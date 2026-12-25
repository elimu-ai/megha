package ai.elimu.megha

import ai.elimu.megha.lesson.Consonant
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.SyllableStats
import android.content.Context

/** Keeps progress on the device. */
class ProgressStore(context: Context) {
    private val preferences = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun stars(levels: List<Consonant>): Map<Consonant, Int> = levels.associateWith { preferences.getInt("stars_${it.key}", 0) }

    fun saveStars(level: Consonant, stars: Int) {
        if (stars > preferences.getInt("stars_${level.key}", 0)) preferences.edit().putInt("stars_${level.key}", stars).apply()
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
