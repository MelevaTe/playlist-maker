package ru.melevate.playlistmaker.ui

import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.*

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun libraryModel(): LibraryViewModel {
    val activity = LocalContext.current as ComponentActivity
    return remember(activity) { ViewModelProvider(activity, ru.melevate.playlistmaker.AppViewModelFactory(activity.application))[LibraryViewModel::class.java] }
}

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(onCreate: () -> Unit, onPlaylist: (Long) -> Unit, onFavorites: () -> Unit) {
    val model = libraryModel()
    val context = LocalContext.current
    val playlists = libraryData(model.playlists, emptyList(), model)
    var selected by remember { mutableStateOf<Playlist?>(null) }
    var deleteConfirm by remember { mutableStateOf<Playlist?>(null) }
    var mergeTarget by remember { mutableStateOf<Playlist?>(null) }
    val mergedFormat = stringResource(R.string.merged)
    LibraryOperationEffect(model) { result ->
        if (result is LibraryOperation.Merged) android.widget.Toast.makeText(context, mergedFormat.format(result.source, result.target), android.widget.Toast.LENGTH_SHORT).show()
    }
    Box(Modifier.fillMaxWidth().weightInColumn()) {
        LazyColumn(Modifier.fillMaxSize().padding(bottom = 72.dp)) {
            item { TextButton(onClick = onFavorites) { Text(stringResource(R.string.favorites)) } }
            items(playlists, key = { it.playlist.id }) { item ->
                Column(Modifier.fillMaxWidth().combinedClickable(onClick = { onPlaylist(item.playlist.id) }, onLongClick = { selected = item.playlist }).padding(vertical = 12.dp)) {
                    Text(item.playlist.name, style = MaterialTheme.typography.titleMedium)
                    Text(pluralStringResource(R.plurals.track_count, item.trackCount, item.trackCount))
                }
            }
        }
        FloatingActionButton(onClick = onCreate, modifier = Modifier.align(androidx.compose.ui.Alignment.BottomEnd).padding(8.dp)) { Text("+") }
    }
    selected?.let { source ->
        ModalBottomSheet(onDismissRequest = { selected = null }) {
            TextButton(onClick = { deleteConfirm = source; selected = null }) { Text(stringResource(R.string.delete_playlist)) }
            Text(stringResource(R.string.merge_playlist), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            playlists.filter { it.playlist.id != source.id }.forEach { item ->
                Text(item.playlist.name, modifier = Modifier.fillMaxWidth().clickable { mergeTarget = item.playlist }.padding(16.dp))
            }
        }
        mergeTarget?.let { target ->
            AlertDialog(onDismissRequest = { mergeTarget = null }, title = { Text(stringResource(R.string.merge)) },
                text = { Text(stringResource(R.string.merge_confirm, source.name, target.name)) },
                confirmButton = { TextButton(onClick = {
                    model.merge(source, target)
                    mergeTarget = null; selected = null
                }) { Text(stringResource(R.string.merge)) } },
                dismissButton = { TextButton(onClick = { mergeTarget = null }) { Text(stringResource(R.string.cancel)) } })
        }
    }
    deleteConfirm?.let { playlist ->
        AlertDialog(onDismissRequest = { deleteConfirm = null }, title = { Text(stringResource(R.string.delete_playlist)) },
            text = { Text(stringResource(R.string.delete_playlist_confirm, playlist.name)) },
            confirmButton = { TextButton(onClick = { model.deletePlaylist(playlist.id); deleteConfirm = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { deleteConfirm = null }) { Text(stringResource(R.string.cancel)) } })
    }
}

// This modifier fills the remaining content area when hosted in the main column.
private fun Modifier.weightInColumn(): Modifier = this.fillMaxHeight(0.8f)

@Composable
fun CreatePlaylistScreen(onSaved: () -> Unit) {
    val model = libraryModel()
    LibraryOperationEffect(model) { if (it is LibraryOperation.Created) onSaved() }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.playlist_name)) }, modifier = Modifier.fillMaxWidth())
    OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(stringResource(R.string.playlist_description)) }, modifier = Modifier.fillMaxWidth())
    Button(onClick = { model.create(name, description) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.save)) }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlaylistDetailsScreen(id: Long, onDeleted: () -> Unit, onTrack: (Track) -> Unit) {
    val model = libraryModel()
    val playlist = libraryData(remember(id) { model.observePlaylist(id) }, null, model)
    val tracks = libraryData(remember(id) { model.playlistTracks(id) }, emptyList(), model)
    LibraryOperationEffect(model) { if (it is LibraryOperation.Deleted && it.id == id) onDeleted() }
    var confirmDelete by remember { mutableStateOf(false) }
    var trackToRemove by remember { mutableStateOf<Track?>(null) }
    playlist?.let { item ->
        Text(item.name, style = MaterialTheme.typography.headlineSmall); Text(item.description)
        TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.delete_playlist)) }
        if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text(stringResource(R.string.delete_playlist)) },
            text = { Text(stringResource(R.string.delete_playlist_confirm, item.name)) },
            confirmButton = { TextButton(onClick = { confirmDelete = false; model.deletePlaylist(id) }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } })
    }
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.7f)) {
        items(tracks, key = { it.id }) { item ->
            Column(Modifier.fillMaxWidth().combinedClickable(onClick = {
                onTrack(item)
            }, onLongClick = { trackToRemove = item }).padding(vertical = 12.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text("${item.artist} · ${formatDuration(item.durationMs)}")
            }
        }
    }
    trackToRemove?.let { item ->
        AlertDialog(onDismissRequest = { trackToRemove = null }, title = { Text(stringResource(R.string.delete)) },
            text = { Text(stringResource(R.string.delete_track_confirm, item.title)) },
            confirmButton = { TextButton(onClick = { model.removeTrack(id, item.id); trackToRemove = null }) { Text(stringResource(R.string.delete)) } },
            dismissButton = { TextButton(onClick = { trackToRemove = null }) { Text(stringResource(R.string.cancel)) } })
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun FavoritesScreen(onTrack: (Track) -> Unit) {
    val model = libraryModel()
    val tracks = libraryData(model.favorites, emptyList(), model)
    LibraryOperationEffect(model)
    if (tracks.isEmpty()) Text(stringResource(R.string.favorites_empty))
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(0.7f)) {
        items(tracks, key = { it.id }) { item ->
            val track = item
            Column(Modifier.fillMaxWidth().combinedClickable(onClick = { onTrack(track) }, onLongClick = { model.toggleFavorite(track) }).padding(vertical = 12.dp)) {
                TrackArtwork(item.artworkUrl, 48.dp)
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text("${item.artist} · ${formatDuration(item.durationMs)}")
            }
        }
    }
}
