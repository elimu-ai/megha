package ai.elimu.megha

import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.Word
import ai.elimu.megha.lesson.pairsByFrequency
import org.junit.Assert.assertEquals
import org.junit.Test

class LetterSoundPairsTest {
    private val c = LetterSound(1, "c", "k", 0)
    private val a = LetterSound(2, "a", "æ", 0)
    private val t = LetterSound(3, "t", "t", 0)
    private val silent = LetterSound(4, "e", "", 0)

    private fun texts(vararg words: Word) = pairsByFrequency(words.toList()).map { it.first.letters + it.second.letters }

    @Test
    fun usageCountsAreSummedAcrossWords() {
        assertEquals(listOf("at", "ca"), texts(Word(listOf(c, a), 5), Word(listOf(a, t), 3), Word(listOf(a, t), 4)))
    }

    @Test
    fun unusedAndSilentPairsAreSkipped() {
        assertEquals(listOf("ca"), texts(Word(listOf(c, a, silent), 1), Word(listOf(a, t), 0)))
    }
}
