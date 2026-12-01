package ru.melevate.playlistmaker.ui

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore by preferencesDataStore(name = "appearance")
private val darkThemeKey = booleanPreferencesKey("dark_theme")

internal class ThemeSettings(private val context: Context) {
    val darkTheme = context.settingsStore.data
        .map { it[darkThemeKey] }
        .catch { failure ->
            if (failure is IOException) emit(null) else throw failure
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsStore.edit { it[darkThemeKey] = enabled }
    }
}
