package ru.melevate.playlistmaker.domain

data class Track(val id: Long, val title: String, val artist: String, val durationMs: Long, val artworkUrl: String, val previewUrl: String = "", val isFavorite: Boolean = false) : java.io.Serializable

interface TracksRepository { suspend fun search(query: String): List<Track> }
