package ru.melevate.playlistmaker

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import ru.melevate.playlistmaker.data.*
import ru.melevate.playlistmaker.ui.*

class AppViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when (modelClass) {
        SearchViewModel::class.java -> SearchViewModel(ItunesTracksRepository())
        LibraryViewModel::class.java -> LibraryViewModel(application, RoomLibraryRepository(LibraryDatabase.get(application).libraryDao(), application.contentResolver))
        SearchHistoryViewModel::class.java -> SearchHistoryViewModel(application, SearchHistory(application))
        else -> throw IllegalArgumentException("Unknown ViewModel: $modelClass")
    } as T
}
