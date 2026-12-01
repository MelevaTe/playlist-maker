package ru.melevate.playlistmaker.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.Track
import ru.melevate.playlistmaker.domain.PlaylistWithCount

@Composable
internal fun FrameIcon(
    @DrawableRes id: Int,
    description: String? = null,
    tint: Color = LocalContentColor.current,
    modifier: Modifier = Modifier.size(24.dp),
) {
    Icon(painterResource(id), contentDescription = description, modifier = modifier, tint = tint)
}

@Composable
internal fun ScreenHeader(title: String?, onBack: () -> Unit, action: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
            FrameIcon(R.drawable.figma_back, stringResource(R.string.back))
        }
        Box(Modifier.weight(1f).padding(start = 12.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleLarge)
        }
        action()
    }
}

@Composable
internal fun TrackRow(track: Track, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val interaction = if (onLongClick == null) Modifier.clickable(onClick = onClick)
    else Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    Row(
        Modifier.fillMaxWidth().then(interaction).heightIn(min = 61.dp)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtwork(track.artworkUrl, 45.dp)
        Column(Modifier.weight(1f)) {
            Text(track.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                "${track.artist} · ${formatDuration(track.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FrameIcon(R.drawable.figma_chevron, tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
internal fun PlaylistButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp),
        enabled = enabled,
    ) { Text(text) }
}

@Composable
internal fun PlaylistRow(item: PlaylistWithCount, onClick: () -> Unit, onLongClick: (() -> Unit)? = null) {
    val interaction = if (onLongClick == null) Modifier.clickable(onClick = onClick)
    else Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick)
    Row(
        Modifier.fillMaxWidth().then(interaction).heightIn(min = 61.dp)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(45.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            FrameIcon(R.drawable.figma_library, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(Modifier.weight(1f)) {
            Text(item.playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                pluralStringResource(R.plurals.track_count, item.trackCount, item.trackCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FrameIcon(R.drawable.figma_chevron, tint = MaterialTheme.colorScheme.outline)
    }
}
