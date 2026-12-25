package ai.elimu.megha.lesson

/** Keys used in the names of the bundled audio clips. */
private val CLIP_KEYS = mapOf(
    "म" to "m", "न" to "n", "स" to "s", "ल" to "l", "र" to "r",
    "आ" to "aa", "ई" to "ii", "ऊ" to "uu", "ए" to "e", "ओ" to "o",
)

data class Consonant(val letter: String, val soundIpa: String, val letterSoundId: Long = 0) {
    val key get() = CLIP_KEYS[letter] ?: letter
}

data class Vowel(val letter: String, val matra: String, val letterSoundId: Long = 0) {
    val key get() = CLIP_KEYS[letter] ?: letter
}

data class Syllable(val consonant: Consonant, val vowel: Vowel) {
    /** Also the name of the syllable's audio clip, if one is bundled. */
    val id = "${consonant.key}_${vowel.key}"
    val text = consonant.letter + vowel.matra

    /** The letter-sounds within the syllable, in reading order. */
    val letterSoundIds get() = listOf(consonant.letterSoundId, vowel.letterSoundId)
}

/** The consonants and vowels which the child can blend, most frequent first. */
data class Alphabet(val consonants: List<Consonant>, val vowels: List<Vowel>) {
    val syllables get() = consonants.flatMap { consonant -> vowels.map { Syllable(consonant, it) } }

    /** A level needs two syllables to choose between. */
    val levels get() = if (vowels.size >= 2) consonants else emptyList()
}
