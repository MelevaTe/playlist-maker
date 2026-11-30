package ru.melevate.playlistmaker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.melevate.playlistmaker.domain.SearchHistoryRepository
import ru.melevate.playlistmaker.domain.Track

class SearchHistoryViewModel(application: Application, private val history: SearchHistoryRepository) : AndroidViewModel(application) {
    private val mutableTracks = MutableStateFlow<LoadState<List<Track>>>(LoadState.Loading)
    val tracks = mutableTracks.asStateFlow()
    private val mutableError = MutableStateFlow(false)
    val error = mutableError.asStateFlow()
    private var readJob: Job? = null
    private var retryAction: (() -> Unit)? = null
    init { retryRead() }
    fun retryRead() {
        readJob?.cancel()
        readJob = viewModelScope.launch {
            mutableTracks.value = LoadState.Loading
            try { history.tracks.collect { mutableTracks.value = LoadState.Data(it) } }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableTracks.value = LoadState.Error }
        }
    }
    private fun write(action: suspend () -> Unit) {
        retryAction = { write(action) }
        viewModelScope.launch {
            try { action(); mutableError.value = false; retryAction = null }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableError.value = true }
        }
    }
    fun add(track: Track) = write { history.add(track) }
    fun clear() = write { history.clear() }
    fun retryWrite() { mutableError.value = false; retryAction?.invoke() }
    fun dismissWriteError() { mutableError.value = false; retryAction = null }
}
