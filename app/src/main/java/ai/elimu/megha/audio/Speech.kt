package ai.elimu.megha.audio

import android.content.Context
import android.icu.lang.UScript
import android.icu.util.ULocale
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

/** Speaks text for which no audio clip is bundled, using the device's voice for that language. */
class Speech(context: Context) {
    private val ready = CompletableDeferred<Boolean>()
    private val engine = TextToSpeech(context) { ready.complete(it == TextToSpeech.SUCCESS) }
    private var continuation: CancellableContinuation<Unit>? = null

    init {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) {}
            override fun onDone(utteranceId: String) = finish(utteranceId)

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) = finish(utteranceId)
        })
    }

    /** Returns when the text has been spoken. Cancelling stops the voice. */
    suspend fun speak(text: String, locale: Locale) {
        if (!ready.await()) return
        engine.language = locale
        suspendCancellableCoroutine { waiting ->
            continuation = waiting
            waiting.invokeOnCancellation { engine.stop() }
            val id = waiting.hashCode().toString()
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) finish(id)
        }
    }

    private fun finish(utteranceId: String) {
        continuation?.takeIf { it.isActive && it.hashCode().toString() == utteranceId }?.resume(Unit)
    }

    fun shutdown() = engine.shutdown()
}

/** The most likely language in India of text written in the same script, e.g. Hindi for Devanagari. */
fun localeFor(text: String): Locale {
    val script = UScript.getShortName(UScript.getScript(text.codePointAt(0)))
    return ULocale.addLikelySubtags(ULocale("und_${script}_IN")).toLocale()
}
