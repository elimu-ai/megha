package ai.elimu.megha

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
    private fun steps(lesson: Lesson) = generateSequence { lesson.next() }.toList()

    @Test
    fun levelHasBlendListenAndCheckSteps() {
        val steps = steps(Lesson(Consonant.MA, random = Random(1)))
        assertEquals(5, steps.count { it is Step.Blend })
        assertEquals(9, steps.count { it is Step.Listen })
        assertEquals(5, steps.count { it is Step.Read })
    }

    @Test
    fun atMostTwoWeakSyllablesFromOtherLevelsAreReviewed() {
        val weak = listOf(Vowel.AA, Vowel.II, Vowel.UU).map { Syllable(Consonant.MA, it) }
        val steps = steps(Lesson(Consonant.NA, weak, Random(1)))
        assertEquals(2, steps.count { it is Step.Read && !it.isCheck })
    }

    @Test
    fun wrongAnswerTeachesAgainThenAsksAgain() {
        val lesson = Lesson(Consonant.MA, random = Random(1))
        lesson.next()
        val question = lesson.next() as Step.Question
        lesson.answer(question, correct = false)
        assertEquals(Step.Blend(question.syllable), lesson.next())
        lesson.next()
        assertEquals(question.retry(), lesson.next())
    }

    @Test
    fun onlyFirstTryCheckAnswersCount() {
        val lesson = Lesson(Consonant.MA, random = Random(1))
        val syllable = Syllable(Consonant.MA, Vowel.AA)
        lesson.answer(Step.Read(syllable, isCheck = true), correct = true)
        lesson.answer(Step.Read(syllable, isRetry = true), correct = true)
        lesson.answer(Step.Listen(syllable), correct = true)
        assertEquals(1, lesson.firstTryCorrect)
    }

    @Test
    fun wrongChoicesShareOneSound() {
        val answer = Syllable(Consonant.SA, Vowel.O)
        val options = Lesson(Consonant.SA, random = Random(1)).options(answer)
        assertEquals(3, options.distinct().size)
        assertTrue(answer in options)
        options.filter { it != answer }.forEach {
            assertTrue((it.consonant == answer.consonant) != (it.vowel == answer.vowel))
        }
    }

    @Test
    fun starsAndUnlocking() {
        assertEquals(listOf(1, 2, 3), listOf(3, 4, 5).map(::starsFor))
        assertTrue(isUnlocked(Consonant.MA, emptyMap()))
        assertFalse(isUnlocked(Consonant.NA, mapOf(Consonant.MA to 1)))
        assertTrue(isUnlocked(Consonant.NA, mapOf(Consonant.MA to 2)))
    }

    @Test
    fun wrongAnswerResetsStreak() {
        val stats = SyllableStats().record(true).record(true).record(false)
        assertEquals(SyllableStats(seen = 3, right = 2, streak = 0), stats)
    }
}
