package ru.melevate.playlistmaker.domain

import kotlinx.coroutines.flow.Flow

interface SearchHistoryRepository {
    val tracks: Flow<List<Track>>
    suspend fun add(track: Track)
    suspend fun clear()
}
