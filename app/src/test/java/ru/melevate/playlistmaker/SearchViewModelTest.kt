package ru.melevate.playlistmaker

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
        assertEquals(SearchState.Fail, model.state.value)
        model.retry()
        advanceUntilIdle()
        assertEquals(SearchState.Success(emptyList()), model.state.value)
    }
}
