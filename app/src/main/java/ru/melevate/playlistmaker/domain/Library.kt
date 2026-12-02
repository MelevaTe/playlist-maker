package ru.melevate.playlistmaker.domain

import kotlinx.coroutines.flow.Flow

data class Playlist(val id: Long, val name: String, val description: String, val coverUri: String? = null)
data class PlaylistWithCount(val playlist: Playlist, val trackCount: Int)

interface LibraryRepository {
    val playlists: Flow<List<PlaylistWithCount>>
    val favorites: Flow<List<Track>>
    fun observePlaylist(id: Long): Flow<Playlist?>
    fun playlistTracks(id: Long): Flow<List<Track>>
    fun observeTrack(id: Long): Flow<Track?>
    suspend fun createPlaylist(name: String, description: String, coverUri: String? = null): Long
    suspend fun deletePlaylist(id: Long)
    suspend fun removeTrack(playlistId: Long, trackId: Long)
    suspend fun merge(source: Long, target: Long)
    suspend fun addTrack(playlistId: Long, track: Track)
    suspend fun setFavorite(track: Track, favorite: Boolean)
}
