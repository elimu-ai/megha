package ai.elimu.megha

import ai.elimu.megha.lesson.Level
import ai.elimu.megha.lesson.Syllable
import android.content.Context

/** Keeps progress on the device. */
class ProgressStore(context: Context) {
    private val preferences = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    /** The stars of the syllables which have been part of a completed level. */
    fun stars(syllables: List<Syllable>): Map<Syllable, Int> = syllables
        .associateWith { preferences.getInt("stars_${it.id}", 0) }
        .filterValues { it > 0 }

    fun saveStars(level: Level, stars: Int) {
        val editor = preferences.edit()
        level.syllables
            .filter { stars > preferences.getInt("stars_${it.id}", 0) }
            .forEach { editor.putInt("stars_${it.id}", stars) }
        editor.apply()
    }
}
