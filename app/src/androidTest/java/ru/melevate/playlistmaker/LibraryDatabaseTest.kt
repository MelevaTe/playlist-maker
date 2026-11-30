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

    @Test fun migrationPreservesExistingTrackAndFavorite() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val old = context.openOrCreateDatabase(name, android.content.Context.MODE_PRIVATE, null)
        old.execSQL("CREATE TABLE IF NOT EXISTS tracks (id INTEGER NOT NULL PRIMARY KEY, title TEXT NOT NULL, artist TEXT NOT NULL, durationMs INTEGER NOT NULL, artworkUrl TEXT NOT NULL, isFavorite INTEGER NOT NULL)")
        old.execSQL("CREATE TABLE IF NOT EXISTS playlists (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, description TEXT NOT NULL)")
        old.execSQL("CREATE TABLE IF NOT EXISTS playlist_tracks (playlistId INTEGER NOT NULL, trackId INTEGER NOT NULL, PRIMARY KEY(playlistId, trackId), FOREIGN KEY(playlistId) REFERENCES playlists(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(trackId) REFERENCES tracks(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        old.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_tracks_trackId ON playlist_tracks(trackId)")
        old.execSQL("INSERT INTO tracks VALUES (1, 'Song', 'Artist', 90000, '', 1)")
        old.version = 1
        old.close()
        val migrated = Room.databaseBuilder(context, LibraryDatabase::class.java, name).addMigrations(LibraryDatabase.MIGRATION_1_2).build()
        try {
            val restored = migrated.libraryDao().track(1)!!
            assertTrue(restored.isFavorite)
            assertEquals("", restored.previewUrl)
        } finally { migrated.close(); context.deleteDatabase(name) }
    }
}
