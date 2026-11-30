package ru.melevate.playlistmaker

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class Track(val id: Long, val title: String, val artist: String, val durationMs: Long, val artworkUrl: String)

interface TracksRepository {
    suspend fun search(query: String): List<Track>
}

class ItunesTracksRepository : TracksRepository {
    override suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query, Charsets.UTF_8.name())
        val connection = URL("https://itunes.apple.com/search?entity=song&term=$encoded").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
            val results = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getJSONArray("results")
            buildList {
                for (index in 0 until results.length()) {
                    val item = results.getJSONObject(index)
                    if (!item.has("trackId")) continue
                    add(Track(item.getLong("trackId"), item.optString("trackName"), item.optString("artistName"), item.optLong("trackTimeMillis"), item.optString("artworkUrl100")))
                }
            }.distinctBy { it.id }
        } finally { connection.disconnect() }
    }
}

fun formatDuration(durationMs: Long): String {
    val seconds = durationMs.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
}
