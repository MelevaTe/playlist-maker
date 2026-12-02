package ru.melevate.playlistmaker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.melevate.playlistmaker.domain.*

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Error : LoadState<Nothing>
    data class Data<T>(val value: T) : LoadState<T>
}
sealed interface LibraryOperation {
    data object Idle : LibraryOperation
    data object Working : LibraryOperation
    data object Error : LibraryOperation
    data object Done : LibraryOperation
    data object Created : LibraryOperation
    data class Deleted(val id: Long) : LibraryOperation
    data class Merged(val source: String, val target: String) : LibraryOperation
}

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModel(
    application: Application,
    private val repository: LibraryRepository
) : AndroidViewModel(application) {
    private val reloads = MutableStateFlow(0)
    private fun <T> observe(source: () -> Flow<T>): Flow<LoadState<T>> = reloads.flatMapLatest {
        flow { emitAll(source()) }.map<T, LoadState<T>> { LoadState.Data(it) }
            .onStart { emit(LoadState.Loading) }
            .catch { error -> if (error is CancellationException) throw error else emit(LoadState.Error) }
    }
    val playlists = observe { repository.playlists }
    val favorites = observe { repository.favorites }
    fun observePlaylist(id: Long) = observe { repository.observePlaylist(id) }
    fun playlistTracks(id: Long) = observe { repository.playlistTracks(id) }
    fun observeTrack(id: Long) = observe { repository.observeTrack(id) }
    fun retryReads() { reloads.update { it + 1 } }

    private val mutableOperation = MutableStateFlow<LibraryOperation>(LibraryOperation.Idle)
    val operation = mutableOperation.asStateFlow()
    private var job: Job? = null
    private var retry: (() -> Unit)? = null
    private var cancelOnLeave = true
    private fun perform(
        success: LibraryOperation,
        cancelOnLeave: Boolean = true,
        action: suspend () -> Unit,
    ) {
        if (job?.isActive == true) return
        this.cancelOnLeave = cancelOnLeave
        retry = { perform(success, cancelOnLeave, action) }
        job = viewModelScope.launch {
            mutableOperation.value = LibraryOperation.Working
            try { action(); mutableOperation.value = success }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableOperation.value = LibraryOperation.Error }
        }
    }
    fun retryOperation() { retry?.invoke() }
    fun consumeOperation() { mutableOperation.value = LibraryOperation.Idle; retry = null }
    fun cancelOperation() { job?.cancel(); job = null; consumeOperation() }
    fun leaveScreen() {
        if (cancelOnLeave) cancelOperation()
    }

    fun deletePlaylist(id: Long) = perform(LibraryOperation.Deleted(id)) { repository.deletePlaylist(id) }
    fun removeTrack(playlistId: Long, trackId: Long) = perform(LibraryOperation.Done) { repository.removeTrack(playlistId, trackId) }
    fun merge(source: Playlist, target: Playlist) = perform(LibraryOperation.Merged(source.name, target.name)) { repository.merge(source.id, target.id) }
    fun setFavorite(track: Track, favorite: Boolean) = perform(LibraryOperation.Done, cancelOnLeave = false) {
        repository.setFavorite(track, favorite)
    }
    fun addTrack(playlistId: Long, track: Track) = perform(LibraryOperation.Done) { repository.addTrack(playlistId, track) }
    fun create(name: String, description: String, coverUri: String? = null) {
        if (name.isNotBlank()) perform(LibraryOperation.Created) {
            repository.createPlaylist(name.trim(), description.trim(), coverUri)
        }
    }
}
