package ru.melevate.playlistmaker

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTest {
    @Test fun backFromMainSectionsReturnsHome() {
        listOf(Screen.SEARCH, Screen.LIBRARY, Screen.SETTINGS).forEach {
            assertEquals(Screen.HOME, navigateBack(it))
        }
    }

    @Test fun backFromPlaylistFormReturnsToLibrary() {
        assertEquals(Screen.LIBRARY, navigateBack(Screen.NEW_PLAYLIST))
    }

    @Test fun backOnHomeKeepsHome() {
        assertEquals(Screen.HOME, navigateBack(Screen.HOME))
    }
}
