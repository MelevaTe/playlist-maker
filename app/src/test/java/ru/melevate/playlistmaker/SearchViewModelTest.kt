package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun searchShowsResultsAndClearRestoresInitialState() = runTest(dispatcher) {
        val track = Track(1, "Song", "Artist", 1000, "")
        val model = SearchViewModel(object : TracksRepository {
            override suspend fun search(query: String) = listOf(track)
        })
        model.search("song")
        advanceUntilIdle()
        assertEquals(SearchState.Success(listOf(track)), model.state.value)
        model.clear()
        assertEquals(SearchState.Initial, model.state.value)
    }

    @Test fun failureCanBeRetriedWithLastQuery() = runTest(dispatcher) {
        var calls = 0
        val model = SearchViewModel(object : TracksRepository {
            override suspend fun search(query: String): List<Track> {
                calls++
                if (calls == 1) error("network")
                assertEquals("song", query)
                return emptyList()
            }
        })
        model.search("song")
        advanceUntilIdle()
        assertEquals(SearchState.Fail(SearchError.UNEXPECTED), model.state.value)
        model.retry()
        advanceUntilIdle()
        assertEquals(SearchState.Success(emptyList()), model.state.value)
    }
    @Test fun clearingAfterQueryChangesCancelsOldResults() = runTest(dispatcher) {
        val model = SearchViewModel(object : TracksRepository {
            override suspend fun search(query: String): List<Track> {
                kotlinx.coroutines.delay(1000)
                return listOf(Track(1, "Old", "Artist", 1, ""))
            }
        })
        model.search("old")
        model.clear()
        advanceUntilIdle()
        assertEquals(SearchState.Initial, model.state.value)
    }
}
