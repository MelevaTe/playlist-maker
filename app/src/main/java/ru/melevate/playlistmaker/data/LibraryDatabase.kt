package ru.melevate.playlistmaker.data

import ru.melevate.playlistmaker.domain.*

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tracks")
data class TrackEntity(@PrimaryKey val id: Long, val title: String, val artist: String, val durationMs: Long, val artworkUrl: String, val isFavorite: Boolean = false, @ColumnInfo(defaultValue = "''") val previewUrl: String = "")

@Entity(tableName = "playlists")
data class PlaylistEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val description: String, val coverUri: String? = null)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [ForeignKey(entity = PlaylistEntity::class, parentColumns = ["id"], childColumns = ["playlistId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TrackEntity::class, parentColumns = ["id"], childColumns = ["trackId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("trackId")])
data class PlaylistTrackEntity(val playlistId: Long, val trackId: Long)

data class PlaylistWithCount(@Embedded val playlist: PlaylistEntity, val trackCount: Int)

@Dao
abstract class LibraryDao {
    @Query("SELECT playlists.*, COUNT(playlist_tracks.trackId) AS trackCount FROM playlists LEFT JOIN playlist_tracks ON playlists.id = playlist_tracks.playlistId GROUP BY playlists.id ORDER BY playlists.id DESC")
    abstract fun playlists(): Flow<List<PlaylistWithCount>>
    @Query("SELECT * FROM playlists WHERE id = :id") abstract fun observePlaylist(id: Long): Flow<PlaylistEntity?>
    @Query("SELECT * FROM playlists WHERE id = :id") abstract suspend fun playlist(id: Long): PlaylistEntity?
    @Insert abstract suspend fun createPlaylist(playlist: PlaylistEntity): Long
    @Query("DELETE FROM playlists WHERE id = :id") protected abstract suspend fun deletePlaylistRow(id: Long)
    @Query("DELETE FROM tracks WHERE isFavorite = 0 AND NOT EXISTS (SELECT 1 FROM playlist_tracks WHERE playlist_tracks.trackId = tracks.id)") protected abstract suspend fun deleteOrphanTracks()
    @Transaction open suspend fun deletePlaylist(id: Long) { deletePlaylistRow(id); deleteOrphanTracks() }
    @Query("SELECT tracks.* FROM tracks INNER JOIN playlist_tracks ON tracks.id = playlist_tracks.trackId WHERE playlist_tracks.playlistId = :playlistId")
    abstract fun playlistTracks(playlistId: Long): Flow<List<TrackEntity>>
    @Query("SELECT * FROM tracks WHERE isFavorite = 1") abstract fun favorites(): Flow<List<TrackEntity>>
    @Query("SELECT * FROM tracks WHERE id = :id") abstract fun observeTrack(id: Long): Flow<TrackEntity?>
    @Query("SELECT * FROM tracks WHERE id = :id") abstract suspend fun track(id: Long): TrackEntity?
    @Upsert abstract suspend fun putTrack(track: TrackEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE) abstract suspend fun insertCrossRef(ref: PlaylistTrackEntity)
    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId") protected abstract suspend fun removeTrackRow(playlistId: Long, trackId: Long)
    @Transaction open suspend fun removeTrack(playlistId: Long, trackId: Long) { removeTrackRow(playlistId, trackId); deleteOrphanTracks() }
    @Query("INSERT OR IGNORE INTO playlist_tracks (playlistId, trackId) SELECT :target, trackId FROM playlist_tracks WHERE playlistId = :source")
    protected abstract suspend fun copyTracks(source: Long, target: Long)
    @Transaction open suspend fun addTrack(playlistId: Long, track: TrackEntity) {
        if (playlist(playlistId) == null) return
        val favorite = track(track.id)?.isFavorite ?: track.isFavorite
        putTrack(track.copy(isFavorite = favorite))
        insertCrossRef(PlaylistTrackEntity(playlistId, track.id))
    }
    @Query("UPDATE tracks SET isFavorite = :favorite WHERE id = :id")
    protected abstract suspend fun updateFavorite(id: Long, favorite: Boolean)

    @Transaction open suspend fun setFavorite(track: TrackEntity, favorite: Boolean) {
        if (track(track.id) == null) {
            if (favorite) putTrack(track.copy(isFavorite = true))
        } else {
            updateFavorite(track.id, favorite)
            if (!favorite) deleteOrphanTracks()
        }
    }

    @Transaction open suspend fun mergePlaylists(source: Long, target: Long) {
        if (source == target || playlist(source) == null || playlist(target) == null) return
        copyTracks(source, target)
        deletePlaylist(source)
    }
}

@Database(entities = [TrackEntity::class, PlaylistEntity::class, PlaylistTrackEntity::class], version = 3, exportSchema = true)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) { db.execSQL("ALTER TABLE tracks ADD COLUMN previewUrl TEXT NOT NULL DEFAULT ''") }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playlists ADD COLUMN coverUri TEXT")
            }
        }

        @Volatile private var instance: LibraryDatabase? = null
        fun get(context: Context): LibraryDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, LibraryDatabase::class.java, "playlist-maker.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
        }
    }
}
