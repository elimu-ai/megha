package ai.elimu.megha

import ai.elimu.megha.lesson.Lesson
import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.Level
import ai.elimu.megha.lesson.Step
import ai.elimu.megha.lesson.Syllabary
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.currentLevel
import ai.elimu.megha.lesson.dueSyllables
import ai.elimu.megha.lesson.isUnlocked
import ai.elimu.megha.lesson.starsFor
import ai.elimu.megha.lesson.toPractise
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
    fun dueSyllablesAreBelowTheThreshold() {
        val (low, atThreshold, new) = ma.syllables
        val recall = mapOf(low to 0.79f, atThreshold to 0.8f)
        assertEquals(listOf(low), dueSyllables(listOf(low, atThreshold, new), recall))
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
    fun stars() {
        assertEquals(listOf(1, 2, 3), listOf(3, 4, 5).map { starsFor(it, 5) })
        assertEquals(1, starsFor(1, 2))
    }

    @Test
    fun nextLevelOpensOnceAllEarlierSyllablesAreMemorized() {
        val levels = syllabary.levels
        fun recall(level: Level, probability: Float) = level.syllables.associateWith { probability }
        assertTrue(isUnlocked(ma, levels, emptyMap()))
        assertFalse(isUnlocked(na, levels, emptyMap()))
        assertFalse(isUnlocked(na, levels, recall(ma, 1f) + (ma.syllables.last() to 0.79f)))
        assertTrue(isUnlocked(na, levels, recall(ma, 0.8f)))
        assertEquals(na, currentLevel(levels, recall(ma, 1f)))
    }

    @Test
    fun levelLocksAgainWhenAnEarlierSyllableIsForgotten() {
        val levels = syllabary.levels
        val recall = (ma.syllables + na.syllables).associateWith { 1f }
        assertTrue(isUnlocked(levels[2], levels, recall))
        val forgotten = recall + (ma.syllables.first() to 0f)
        assertFalse(isUnlocked(na, levels, forgotten))
        assertFalse(isUnlocked(levels[2], levels, forgotten))
    }

    @Test
    fun allLevelsAreOpenOnceAllAreMemorized() {
        val recall = syllabary.syllables.associateWith { 1f }
        assertEquals(null, currentLevel(syllabary.levels, recall))
        assertTrue(isUnlocked(syllabary.levels.last(), syllabary.levels, recall))
    }

    @Test
    fun onlySyllablesNotYetMemorizedArePractised() {
        val (forgotten, new) = ma.syllables
        val recall = ma.syllables.associateWith { 1f } + (forgotten to 0.5f) - new
        assertEquals(listOf(forgotten, new), toPractise(ma, recall).syllables)
        assertEquals(ma, toPractise(ma, ma.syllables.associateWith { 1f }))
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
}
