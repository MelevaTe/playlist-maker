package ru.melevate.playlistmaker.ui

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.Flow
import ru.melevate.playlistmaker.R

@Composable
fun <T> libraryData(flow: Flow<LoadState<T>>, fallback: T, model: LibraryViewModel): T {
    val state by flow.collectAsStateWithLifecycle(initialValue = LoadState.Loading)
    if (state is LoadState.Error) ReadError(model::retryReads)
    return (state as? LoadState.Data)?.value ?: fallback
}

@Composable
fun StorageError(onRetry: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss,
        text = { Text(stringResource(R.string.storage_error)) },
        confirmButton = { TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable
fun LibraryOperationEffect(model: LibraryViewModel, onResult: (LibraryOperation) -> Unit = {}) {
    val operation by model.operation.collectAsStateWithLifecycle()
    val callback by rememberUpdatedState(onResult)
    LaunchedEffect(operation) {
        when (val result = operation) {
            LibraryOperation.Idle, LibraryOperation.Working, LibraryOperation.Error -> Unit
            else -> { model.consumeOperation(); callback(result) }
        }
    }
    if (operation is LibraryOperation.Error) StorageError(model::retryOperation, model::consumeOperation)
    DisposableEffect(model) { onDispose { model.cancelOperation() } }
}

@Composable
fun ReadError(onRetry: () -> Unit) {
    Text(stringResource(R.string.storage_error))
    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
}
