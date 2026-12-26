package ai.elimu.megha.lesson

data class SyllableStats(val seen: Int = 0, val right: Int = 0, val streak: Int = 0) {
    fun record(correct: Boolean) = SyllableStats(
        seen = seen + 1,
        right = if (correct) right + 1 else right,
        streak = if (correct) streak + 1 else 0,
    )
}

/**
 * A level opens once the one before it has at least two stars. A level with a syllable which has been
 * played stays open, since newly mastered syllables may move it.
 */
fun isUnlocked(level: Level, levels: List<Level>, stars: Map<Syllable, Int>): Boolean {
    val index = levels.indexOf(level)
    return index == 0 || level.syllables.any { it in stars } || starsOf(levels[index - 1], stars) >= 2
}

/** A level has as many stars as its weakest syllable. */
fun starsOf(level: Level, stars: Map<Syllable, Int>) = level.syllables.minOf { stars[it] ?: 0 }

fun starsFor(firstTryCorrect: Int, total: Int) = when {
    firstTryCorrect >= total -> 3
    firstTryCorrect >= total * 0.75 -> 2
    else -> 1
}
