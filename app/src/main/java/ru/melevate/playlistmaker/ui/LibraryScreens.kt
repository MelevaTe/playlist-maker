package ru.melevate.playlistmaker.ui

import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import ru.melevate.playlistmaker.AppViewModelFactory
import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.Playlist
import ru.melevate.playlistmaker.domain.Track

@Composable
fun libraryModel(): LibraryViewModel {
    val activity = LocalContext.current as ComponentActivity
    return remember(activity) {
        ViewModelProvider(activity, AppViewModelFactory(activity.application))[LibraryViewModel::class.java]
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onCreate: () -> Unit, onPlaylist: (Long) -> Unit) {
    val model = libraryModel()
    val context = LocalContext.current
    val playlists = libraryData(model.playlists, emptyList(), model)
    var selected by remember { mutableStateOf<Playlist?>(null) }
    var deleteConfirm by remember { mutableStateOf<Playlist?>(null) }
    var mergeTarget by remember { mutableStateOf<Playlist?>(null) }
    val mergedFormat = stringResource(R.string.merged)
    LibraryOperationEffect(model) { result ->
        if (result is LibraryOperation.Merged) {
            android.widget.Toast.makeText(context, mergedFormat.format(result.source, result.target), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Box(Modifier.fillMaxSize()) {
        if (playlists.isEmpty()) {
            LibraryEmpty(stringResource(R.string.no_playlists), R.drawable.figma_library)
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 84.dp)) {
                items(playlists, key = { it.playlist.id }) { item ->
                    PlaylistRow(item, { onPlaylist(item.playlist.id) }, { selected = item.playlist })
                }
            }
        }
        FloatingActionButton(
            onClick = onCreate,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ) { Icon(Icons.Default.Add, stringResource(R.string.new_playlist)) }
    }

    selected?.let { source ->
        ModalBottomSheet(onDismissRequest = { selected = null; mergeTarget = null }) {
            Text(source.name, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { deleteConfirm = source; selected = null }) {
                Text(stringResource(R.string.delete_playlist))
            }
            val targets = playlists.filter { it.playlist.id != source.id }
            if (targets.isNotEmpty()) {
                Text(
                    stringResource(R.string.merge_playlist),
                    Modifier.padding(16.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                LazyColumn {
                    items(targets, key = { it.playlist.id }) { item ->
                        PlaylistRow(item, onClick = { mergeTarget = item.playlist })
                    }
                }
            }
        }

        mergeTarget?.let { target ->
            LibraryConfirmation(
                title = stringResource(R.string.merge),
                message = stringResource(R.string.merge_confirm, source.name, target.name),
                confirmLabel = stringResource(R.string.merge),
                onConfirm = {
                    model.merge(source, target)
                    mergeTarget = null
                    selected = null
                },
                onDismiss = { mergeTarget = null },
            )
        }
    }

    deleteConfirm?.let { playlist ->
        DeletePlaylistConfirmation(
            playlist = playlist,
            onConfirm = { model.deletePlaylist(playlist.id); deleteConfirm = null },
            onDismiss = { deleteConfirm = null },
        )
    }
}

@Composable
fun CreatePlaylistScreen(onSaved: () -> Unit) {
    val model = libraryModel()
    LibraryOperationEffect(model) { if (it is LibraryOperation.Created) onSaved() }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var coverUri by rememberSaveable { mutableStateOf<String?>(null) }
    val chooseCover = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri.toString()
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val size = minOf(maxWidth, 312.dp)
                val coverAction = stringResource(if (coverUri == null) R.string.choose_playlist_cover else R.string.change_playlist_cover)
                Box(
                    Modifier.size(size).semantics { contentDescription = coverAction }
                        .clickable(role = Role.Button) {
                            chooseCover.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                ) { PlaylistArtwork(coverUri, size) }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.playlist_name_required)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text(stringResource(R.string.playlist_description)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        PlaylistButton(
            stringResource(R.string.create_playlist),
            onClick = { model.create(name, description, coverUri) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            enabled = name.isNotBlank(),
        )
    }
}

@Composable
fun PlaylistDetailsScreen(id: Long, onDeleted: () -> Unit, onTrack: (Track) -> Unit) {
    val model = libraryModel()
    val playlist = libraryData(remember(id) { model.observePlaylist(id) }, null, model)
    val tracks = libraryData(remember(id) { model.playlistTracks(id) }, emptyList(), model)
    LibraryOperationEffect(model) { if (it is LibraryOperation.Deleted && it.id == id) onDeleted() }
    var showActions by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var trackToRemove by remember { mutableStateOf<Track?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
        playlist?.let { item ->
            item {
                BoxWithConstraints(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PlaylistArtwork(
                        item.coverUri,
                        minOf(maxWidth, 312.dp),
                        fallbackTrackUrl = tracks.firstOrNull { it.artworkUrl.isNotBlank() }?.artworkUrl,
                    )
                }
                Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
                    Text(item.name, style = MaterialTheme.typography.headlineSmall)
                    if (item.description.isNotBlank()) {
                        Text(item.description, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                    Text(
                        pluralStringResource(R.plurals.track_count, tracks.size, tracks.size),
                        Modifier.padding(top = 6.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Box(Modifier.padding(start = 4.dp)) {
                    IconButton(onClick = { showActions = true }) {
                        FrameIcon(R.drawable.figma_more, stringResource(R.string.playlist_actions))
                    }
                    DropdownMenu(expanded = showActions, onDismissRequest = { showActions = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.delete_playlist)) },
                            onClick = { showActions = false; confirmDelete = true },
                        )
                    }
                }
            }
        }
        items(tracks, key = { it.id }) { track ->
            TrackRow(track, onClick = { onTrack(track) }, onLongClick = { trackToRemove = track })
        }
    }

    if (confirmDelete && playlist != null) {
        DeletePlaylistConfirmation(
            playlist,
            onConfirm = { confirmDelete = false; model.deletePlaylist(id) },
            onDismiss = { confirmDelete = false },
        )
    }
    trackToRemove?.let { track ->
        LibraryConfirmation(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.delete_track_confirm, track.title),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = { model.removeTrack(id, track.id); trackToRemove = null },
            onDismiss = { trackToRemove = null },
        )
    }
}

@Composable
fun FavoritesScreen(onTrack: (Track) -> Unit) {
    val model = libraryModel()
    val tracks = libraryData(model.favorites, emptyList(), model)
    LibraryOperationEffect(model)
    if (tracks.isEmpty()) {
        LibraryEmpty(stringResource(R.string.favorites_empty), R.drawable.figma_heart)
    } else {
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            items(tracks, key = { it.id }) { track ->
                TrackRow(track, onClick = { onTrack(track) }, onLongClick = { model.setFavorite(track, false) })
            }
        }
    }
}

@Composable
private fun LibraryEmpty(message: String, icon: Int) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        FrameIcon(icon, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(72.dp))
        Text(message, Modifier.padding(top = 16.dp), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun DeletePlaylistConfirmation(playlist: Playlist, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    LibraryConfirmation(
        title = stringResource(R.string.delete_playlist),
        message = stringResource(R.string.delete_playlist_confirm, playlist.name),
        confirmLabel = stringResource(R.string.delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    )
}

@Composable
private fun LibraryConfirmation(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(8.dp),
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(message, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
