package ru.melevate.playlistmaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.melevate.playlistmaker.domain.Track
import ru.melevate.playlistmaker.ui.*
import java.io.IOException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = ThemeSettings(applicationContext)
        setContent {
            val systemDark = isSystemInDarkTheme()
            val preference by settings.darkTheme.collectAsStateWithLifecycle(initialValue = null)
            val dark = preference ?: systemDark
            val scope = rememberCoroutineScope()
            var retryTheme by remember { mutableStateOf<Boolean?>(null) }
            val changeTheme: (Boolean) -> Unit = { enabled ->
                scope.launch {
                    try {
                        settings.setDarkTheme(enabled)
                        retryTheme = null
                    } catch (_: IOException) {
                        retryTheme = enabled
                    }
                }
            }

            PlaylistTheme(dark) {
                Surface(Modifier.fillMaxSize()) {
                    PlaylistHost(dark, changeTheme) { isHome ->
                        val transparent = android.graphics.Color.TRANSPARENT
                        val lightBar = SystemBarStyle.light(transparent, transparent)
                        val darkBar = SystemBarStyle.dark(transparent)
                        enableEdgeToEdge(
                            statusBarStyle = if (isHome || !dark) lightBar else darkBar,
                            navigationBarStyle = if (dark) darkBar else lightBar,
                        )
                    }
                }
                retryTheme?.let { enabled ->
                    StorageError(onRetry = { changeTheme(enabled) }, onDismiss = { retryTheme = null })
                }
            }
        }
    }
}

@Composable
fun PlaylistHost(
    dark: Boolean = false,
    onThemeChange: (Boolean) -> Unit = {},
    onScreenChanged: (Boolean) -> Unit = {},
) {
    val screenState = rememberSaveableStateHolder()
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    var selectedTrack by rememberSaveable { mutableStateOf<Track?>(null) }
    var selectedPlaylistId by rememberSaveable { mutableLongStateOf(0L) }
    var trackOrigin by rememberSaveable { mutableStateOf(Screen.SEARCH) }
    var favoritesOrigin by rememberSaveable { mutableStateOf(Screen.LIBRARY) }

    fun goBack() {
        screen = when (screen) {
            Screen.TRACK -> trackOrigin
            Screen.FAVORITES -> favoritesOrigin
            else -> navigateBack(screen)
        }
    }

    fun openTrack(track: Track) {
        selectedTrack = track
        trackOrigin = screen
        screen = Screen.TRACK
    }

    LaunchedEffect(screen, dark) { onScreenChanged(screen == Screen.HOME) }

    BackHandler(enabled = screen != Screen.HOME) { goBack() }

    if (screen == Screen.HOME) {
        HomeScreen(
            onSearch = { screen = Screen.SEARCH },
            onLibrary = { screen = Screen.LIBRARY },
            onFavorites = {
                favoritesOrigin = Screen.HOME
                screen = Screen.FAVORITES
            },
            onSettings = { screen = Screen.SETTINGS },
        )
        return
    }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))) {
        val title = when (screen) {
            Screen.SEARCH -> R.string.search
            Screen.LIBRARY -> R.string.playlists
            Screen.SETTINGS -> R.string.settings
            Screen.NEW_PLAYLIST -> R.string.new_playlist
            Screen.FAVORITES -> R.string.favorites
            Screen.PLAYLIST, Screen.TRACK, Screen.HOME -> null
        }
        ScreenHeader(title?.let { stringResource(it) }, ::goBack) {
            if (screen == Screen.LIBRARY) {
                IconButton(onClick = { favoritesOrigin = Screen.LIBRARY; screen = Screen.FAVORITES }) {
                    FrameIcon(R.drawable.figma_heart, stringResource(R.string.favorites))
                }
            }
        }
        when (screen) {
            Screen.SEARCH -> screenState.SaveableStateProvider(Screen.SEARCH.name) {
                SearchScreen(onTrack = ::openTrack)
            }
            Screen.SETTINGS -> SettingsScreen(dark, onThemeChange)
            Screen.LIBRARY -> LibraryScreen(
                onCreate = { screen = Screen.NEW_PLAYLIST },
                onPlaylist = { selectedPlaylistId = it; screen = Screen.PLAYLIST },
            )
            Screen.FAVORITES -> FavoritesScreen(onTrack = ::openTrack)
            Screen.PLAYLIST -> PlaylistDetailsScreen(
                selectedPlaylistId,
                onDeleted = { screen = Screen.LIBRARY },
                onTrack = ::openTrack,
            )
            Screen.NEW_PLAYLIST -> CreatePlaylistScreen(onSaved = { screen = Screen.LIBRARY })
            Screen.TRACK -> selectedTrack?.let { TrackScreen(it) }
            Screen.HOME -> Unit
        }
    }
}
