package ru.melevate.playlistmaker.ui

import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.*

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Clear
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun SearchScreen(onTrack: (Track) -> Unit, modelOverride: SearchViewModel? = null) {
    var query by rememberSaveable { mutableStateOf("") }
    val activity = LocalContext.current as ComponentActivity
    val model = modelOverride ?: remember(activity) { ViewModelProvider(activity, ru.melevate.playlistmaker.AppViewModelFactory(activity.application))[SearchViewModel::class.java] }
    val state by model.state.collectAsStateWithLifecycle()
    val history = remember(activity) { ViewModelProvider(activity, ru.melevate.playlistmaker.AppViewModelFactory(activity.application))[SearchHistoryViewModel::class.java] }
    val historyState by history.tracks.collectAsStateWithLifecycle()
    val historyError by history.error.collectAsStateWithLifecycle()
    val historyTracks = (historyState as? LoadState.Data)?.value ?: emptyList()
    if (historyState is LoadState.Error) ReadError(history::retryRead)
    if (historyError) StorageError(history::retryWrite, history::dismissWriteError)
    fun selectTrack(track: Track) { history.add(track); onTrack(track) }
    OutlinedTextField(
        value = query, onValueChange = { query = it; model.clear() }, modifier = Modifier.fillMaxWidth(),
        singleLine = true, label = { Text(stringResource(R.string.search)) },
        leadingIcon = { IconButton(onClick = { model.search(query) }, enabled = query.isNotBlank()) { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.search)) } },
        trailingIcon = {
            if (query.isNotEmpty()) IconButton(onClick = { query = ""; model.clear() }) {
                Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.clear))
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { model.search(query) })
    )
    Button(onClick = { model.search(query) }, enabled = state !is SearchState.Searching && query.isNotBlank()) { Text(stringResource(R.string.search)) }
    when (val current = state) {
        SearchState.Initial -> if (historyTracks.isNotEmpty() && query.isBlank()) {
            Text(stringResource(R.string.history), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { history.clear() }) { Text(stringResource(R.string.clear_history)) }
            LazyColumn { items(historyTracks, key = { it.id }) { track ->
                Column(Modifier.fillMaxWidth().clickable { selectTrack(track) }.padding(vertical = 8.dp)) {
                    Text(track.title); Text("${track.artist} · ${formatDuration(track.durationMs)}")
                }
            } }
        }
        SearchState.Searching -> CircularProgressIndicator()
        SearchState.Fail -> {
            Text(stringResource(R.string.search_error))
            Button(onClick = { model.retry() }) { Text(stringResource(R.string.retry)) }
        }
        is SearchState.Success -> if (current.tracks.isEmpty()) Text(stringResource(R.string.no_results)) else {
            LazyColumn { items(current.tracks, key = { it.id }) { track ->
                Row(Modifier.fillMaxWidth().clickable { selectTrack(track) }.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TrackArtwork(track.artworkUrl, 48.dp)
                    Column { Text(track.title, style = MaterialTheme.typography.titleMedium); Text("${track.artist} · ${formatDuration(track.durationMs)}") }
                }
            } }
        }
    }
}

@Composable
internal fun SettingsScreen(dark: Boolean, onThemeChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    val shareText = stringResource(R.string.share_text)
    val shareTitle = stringResource(R.string.share_title)
    val email = stringResource(R.string.support_email)
    val subject = stringResource(R.string.email_subject)
    val message = stringResource(R.string.email_body)
    val agreement = stringResource(R.string.agreement_url)
    fun launch(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: android.content.ActivityNotFoundException) {
            android.widget.Toast.makeText(context, R.string.no_intent_handler, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().toggleable(dark, role = Role.Switch, onValueChange = onThemeChange)
                .heightIn(min = 61.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.dark_theme), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = dark, onCheckedChange = null)
        }
        SettingsRow(R.string.share_app, R.drawable.figma_share) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
            launch(Intent.createChooser(send, shareTitle))
        }
        SettingsRow(R.string.contact_developers, R.drawable.figma_support) {
            launch(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))
                .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, message))
        }
        SettingsRow(R.string.user_agreement, R.drawable.figma_chevron) {
            launch(Intent(Intent.ACTION_VIEW, Uri.parse(agreement)))
        }
    }
}

@Composable
private fun SettingsRow(label: Int, icon: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 61.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        FrameIcon(icon)
    }
}
