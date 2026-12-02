package ru.melevate.playlistmaker.ui

import android.media.MediaPlayer
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.Track
import ru.melevate.playlistmaker.domain.formatDuration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackScreen(track: Track) {
    val model = libraryModel()
    val storedState by remember(model, track.id) { model.observeTrack(track.id) }
        .collectAsStateWithLifecycle(initialValue = LoadState.Loading)
    if (storedState is LoadState.Error) ReadError(model::retryReads)
    val stored = (storedState as? LoadState.Data)?.value
    val isFavorite = stored?.isFavorite == true
    val operation by model.operation.collectAsStateWithLifecycle()
    var pendingFavorite by remember(track.id) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(isFavorite, operation, pendingFavorite) {
        if (isFavorite == pendingFavorite || operation == LibraryOperation.Error) pendingFavorite = null
    }
    val playlists = libraryData(model.playlists, emptyList(), model)
    LibraryOperationEffect(model)
    var showSheet by remember(track.id) { mutableStateOf(false) }
    var playing by remember(track.id) { mutableStateOf(false) }
    var preparing by remember(track.id) { mutableStateOf(false) }
    var prepared by remember(track.id) { mutableStateOf(false) }
    var playbackError by remember(track.id) { mutableStateOf(false) }
    var elapsed by remember(track.id) { mutableLongStateOf(0L) }
    val player = remember(track.id) { MediaPlayer() }
    DisposableEffect(player) { onDispose { player.release() } }
    LaunchedEffect(player, playing) {
        while (playing) {
            elapsed = runCatching { player.currentPosition.toLong() }.getOrDefault(elapsed)
            delay(200)
        }
    }

    fun togglePlayback() {
        if (playing) {
            player.pause()
            playing = false
        } else if (prepared) {
            player.start()
            playing = true
        } else {
            preparing = true
            playbackError = false
            try {
                player.reset()
                player.setDataSource(track.previewUrl)
                player.setOnPreparedListener {
                    preparing = false
                    prepared = true
                    it.start()
                    playing = true
                }
                player.setOnCompletionListener {
                    playing = false
                    elapsed = 0L
                }
                player.setOnErrorListener { _, _, _ ->
                    preparing = false
                    prepared = false
                    playing = false
                    playbackError = true
                    true
                }
                player.prepareAsync()
            } catch (_: Exception) {
                preparing = false
                playing = false
                playbackError = true
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artworkSize = minOf((maxWidth - 48.dp).coerceAtLeast(0.dp), 312.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 24.dp, top = 26.dp, end = 24.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            TrackArtwork(stored?.artworkUrl?.ifBlank { track.artworkUrl } ?: track.artworkUrl, artworkSize, 8.dp)
            Spacer(Modifier.height(24.dp))
            Column(Modifier.widthIn(max = 312.dp).fillMaxWidth()) {
                Text(track.title, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(track.artist, style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.widthIn(max = 312.dp).fillMaxWidth().padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(onClick = { showSheet = true }, modifier = Modifier.size(52.dp)) {
                    Icon(Icons.Default.Add, stringResource(R.string.add_to_playlist))
                }
                val playbackLabel = stringResource(if (playing) R.string.pause else R.string.play)
                FilledIconButton(
                    onClick = ::togglePlayback,
                    enabled = track.previewUrl.isNotBlank() && !preparing,
                    modifier = Modifier.size(82.dp).semantics { contentDescription = playbackLabel },
                    shape = CircleShape,
                ) {
                    when {
                        preparing -> CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        playing -> Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            repeat(2) { Surface(Modifier.size(8.dp, 29.dp), color = LocalContentColor.current) {} }
                        }
                        else -> Icon(Icons.Default.PlayArrow, null, Modifier.size(48.dp))
                    }
                }
                val favorite = pendingFavorite ?: isFavorite
                val favoriteLabel = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite)
                FilledTonalIconButton(
                    onClick = {
                        pendingFavorite = !favorite
                        model.setFavorite(track, !favorite)
                    },
                    enabled = storedState is LoadState.Data && pendingFavorite == null &&
                        operation != LibraryOperation.Working && operation != LibraryOperation.Error,
                    modifier = Modifier.size(52.dp),
                ) {
                    if (favorite) Icon(Icons.Filled.Favorite, favoriteLabel, tint = MaterialTheme.colorScheme.primary)
                    else FrameIcon(R.drawable.figma_heart, favoriteLabel)
                }
            }
            Text(formatDuration(elapsed), Modifier.padding(top = 10.dp), style = MaterialTheme.typography.bodyMedium)
            if (track.previewUrl.isBlank() || playbackError) {
                Text(stringResource(R.string.no_preview), Modifier.padding(top = 8.dp))
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 28.dp, start = 8.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.duration), Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(track.formattedDuration)
            }
        }
    }

    if (showSheet) ModalBottomSheet(onDismissRequest = { showSheet = false }) {
        Text(
            stringResource(R.string.add_to_playlist),
            Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
            style = MaterialTheme.typography.titleLarge,
        )
        if (playlists.isEmpty()) Text(stringResource(R.string.no_playlists), Modifier.padding(16.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
            items(playlists, key = { it.playlist.id }) { item ->
                PlaylistRow(item, onClick = {
                    model.addTrack(item.playlist.id, track)
                    showSheet = false
                })
            }
        }
    }
}
