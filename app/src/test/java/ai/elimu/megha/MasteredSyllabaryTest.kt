package ai.elimu.megha

import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.isMastered
import ai.elimu.megha.lesson.masteredSyllabary
import ai.elimu.megha.lesson.withSpokenLetters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MasteredSyllabaryTest {
    private val ma = LetterSound(1, "म", "m", 3)
    private val aaMatra = LetterSound(2, "ा", "aː", 2)
    private val aa = LetterSound(3, "आ", "aː", 1)

    @Test
    fun bothLetterSoundsMustBeMastered() {
        val syllabary = masteredSyllabary(listOf(ma to aaMatra, ma to aa)) { it != aa }
        assertEquals(listOf("मा"), syllabary.syllables.map { it.text })
        assertEquals(listOf(1L, 2L), syllabary.syllables.single().letterSoundIds)
    }

    @Test
    fun vowelSignIsSpokenAsTheLetterWithTheSameSound() {
        assertEquals(listOf("म", "आ", "आ"), withSpokenLetters(listOf(ma, aaMatra, aa)).map { it.spokenLetters })
    }

    @Test
    fun masteryNeedsTwoCorrectAnswersInARow() {
        assertFalse(isMastered(emptyList()))
        assertFalse(isMastered(listOf(1f)))
        assertFalse(isMastered(listOf(0f, 1f, 1f)))
        assertTrue(isMastered(listOf(1f, 1f, 0f)))
    }
}
