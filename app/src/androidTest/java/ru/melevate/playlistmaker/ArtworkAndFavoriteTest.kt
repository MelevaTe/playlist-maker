package ru.melevate.playlistmaker

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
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
        dao.setFavorite(entity, false)
        rule.setContent { MaterialTheme { Column { TrackScreen(Track(entity.id, entity.title, entity.artist, entity.durationMs, "")) } } }
        waitForEnabledFavorite("В избранное")
        rule.onNodeWithContentDescription("В избранное").performClick()
        waitForEnabledFavorite("Убрать из избранного")
        rule.onNodeWithContentDescription("Убрать из избранного").performClick()
        waitForEnabledFavorite("В избранное")
    }
    @Test fun emptyFavoritesShowsPlaceholder() = runBlocking {
        val db = LibraryDatabase.get(ApplicationProvider.getApplicationContext())
        db.clearAllTables()
        rule.setContent { MaterialTheme { Column { FavoritesScreen(onTrack = {}) } } }
        rule.waitUntil(5000) { rule.onAllNodesWithText("Здесь появятся избранные треки").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Здесь появятся избранные треки").assertExists()
        Unit
    }

    @Test fun longPressRemovesFavoritesAndPreservesPlaylistMembership() = runBlocking {
        val db = LibraryDatabase.get(ApplicationProvider.getApplicationContext())
        db.clearAllTables()
        val dao = db.libraryDao()
        val lone = TrackEntity(20, "Favorite only", "Artist", 1000, "")
        val shared = TrackEntity(21, "Also in playlist", "Artist", 2000, "")
        val playlist = dao.createPlaylist(ru.melevate.playlistmaker.data.PlaylistEntity(name = "Keep", description = ""))
        dao.addTrack(playlist, shared)
        dao.setFavorite(lone, true)
        dao.setFavorite(shared, true)
        rule.setContent { MaterialTheme { Column { FavoritesScreen(onTrack = {}) } } }
        rule.waitUntil(5000) { rule.onAllNodesWithText(lone.title).fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText(lone.title).performTouchInput { longClick() }
        rule.waitUntil(5000) { rule.onAllNodesWithText(lone.title).fetchSemanticsNodes().isEmpty() }
        org.junit.Assert.assertNull(dao.track(lone.id))

        rule.onNodeWithText(shared.title).performTouchInput { longClick() }
        rule.waitUntil(5000) { rule.onAllNodesWithText("Здесь появятся избранные треки").fetchSemanticsNodes().isNotEmpty() }
        org.junit.Assert.assertFalse(dao.track(shared.id)!!.isFavorite)
        org.junit.Assert.assertEquals(listOf(shared.id), dao.playlistTracks(playlist).first().map { it.id })
        Unit
    }

    private fun waitForEnabledFavorite(label: String) {
        rule.waitUntil(5_000) {
            rule.onAllNodesWithContentDescription(label).fetchSemanticsNodes().any {
                it.config.getOrNull(SemanticsProperties.Disabled) == null
            }
        }
    }
}
