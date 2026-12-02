package ru.melevate.playlistmaker

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class LibraryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()
    private class FakeRepository : LibraryRepository {
        var failRead = true
        var failWrite = true
        var writes = 0
        override val playlists: Flow<List<PlaylistWithCount>> = flow {
            if (failRead) throw IOException("read")
            emit(emptyList())
        }
        override val favorites: Flow<List<Track>> = flowOf(emptyList())
        override fun observePlaylist(id: Long): Flow<Playlist?> = flowOf(null)
        override fun playlistTracks(id: Long): Flow<List<Track>> = flowOf(emptyList())
        override fun observeTrack(id: Long): Flow<Track?> = flowOf(null)
        override suspend fun createPlaylist(name: String, description: String, coverUri: String?): Long {
            writes++
            if (failWrite) throw IOException("write")
            return 1
        }
        override suspend fun deletePlaylist(id: Long) { delay(1000) }
        override suspend fun removeTrack(playlistId: Long, trackId: Long) = Unit
        override suspend fun merge(source: Long, target: Long) = Unit
        override suspend fun addTrack(playlistId: Long, track: Track) = Unit
        override suspend fun setFavorite(track: Track, favorite: Boolean) = Unit
    }
    @Test fun failedWriteCanBeRetriedAndReturnsResultState() = runTest(dispatcher) {
        val repo = FakeRepository()
        val model = LibraryViewModel(ApplicationProvider.getApplicationContext<Application>(), repo)
        model.create("name", "")
        advanceUntilIdle()
        assertEquals(LibraryOperation.Error, model.operation.value)
        repo.failWrite = false
        model.retryOperation()
        advanceUntilIdle()
        assertEquals(LibraryOperation.Created, model.operation.value)
        assertEquals(2, repo.writes)
    }
    @Test fun leavingScreenCancelsPendingOperation() = runTest(dispatcher) {
        val model = LibraryViewModel(ApplicationProvider.getApplicationContext<Application>(), FakeRepository())
        model.deletePlaylist(1)
        runCurrent()
        assertEquals(LibraryOperation.Working, model.operation.value)
        model.cancelOperation()
        advanceUntilIdle()
        assertEquals(LibraryOperation.Idle, model.operation.value)
    }
    @Test fun failedReadCanBeRetried() = runTest(dispatcher) {
        val repo = FakeRepository()
        val model = LibraryViewModel(ApplicationProvider.getApplicationContext<Application>(), repo)
        val seen = mutableListOf<LoadState<List<PlaylistWithCount>>>()
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.playlists.toList(seen) }
        runCurrent()
        assertTrue(seen.last() is LoadState.Error)
        repo.failRead = false
        model.retryReads()
        runCurrent()
        assertEquals(LoadState.Data(emptyList<PlaylistWithCount>()), seen.last())
        collector.cancel()
    }
}
