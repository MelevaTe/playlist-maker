package ru.melevate.playlistmaker

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.melevate.playlistmaker.data.LibraryDatabase
import ru.melevate.playlistmaker.data.TrackEntity
import ru.melevate.playlistmaker.domain.Track
import ru.melevate.playlistmaker.ui.*

@RunWith(AndroidJUnit4::class)
class ArtworkAndFavoriteTest {
    @get:Rule val rule = createComposeRule()
    @Test fun missingArtworkHasPlaceholder() {
        rule.setContent { MaterialTheme { TrackArtwork("", 48.dp) } }
        rule.onNodeWithText("♪").assertExists()
    }
    @Test fun favoriteIconReflectsStoredState() = runBlocking {
        val dao = LibraryDatabase.get(ApplicationProvider.getApplicationContext()).libraryDao()
        val entity = TrackEntity(999991, "Song", "Artist", 1000, "")
        if (dao.track(entity.id)?.isFavorite == true) dao.toggleFavorite(entity)
        rule.setContent { MaterialTheme { Column { TrackScreen(Track(entity.id, entity.title, entity.artist, entity.durationMs, "")) } } }
        rule.onNodeWithContentDescription("В избранное").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithContentDescription("Убрать из избранного").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithContentDescription("Убрать из избранного").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithContentDescription("В избранное").fetchSemanticsNodes().isNotEmpty() }
    }
    @Test fun emptyFavoritesShowsPlaceholder() = runBlocking {
        val db = LibraryDatabase.get(ApplicationProvider.getApplicationContext())
        db.clearAllTables()
        rule.setContent { MaterialTheme { Column { FavoritesScreen(onTrack = {}) } } }
        rule.waitUntil(5000) { rule.onAllNodesWithText("Здесь появятся избранные треки").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Здесь появятся избранные треки").assertExists()
        Unit
    }
}
