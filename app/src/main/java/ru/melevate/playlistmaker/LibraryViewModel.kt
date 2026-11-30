package ru.melevate.playlistmaker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LibraryRepository(LibraryDatabase.get(application).libraryDao())
    val playlists = repository.playlists
    val favorites = repository.favorites
    fun deletePlaylist(id: Long, onDeleted: () -> Unit = {}) { viewModelScope.launch { repository.deletePlaylist(id); onDeleted() } }
    fun removeTrack(playlistId: Long, trackId: Long) { viewModelScope.launch { repository.removeTrack(playlistId, trackId) } }
    fun merge(source: Long, target: Long, onMerged: () -> Unit) { viewModelScope.launch { repository.merge(source, target); onMerged() } }
    fun observePlaylist(id: Long) = repository.observePlaylist(id)
    fun playlistTracks(id: Long) = repository.playlistTracks(id)
    fun observeTrack(id: Long) = repository.observeTrack(id)
    fun toggleFavorite(track: Track) { viewModelScope.launch { repository.toggleFavorite(track) } }
    fun addTrack(playlistId: Long, track: Track) { viewModelScope.launch { repository.addTrack(playlistId, track) } }
    fun create(name: String, description: String, onSaved: () -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createPlaylist(name.trim(), description.trim()); onSaved() }
    }
}
