package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchHistoryTest {
    @Test fun historyDeduplicatesAndCanBeCleared() = runTest {
        val store = SearchHistory(ApplicationProvider.getApplicationContext<Context>())
        store.clear()
        val one = Track(1, "One", "Artist", 1000, "")
        val two = Track(2, "Two", "Artist", 2000, "")
        store.add(one); store.add(two); store.add(one)
        assertEquals(listOf(one, two), store.tracks.first())
        store.clear()
        assertEquals(emptyList<Track>(), store.tracks.first())
    }

    @Test fun historyKeepsOnlyTenMostRecentTracks() = runTest {
        val store = SearchHistory(ApplicationProvider.getApplicationContext<Context>())
        store.clear()
        try {
            for (id in 1L..12L) store.add(Track(id, "Track $id", "Artist", 0, ""))
            assertEquals((12L downTo 3L).toList(), store.tracks.first().map { it.id })
        } finally {
            store.clear()
        }
    }
}
