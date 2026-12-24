package ai.elimu.megha

import ai.elimu.megha.audio.MouthFrame
import ai.elimu.megha.audio.MouthTrack
import org.junit.Assert.assertEquals
import org.junit.Test

class MouthTrackTest {
    private val track = MouthTrack(listOf(0f to "m", 0.13f to "aa"), listOf(0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f))

    @Test
    fun lipsStayClosedForM() = assertEquals(MouthFrame("m", 1f), track.frameAt(0f))

    @Test
    fun mouthFollowsTheVowelAndItsLoudness() {
        assertEquals(MouthFrame("aa", 1f), track.frameAt(0.17f))
        assertEquals(MouthFrame("aa", 0.35f), track.frameAt(0.21f))
    }

    @Test
    fun timesPastTheEndUseTheLastFrame() = assertEquals(MouthFrame("aa", 0.35f), track.frameAt(9f))
}
