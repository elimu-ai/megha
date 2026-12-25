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
 * The steps of one level.
 *
 * @param weak syllables from other levels which still need practice
 */
class Lesson(
    val level: Consonant,
    private val alphabet: Alphabet,
    weak: List<Syllable> = emptyList(),
    private val random: Random = Random.Default,
) {
    private val queue = ArrayDeque<Step>()
    private var started = 0

    /** The syllables taught in this level. Weak ones are picked first. */
    val syllables: List<Syllable> = alphabet.vowels
        .map { Syllable(level, it) }
        .sortedByDescending { it in weak }
        .take(MAX_SYLLABLES)

    /** Number of check questions answered correctly on the first try. */
    var firstTryCorrect = 0
        private set

    init {
        syllables.forEachIndexed { index, syllable ->
            queue.add(Step.Blend(syllable))
            queue.add(Step.Listen(syllable))
            if (index > 0) queue.add(Step.Listen(syllables[random.nextInt(index)]))
        }
        weak.filter { it.consonant != level }.shuffled(random).take(2).forEach { queue.add(Step.Read(it)) }
        syllables.shuffled(random).forEach { queue.add(Step.Read(it, isCheck = true)) }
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
     * Up to three choices. The wrong ones share one sound with the answer, so both sounds must be read.
     * There is no other consonant to choose until a second one has been mastered.
     */
    fun options(answer: Syllable): List<Syllable> {
        val otherVowel = alphabet.vowels.filter { it != answer.vowel }.random(random)
        // Consonants which sound the same (e.g. श and ष) cannot be told apart by ear
        val otherConsonant = alphabet.consonants
            .filter { it.soundIpa != answer.consonant.soundIpa }
            .randomOrNull(random)
        return listOfNotNull(
            answer,
            answer.copy(vowel = otherVowel),
            otherConsonant?.let { answer.copy(consonant = it) },
        ).shuffled(random)
    }

    private companion object {
        const val MAX_SYLLABLES = 5
    }
}
