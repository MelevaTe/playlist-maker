package ru.melevate.playlistmaker.ui

import ru.melevate.playlistmaker.R
import ru.melevate.playlistmaker.domain.*

enum class Screen { HOME, SEARCH, LIBRARY, SETTINGS, NEW_PLAYLIST, PLAYLIST, FAVORITES, TRACK }

fun navigateBack(screen: Screen): Screen = when (screen) {
    Screen.HOME -> Screen.HOME
    Screen.SEARCH, Screen.LIBRARY, Screen.SETTINGS -> Screen.HOME
    Screen.NEW_PLAYLIST, Screen.PLAYLIST, Screen.FAVORITES -> Screen.LIBRARY
    Screen.TRACK -> Screen.SEARCH
}
