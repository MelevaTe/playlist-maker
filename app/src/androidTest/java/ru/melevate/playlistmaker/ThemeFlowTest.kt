package ru.melevate.playlistmaker

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun themeSettingPersistsThroughActivityRecreation() {
        rule.onNodeWithText("Настройки").performClick()
        setDarkTheme(ToggleableState.Off)
        try {
            setDarkTheme(ToggleableState.On)
            rule.activityRule.scenario.recreate()
            waitForTheme(ToggleableState.On)

            setDarkTheme(ToggleableState.Off)
            rule.activityRule.scenario.recreate()
            waitForTheme(ToggleableState.Off)
        } finally {
            setDarkTheme(ToggleableState.Off)
        }
    }

    private fun setDarkTheme(state: ToggleableState) {
        rule.waitUntil(5_000) { themeState() != null }
        if (themeState() != state) rule.onNodeWithText("Тёмная тема").performClick()
        waitForTheme(state)
    }

    private fun waitForTheme(state: ToggleableState) {
        rule.waitUntil(5_000) { themeState() == state }
    }

    private fun themeState(): ToggleableState? = rule.onAllNodesWithText("Тёмная тема")
        .fetchSemanticsNodes()
        .singleOrNull()
        ?.config
        ?.getOrNull(SemanticsProperties.ToggleableState)
}
