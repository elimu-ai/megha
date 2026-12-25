package ai.elimu.megha

import ai.elimu.megha.lesson.Alphabet
import ai.elimu.megha.lesson.Consonant
import ai.elimu.megha.lesson.Lesson
import ai.elimu.megha.lesson.Step
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.SyllableStats
import ai.elimu.megha.lesson.Vowel
import ai.elimu.megha.lesson.isUnlocked
import ai.elimu.megha.lesson.starsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LessonTest {
    private val alphabet = Alphabet(
        consonants = listOf("म" to "m", "न" to "n", "स" to "s", "ल" to "l", "र" to "r")
            .map { (letter, soundIpa) -> Consonant(letter, soundIpa) },
        vowels = listOf("आ" to "ा", "ई" to "ी", "ऊ" to "ू", "ए" to "े", "ओ" to "ो")
            .map { (letter, matra) -> Vowel(letter, matra) },
    )
    private val ma = alphabet.consonants[0]
    private val na = alphabet.consonants[1]
    private val sa = alphabet.consonants[2]
    private val vowels = alphabet.vowels
    private fun steps(lesson: Lesson) = generateSequence { lesson.next() }.toList()

    @Test
    fun levelHasBlendListenAndCheckSteps() {
        val steps = steps(Lesson(ma, alphabet, random = Random(1)))
        assertEquals(5, steps.count { it is Step.Blend })
        assertEquals(9, steps.count { it is Step.Listen })
        assertEquals(5, steps.count { it is Step.Read })
    }

    @Test
    fun atMostTwoWeakSyllablesFromOtherLevelsAreReviewed() {
        val weak = vowels.take(3).map { Syllable(ma, it) }
        val steps = steps(Lesson(na, alphabet, weak, Random(1)))
        assertEquals(2, steps.count { it is Step.Read && !it.isCheck })
    }

    @Test
    fun wrongAnswerTeachesAgainThenAsksAgain() {
        val lesson = Lesson(ma, alphabet, random = Random(1))
        lesson.next()
        val question = lesson.next() as Step.Question
        lesson.answer(question, correct = false)
        assertEquals(Step.Blend(question.syllable), lesson.next())
        lesson.next()
        assertEquals(question.retry(), lesson.next())
    }

    @Test
    fun onlyFirstTryCheckAnswersCount() {
        val lesson = Lesson(ma, alphabet, random = Random(1))
        val syllable = Syllable(ma, vowels[0])
        lesson.answer(Step.Read(syllable, isCheck = true), correct = true)
        lesson.answer(Step.Read(syllable, isRetry = true), correct = true)
        lesson.answer(Step.Listen(syllable), correct = true)
        assertEquals(1, lesson.firstTryCorrect)
    }

    @Test
    fun wrongChoicesShareOneSound() {
        val answer = Syllable(sa, vowels[4])
        val options = Lesson(sa, alphabet, random = Random(1)).options(answer)
        assertEquals(3, options.distinct().size)
        assertTrue(answer in options)
        options.filter { it != answer }.forEach {
            assertTrue((it.consonant == answer.consonant) != (it.vowel == answer.vowel))
        }
    }

    @Test
    fun starsAndUnlocking() {
        assertEquals(listOf(1, 2, 3), listOf(3, 4, 5).map { starsFor(it, 5) })
        assertEquals(1, starsFor(1, 2))
        val levels = alphabet.levels
        assertTrue(isUnlocked(ma, levels, emptyMap()))
        assertFalse(isUnlocked(na, levels, mapOf(ma to 1)))
        assertTrue(isUnlocked(na, levels, mapOf(ma to 2)))
        assertTrue(isUnlocked(na, levels, mapOf(na to 1)))
    }

    @Test
    fun oneConsonantAndTwoVowelsGiveTwoChoices() {
        val small = Alphabet(listOf(ma), vowels.take(2))
        val lesson = Lesson(ma, small, random = Random(1))
        assertEquals(small.syllables.toSet(), lesson.options(small.syllables[0]).toSet())
    }

    @Test
    fun noLevelsUntilTwoVowelsAreMastered() {
        assertEquals(emptyList<Any>(), Alphabet(listOf(ma), vowels.take(1)).levels)
    }

    @Test
    fun wrongAnswerResetsStreak() {
        val stats = SyllableStats().record(true).record(true).record(false)
        assertEquals(SyllableStats(seen = 3, right = 2, streak = 0), stats)
    }
}
