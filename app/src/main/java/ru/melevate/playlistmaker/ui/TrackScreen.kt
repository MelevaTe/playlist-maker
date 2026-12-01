package ru.melevate.playlistmaker.ui

import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.*

import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackScreen(track: Track) {
    val model = libraryModel()
    val stored = libraryData(remember(track.id) { model.observeTrack(track.id) }, null, model)
    val playlists = libraryData(model.playlists, emptyList(), model)
    LibraryOperationEffect(model)
    var showSheet by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var prepared by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf(false) }
    val player = remember(track.id) { MediaPlayer() }
    DisposableEffect(player) { onDispose { player.release() } }
    TrackArtwork(track.artworkUrl, 200.dp)
    Text(track.title, style = MaterialTheme.typography.titleLarge)
    Text(track.artist)
    Text(formatDuration(track.durationMs))
    Button(onClick = {
        if (playing) { player.pause(); playing = false }
        else if (prepared) { player.start(); playing = true }
        else {
            preparing = true
            playbackError = false
            player.reset()
            try {
                player.setDataSource(track.previewUrl)
                player.setOnPreparedListener { preparing = false; prepared = true; it.start(); playing = true }
                player.setOnCompletionListener { playing = false }
                player.setOnErrorListener { _, _, _ -> preparing = false; prepared = false; playing = false; playbackError = true; true }
                player.prepareAsync()
            } catch (_: Exception) { preparing = false; playing = false; playbackError = true }
        }
    }, enabled = track.previewUrl.isNotBlank() && !preparing) { Text(stringResource(if (playing) R.string.pause else R.string.play)) }
    if (track.previewUrl.isBlank() || playbackError) Text(stringResource(R.string.no_preview))
    IconButton(onClick = { model.toggleFavorite(track) }) {
        Icon(if (stored?.isFavorite == true) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(if (stored?.isFavorite == true) R.string.remove_favorite else R.string.add_favorite))
    }
    Button(onClick = { showSheet = true }) { Text(stringResource(R.string.add_to_playlist)) }
    if (showSheet) ModalBottomSheet(onDismissRequest = { showSheet = false }) {
        if (playlists.isEmpty()) Text(stringResource(R.string.no_playlists), modifier = Modifier.padding(16.dp))
        LazyColumn {
            items(playlists, key = { it.playlist.id }) { item ->
                Text(item.playlist.name, modifier = Modifier.fillMaxWidth().clickable { model.addTrack(item.playlist.id, track); showSheet = false }.padding(16.dp))
            }
        }
    }
}
