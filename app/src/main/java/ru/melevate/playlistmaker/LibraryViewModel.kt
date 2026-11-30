package ru.melevate.playlistmaker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = LibraryDatabase.get(application).libraryDao()
    val playlists = dao.playlists()
    val favorites = dao.favorites()
    fun observePlaylist(id: Long) = dao.observePlaylist(id)
    fun playlistTracks(id: Long) = dao.playlistTracks(id)
    fun observeTrack(id: Long) = dao.observeTrack(id)
    fun toggleFavorite(track: Track) { viewModelScope.launch { dao.toggleFavorite(track.toEntity()) } }
    fun addTrack(playlistId: Long, track: Track) { viewModelScope.launch { dao.addTrack(playlistId, track.toEntity()) } }
    private fun Track.toEntity() = TrackEntity(id, title, artist, durationMs, artworkUrl, isFavorite, previewUrl)
    fun create(name: String, description: String, onSaved: () -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch { dao.createPlaylist(PlaylistEntity(name = name.trim(), description = description.trim())); onSaved() }
    }
}
