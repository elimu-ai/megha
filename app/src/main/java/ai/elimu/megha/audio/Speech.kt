package ai.elimu.megha.audio

import android.content.Context
import android.icu.lang.UScript
import android.icu.util.ULocale
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.Locale
import kotlin.coroutines.resume

/** Speaks text using the device's voice for that language. */
class Speech(context: Context) {
    private val ready = CompletableDeferred<Boolean>()
    private val engine = TextToSpeech(context) { ready.complete(it == TextToSpeech.SUCCESS) }
    private var continuation: CancellableContinuation<Unit>? = null
    private var started = CompletableDeferred<Unit>()

    init {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String) {
                if (continuation?.hashCode().toString() == utteranceId) started.complete(Unit)
            }

            override fun onDone(utteranceId: String) = finish(utteranceId)

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String) = finish(utteranceId)
        })
    }

    /**
     * Returns when the text has been spoken. Cancelling stops the voice. While the voice is
     * speaking, [onMouth] is called with the [shapes] of the sounds, if any.
     */
    suspend fun speak(
        text: String,
        locale: Locale,
        shapes: List<String> = emptyList(),
        onMouth: (MouthFrame?) -> Unit = {},
    ) {
        if (!ready.await()) return
        engine.language = locale
        started = CompletableDeferred()
        try {
            coroutineScope {
                val starting = started
                val lipSync = launch {
                    if (shapes.isEmpty()) return@launch
                    starting.await()
                    moveMouth(shapes, onMouth)
                }
                suspendCancellableCoroutine { waiting ->
                    continuation = waiting
                    waiting.invokeOnCancellation { engine.stop() }
                    val id = waiting.hashCode().toString()
                    if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) finish(id)
                }
                lipSync.cancel()
            }
        } finally {
            onMouth(null)
        }
    }

    /**
     * The voice does not report when each sound is said, so the timing is approximate: each shape
     * is shown in turn, and the last one keeps moving until the voice is done.
     */
    private suspend fun moveMouth(shapes: List<String>, onMouth: (MouthFrame?) -> Unit) {
        shapes.dropLast(1).forEach {
            onMouth(MouthFrame(it, 1f))
            delay(SHAPE_MILLIS)
        }
        var wide = true
        while (true) {
            // The lips stay closed for "m"
            onMouth(MouthFrame(shapes.last(), if (wide || shapes.last() == "m") 1f else 0.65f))
            wide = !wide
            delay(FLAP_MILLIS)
        }
    }

    private fun finish(utteranceId: String) {
        continuation?.takeIf { it.isActive && it.hashCode().toString() == utteranceId }?.resume(Unit)
    }

    fun shutdown() = engine.shutdown()

    private companion object {
        const val SHAPE_MILLIS = 250L
        const val FLAP_MILLIS = 120L
    }
}

/** The most likely language in India of text written in the same script, e.g. Hindi for Devanagari. */
fun localeFor(text: String): Locale {
    val script = UScript.getShortName(UScript.getScript(text.codePointAt(0)))
    return ULocale.addLikelySubtags(ULocale("und_${script}_IN")).toLocale()
}
