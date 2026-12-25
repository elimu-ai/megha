package ai.elimu.megha.lesson

val BUILT_IN_ALPHABET = Alphabet(
    consonants = listOf("म" to "m", "न" to "n", "स" to "s", "ल" to "l", "र" to "r")
        .map { (letter, soundIpa) -> Consonant(letter, soundIpa) },
    vowels = listOf("आ" to "ा", "ई" to "ी", "ऊ" to "ू", "ए" to "े", "ओ" to "ो")
        .map { (letter, matra) -> Vowel(letter, matra) },
)
