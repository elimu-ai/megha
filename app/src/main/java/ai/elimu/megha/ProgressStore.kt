package ai.elimu.megha

import ai.elimu.megha.lesson.Level
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.SyllableStats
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

    private fun stats(syllable: Syllable): SyllableStats? {
        val saved = preferences.getString("syllable_${syllable.id}", null) ?: return null
        val (seen, right, streak) = saved.split(",").map(String::toInt)
        return SyllableStats(seen, right, streak)
    }

    fun record(syllable: Syllable, correct: Boolean) {
        val stats = (stats(syllable) ?: SyllableStats()).record(correct)
        preferences.edit()
            .putString("syllable_${syllable.id}", "${stats.seen},${stats.right},${stats.streak}")
            .apply()
    }

    /** Syllables which have been asked but not yet answered correctly twice in a row. */
    fun weakSyllables(syllables: List<Syllable>) = syllables.filter { syllable -> stats(syllable)?.let { it.streak < 2 } == true }
}
