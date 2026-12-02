package ru.melevate.playlistmaker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import ru.melevate.playlistmaker.R

@Composable
fun TrackArtwork(url: String, size: Dp, cornerRadius: Dp = 4.dp) {
    Artwork(url, size, cornerRadius, stringResource(R.string.cover_description)) {
        Text(stringResource(R.string.cover_placeholder))
    }
}

@Composable
internal fun PlaylistArtwork(uri: String?, size: Dp, fallbackTrackUrl: String? = null) {
    Artwork(uri ?: fallbackTrackUrl, size, 8.dp, stringResource(R.string.playlist_cover)) {
        FrameIcon(
            R.drawable.figma_library,
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size((size / 3).coerceIn(24.dp, 72.dp)),
        )
    }
}

@Composable
private fun Artwork(
    uri: String?,
    size: Dp,
    cornerRadius: Dp,
    description: String,
    placeholder: @Composable () -> Unit,
) {
    SubcomposeAsyncImage(
        model = uri?.takeUnless { it.isBlank() },
        contentDescription = description,
        modifier = Modifier.size(size).clip(RoundedCornerShape(cornerRadius)),
        contentScale = ContentScale.Crop,
        // Coil may report an empty request before a load is started.
        content = {
            if (painter.state is coil.compose.AsyncImagePainter.State.Success) {
                SubcomposeAsyncImageContent()
            } else Box(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) { placeholder() }
        }
    )
}
