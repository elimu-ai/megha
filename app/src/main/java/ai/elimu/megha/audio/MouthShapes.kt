package ai.elimu.megha.audio

/** The mouth shape to draw, and how far it is open (1 = fully). */
data class MouthFrame(val shape: String, val open: Float)

/** The IPA symbols which each mouth shape stands for. */
private val SYMBOLS_BY_SHAPE = mapOf(
    "m" to "mpb",
    "n" to "ntdkgɡŋɳʈɖ",
    "s" to "szfvʃʒʂ",
    "l" to "lɫɭ",
    "r" to "rɾɹɽ",
    "aa" to "aɑæʌəɐ",
    "ii" to "iɪj",
    "uu" to "uʊw",
    "e" to "eɛ",
    "o" to "oɔɒ",
)

/** The mouth shapes of a sound, in the order in which they are said. */
fun mouthShapes(soundIpa: String): List<String> =
    soundIpa.mapNotNull { symbol -> SYMBOLS_BY_SHAPE.entries.firstOrNull { symbol in it.value }?.key }
        .ifEmpty { listOf("aa") }
