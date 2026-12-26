package ai.elimu.megha

import ai.elimu.analytics.utils.EventProviderUtil
import ai.elimu.content_provider.utils.ContentProviderUtil
import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.Syllabary
import ai.elimu.megha.lesson.Syllable
import ai.elimu.megha.lesson.Word
import ai.elimu.megha.lesson.isMastered
import ai.elimu.megha.lesson.masteredSyllabary
import ai.elimu.megha.lesson.pairsByFrequency
import ai.elimu.megha.lesson.withSpokenLetters
import ai.elimu.model.v2.enums.analytics.ContentType
import ai.elimu.model.v2.enums.content.LiteracySkill
import ai.elimu.model.v2.srs.SpacedRepetitionHelper
import android.content.Context
import android.util.Log
import android.net.Uri
import java.util.Calendar

private const val PROVIDER_APPLICATION_ID = BuildConfig.CONTENT_PROVIDER_APPLICATION_ID

private fun hasProvider(context: Context, name: String) =
    context.packageManager.resolveContentProvider("$PROVIDER_APPLICATION_ID.provider.$name", 0) != null

/**
 * Loads the pairs of letter-sounds within the words of the Content Provider, most frequent first.
 * Slow, so not to be called on the main thread. The calling thread needs a Looper.
 */
fun loadLetterSoundPairs(context: Context): List<Pair<LetterSound, LetterSound>> {
    if (!hasProvider(context, "letter_sound_provider") || !hasProvider(context, "word_provider")) return emptyList()

    return try {
        val letterSoundsById = withSpokenLetters(
            ContentProviderUtil
                .getAllLetterSoundGsons(context, PROVIDER_APPLICATION_ID)
                .map { gson ->
                    LetterSound(
                        id = gson.id,
                        letters = gson.letters.orEmpty().joinToString("") { it.text.orEmpty() },
                        soundIpa = gson.sounds.orEmpty().joinToString("") { it.valueIpa.orEmpty() },
                        usageCount = gson.usageCount ?: 0,
                    )
                }
        ).associateBy { it.id }

        // The words are provided without their letter-sounds, since including them is too slow.
        // So only the letter-sound IDs are looked up per word.
        val words = ContentProviderUtil.getAllWordGsons(context, PROVIDER_APPLICATION_ID).map { wordGson ->
            Word(
                // An unknown letter-sound has no sound, so its pairs are skipped
                letterSounds = letterSoundIdsOf(context, wordGson.id)
                    .map { letterSoundsById[it] ?: LetterSound(it, "", "", 0) },
                usageCount = wordGson.usageCount ?: 0,
            )
        }
        pairsByFrequency(words)
    } catch (e: Exception) {
        Log.e("ContentLoader", "Failed to load letter-sound pairs", e)
        emptyList()
    }
}

/** The IDs of the letter-sounds of a word, in the order in which they appear in the word. */
private fun letterSoundIdsOf(context: Context, wordId: Long): List<Long> {
    val uri = Uri.parse("content://$PROVIDER_APPLICATION_ID.provider.letter_sound_provider/letter_sounds/by-word-id/$wordId")
    val cursor = context.contentResolver.query(uri, null, null, null, null)
    return checkNotNull(cursor) { "cursor == null" }.use {
        val columnIndex = it.getColumnIndexOrThrow("letterSounds_id")
        buildList {
            while (it.moveToNext()) add(it.getLong(columnIndex))
        }
    }
}

/** Keeps the pairs whose letter-sounds Analytics shows as mastered. */
fun loadMasteredSyllabary(context: Context, pairs: List<Pair<LetterSound, LetterSound>>): Syllabary = try {
    masteredSyllabary(pairs) { letterSound ->
        val events = EventProviderUtil.getLiteracyAssessmentEventGsons(
            literacySkill = LiteracySkill.LETTER_IDENTIFICATION,
            contentIds = listOf(letterSound.id),
            contentType = ContentType.LETTER_SOUND,
            context = context,
            analyticsApplicationId = BuildConfig.ANALYTICS_APPLICATION_ID,
        )
        isMastered(events.map { it.masteryScore })
    }
} catch (e: Exception) {
    Log.e("ContentLoader", "Failed to load masteries", e)
    Syllabary(emptyList())
}

/**
 * The probability that each syllable can still be recalled. Syllables which have never been assessed
 * are left out.
 */
fun loadRecallProbabilities(context: Context, syllables: List<Syllable>): Map<Syllable, Float> = try {
    val now = Calendar.getInstance()
    syllables.mapNotNull { syllable ->
        // Most recent first, as expected by SpacedRepetitionHelper
        val events = EventProviderUtil.getLiteracyAssessmentEventGsons(
            literacySkill = LiteracySkill.SYLLABLE_NAMING,
            contentIds = syllable.letterSoundIds,
            contentType = ContentType.LETTER_SOUND,
            context = context,
            analyticsApplicationId = BuildConfig.ANALYTICS_APPLICATION_ID,
        )
        if (events.isEmpty()) null else syllable to SpacedRepetitionHelper.getRecallProbability(events, now)
    }.toMap()
} catch (e: Exception) {
    Log.e("ContentLoader", "Failed to load recall probabilities", e)
    emptyMap()
}
