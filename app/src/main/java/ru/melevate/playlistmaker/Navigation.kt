package ru.melevate.playlistmaker

enum class Screen { HOME, SEARCH, LIBRARY, SETTINGS, NEW_PLAYLIST, PLAYLIST, TRACK }

fun navigateBack(screen: Screen): Screen = when (screen) {
    Screen.HOME -> Screen.HOME
    Screen.SEARCH, Screen.LIBRARY, Screen.SETTINGS -> Screen.HOME
    Screen.NEW_PLAYLIST, Screen.PLAYLIST -> Screen.LIBRARY
    Screen.TRACK -> Screen.SEARCH
}
