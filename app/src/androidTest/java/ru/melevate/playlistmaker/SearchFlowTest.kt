package ru.melevate.playlistmaker

import androidx.compose.runtime.*
import androidx.compose.material3.Text
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ru.melevate.playlistmaker.domain.*
import ru.melevate.playlistmaker.ui.*

@RunWith(AndroidJUnit4::class)
class SearchFlowTest {
    @get:Rule val rule = createComposeRule()
    @Test fun searchOpensSelectedTrackWithFixedResults() {
        val track = Track(123, "Test song", "Test artist", 90000, "")
        val model = SearchViewModel(object : TracksRepository {
            override suspend fun search(query: String): List<Track> = listOf(track)
        })
        rule.setContent {
            var selected by remember { mutableStateOf<Track?>(null) }
            if (selected == null) SearchScreen(onTrack = { selected = it }, modelOverride = model)
            else Text("Selected: ${selected!!.title}")
        }
        rule.onNode(hasSetTextAction()).performTextInput("test")
        rule.onNodeWithContentDescription("Поиск").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("Test song").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("♪").assertExists()
        rule.onNode(hasSetTextAction()).performTextInput(" changed")
        rule.onNodeWithText("Test song").assertDoesNotExist()
        rule.onNodeWithContentDescription("Поиск").performClick()
        rule.waitUntil(5000) { rule.onAllNodesWithText("Test song").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Test song").performClick()
        rule.onNodeWithText("Selected: Test song").assertExists()
    }

    @Test fun serverErrorRetriesSameQueryAndShowsEmptyPlaceholder() {
        var requests = 0
        val model = SearchViewModel(object : TracksRepository {
            override suspend fun search(query: String): List<Track> {
                check(query == "no matching song")
                if (++requests == 1) throw TrackSearchException(SearchError.SERVER, IllegalStateException())
                return emptyList()
            }
        })
        rule.setContent { SearchScreen(onTrack = {}, modelOverride = model) }
        rule.onNode(hasSetTextAction()).performTextInput("no matching song")
        rule.onNodeWithContentDescription("Поиск").performClick()
        rule.onNodeWithText("Сервис поиска временно недоступен.").assertIsDisplayed()
        rule.onNodeWithText("Обновить").performClick()
        rule.onNodeWithText("Ничего не найдено").assertIsDisplayed()
        rule.onNodeWithContentDescription("Очистить").performClick()
        rule.onNodeWithText("Ничего не найдено").assertDoesNotExist()
        rule.onNodeWithContentDescription("Очистить").assertDoesNotExist()
    }
}
