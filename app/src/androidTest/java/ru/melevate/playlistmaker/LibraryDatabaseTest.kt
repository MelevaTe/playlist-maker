package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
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
    @get:Rule val migrationHelper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), LibraryDatabase::class.java)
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
        dao.setFavorite(track, true)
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

    @Test fun migrationPreservesExistingTrackAndFavorite() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val old = migrationHelper.createDatabase(name, 1)
        old.execSQL("INSERT INTO tracks VALUES (1, 'Song', 'Artist', 90000, '', 1)")
        old.execSQL("INSERT INTO playlists VALUES (4, 'Saved', 'Description')")
        old.execSQL("INSERT INTO playlist_tracks VALUES (4, 1)")
        old.close()
        val migrations = arrayOf(LibraryDatabase.MIGRATION_1_2, LibraryDatabase.MIGRATION_2_3)
        migrationHelper.runMigrationsAndValidate(name, 3, true, *migrations).close()
        val migrated = Room.databaseBuilder(context, LibraryDatabase::class.java, name).addMigrations(*migrations).build()
        try {
            val restored = migrated.libraryDao().track(1)!!
            assertTrue(restored.isFavorite)
            assertEquals("", restored.previewUrl)
            val restoredPlaylist = migrated.libraryDao().playlist(4)!!
            assertEquals("Saved", restoredPlaylist.name)
            assertNull(restoredPlaylist.coverUri)
            assertEquals(1L, migrated.libraryDao().playlistTracks(4).first().single().id)
        } finally { migrated.close(); context.deleteDatabase(name) }
    }

    @Test fun selectedCoverIsReadableFromPlaylistAndList() = runTest {
        val uri = "content://media/cover/47"
        val id = dao.createPlaylist(PlaylistEntity(name = "With art", description = "Description", coverUri = uri))
        val repository = RoomLibraryRepository(dao, ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver)
        assertEquals(uri, repository.observePlaylist(id).first()!!.coverUri)
        assertEquals(uri, repository.playlists.first().single().playlist.coverUri)
    }

    @Test fun addingAStaleTrackToPlaylistDoesNotRestoreItsRemovedFavoriteFlag() = runTest {
        val playlist = dao.createPlaylist(PlaylistEntity(name = "Keep", description = ""))
        val track = TrackEntity(9, "Song", "Artist", 90000, "", isFavorite = true)
        dao.setFavorite(track, true)
        dao.setFavorite(track, false)
        assertNull(dao.track(track.id))
        dao.addTrack(playlist, track)
        assertFalse(dao.playlistTracks(playlist).first().single().isFavorite)
    }
}
