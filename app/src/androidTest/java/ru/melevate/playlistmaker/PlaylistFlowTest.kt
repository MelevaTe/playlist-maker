package ru.melevate.playlistmaker

import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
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
}
