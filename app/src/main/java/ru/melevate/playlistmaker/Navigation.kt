package ru.melevate.playlistmaker

enum class Screen { HOME, SEARCH, LIBRARY, SETTINGS }

fun navigateBack(screen: Screen): Screen = when (screen) {
    Screen.HOME -> Screen.HOME
    Screen.SEARCH, Screen.LIBRARY, Screen.SETTINGS -> Screen.HOME
}
