package ru.melevate.playlistmaker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF1A1B22)
private val SpotifyGreen = Color(0xFF1ED760)
internal val HomeGreen = SpotifyGreen

private val LightColors = lightColorScheme(
    primary = Color(0xFF006D35),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD4F7DF),
    onPrimaryContainer = Color(0xFF103C23),
    secondary = Color(0xFF4F6054),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6E8EB),
    onSecondaryContainer = Ink,
    inversePrimary = SpotifyGreen,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    surfaceTint = Color(0xFF006D35),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF5F6F5),
    surfaceContainerHigh = Color(0xFFEFF1EF),
    surfaceContainerHighest = Color(0xFFE6E8EB),
    inverseSurface = Ink,
    inverseOnSurface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE6E8EB),
    onSurfaceVariant = Color(0xFF585B64),
    outline = Color(0xFF777A84),
    outlineVariant = Color(0xFFCBCDD2),
)

private val DarkColors = darkColorScheme(
    primary = SpotifyGreen,
    onPrimary = Ink,
    primaryContainer = Color(0xFF164C2C),
    onPrimaryContainer = Color(0xFFB5F8CA),
    secondary = Color(0xFFB5C8BA),
    onSecondary = Ink,
    secondaryContainer = Color(0xFF393B43),
    onSecondaryContainer = Color.White,
    inversePrimary = Color(0xFF006D35),
    background = Ink,
    onBackground = Color.White,
    surface = Ink,
    surfaceTint = SpotifyGreen,
    surfaceContainerLowest = Color(0xFF14151A),
    surfaceContainerLow = Color(0xFF202127),
    surfaceContainer = Color(0xFF26272E),
    surfaceContainerHigh = Color(0xFF303139),
    surfaceContainerHighest = Color(0xFF393B43),
    inverseSurface = Color(0xFFE6E8EB),
    inverseOnSurface = Ink,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF33353D),
    onSurfaceVariant = Color(0xFFD4D5DA),
    outline = Color(0xFFA8ABB4),
    outlineVariant = Color(0xFF565862),
)

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
)

private val PlaylistTypography = Typography(
    headlineSmall = type(24, 28, FontWeight.Bold),
    titleLarge = type(22, 26, FontWeight.Medium),
    titleMedium = type(19, 24, FontWeight.Medium),
    bodyLarge = type(16, 20),
    bodyMedium = type(14, 19),
    bodySmall = type(12, 16),
    labelLarge = type(16, 20, FontWeight.Medium),
)

@Composable
internal fun PlaylistTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = PlaylistTypography,
        content = content,
    )
}
