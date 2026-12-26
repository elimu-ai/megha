package ai.elimu.megha

import ai.elimu.analytics.utils.EventProviderUtil
import ai.elimu.content_provider.utils.ContentProviderUtil
import ai.elimu.content_provider.utils.LanguageUtils
import ai.elimu.megha.lesson.Alphabet
import ai.elimu.megha.lesson.LetterSound
import ai.elimu.megha.lesson.isMastered
import ai.elimu.megha.lesson.masteredAlphabet
import ai.elimu.model.v2.enums.Language
import ai.elimu.model.v2.enums.analytics.ContentType
import ai.elimu.model.v2.enums.content.LiteracySkill
import android.content.Context
import android.util.Log

/**
 * Loads the letter-sounds from the Content Provider, keeping those which Analytics shows as
 * mastered. Slow, so not to be called on the main thread. The calling thread needs a Looper.
 */
fun loadMasteredAlphabet(context: Context): Alphabet {
    val empty = Alphabet(emptyList(), emptyList())
    val authority = "${BuildConfig.CONTENT_PROVIDER_APPLICATION_ID}.provider.letter_sound_provider"
    if (context.packageManager.resolveContentProvider(authority, 0) == null) return empty

    return try {
        val language = LanguageUtils.getLanguage(context, BuildConfig.CONTENT_PROVIDER_APPLICATION_ID)
            ?: Language.HIN
        val letterSounds = ContentProviderUtil
            .getAllLetterSoundGsons(context, BuildConfig.CONTENT_PROVIDER_APPLICATION_ID)
            .map { gson ->
                LetterSound(
                    id = gson.id,
                    letters = gson.letters.orEmpty().joinToString("") { it.text.orEmpty() },
                    soundIpa = gson.sounds.orEmpty().joinToString("") { it.valueIpa.orEmpty() },
                    usageCount = gson.usageCount ?: 0,
                )
            }
        masteredAlphabet(letterSounds, language) { letterSound ->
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
        Log.e("ContentLoader", "Failed to load letter-sounds", e)
        empty
    }
}
