package ru.melevate.playlistmaker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SearchFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    @Test fun searchOpensActualTrackAndShowsDetails() {
        rule.onNodeWithText("Поиск").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("beatles")
        rule.onAllNodesWithText("Поиск").onLast().performClick()
        rule.waitUntil(30000) { rule.onAllNodes((hasText("Hey Jude", substring = true, ignoreCase = true) and !hasSetTextAction())).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasText("Hey Jude", substring = true, ignoreCase = true) and !hasSetTextAction()).onFirst().performClick()
        rule.onNodeWithText("Добавить в плейлист").assertExists()
        rule.onNodeWithText("В избранное").assertExists()
    }
}
