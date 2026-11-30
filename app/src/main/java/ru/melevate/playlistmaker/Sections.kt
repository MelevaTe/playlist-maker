package ru.melevate.playlistmaker

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job

@Composable
fun SearchScreen() {
    var query by rememberSaveable { mutableStateOf("") }
    var lastQuery by rememberSaveable { mutableStateOf("") }
    var tracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var searchJob by remember { mutableStateOf<Job?>(null) }
    val repository = remember { ItunesTracksRepository() }
    fun search(term: String) {
        if (term.isBlank() || loading) return
        lastQuery = term
        searchJob = scope.launch {
            loading = true
            error = false
            searched = true
            try { tracks = repository.search(term) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { error = true; tracks = emptyList() }
            finally { loading = false }
        }
    }
    OutlinedTextField(
        value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
        singleLine = true, label = { Text(stringResource(R.string.search)) },
        trailingIcon = {
            if (query.isNotEmpty()) TextButton(onClick = { searchJob?.cancel(); query = ""; tracks = emptyList(); searched = false; error = false }) {
                Text(stringResource(R.string.clear))
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { search(query) })
    )
    Button(onClick = { search(query) }, enabled = !loading && query.isNotBlank()) { Text(stringResource(R.string.search)) }
    when {
        loading -> CircularProgressIndicator()
        error -> {
            Text(stringResource(R.string.search_error))
            Button(onClick = { search(lastQuery) }) { Text(stringResource(R.string.retry)) }
        }
        searched && tracks.isEmpty() -> Text(stringResource(R.string.no_results))
        else -> LazyColumn { items(tracks, key = { it.id }) { track ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium)
                Text("${track.artist} · ${formatDuration(track.durationMs)}")
            }
        } }
    }
}

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val shareText = stringResource(R.string.share_text)
    val shareTitle = stringResource(R.string.share_title)
    val email = stringResource(R.string.support_email)
    val subject = stringResource(R.string.email_subject)
    val message = stringResource(R.string.email_body)
    val agreement = stringResource(R.string.agreement_url)
    fun launch(intent: Intent) {
        if (intent.resolveActivity(context.packageManager) != null) context.startActivity(intent)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shareText)
            launch(Intent.createChooser(send, shareTitle))
        }) { Text(stringResource(R.string.share_app)) }
        TextButton(onClick = {
            launch(Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", email, null))
                .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, message))
        }) { Text(stringResource(R.string.contact_developers)) }
        TextButton(onClick = { launch(Intent(Intent.ACTION_VIEW, Uri.parse(agreement))) }) {
            Text(stringResource(R.string.user_agreement))
        }
    }
}
