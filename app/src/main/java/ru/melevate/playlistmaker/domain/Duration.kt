package ru.melevate.playlistmaker.domain

fun formatDuration(durationMs: Long): String {
    val seconds = durationMs.coerceAtLeast(0) / 1000
    return "%02d:%02d".format(java.util.Locale.ROOT, seconds / 60, seconds % 60)
}
