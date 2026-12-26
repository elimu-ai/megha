package ai.elimu.megha

import ai.elimu.megha.audio.mouthShapes
import org.junit.Assert.assertEquals
import org.junit.Test

class MouthShapesTest {
    @Test
    fun shapesFollowTheOrderOfTheSounds() {
        assertEquals(listOf("m", "aa"), mouthShapes("maː"))
        assertEquals(listOf("aa", "n"), mouthShapes("æt"))
    }

    @Test
    fun unknownSymbolsStillOpenTheMouth() = assertEquals(listOf("aa"), mouthShapes("h"))
}
