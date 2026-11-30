package ru.melevate.playlistmaker

import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider

@Composable
fun libraryModel(): LibraryViewModel {
    val activity = LocalContext.current as ComponentActivity
    return remember(activity) { ViewModelProvider(activity)[LibraryViewModel::class.java] }
}

@Composable
fun LibraryScreen(onCreate: () -> Unit, onPlaylist: (Long) -> Unit, onFavorites: () -> Unit) {
    val model = libraryModel()
    val playlists by model.playlists.collectAsState(initial = emptyList())
    Box(Modifier.fillMaxWidth().weightInColumn()) {
        LazyColumn(Modifier.fillMaxSize().padding(bottom = 72.dp)) {
            item { TextButton(onClick = onFavorites) { Text(stringResource(R.string.favorites)) } }
            items(playlists, key = { it.playlist.id }) { item ->
                Column(Modifier.fillMaxWidth().clickable { onPlaylist(item.playlist.id) }.padding(vertical = 12.dp)) {
                    Text(item.playlist.name, style = MaterialTheme.typography.titleMedium)
                    Text(pluralStringResource(R.plurals.track_count, item.trackCount, item.trackCount))
                }
            }
        }
        FloatingActionButton(onClick = onCreate, modifier = Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(8.dp)) { Text("+") }
    }
}

// This modifier fills the remaining content area when hosted in the main column.
private fun Modifier.weightInColumn(): Modifier = this.fillMaxHeight(0.8f)

@Composable
fun CreatePlaylistScreen(onSaved: () -> Unit) {
    val model = libraryModel()
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.playlist_name)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(stringResource(R.string.playlist_description)) }, modifier = Modifier.fillMaxWidth())
    Button(onClick = { model.create(name, description, onSaved) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) }
}

@Composable
fun PlaylistDetailsScreen(id: Long, onTrack: (Track) -> Unit) {
    val model = libraryModel()
    val playlist by remember(id) { model.observePlaylist(id) }.collectAsState(initial = null)
    val tracks by remember(id) { model.playlistTracks(id) }.collectAsState(initial = emptyList())
    playlist?.let { Text(it.name, style = MaterialTheme.typography.headlineSmall); Text(it.description) }
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.7f)) {
        items(tracks, key = { it.id }) { item ->
            Column(Modifier.fillMaxWidth().clickable {
                onTrack(Track(item.id, item.title, item.artist, item.durationMs, item.artworkUrl, item.previewUrl, item.isFavorite))
            }.padding(vertical = 12.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text("${item.artist} · ${formatDuration(item.durationMs)}")
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FavoritesScreen(onTrack: (Track) -> Unit) {
    val model = libraryModel()
    val tracks by model.favorites.collectAsState(initial = emptyList())
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.7f)) {
        items(tracks, key = { it.id }) { item ->
            val track = Track(item.id, item.title, item.artist, item.durationMs, item.artworkUrl, item.previewUrl, item.isFavorite)
            Column(Modifier.fillMaxWidth().combinedClickable(onClick = { onTrack(track) }, onLongClick = { model.toggleFavorite(track) }).padding(vertical = 12.dp)) {
                if (item.artworkUrl.isNotBlank()) coil.compose.AsyncImage(item.artworkUrl, contentDescription = stringResource(R.string.cover_description), modifier = Modifier.size(48.dp))
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text("${item.artist} · ${formatDuration(item.durationMs)}")
            }
        }
    }
}
