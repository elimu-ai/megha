package ai.elimu.megha.audio

import android.content.res.AssetManager
import org.json.JSONObject

/** Reads assets/mouth.json, which is written by make_mouth.py. */
fun loadMouthTracks(assets: AssetManager): Map<String, MouthTrack> {
    val json = JSONObject(assets.open("mouth.json").bufferedReader().use { it.readText() })
    return json.keys().asSequence().associateWith { name ->
        val track = json.getJSONArray(name)
        val shapes = track.getJSONArray(0)
        val loudness = track.getJSONArray(1)
        MouthTrack(
            shapes = List(shapes.length()) {
                val shape = shapes.getJSONArray(it)
                shape.getDouble(0).toFloat() to shape.getString(1)
            },
            loudness = List(loudness.length()) { loudness.getDouble(it).toFloat() },
        )
    }
}
