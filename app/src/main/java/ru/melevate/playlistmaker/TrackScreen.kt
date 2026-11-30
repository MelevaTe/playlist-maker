package ru.melevate.playlistmaker

import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackScreen(track: Track) {
    val model = libraryModel()
    val stored by remember(track.id) { model.observeTrack(track.id) }.collectAsState(initial = null)
    val playlists by model.playlists.collectAsState(initial = emptyList())
    var showSheet by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    var prepared by remember { mutableStateOf(false) }
    var playbackError by remember { mutableStateOf(false) }
    val player = remember(track.id) { MediaPlayer() }
    DisposableEffect(player) { onDispose { player.release() } }
    if (track.artworkUrl.isNotBlank()) AsyncImage(model = track.artworkUrl, contentDescription = stringResource(R.string.cover_description), modifier = Modifier.size(200.dp))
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
    Button(onClick = { model.toggleFavorite(track) }) {
        Text(stringResource(if (stored?.isFavorite == true) R.string.remove_favorite else R.string.add_favorite))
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
