package ai.elimu.megha.lesson

/**
 * A letter-sound correspondence, reduced to what is needed to build syllables.
 *
 * @param spokenLetters what is read to say the sound on its own, see [withSpokenLetters]
 */
data class LetterSound(
    val id: Long,
    val letters: String,
    val soundIpa: String,
    val usageCount: Int,
    val spokenLetters: String = letters,
)

private val COMBINING_MARKS = setOf(
    Character.NON_SPACING_MARK.toInt(),
    Character.COMBINING_SPACING_MARK.toInt(),
    Character.ENCLOSING_MARK.toInt(),
)

private fun isCombiningMark(letters: String) =
    letters.isNotEmpty() && letters.all { Character.getType(it) in COMBINING_MARKS }

/**
 * Letters such as vowel signs cannot be read on their own, so their sound is said using the most
 * frequent letters which have the same sound and can be, e.g. आ for ा.
 */
fun withSpokenLetters(letterSounds: List<LetterSound>): List<LetterSound> {
    val standalone = letterSounds
        .filterNot { isCombiningMark(it.letters) }
        .sortedByDescending { it.usageCount }
    return letterSounds.map { letterSound ->
        val substitute = standalone.firstOrNull { it.soundIpa == letterSound.soundIpa }
        if (isCombiningMark(letterSound.letters) && substitute != null) {
            letterSound.copy(spokenLetters = substitute.letters)
        } else {
            letterSound
        }
    }
}

/** A syllable can be read only after the letter-sounds within it have been mastered. */
fun masteredSyllabary(
    pairs: List<Pair<LetterSound, LetterSound>>,
    isMastered: (LetterSound) -> Boolean,
): Syllabary {
    val mastery = mutableMapOf<Long, Boolean>()
    fun mastered(letterSound: LetterSound) = mastery.getOrPut(letterSound.id) { isMastered(letterSound) }

    return Syllabary(
        pairs
            .filter { (first, second) -> mastered(first) && mastered(second) }
            .map { (first, second) -> Syllable(first, second) }
            // Pairs which look the same cannot be told apart when reading
            .distinctBy { it.text }
    )
}

/** Mastered means that the two most recent assessments (newest first) were both correct. */
fun isMastered(masteryScores: List<Float>) = masteryScores.size >= 2 && masteryScores.take(2).all { it == 1f }
