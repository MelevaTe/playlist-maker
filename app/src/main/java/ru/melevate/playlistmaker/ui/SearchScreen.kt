package ru.melevate.playlistmaker.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.melevate.playlistmaker.AppViewModelFactory
import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.SearchError
import ru.melevate.playlistmaker.domain.Track

@Composable
fun SearchScreen(onTrack: (Track) -> Unit, modelOverride: SearchViewModel? = null) {
    var query by rememberSaveable { mutableStateOf("") }
    val activity = LocalContext.current as ComponentActivity
    val models = remember(activity) { ViewModelProvider(activity, AppViewModelFactory(activity.application)) }
    val model = modelOverride ?: remember(models) { models[SearchViewModel::class.java] }
    val history = remember(models) { models[SearchHistoryViewModel::class.java] }
    val state by model.state.collectAsStateWithLifecycle()
    val historyState by history.tracks.collectAsStateWithLifecycle()
    val historyError by history.error.collectAsStateWithLifecycle()
    val historyTracks = (historyState as? LoadState.Data)?.value.orEmpty()
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current

    fun submit() {
        if (query.isBlank()) return
        keyboard?.hide()
        focus.clearFocus()
        model.search(query)
    }

    fun selectTrack(track: Track) {
        history.add(track)
        keyboard?.hide()
        onTrack(track)
    }

    Column(Modifier.fillMaxSize()) {
        SearchField(
            query = query,
            onQueryChange = { query = it; model.clear() },
            onSearch = ::submit,
            canSubmit = state !is SearchState.Searching,
        )
        if (historyError) StorageError(history::retryWrite, history::dismissWriteError)
        when (val current = state) {
            SearchState.Initial -> if (query.isBlank()) {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    if (historyState is LoadState.Error) ReadError(history::retryRead)
                    if (historyTracks.isNotEmpty()) {
                        Text(
                            stringResource(R.string.history),
                            Modifier.fillMaxWidth().padding(12.dp),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(historyTracks, key = { it.id }) { track -> TrackRow(track, { selectTrack(track) }) }
                            item {
                                Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
                                    PlaylistButton(stringResource(R.string.clear_history), history::clear)
                                }
                            }
                        }
                    }
                }
            }
            SearchState.Searching -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is SearchState.Fail -> SearchMessage(
                stringResource(when (current.error) {
                    SearchError.CONNECTION -> R.string.search_error
                    SearchError.SERVER -> R.string.search_server_error
                    SearchError.UNEXPECTED -> R.string.search_unexpected_error
                }),
                illustration = { OfflineArtwork() },
                action = { PlaylistButton(stringResource(R.string.retry), model::retry) },
            )
            is SearchState.Success -> if (current.tracks.isEmpty()) {
                SearchMessage(stringResource(R.string.no_results), illustration = { NoResultsArtwork() })
            } else {
                LazyColumn(contentPadding = PaddingValues(top = 4.dp, bottom = 12.dp)) {
                    items(current.tracks.distinctBy { it.id }, key = { it.id }) { track -> TrackRow(track, { selectTrack(track) }) }
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, onSearch: () -> Unit, canSubmit: Boolean) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(R.string.search)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        decorationBox = { input ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .background(colors.surfaceVariant, RoundedCornerShape(8.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onSearch, enabled = canSubmit && query.isNotBlank()) {
                    FrameIcon(R.drawable.figma_search, label, colors.onSurfaceVariant)
                }
                Box(Modifier.weight(1f).padding(end = 4.dp)) {
                    if (query.isEmpty()) Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    input()
                }
                if (query.isNotEmpty()) IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Default.Clear, stringResource(R.string.clear), tint = colors.onSurfaceVariant)
                }
            }
        },
    )
}

@Composable
private fun SearchMessage(text: String, illustration: @Composable () -> Unit, action: @Composable () -> Unit = {}) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 88.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { illustration() }
        item { Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
        item { action() }
    }
}

@Composable
private fun OfflineArtwork() {
    val image = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) R.drawable.figma_offline_dark
    else R.drawable.figma_offline
    Image(painterResource(image), null, Modifier.size(120.dp))
}

@Composable
private fun NoResultsArtwork() {
    val silhouette = ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
    Box(Modifier.size(120.dp)) {
        Image(
            painterResource(R.drawable.figma_empty_note), null,
            Modifier.offset(9.dp, 3.dp).size(102.dp, 94.dp), colorFilter = silhouette,
        )
        Image(
            painterResource(R.drawable.figma_empty_group), null,
            Modifier.offset(37.dp, 28.dp).size(69.dp), colorFilter = silhouette,
        )
        Image(painterResource(R.drawable.figma_empty_vector), null, Modifier.offset(37.dp, 28.dp).size(69.dp))
        Image(
            painterResource(R.drawable.figma_empty_union), null,
            Modifier.offset(80.dp, 6.dp).size(31.dp, 110.dp), colorFilter = silhouette,
        )
    }
}
