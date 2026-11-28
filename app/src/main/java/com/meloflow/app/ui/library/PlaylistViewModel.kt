package com.meloflow.app.ui.library

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.Playlist
import com.meloflow.app.domain.repository.LibraryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val library: LibraryRepository
) : ViewModel() {

    private val playlistId: Long = checkNotNull(savedStateHandle[ARG_PLAYLIST_ID])

    /** Null once the playlist was deleted. */
    val playlist: StateFlow<Playlist?> =
        library.playlist(playlistId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val items: StateFlow<List<MediaItem>> =
        library.playlistItems(playlistId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun rename(name: String) {
        viewModelScope.launch { library.renamePlaylist(playlistId, name) }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            library.deletePlaylist(playlistId)
            onDone()
        }
    }

    fun remove(mediaId: String) {
        viewModelScope.launch { library.removeFromPlaylist(playlistId, mediaId) }
    }

    companion object {
        const val ARG_PLAYLIST_ID = "playlistId"
    }
}
