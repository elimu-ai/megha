package ai.elimu.megha.audio

/** The mouth shape to draw, and how far it is open (1 = fully). */
data class MouthFrame(val shape: String, val open: Float)

/**
 * How the mouth moves during one clip.
 *
 * @param shapes start time in seconds and shape, in time order
 * @param loudness volume from 0 to 1 for each 40 ms of the clip
 */
class MouthTrack(private val shapes: List<Pair<Float, String>>, private val loudness: List<Float>) {

    fun frameAt(seconds: Float): MouthFrame {
        val shape = (shapes.lastOrNull { it.first <= seconds } ?: shapes.first()).second
        val level = loudness[(seconds / 0.04f).toInt().coerceIn(0, loudness.lastIndex)]
        val open = when {
            shape == "m" -> 1f // lips stay closed
            level < 0.08f -> 0.35f
            else -> 0.65f + 0.35f * level
        }
        return MouthFrame(shape, open)
    }
}
