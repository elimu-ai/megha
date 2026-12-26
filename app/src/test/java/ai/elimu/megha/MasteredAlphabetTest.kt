package ai.elimu.megha

import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.contentLanguage
import ai.elimu.megha.lesson.isMastered
import ai.elimu.megha.lesson.masteredAlphabet
import ai.elimu.model.v2.enums.Language
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MasteredAlphabetTest {
    private val content = listOf("म", "न", "आ", "ा", "ई", "अ", "क्ष")
        .mapIndexed { index, letters -> LetterSound(index.toLong(), letters, letters, usageCount = 100 - index) }

    private fun alphabet(vararg mastered: String) = masteredAlphabet(content) { it.letters in mastered }

    @Test
    fun onlyMasteredLettersMakeSyllables() {
        assertEquals(listOf("मी"), alphabet("म", "ई").syllables.map { it.text })
    }

    @Test
    fun syllableHasTheIdsOfItsConsonantAndMatra() {
        assertEquals(listOf(0L, 3L), alphabet("म", "आ", "ा").syllables.single().letterSoundIds)
    }

    @Test
    fun vowelNeedsBothItsLetterAndItsMatra() {
        assertTrue(alphabet("म", "आ").vowels.isEmpty())
        assertTrue(alphabet("म", "ा").vowels.isEmpty())
        assertEquals(listOf("मा"), alphabet("म", "आ", "ा").syllables.map { it.text })
    }

    @Test
    fun inherentVowelAndConjunctsAreSkipped() {
        val alphabet = alphabet("अ", "क्ष")
        assertTrue(alphabet.consonants.isEmpty())
        assertTrue(alphabet.vowels.isEmpty())
    }

    @Test
    fun englishSyllablesAreReadVowelFirst() {
        val english = listOf(LetterSound(1, "m", "m", 2), LetterSound(2, "a", "æ", 1))
        val syllable = masteredAlphabet(english, Language.ENG) { true }.syllables.single()
        assertEquals("am", syllable.text)
        assertEquals("eng_am", syllable.id)
        assertEquals(listOf("eng_a", "eng_m"), syllable.soundKeys)
        assertEquals(listOf(2L, 1L), syllable.letterSoundIds)
    }

    @Test
    fun onlyShortVowelsAndFinalConsonantsAreBlendedInEnglish() {
        val english = listOf(LetterSound(1, "a", "eɪ", 3), LetterSound(2, "r", "r", 2), LetterSound(3, "s", "z", 1))
        val alphabet = masteredAlphabet(english, Language.ENG) { true }
        assertTrue(alphabet.consonants.isEmpty())
        assertTrue(alphabet.vowels.isEmpty())
    }

    @Test
    fun contentLanguageComesFromTheScriptOfTheLetters() {
        assertEquals(Language.HIN, contentLanguage(content))
        assertEquals(Language.ENG, contentLanguage(listOf(LetterSound(1, "m", "m", 1))))
    }

    @Test
    fun masteryNeedsTwoCorrectAnswersInARow() {
        assertFalse(isMastered(emptyList()))
        assertFalse(isMastered(listOf(1f)))
        assertFalse(isMastered(listOf(0f, 1f, 1f)))
        assertTrue(isMastered(listOf(1f, 1f, 0f)))
    }
}
