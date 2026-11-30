package ru.melevate.playlistmaker

class LibraryRepository(private val dao: LibraryDao) {
    val playlists = dao.playlists()
    val favorites = dao.favorites()
    fun observePlaylist(id: Long) = dao.observePlaylist(id)
    fun playlistTracks(id: Long) = dao.playlistTracks(id)
    fun observeTrack(id: Long) = dao.observeTrack(id)
    suspend fun createPlaylist(name: String, description: String) = dao.createPlaylist(PlaylistEntity(name = name, description = description))
    suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)
    suspend fun removeTrack(playlistId: Long, trackId: Long) = dao.removeTrack(playlistId, trackId)
    suspend fun merge(source: Long, target: Long) = dao.mergePlaylists(source, target)
    suspend fun addTrack(playlistId: Long, track: Track) = dao.addTrack(playlistId, track.toEntity())
    suspend fun toggleFavorite(track: Track) = dao.toggleFavorite(track.toEntity())
    private fun Track.toEntity() = TrackEntity(id, title, artist, durationMs, artworkUrl, isFavorite, previewUrl)
}
