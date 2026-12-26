package ai.elimu.megha

import ai.elimu.megha.lesson.Lesson
import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.Level
import ai.elimu.megha.lesson.Step
import ai.elimu.megha.lesson.Syllabary
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.SyllableStats
import ai.elimu.megha.lesson.dueSyllables
import ai.elimu.megha.lesson.isUnlocked
import ai.elimu.megha.lesson.starsFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LessonTest {
    private val consonants = listOf("म" to "m", "न" to "n", "स" to "s", "ल" to "l", "र" to "r")
        .mapIndexed { index, (letters, ipa) -> LetterSound(index.toLong(), letters, ipa, 0) }
    private val vowels = listOf("ा" to "aː", "ी" to "iː", "ू" to "uː", "े" to "eː", "ो" to "oː")
        .mapIndexed { index, (letters, ipa) -> LetterSound(10L + index, letters, ipa, 0) }
    private val syllabary = Syllabary(consonants.flatMap { first -> vowels.map { Syllable(first, it) } })
    private val ma = syllabary.levels[0]
    private val na = syllabary.levels[1]
    private fun steps(lesson: Lesson) = generateSequence { lesson.next() }.toList()

    @Test
    fun levelHasBlendListenAndCheckSteps() {
        val steps = steps(Lesson(ma, syllabary, random = Random(1)))
        assertEquals(5, steps.count { it is Step.Blend })
        assertEquals(9, steps.count { it is Step.Listen })
        assertEquals(5, steps.count { it is Step.Read })
    }

    @Test
    fun reviewsAreAskedFirstWithoutBeingTaught() {
        val reviews = ma.syllables.take(2)
        val lesson = Lesson(na, syllabary, reviews, Random(1))
        val steps = steps(lesson)
        assertEquals(reviews.toSet(), steps.take(2).map { (it as Step.Read).syllable }.toSet())
        assertTrue(steps.drop(2).none { it.syllable in reviews && it !is Step.Read })
        assertEquals(reviews + na.syllables.take(3), lesson.syllables)
    }

    @Test
    fun fullReviewLessonTeachesNothingNew() {
        val steps = steps(Lesson(na, syllabary, syllabary.syllables.take(8), Random(1)))
        assertEquals(5, steps.size)
        assertTrue(steps.all { it is Step.Read && it.isCheck })
    }

    @Test
    fun dueSyllablesAreBelowTheThresholdAndNotYetAsked() {
        val (low, atThreshold, alreadyAsked, new) = ma.syllables
        val recall = mapOf(low to 0.79f, atThreshold to 0.8f, alreadyAsked to 0f)
        assertEquals(listOf(low), dueSyllables(listOf(low, atThreshold, alreadyAsked, new), recall, setOf(alreadyAsked)))
    }

    @Test
    fun wrongAnswerTeachesAgainThenAsksAgain() {
        val lesson = Lesson(ma, syllabary, random = Random(1))
        lesson.next()
        val question = lesson.next() as Step.Question
        lesson.answer(question, correct = false)
        assertEquals(Step.Blend(question.syllable), lesson.next())
        lesson.next()
        assertEquals(question.retry(), lesson.next())
    }

    @Test
    fun onlyFirstTryCheckAnswersCount() {
        val lesson = Lesson(ma, syllabary, random = Random(1))
        val syllable = ma.syllables[0]
        lesson.answer(Step.Read(syllable, isCheck = true), correct = true)
        lesson.answer(Step.Read(syllable, isRetry = true), correct = true)
        lesson.answer(Step.Listen(syllable), correct = true)
        assertEquals(1, lesson.firstTryCorrect)
    }

    @Test
    fun wrongChoicesShareOneSound() {
        val answer = syllabary.syllables[14]
        val options = Lesson(na, syllabary, random = Random(1)).options(answer)
        assertEquals(3, options.distinct().size)
        assertTrue(answer in options)
        options.filter { it != answer }.forEach {
            assertTrue((it.first == answer.first) != (it.second == answer.second))
        }
    }

    @Test
    fun starsAndUnlocking() {
        assertEquals(listOf(1, 2, 3), listOf(3, 4, 5).map { starsFor(it, 5) })
        assertEquals(1, starsFor(1, 2))
        val levels = syllabary.levels
        fun stars(level: Level, count: Int) = level.syllables.associateWith { count }
        assertTrue(isUnlocked(ma, levels, emptyMap()))
        assertFalse(isUnlocked(na, levels, stars(ma, 1)))
        assertTrue(isUnlocked(na, levels, stars(ma, 2)))
        assertTrue(isUnlocked(na, levels, stars(na, 1)))
    }

    @Test
    fun twoSyllablesGiveTwoChoices() {
        val small = Syllabary(syllabary.syllables.take(2))
        val lesson = Lesson(small.levels.single(), small, random = Random(1))
        assertEquals(small.syllables.toSet(), lesson.options(small.syllables[0]).toSet())
    }

    @Test
    fun noLevelsUntilTwoSyllablesCanBeRead() {
        assertEquals(emptyList<Level>(), Syllabary(syllabary.syllables.take(1)).levels)
    }

    @Test
    fun wrongAnswerResetsStreak() {
        val stats = SyllableStats().record(true).record(true).record(false)
        assertEquals(SyllableStats(seen = 3, right = 2, streak = 0), stats)
    }
}
