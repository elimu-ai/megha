package ai.elimu.megha.lesson

import ai.elimu.model.v2.enums.Language

/** A letter-sound correspondence, reduced to what is needed to build syllables. */
data class LetterSound(val id: Long, val letters: String, val soundIpa: String, val usageCount: Int)

private val CONSONANT = Regex("[\u0915-\u0939]\u093C?|[\u0958-\u095F]")

/**
 * Vowels which change how a consonant is written. अ is left out, since it is inherent in the
 * consonant: there is nothing to blend.
 */
private val VOWELS = listOf(
    "आ" to "ा", "इ" to "ि", "ई" to "ी", "उ" to "ु", "ऊ" to "ू", "ऋ" to "ृ",
    "ए" to "े", "ऐ" to "ै", "ओ" to "ो", "औ" to "ौ",
).map { (letter, matra) -> Vowel(letter, matra) }

/** The short vowel sounds. Letters have other sounds too, which are not blended here. */
private val ENGLISH_VOWELS = mapOf(
    "a" to setOf("æ"),
    "e" to setOf("ɛ", "e"),
    "i" to setOf("ɪ"),
    "o" to setOf("ɒ", "ɑ", "ɔ"),
    "u" to setOf("ʌ"),
)

/**
 * Consonants which keep their sound at the end of a syllable. h, r, w and y change the vowel before
 * them or are silent, and c, j, q and x are not read as a single sound there.
 */
private val ENGLISH_CONSONANTS = mapOf(
    "b" to setOf("b"), "d" to setOf("d"), "f" to setOf("f"), "g" to setOf("g", "ɡ"), "k" to setOf("k"),
    "l" to setOf("l", "ɫ"), "m" to setOf("m"), "n" to setOf("n"), "p" to setOf("p"), "s" to setOf("s"),
    "t" to setOf("t"), "v" to setOf("v"), "z" to setOf("z"),
)

private val DEVANAGARI = Regex("[\u0900-\u097F]")

/** Hindi content is written in Devanagari. Other content is treated as English. */
fun contentLanguage(letterSounds: List<LetterSound>) =
    if (letterSounds.any { DEVANAGARI.containsMatchIn(it.letters) }) Language.HIN else Language.ENG

/**
 * A syllable can be read only after the letter-sounds within it have been mastered. A vowel is
 * included once all of its forms in the content (independent letter and matra) are mastered.
 */
fun masteredAlphabet(
    letterSounds: List<LetterSound>,
    language: Language = Language.HIN,
    isMastered: (LetterSound) -> Boolean,
): Alphabet = when (language) {
    Language.HIN -> masteredHindiAlphabet(letterSounds, isMastered)
    Language.ENG -> masteredEnglishAlphabet(letterSounds, isMastered)
    else -> Alphabet(emptyList(), emptyList(), language)
}

private fun masteredEnglishAlphabet(letterSounds: List<LetterSound>, isMastered: (LetterSound) -> Boolean): Alphabet {
    val byFrequency = letterSounds.sortedByDescending { it.usageCount }
    fun mastered(sounds: Map<String, Set<String>>) = byFrequency
        .filter { it.soundIpa in sounds[it.letters].orEmpty() && isMastered(it) }
        .distinctBy { it.letters }

    return Alphabet(
        consonants = mastered(ENGLISH_CONSONANTS).map { Consonant(it.letters, it.soundIpa, it.id, Language.ENG) },
        vowels = mastered(ENGLISH_VOWELS).map { Vowel(it.letters, matra = "", it.id, Language.ENG) },
        language = Language.ENG,
    )
}

private fun masteredHindiAlphabet(letterSounds: List<LetterSound>, isMastered: (LetterSound) -> Boolean): Alphabet {
    val byFrequency = letterSounds.sortedByDescending { it.usageCount }

    val consonants = byFrequency
        .filter { CONSONANT.matches(it.letters) && isMastered(it) }
        .distinctBy { it.letters }
        .map { Consonant(it.letters, it.soundIpa, it.id) }

    val vowels = VOWELS.mapNotNull { vowel ->
        val forms = byFrequency.filter { it.letters == vowel.letter || it.letters == vowel.matra }
        if (forms.isEmpty() || !forms.all(isMastered)) return@mapNotNull null
        // The matra is the form which is read within a syllable
        val form = forms.firstOrNull { it.letters == vowel.matra } ?: forms.first()
        vowel.copy(letterSoundId = form.id) to forms.maxOf { it.usageCount }
    }.sortedByDescending { it.second }.map { it.first }

    return Alphabet(consonants, vowels)
}

/** Mastered means that the two most recent assessments (newest first) were both correct. */
fun isMastered(masteryScores: List<Float>) = masteryScores.size >= 2 && masteryScores.take(2).all { it == 1f }
