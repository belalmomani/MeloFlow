package com.meloflow.app.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.model.HistoryEntry
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.Playlist
import com.meloflow.app.domain.repository.LibraryRepository
import com.meloflow.app.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val preferences: PreferencesRepository
) : ViewModel() {

    private fun <T> Flow<T>.asState(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initial)

    val favorites: StateFlow<List<MediaItem>> = library.favorites().asState(emptyList())
    val history: StateFlow<List<HistoryEntry>> = library.history().asState(emptyList())
    val continueWatching: StateFlow<List<HistoryEntry>> =
        library.history().map { list -> list.filter { it.isResumable } }.asState(emptyList())
    val playlists: StateFlow<List<Playlist>> = library.playlists().asState(emptyList())
    val favoriteArtists: StateFlow<List<String>> =
        preferences.preferences.map { it.favoriteArtists.sorted() }.asState(emptyList())

    fun createPlaylist(name: String) {
        viewModelScope.launch { library.createPlaylist(name) }
    }

    fun clearHistory() {
        viewModelScope.launch { library.clearHistory() }
    }

    fun removeFavoriteArtist(name: String) {
        viewModelScope.launch {
            val current = preferences.preferences.first()
            preferences.save(current.copy(favoriteArtists = current.favoriteArtists - name))
        }
    }
}
