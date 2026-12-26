package ai.elimu.megha.lesson

import kotlin.random.Random

sealed interface Step {
    val syllable: Syllable

    /** Blend the two sounds of a syllable. */
    data class Blend(override val syllable: Syllable) : Step

    /** A step the child can get right or wrong. */
    sealed interface Question : Step {
        val isRetry: Boolean
        fun retry(): Question
    }

    /** Hear a syllable and find its letters. */
    data class Listen(override val syllable: Syllable, override val isRetry: Boolean = false) : Question {
        override fun retry() = copy(isRetry = true)
    }

    /** Read a syllable and find its sound. */
    data class Read(
        override val syllable: Syllable,
        val isCheck: Boolean = false,
        override val isRetry: Boolean = false,
    ) : Question {
        override fun retry() = copy(isRetry = true, isCheck = false)
    }
}

/**
 * The steps of one lesson. Reviews come first, and are asked without being taught again. Any
 * remaining places are filled with the syllables of the chosen level.
 *
 * @param reviews syllables which are due for review, most important first
 */
class Lesson(
    level: Level,
    private val syllabary: Syllabary,
    reviews: List<Syllable> = emptyList(),
    private val random: Random = Random.Default,
) {
    private val queue = ArrayDeque<Step>()
    private var started = 0

    private val reviewed = reviews.take(SYLLABLES_PER_LESSON)

    /** The syllables taught or reviewed in this lesson. */
    val syllables: List<Syllable> = (reviewed + level.syllables).distinct().take(SYLLABLES_PER_LESSON)

    /** Number of check questions answered correctly on the first try. */
    var firstTryCorrect = 0
        private set

    init {
        reviewed.shuffled(random).forEach { queue.add(Step.Read(it, isCheck = true)) }
        val taught = syllables - reviewed.toSet()
        taught.forEachIndexed { index, syllable ->
            queue.add(Step.Blend(syllable))
            queue.add(Step.Listen(syllable))
            if (index > 0) queue.add(Step.Listen(taught[random.nextInt(index)]))
        }
        taught.shuffled(random).forEach { queue.add(Step.Read(it, isCheck = true)) }
    }

    /** How far through the level the current step is, from 0 to 1. */
    val progress: Float
        get() = ((started - 1).coerceAtLeast(0).toFloat() / (started + queue.size).coerceAtLeast(1))

    val stepNumber get() = started

    /** Returns the next step, or null when the level is complete. */
    fun next(): Step? = queue.removeFirstOrNull()?.also { started++ }

    fun answer(question: Step.Question, correct: Boolean) {
        if (correct) {
            if (question is Step.Read && question.isCheck && !question.isRetry) firstTryCorrect++
        } else {
            // Teach it again now, then ask again a little later
            queue.add(minOf(1, queue.size), question.retry())
            queue.addFirst(Step.Blend(question.syllable))
        }
    }

    /**
     * Up to three choices. Where possible, the wrong ones share one letter-sound with the answer, so
     * both letter-sounds must be read.
     */
    fun options(answer: Syllable): List<Syllable> {
        // Syllables which sound the same cannot be told apart by ear
        val others = syllabary.syllables.filter { it.soundIpa != answer.soundIpa }.shuffled(random)
        val similar = listOfNotNull(
            others.firstOrNull { it.first == answer.first },
            others.firstOrNull { it.second == answer.second },
        )
        val wrong = (similar + others).distinctBy { it.soundIpa }.take(2)
        return (wrong + answer).shuffled(random)
    }
}
