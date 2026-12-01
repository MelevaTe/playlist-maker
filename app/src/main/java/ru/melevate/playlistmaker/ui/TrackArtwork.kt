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
    @Composable fun Placeholder() {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.cover_placeholder))
        }
    }
    SubcomposeAsyncImage(
        model = url.takeIf { it.isNotBlank() },
        contentDescription = stringResource(R.string.cover_description),
        modifier = Modifier.size(size).clip(RoundedCornerShape(cornerRadius)),
        contentScale = ContentScale.Crop,
        // Coil may report an empty request before a load is started.
        content = {
            if (painter.state is coil.compose.AsyncImagePainter.State.Success) {
                SubcomposeAsyncImageContent()
            } else Placeholder()
        }
    )
}
