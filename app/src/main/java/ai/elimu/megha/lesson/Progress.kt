package ai.elimu.megha.lesson

data class SyllableStats(val seen: Int = 0, val right: Int = 0, val streak: Int = 0) {
    fun record(correct: Boolean) = SyllableStats(
        seen = seen + 1,
        right = if (correct) right + 1 else right,
        streak = if (correct) streak + 1 else 0,
    )
}

/**
 * A level opens once the one before it has at least two stars. A level which has been played stays
 * open, since a newly mastered consonant may be listed before it.
 */
fun isUnlocked(level: Consonant, levels: List<Consonant>, stars: Map<Consonant, Int>): Boolean {
    val index = levels.indexOf(level)
    return index == 0 || (stars[level] ?: 0) > 0 || (stars[levels[index - 1]] ?: 0) >= 2
}

fun starsFor(firstTryCorrect: Int, total: Int) = when {
    firstTryCorrect >= total -> 3
    firstTryCorrect >= total * 0.75 -> 2
    else -> 1
}
