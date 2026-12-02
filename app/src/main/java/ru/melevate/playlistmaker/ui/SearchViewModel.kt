package ru.melevate.playlistmaker.ui

import ru.melevate.playlistmaker.domain.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SearchState {
    data object Initial : SearchState
    data object Searching : SearchState
    data class Success(val tracks: List<Track>) : SearchState
    data class Fail(val error: SearchError) : SearchState
}

class SearchViewModel(private val repository: TracksRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<SearchState>(SearchState.Initial)
    val state = mutableState.asStateFlow()
    private var lastQuery = ""
    private var job: Job? = null

    fun search(query: String) {
        if (query.isBlank()) return
        job?.cancel()
        lastQuery = query
        job = viewModelScope.launch {
            mutableState.value = SearchState.Searching
            try { mutableState.value = SearchState.Success(repository.search(query)) }
            catch (e: CancellationException) { throw e }
            catch (failure: TrackSearchException) { mutableState.value = SearchState.Fail(failure.error) }
            catch (_: Exception) { mutableState.value = SearchState.Fail(SearchError.UNEXPECTED) }
        }
    }
    fun retry() = search(lastQuery)
    fun clear() { job?.cancel(); mutableState.value = SearchState.Initial }
}
