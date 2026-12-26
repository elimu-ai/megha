package ai.elimu.megha.lesson

import ai.elimu.model.v2.enums.Language

/** Keys used in the names of the bundled audio clips. */
private val CLIP_KEYS = mapOf(
    "म" to "m", "न" to "n", "स" to "s", "ल" to "l", "र" to "r",
    "आ" to "aa", "ई" to "ii", "ऊ" to "uu", "ए" to "e", "ओ" to "o",
)

data class Consonant(
    val letter: String,
    val soundIpa: String,
    val letterSoundId: Long = 0,
    val language: Language = Language.HIN,
) {
    val key get() = if (language == Language.ENG) "eng_$letter" else CLIP_KEYS[letter] ?: letter
}

/** English vowels have no matra. */
data class Vowel(val letter: String, val matra: String, val letterSoundId: Long = 0, val language: Language = Language.HIN) {
    val key get() = if (language == Language.ENG) "eng_$letter" else CLIP_KEYS[letter] ?: letter
}

data class Syllable(val consonant: Consonant, val vowel: Vowel) {
    /** English is blended vowel first ("am"), Hindi consonant first ("मा"). */
    val isVowelFirst get() = consonant.language == Language.ENG

    /** Also the name of the syllable's audio clip, if one is bundled. */
    val id = if (isVowelFirst) "eng_${vowel.letter}${consonant.letter}" else "${consonant.key}_${vowel.key}"
    val text = if (isVowelFirst) vowel.letter + consonant.letter else consonant.letter + vowel.matra

    /** The clips of the two sounds, in reading order. */
    val soundKeys get() = inReadingOrder(consonant.key, vowel.key)

    /** The letter-sounds within the syllable, in reading order. */
    val letterSoundIds get() = inReadingOrder(consonant.letterSoundId, vowel.letterSoundId)

    private fun <T> inReadingOrder(consonantValue: T, vowelValue: T) =
        if (isVowelFirst) listOf(vowelValue, consonantValue) else listOf(consonantValue, vowelValue)
}

/** The consonants and vowels which the child can blend, most frequent first. */
data class Alphabet(
    val consonants: List<Consonant>,
    val vowels: List<Vowel>,
    val language: Language = Language.HIN,
) {
    val syllables get() = consonants.flatMap { consonant -> vowels.map { Syllable(consonant, it) } }

    /** A level needs two syllables to choose between. */
    val levels get() = if (vowels.size >= 2) consonants else emptyList()
}
