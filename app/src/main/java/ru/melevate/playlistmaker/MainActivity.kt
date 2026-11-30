package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { PlaylistHost() } }
    }
}

@Composable
fun PlaylistHost() {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var selectedTrack by rememberSaveable { mutableStateOf<Track?>(null) }
    var selectedPlaylistId by rememberSaveable { mutableLongStateOf(0L) }
    var trackOrigin by rememberSaveable { mutableStateOf(Screen.SEARCH) }
    fun goBack() { screen = if (screen == Screen.TRACK) trackOrigin else navigateBack(screen) }
    BackHandler(enabled = screen != Screen.HOME) { goBack() }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (screen == Screen.HOME) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            Button(onClick = { screen = Screen.SEARCH }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.search)) }
            Button(onClick = { screen = Screen.LIBRARY }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.library)) }
            Button(onClick = { screen = Screen.SETTINGS }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.settings)) }
        } else {
            Text(stringResource(when (screen) { Screen.SEARCH -> R.string.search; Screen.LIBRARY -> R.string.library; Screen.SETTINGS -> R.string.settings; Screen.NEW_PLAYLIST -> R.string.new_playlist; Screen.TRACK -> R.string.track_details; Screen.PLAYLIST -> R.string.playlist_details; Screen.FAVORITES -> R.string.favorites; Screen.HOME -> R.string.app_name }), style = MaterialTheme.typography.headlineMedium)
            when (screen) {
                Screen.SEARCH -> SearchScreen(onTrack = { selectedTrack = it; trackOrigin = Screen.SEARCH; screen = Screen.TRACK })
                Screen.LIBRARY -> LibraryScreen(onCreate = { screen = Screen.NEW_PLAYLIST }, onPlaylist = { selectedPlaylistId = it; screen = Screen.PLAYLIST }, onFavorites = { screen = Screen.FAVORITES })
                Screen.FAVORITES -> FavoritesScreen(onTrack = { selectedTrack = it; trackOrigin = Screen.FAVORITES; screen = Screen.TRACK })
                Screen.PLAYLIST -> PlaylistDetailsScreen(selectedPlaylistId, onDeleted = { screen = Screen.LIBRARY }, onTrack = { selectedTrack = it; trackOrigin = Screen.PLAYLIST; screen = Screen.TRACK })
                Screen.NEW_PLAYLIST -> CreatePlaylistScreen(onSaved = { screen = Screen.LIBRARY })
                Screen.SETTINGS -> SettingsScreen()
                Screen.TRACK -> selectedTrack?.let { TrackScreen(it) }
                else -> Unit
            }
            Button(onClick = { goBack() }) { Text(stringResource(R.string.back)) }
        }
    }
}
