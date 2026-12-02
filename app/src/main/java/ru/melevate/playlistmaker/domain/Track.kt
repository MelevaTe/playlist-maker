package ru.melevate.playlistmaker.domain

data class Track(val id: Long, val title: String, val artist: String, val durationMs: Long, val artworkUrl: String, val previewUrl: String = "", val isFavorite: Boolean = false) : java.io.Serializable {
    val formattedDuration: String get() = formatDuration(durationMs)
}

interface TracksRepository { suspend fun search(query: String): List<Track> }


fun interface NetworkClient<T> {
    suspend fun search(query: String): T
}

enum class SearchError { CONNECTION, SERVER, UNEXPECTED }

class TrackSearchException(val error: SearchError, cause: Throwable) : Exception(cause)
