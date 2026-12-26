package ai.elimu.megha.ui

import ai.elimu.analytics.utils.AssessmentEventUtil
import ai.elimu.analytics.utils.LearningEventUtil
import ai.elimu.megha.BuildConfig
import ai.elimu.megha.ProgressStore
import ai.elimu.megha.R
import ai.elimu.megha.loadLetterSoundPairs
import ai.elimu.megha.loadMasteredSyllabary
import ai.elimu.megha.loadRecallProbabilities
import ai.elimu.megha.audio.MouthFrame
import ai.elimu.megha.audio.Speech
import ai.elimu.megha.audio.localeFor
import ai.elimu.megha.audio.mouthShapes
import ai.elimu.megha.lesson.Lesson
import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.Level
import ai.elimu.megha.lesson.Step
import ai.elimu.megha.lesson.Syllabary
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.dueSyllables
import ai.elimu.megha.lesson.isUnlocked
import ai.elimu.megha.lesson.starsFor
import ai.elimu.model.v2.enums.content.LiteracySkill
import android.app.Application
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** After a break this long, syllables asked before it can be reviewed again. */
private const val NEW_SITTING_AFTER_MS = 30 * 60 * 1000L

enum class Mood { SMILE, HAPPY, OH }

/** One step on screen, with what the child has done in it so far. */
class Turn(val step: Step, val progress: Float, val options: List<Syllable>) {
    val startTimeMs = SystemClock.elapsedRealtime()

    /** Blend: the two sounds are moving together. */
    var merging by mutableStateOf(false)

    /** Blend: the syllable has appeared. */
    var merged by mutableStateOf(false)

    /** Question: the choice tapped. */
    var picked by mutableStateOf<Syllable?>(null)

    /** Question: whether the answer was right, or null before answering. */
    var correct by mutableStateOf<Boolean?>(null)

    var firstHeard = false
    var secondHeard = false
}

sealed interface Screen {
    data object Home : Screen
    data class Playing(val turn: Turn) : Screen
    data class Finished(val syllables: List<Syllable>, val stars: Int) : Screen
}

/** Something to be spoken. Where [soundIpa] is given, the astronaut's mouth follows it. */
private data class Utterance(val text: String, val soundIpa: String? = null)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ProgressStore(application)

    /** Null while loading. */
    var syllabary by mutableStateOf<Syllabary?>(null)
        private set
    var screen by mutableStateOf<Screen>(Screen.Home)
        private set
    var stars by mutableStateOf(emptyMap<Syllable, Int>())
        private set
    var mood by mutableStateOf(Mood.SMILE)
        private set
    var mouth by mutableStateOf<MouthFrame?>(null)
        private set

    private val speech = Speech(application)

    /** Of the syllables which have been assessed. */
    private var recall = emptyMap<Syllable, Float>()

    /** Syllables asked in this sitting. */
    private val asked = mutableSetOf<Syllable>()
    private var pausedAtMs: Long? = null

    /** Kept, since extracting the pairs is slow. Only the masteries are reloaded. */
    private var cachedPairs: List<Pair<LetterSound, LetterSound>>? = null

    private fun utterance(letterSound: LetterSound) = Utterance(letterSound.spokenLetters, letterSound.soundIpa)
    private fun utterance(syllable: Syllable) = Utterance(syllable.text, syllable.soundIpa)
    private fun sounds(syllable: Syllable) = arrayOf(utterance(syllable.first), utterance(syllable.second))

    /** Instructions follow the device locale: English (values-en), or Hindi for any other language. */
    private fun instruction(@StringRes id: Int) = Utterance(getApplication<Application>().getString(id))

    private var lesson: Lesson? = null
    private var audioJob: Job? = null
    private var turnJob: Job? = null
    private var paused = false
    private var loadJob: Job? = null

    // Content is loaded off the main thread, but the thread needs a Looper because the
    // Content Provider library shows a Toast when loading fails
    private val loaderThread = HandlerThread("ContentLoader").apply { start() }
    private val loaderDispatcher = Handler(loaderThread.looper).asCoroutineDispatcher()

    /** Speaks in order, replacing whatever was being spoken. */
    private fun play(vararg utterances: Utterance): Job {
        audioJob?.cancel()
        mouth = null
        return viewModelScope.launch {
            if (paused) return@launch
            for ((text, soundIpa) in utterances) {
                val shapes = soundIpa?.let(::mouthShapes).orEmpty()
                speech.speak(text, localeFor(text), shapes) { mouth = it }
                delay(180)
            }
        }.also { audioJob = it }
    }

    override fun onCleared() {
        speech.shutdown()
        loaderThread.quitSafely()
    }

    fun pause() {
        paused = true
        pausedAtMs = SystemClock.elapsedRealtime()
        audioJob?.cancel()
    }

    fun resume() {
        paused = false
        pausedAtMs?.let { if (SystemClock.elapsedRealtime() - it >= NEW_SITTING_AFTER_MS) asked.clear() }
        // The child may have mastered more letter-sounds in another app
        if (screen == Screen.Home) load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val (loaded, loadedRecall) = withContext(loaderDispatcher) {
                val pairs = cachedPairs
                    ?: loadLetterSoundPairs(getApplication()).also { cachedPairs = it.ifEmpty { null } }
                val mastered = loadMasteredSyllabary(getApplication(), pairs)
                mastered to loadRecallProbabilities(getApplication(), mastered.syllables)
            }
            recall = loadedRecall
            stars = store.stars(loaded.syllables)
            syllabary = loaded
        }
    }

    fun goHome() {
        turnJob?.cancel()
        audioJob?.cancel()
        lesson = null
        mood = Mood.SMILE
        screen = Screen.Home
        load()
    }

    fun sayHomeInstruction() {
        play(if (syllabary?.levels?.isEmpty() == true) instruction(R.string.p_locked) else instruction(R.string.p_home))
    }

    fun chooseLevel(level: Level) {
        val syllabary = syllabary ?: return
        val levels = syllabary.levels
        if (isUnlocked(level, levels, stars)) {
            lesson = Lesson(level, syllabary, dueSyllables(syllabary.syllables, recall, asked))
            advance()
        } else {
            // Say the syllable which has to be learned first
            play(utterance(levels[levels.indexOf(level) - 1].syllables.first()))
        }
    }

    fun advance() {
        val lesson = lesson ?: return
        turnJob?.cancel()
        val step = lesson.next() ?: return finish(lesson)
        val options = if (step is Step.Question) lesson.options(step.syllable) else emptyList()
        val turn = Turn(step, lesson.progress, options)
        mood = Mood.SMILE
        screen = Screen.Playing(turn)
        introduce(turn)
    }

    private fun introduce(turn: Turn) {
        val syllable = turn.step.syllable
        when (turn.step) {
            is Step.Blend -> play(instruction(R.string.p_blend), *sounds(syllable))
            is Step.Listen -> play(instruction(R.string.p_listen), utterance(syllable))
            is Step.Read -> play(instruction(R.string.p_read))
        }
    }

    fun replay(turn: Turn) {
        val syllable = turn.step.syllable
        when (turn.step) {
            is Step.Blend -> if (turn.merged) sayBlend(syllable) else introduce(turn)
            is Step.Listen -> if (turn.correct == null) play(utterance(syllable))
            is Step.Read -> play(instruction(R.string.p_read))
        }
    }

    fun sayBlend(syllable: Syllable) {
        play(*sounds(syllable), utterance(syllable))
    }

    fun say(syllable: Syllable) {
        play(utterance(syllable))
    }

    fun tapSound(turn: Turn, isFirst: Boolean) {
        if (turn.merging) return
        val syllable = turn.step.syllable
        play(utterance(if (isFirst) syllable.first else syllable.second))
        if (isFirst) turn.firstHeard = true else turn.secondHeard = true
        // Children who cannot drag yet can tap both sounds instead
        if (turn.firstHeard && turn.secondHeard) {
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
                delay(1100)
                merge(turn)
            }
        }
    }

    fun merge(turn: Turn) {
        if (turn.merging) return
        turn.merging = true
        val syllable = turn.step.syllable
        // Not cancelling the previous turnJob: it may be the one calling this
        turnJob = viewModelScope.launch {
            delay(300)
            turn.merged = true
            reportLearning(syllable)
            val audio = play(*sounds(syllable), utterance(syllable), utterance(syllable))
            audio.join()
            if (!audio.isCancelled) mood = Mood.HAPPY
        }
    }

    fun pick(turn: Turn, choice: Syllable) {
        if (turn.correct != null) return
        turn.picked = choice
        play(utterance(choice))
    }

    fun answer(turn: Turn, choice: Syllable) {
        val lesson = lesson ?: return
        val question = turn.step as? Step.Question ?: return
        if (turn.correct != null) return
        val correct = choice == question.syllable
        asked += question.syllable
        // Only first tries of listening questions and reading checks are assessments
        val isAssessment = question is Step.Listen || (question is Step.Read && question.isCheck)
        if (isAssessment && !question.isRetry) reportAssessment(turn, correct)
        lesson.answer(question, correct)
        turn.picked = choice
        turn.correct = correct
        if (!correct) mood = Mood.OH
        turnJob = viewModelScope.launch {
            if (correct) {
                play(utterance(question.syllable)).join()
                mood = Mood.HAPPY
                play(instruction(if (lesson.stepNumber % 3 == 0) R.string.p_great else R.string.p_good)).join()
            } else {
                play(instruction(R.string.p_again)).join()
            }
            delay(400)
            advance()
        }
    }

    private fun reportLearning(syllable: Syllable) {
        val letterSoundIds = JSONArray(syllable.letterSoundIds)
        LearningEventUtil.reportLiteracyLearningEvent(
            literacySkill = LiteracySkill.SYLLABLE_NAMING,
            additionalData = JSONObject().put("letter_sound_ids", letterSoundIds),
            context = getApplication(),
            analyticsApplicationId = BuildConfig.ANALYTICS_APPLICATION_ID,
        )
    }

    private fun reportAssessment(turn: Turn, correct: Boolean) {
        val letterSoundIds = JSONArray(turn.step.syllable.letterSoundIds)
        AssessmentEventUtil.reportLiteracyAssessmentEvent(
            literacySkill = LiteracySkill.SYLLABLE_NAMING,
            masteryScore = if (correct) 1f else 0f,
            timeSpentMs = SystemClock.elapsedRealtime() - turn.startTimeMs,
            additionalData = JSONObject().put("letter_sound_ids", letterSoundIds),
            context = getApplication(),
            analyticsApplicationId = BuildConfig.ANALYTICS_APPLICATION_ID,
        )
    }

    private fun finish(lesson: Lesson) {
        val earned = starsFor(lesson.firstTryCorrect, lesson.syllables.size)
        store.saveStars(Level(lesson.syllables), earned)
        this.lesson = null
        mood = Mood.HAPPY
        screen = Screen.Finished(lesson.syllables, earned)
        play(instruction(R.string.p_great), instruction(R.string.p_tell))
    }
}
