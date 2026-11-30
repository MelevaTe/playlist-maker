package ru.melevate.playlistmaker

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryDatabaseTest {
    private lateinit var db: LibraryDatabase
    private lateinit var dao: LibraryDao
    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), LibraryDatabase::class.java).build()
        dao = db.libraryDao()
    }
    @After fun close() = db.close()

    @Test fun mergePreservesFavoritesAndAvoidsDuplicates() = runTest {
        val source = dao.createPlaylist(PlaylistEntity(name = "Source", description = ""))
        val target = dao.createPlaylist(PlaylistEntity(name = "Target", description = ""))
        val track = TrackEntity(1, "Song", "Artist", 90000, "")
        dao.toggleFavorite(track)
        dao.addTrack(source, track)
        dao.addTrack(target, track)
        dao.mergePlaylists(source, target)
        assertNull(dao.playlist(source))
        assertEquals(1, dao.playlistTracks(target).first().size)
        assertTrue(dao.track(1)!!.isFavorite)
        dao.removeTrack(target, 1)
        assertTrue(dao.playlistTracks(target).first().isEmpty())
        assertTrue(dao.track(1)!!.isFavorite)
    }
}
