package ai.elimu.megha.audio

import android.content.res.AssetManager
import org.json.JSONObject

/** The text of a bundled clip and, where the letters have several sounds, which of them it says. */
private data class Clip(val name: String, val text: String, val sounds: Set<String>)

/** Looks up the bundled clips described in assets/clips.json. */
class Clips(assets: AssetManager) {
    private val clips: Map<String, List<Clip>> = JSONObject(assets.open("clips.json").bufferedReader().use { it.readText() })
        .let { json ->
            json.keys().asSequence().map { name ->
                val clip = json.getJSONObject(name)
                val sounds = clip.optJSONArray("ipa")
                Clip(name, clip.getString("text"), List(sounds?.length() ?: 0) { sounds!!.getString(it) }.toSet())
            }.groupBy { it.text }
        }

    /** The name of the clip which says [text] as [soundIpa], or null if none is bundled. */
    fun find(text: String, soundIpa: String): String? =
        clips[text]?.firstOrNull { it.sounds.isEmpty() || soundIpa in it.sounds }?.name
}
