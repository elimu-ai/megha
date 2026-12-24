package ai.elimu.megha.lesson

data class SyllableStats(val seen: Int = 0, val right: Int = 0, val streak: Int = 0) {
    fun record(correct: Boolean) = SyllableStats(
        seen = seen + 1,
        right = if (correct) right + 1 else right,
        streak = if (correct) streak + 1 else 0,
    )
}

/** A level opens once the one before it has at least two stars. */
fun isUnlocked(level: Consonant, stars: Map<Consonant, Int>) =
    level.ordinal == 0 || (stars[Consonant.entries[level.ordinal - 1]] ?: 0) >= 2

fun starsFor(firstTryCorrect: Int) = when {
    firstTryCorrect >= 5 -> 3
    firstTryCorrect >= 4 -> 2
    else -> 1
}
