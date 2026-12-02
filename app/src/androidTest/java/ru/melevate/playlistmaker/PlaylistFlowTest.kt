package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.espresso.Espresso.pressBack
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaylistFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Before fun seed() = runBlocking {
        val db = LibraryDatabase.get(rule.activity)
        db.clearAllTables()
        val dao = db.libraryDao()
        val a = dao.createPlaylist(PlaylistEntity(name = "First playlist", description = ""))
        val b = dao.createPlaylist(PlaylistEntity(name = "Second playlist", description = ""))
        val track = TrackEntity(123, "Test song", "Test artist", 90000, "")
        dao.addTrack(a, track)
        dao.addTrack(b, track)
    }
    @Test fun mergeRemoveTrackAndDeletePlaylistWithConfirmation() {
        rule.onNodeWithText("Плейлисты").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("First playlist").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("First playlist").performTouchInput { longClick() }
        rule.onAllNodesWithText("Second playlist").onLast().performClick()
        rule.onAllNodesWithText("Объединить", useUnmergedTree = true).onLast().performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("First playlist").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Second playlist").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("Test song").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Test song").performTouchInput { longClick() }
        rule.onAllNodesWithText("Удалить", useUnmergedTree = true).onLast().performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("Test song").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithContentDescription("Действия с плейлистом").performClick()
        rule.onNodeWithText("Удалить плейлист").performClick()
        rule.onAllNodesWithText("Удалить", useUnmergedTree = true).onLast().performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("Second playlist").fetchSemanticsNodes().isEmpty() }
    }
    @Test fun longPressOffersDeletionAndCancelPreservesPlaylist() {
        rule.onNodeWithText("Плейлисты").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("First playlist").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("First playlist").performTouchInput { longClick() }
        rule.onNodeWithText("Удалить плейлист").performClick()
        rule.onNodeWithText("Отмена").performClick()
        rule.onNodeWithText("First playlist").assertExists()
        rule.onNodeWithText("First playlist").performTouchInput { longClick() }
        rule.onNodeWithText("Удалить плейлист").performClick()
        rule.onNodeWithText("Удалить").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("First playlist").fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Second playlist").assertExists()
    }

    @Test fun createAddTrackOpenDetailsAndRemoveWithoutLeavingPlaylist() = runBlocking {
        val dao = LibraryDatabase.get(rule.activity).libraryDao()
        val track = TrackEntity(345, "Favorite song", "Artist", 61000, "")
        dao.setFavorite(track, true)
        rule.onNodeWithText("Плейлисты").performClick()
        rule.onNodeWithContentDescription("Новый плейлист").performClick()
        rule.onNodeWithContentDescription("Выбрать обложку плейлиста").assertExists()
        rule.onAllNodes(hasSetTextAction())[0].performTextInput("Audit mix")
        rule.onAllNodes(hasSetTextAction())[1].performTextInput("Audit description")
        rule.onNodeWithText("Создать").performClick()
        awaitText("Audit mix")
        rule.onNodeWithContentDescription("Назад").performClick()

        rule.onNodeWithText("Избранное").performClick()
        awaitText(track.title)
        rule.onNodeWithText(track.title).performClick()
        rule.onNodeWithContentDescription("Добавить в плейлист").performClick()
        awaitText("Audit mix")
        rule.onNodeWithText("Audit mix").performClick()
        awaitText(track.title)
        rule.onNodeWithContentDescription("Назад").performClick()
        rule.onNodeWithContentDescription("Назад").performClick()

        rule.onNodeWithText("Плейлисты").performClick()
        awaitText("Audit mix")
        rule.onNodeWithText("Audit mix").performClick()
        awaitText("Audit description")
        awaitText(track.title)
        val playlistId = dao.playlists().first().single { it.playlist.name == "Audit mix" }.playlist.id
        assertEquals(listOf(track.id), dao.playlistTracks(playlistId).first().map { it.id })
        pressBack()
        awaitText("Плейлисты")
        rule.onNodeWithText("Audit mix").performClick()
        awaitText(track.title)
        rule.onNodeWithText(track.title).performTouchInput { longClick() }
        rule.onAllNodesWithText("Удалить", useUnmergedTree = true).onLast().performClick()
        rule.waitUntil(5_000) { rule.onAllNodesWithText(track.title).fetchSemanticsNodes().isEmpty() }
        rule.onNodeWithText("Audit description").assertIsDisplayed()
        assertTrue(dao.playlistTracks(playlistId).first().isEmpty())
        assertTrue(dao.track(track.id)!!.isFavorite)
        rule.onNodeWithContentDescription("Назад").performClick()
        rule.onNodeWithText("Плейлисты").assertIsDisplayed()
        Unit
    }

    private fun awaitText(text: String) {
        rule.waitUntil(5_000) { rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
