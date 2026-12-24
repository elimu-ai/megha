package ai.elimu.megha.audio

import android.content.res.AssetManager
import android.media.MediaPlayer
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Plays the clips in assets/audio, reporting the mouth shape while each one plays. */
class ClipPlayer(private val assets: AssetManager, private val mouthTracks: Map<String, MouthTrack>) {

    /** Plays one clip. Returns when it has finished. Cancelling stops the sound. */
    suspend fun play(name: String, onMouth: (MouthFrame?) -> Unit) {
        val player = MediaPlayer()
        try {
            assets.openFd("audio/$name.ogg").use {
                player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            player.prepare()
            coroutineScope {
                // Spoken instructions have no mouth timing
                val lipSync = mouthTracks[name]?.let { track ->
                    launch {
                        while (isActive) {
                            onMouth(track.frameAt(player.currentPosition / 1000f))
                            delay(FRAME_MILLIS)
                        }
                    }
                }
                suspendCancellableCoroutine { continuation ->
                    player.setOnCompletionListener { if (continuation.isActive) continuation.resume(Unit) }
                    player.setOnErrorListener { _, _, _ ->
                        if (continuation.isActive) continuation.resume(Unit)
                        true
                    }
                    player.start()
                }
                lipSync?.cancel()
            }
        } finally {
            onMouth(null)
            player.release()
        }
    }

    private companion object {
        const val FRAME_MILLIS = 16L
    }
}
