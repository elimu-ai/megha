package ai.elimu.megha.lesson

/** Never assessed syllables are not memorized. */
fun isMemorized(syllable: Syllable, recall: Map<Syllable, Float>) = (recall[syllable] ?: 0f) >= RECALL_THRESHOLD

/**
 * The first level with a syllable which is not memorized, or null if all are memorized. The levels
 * after it are locked. Since levels are ordered by frequency, the more frequent syllables have to be
 * memorized first. A level locks again when an earlier syllable is forgotten.
 */
fun currentLevel(levels: List<Level>, recall: Map<Syllable, Float>) =
    levels.firstOrNull { level -> !level.syllables.all { isMemorized(it, recall) } }

fun isUnlocked(level: Level, levels: List<Level>, recall: Map<Syllable, Float>): Boolean {
    val current = currentLevel(levels, recall) ?: return true
    return levels.indexOf(level) <= levels.indexOf(current)
}

/** A level has as many stars as its weakest syllable. */
fun starsOf(level: Level, stars: Map<Syllable, Int>) = level.syllables.minOf { stars[it] ?: 0 }

fun starsFor(firstTryCorrect: Int, total: Int) = when {
    firstTryCorrect >= total -> 3
    firstTryCorrect >= total * 0.75 -> 2
    else -> 1
}
