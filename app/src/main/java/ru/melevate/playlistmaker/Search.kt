package ru.melevate.playlistmaker

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class Track(val id: Long, val title: String, val artist: String, val durationMs: Long, val artworkUrl: String, val previewUrl: String = "", val isFavorite: Boolean = false) : java.io.Serializable
data class TrackDto(val trackId: Long?, val trackName: String?, val artistName: String?, val trackTimeMillis: Long?, val artworkUrl100: String?, val previewUrl: String? = null)
data class SearchResponse(val results: List<TrackDto> = emptyList())

interface NetworkClient {
    @GET("search?entity=song")
    suspend fun search(@Query("term") query: String): SearchResponse
}

interface TracksRepository {
    suspend fun search(query: String): List<Track>
}

class ItunesTracksRepository(
    private val client: NetworkClient = Retrofit.Builder()
        .baseUrl("https://itunes.apple.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build().create(NetworkClient::class.java)
) : TracksRepository {
    override suspend fun search(query: String): List<Track> = client.search(query).results.mapNotNull { dto ->
        dto.trackId?.let { Track(it, dto.trackName.orEmpty(), dto.artistName.orEmpty(), dto.trackTimeMillis ?: 0, dto.artworkUrl100.orEmpty(), dto.previewUrl.orEmpty()) }
    }.distinctBy { it.id }
}

fun formatDuration(durationMs: Long): String {
    val seconds = durationMs.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
}
