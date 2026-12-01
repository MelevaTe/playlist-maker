package ru.melevate.playlistmaker.data

import ru.melevate.playlistmaker.domain.*

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.map

private val Context.searchStore by preferencesDataStore(name = "search_history")
class SearchHistory(private val context: Context) : SearchHistoryRepository {
    private val key = stringPreferencesKey("tracks")
    private val gson = Gson()
    private val type = object : TypeToken<List<Track>>() {}.type
    private fun decode(raw: String?): List<Track> = try { if (raw == null) emptyList() else gson.fromJson<List<Track>>(raw, type) ?: emptyList() } catch (_: Exception) { emptyList() }
    override val tracks = context.searchStore.data.map { decode(it[key]) }
    override suspend fun add(track: Track) {
        context.searchStore.edit { prefs ->
            prefs[key] = gson.toJson((listOf(track) + decode(prefs[key]).filterNot { it.id == track.id }).take(10))
        }
    }
    override suspend fun clear() { context.searchStore.edit { it.remove(key) } }
}
