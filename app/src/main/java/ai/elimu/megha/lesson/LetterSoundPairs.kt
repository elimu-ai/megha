package ai.elimu.megha.lesson

/** A storybook word, reduced to its letter-sounds in reading order. */
data class Word(val letterSounds: List<LetterSound>, val usageCount: Int)

/**
 * The distinct pairs of adjacent letter-sounds within the [words], most frequently used first.
 * E.g. "cat" contains "c + a" and "a + t". The usage count of a pair is the sum of the usage counts
 * of the words in which it occurs, counted once per occurrence.
 *
 * The same technique as in the Kukariri app, except that pairs which never occur in a storybook
 * (usage count 0) are left out. Pairs which include a letter-sound without a sound are skipped.
 */
fun pairsByFrequency(words: List<Word>): List<Pair<LetterSound, LetterSound>> =
    words
        .flatMap { word ->
            word.letterSounds
                .zipWithNext()
                .filter { (first, second) -> first.soundIpa.isNotEmpty() && second.soundIpa.isNotEmpty() }
                .map { pair -> pair to word.usageCount }
        }
        .groupBy({ (pair, _) -> pair.first.id to pair.second.id }, { it })
        .values
        .map { occurrences -> occurrences.first().first to occurrences.sumOf { it.second } }
        .filter { (_, usageCount) -> usageCount > 0 }
        .sortedByDescending { (_, usageCount) -> usageCount }
        .map { (pair, _) -> pair }
