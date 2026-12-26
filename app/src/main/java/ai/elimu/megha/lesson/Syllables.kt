package ai.elimu.megha.lesson

/** Two adjacent letter-sounds, which are blended in reading order. */
data class Syllable(val first: LetterSound, val second: LetterSound) {
    val id = "${first.id}_${second.id}"
    val text = first.letters + second.letters
    val soundIpa = first.soundIpa + second.soundIpa
    val letterSoundIds = listOf(first.id, second.id)
}

/** The syllables of one level. */
data class Level(val syllables: List<Syllable>) {
    /** Shown on the level's button. */
    val label get() = syllables.first().text
}

/** The syllables which the child can blend, most frequent first. */
data class Syllabary(val syllables: List<Syllable>) {
    /** There must be two syllables to choose between. */
    val levels = if (syllables.size >= 2) syllables.chunked(SYLLABLES_PER_LEVEL).map(::Level) else emptyList()

    private companion object {
        const val SYLLABLES_PER_LEVEL = 5
    }
}
