package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class TracksRepositoryTest {
    @Test fun mapsResultsAndIgnoresInvalidAndDuplicateIds() = runTest {
        val client = object : NetworkClient<SearchResponse> {
            override suspend fun search(query: String): SearchResponse {
                assertEquals("hello world", query)
                return SearchResponse(listOf(
                    TrackDto(1, "Song", "Artist", 90000, "cover"),
                    TrackDto(1, "Duplicate", null, null, null),
                    TrackDto(null, "Invalid", null, null, null)
                ))
            }
        }
        assertEquals(listOf(Track(1, "Song", "Artist", 90000, "cover")), ItunesTracksRepository(client).search("hello world"))
    }
}
