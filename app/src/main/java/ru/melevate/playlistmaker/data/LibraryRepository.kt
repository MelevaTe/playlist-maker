package ru.melevate.playlistmaker.data

import kotlinx.coroutines.flow.map
import ru.melevate.playlistmaker.domain.LibraryRepository
import ru.melevate.playlistmaker.domain.Playlist
import ru.melevate.playlistmaker.domain.PlaylistWithCount
import ru.melevate.playlistmaker.domain.Track

class RoomLibraryRepository(private val dao: LibraryDao) : LibraryRepository {
    override val playlists = dao.playlists().map { list -> list.map { PlaylistWithCount(it.playlist.toDomain(), it.trackCount) } }
    override val favorites = dao.favorites().map { list -> list.map { it.toDomain() } }
    override fun observePlaylist(id: Long) = dao.observePlaylist(id).map { it?.toDomain() }
    override fun playlistTracks(id: Long) = dao.playlistTracks(id).map { list -> list.map { it.toDomain() } }
    override fun observeTrack(id: Long) = dao.observeTrack(id).map { it?.toDomain() }
    override suspend fun createPlaylist(name: String, description: String) = dao.createPlaylist(PlaylistEntity(name = name, description = description))
    override suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)
    override suspend fun removeTrack(playlistId: Long, trackId: Long) = dao.removeTrack(playlistId, trackId)
    override suspend fun merge(source: Long, target: Long) = dao.mergePlaylists(source, target)
    override suspend fun addTrack(playlistId: Long, track: Track) = dao.addTrack(playlistId, track.toEntity())
    override suspend fun setFavorite(track: Track, favorite: Boolean) = dao.setFavorite(track.toEntity(), favorite)
    private fun PlaylistEntity.toDomain() = Playlist(id, name, description)
    private fun TrackEntity.toDomain() = Track(id, title, artist, durationMs, artworkUrl, previewUrl, isFavorite)
    private fun Track.toEntity() = TrackEntity(id, title, artist, durationMs, artworkUrl, isFavorite, previewUrl)
}
