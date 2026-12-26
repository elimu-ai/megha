package ai.elimu.megha.ui

import ai.elimu.analytics.utils.AssessmentEventUtil
import ai.elimu.analytics.utils.LearningEventUtil
import ai.elimu.megha.BuildConfig
import ai.elimu.megha.ProgressStore
import ai.elimu.megha.loadMasteredAlphabet
import ai.elimu.megha.audio.ClipPlayer
import ai.elimu.megha.audio.MouthFrame
import ai.elimu.megha.audio.Speech
import ai.elimu.megha.audio.loadMouthTracks
import ai.elimu.megha.lesson.Alphabet
import ai.elimu.megha.lesson.Consonant
import ai.elimu.megha.lesson.Lesson
import ai.elimu.megha.lesson.Step
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.isUnlocked
import ai.elimu.megha.lesson.starsFor
import ai.elimu.model.v2.enums.Language
import ai.elimu.model.v2.enums.content.LiteracySkill
import android.app.Application
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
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
import java.util.Locale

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

    var consonantHeard = false
    var vowelHeard = false
}

sealed interface Screen {
    data object Home : Screen
    data class Playing(val turn: Turn) : Screen
    data class Finished(val syllables: List<Syllable>, val stars: Int) : Screen
}

private const val LOCKED = "locked"

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val store = ProgressStore(application)
    private val player = ClipPlayer(application.assets, loadMouthTracks(application.assets))

    /** Null while loading. */
    var alphabet by mutableStateOf<Alphabet?>(null)
        private set
    var screen by mutableStateOf<Screen>(Screen.Home)
        private set
    var stars by mutableStateOf(emptyMap<Consonant, Int>())
        private set
    var mood by mutableStateOf(Mood.SMILE)
        private set
    var mouth by mutableStateOf<MouthFrame?>(null)
        private set

    private val speech = Speech(application)
    private val clips = application.assets.list("audio").orEmpty().map { it.removeSuffix(".ogg") }.toSet()

    /** What to say when there is no clip with that name. */
    private val spokenText
        get() = alphabet?.run {
            consonants.associate { it.key to it.letter } +
                vowels.associate { it.key to it.letter } +
                syllables.associate { it.id to it.text }
        }.orEmpty() + (LOCKED to if (isDeviceEnglish) "First learn the letter sounds." else "पहले अक्षरों की आवाज़ें सीखो")

    private val isEnglishContent get() = alphabet?.language == Language.ENG

    /** Instructions follow the device locale: English, or Hindi for any other language. */
    private val isDeviceEnglish get() = Locale.getDefault().language == "en"

    /** Spoken instructions are recorded once per language. */
    private fun instruction(name: String) = if (isDeviceEnglish) "eng_$name" else name

    private var lesson: Lesson? = null
    private var audioJob: Job? = null
    private var turnJob: Job? = null
    private var paused = false
    private var loadJob: Job? = null

    // Content is loaded off the main thread, but the thread needs a Looper because the
    // Content Provider library shows a Toast when loading fails
    private val loaderThread = HandlerThread("ContentLoader").apply { start() }
    private val loaderDispatcher = Handler(loaderThread.looper).asCoroutineDispatcher()

    /** Plays clips in order, replacing whatever was playing. */
    private fun play(vararg names: String): Job {
        audioJob?.cancel()
        mouth = null
        return viewModelScope.launch {
            if (paused) return@launch
            for (name in names) {
                if (name in clips) player.play(name) { mouth = it } else spokenText[name]?.let {
                    val isEnglish = if (name == LOCKED) isDeviceEnglish else isEnglishContent
                    speech.speak(it, if (isEnglish) Locale("en", "IN") else Locale("hi", "IN"))
                }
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
        audioJob?.cancel()
    }

    fun resume() {
        paused = false
        // The child may have mastered more letter-sounds in another app
        if (screen == Screen.Home) load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val loaded = withContext(loaderDispatcher) { loadMasteredAlphabet(getApplication()) }
            stars = store.stars(loaded.levels)
            alphabet = loaded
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
        play(if (alphabet?.levels?.isEmpty() == true) LOCKED else instruction("p_home"))
    }

    fun chooseLevel(level: Consonant) {
        val alphabet = alphabet ?: return
        val levels = alphabet.levels
        if (isUnlocked(level, levels, stars)) {
            lesson = Lesson(level, alphabet, store.weakSyllables(alphabet.syllables))
            advance()
        } else {
            // Say the letter which has to be learned first
            play(levels[levels.indexOf(level) - 1].key)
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
            is Step.Blend -> play(instruction("p_blend"), *syllable.soundKeys.toTypedArray())
            is Step.Listen -> play(instruction("p_listen"), syllable.id)
            is Step.Read -> play(instruction("p_read"))
        }
    }

    fun replay(turn: Turn) {
        val syllable = turn.step.syllable
        when (turn.step) {
            is Step.Blend -> if (turn.merged) sayBlend(syllable) else introduce(turn)
            is Step.Listen -> if (turn.correct == null) play(syllable.id)
            is Step.Read -> play(instruction("p_read"))
        }
    }

    fun sayBlend(syllable: Syllable) {
        play(*syllable.soundKeys.toTypedArray(), syllable.id)
    }

    fun say(syllable: Syllable) {
        play(syllable.id)
    }

    fun tapSound(turn: Turn, isConsonant: Boolean) {
        if (turn.merging) return
        val syllable = turn.step.syllable
        play(if (isConsonant) syllable.consonant.key else syllable.vowel.key)
        if (isConsonant) turn.consonantHeard = true else turn.vowelHeard = true
        // Children who cannot drag yet can tap both sounds instead
        if (turn.consonantHeard && turn.vowelHeard) {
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
            val audio = play(*syllable.soundKeys.toTypedArray(), syllable.id, syllable.id)
            audio.join()
            if (!audio.isCancelled) mood = Mood.HAPPY
        }
    }

    fun pick(turn: Turn, choice: Syllable) {
        if (turn.correct != null) return
        turn.picked = choice
        play(choice.id)
    }

    fun answer(turn: Turn, choice: Syllable) {
        val lesson = lesson ?: return
        val question = turn.step as? Step.Question ?: return
        if (turn.correct != null) return
        val correct = choice == question.syllable
        if (!question.isRetry) store.record(question.syllable, correct)
        // Only first tries of listening questions and reading checks are assessments
        val isAssessment = question is Step.Listen || (question is Step.Read && question.isCheck)
        if (isAssessment && !question.isRetry) reportAssessment(turn, correct)
        lesson.answer(question, correct)
        turn.picked = choice
        turn.correct = correct
        if (!correct) mood = Mood.OH
        turnJob = viewModelScope.launch {
            if (correct) {
                play(question.syllable.id).join()
                mood = Mood.HAPPY
                play(instruction(if (lesson.stepNumber % 3 == 0) "p_great" else "p_good")).join()
            } else {
                play(instruction("p_again")).join()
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
        store.saveStars(lesson.level, earned)
        this.lesson = null
        mood = Mood.HAPPY
        screen = Screen.Finished(lesson.syllables, earned)
        play(instruction("p_great"), instruction("p_tell"))
    }
}
