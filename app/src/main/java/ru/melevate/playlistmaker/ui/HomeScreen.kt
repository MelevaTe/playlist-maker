package ru.melevate.playlistmaker.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.melevate.playlistmaker.R

@Composable
internal fun HomeScreen(
    dark: Boolean,
    onSearch: () -> Unit,
    onLibrary: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = if (dark) MaterialTheme.colorScheme.surface else HomeGreen,
        contentColor = if (dark) MaterialTheme.colorScheme.onSurface else Color(0xFF1A1B22),
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            Box(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            }
            Surface(
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            ) {
                Column(
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    MenuRow(R.string.search, R.drawable.figma_search, onSearch)
                    MenuRow(R.string.playlists, R.drawable.figma_library, onLibrary)
                    MenuRow(R.string.favorites, R.drawable.figma_heart, onFavorites)
                    MenuRow(R.string.settings, R.drawable.figma_settings, onSettings)
                }
            }
        }
    }
}

@Composable
private fun MenuRow(label: Int, @DrawableRes icon: Int, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 66.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FrameIcon(icon)
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        FrameIcon(R.drawable.figma_chevron, tint = MaterialTheme.colorScheme.outline)
    }
}
