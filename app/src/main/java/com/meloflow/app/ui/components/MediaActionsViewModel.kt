package com.meloflow.app.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.model.InteractionType
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.Playlist
import com.meloflow.app.domain.repository.LibraryRepository
import com.meloflow.app.domain.repository.RecommendationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Shared by every media card: favorites, playlists and recommendation feedback. */
@HiltViewModel
class MediaActionsViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val recommendations: RecommendationRepository
) : ViewModel() {

    val favoriteIds: StateFlow<Set<String>> =
        library.favoriteIds().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val playlists: StateFlow<List<Playlist>> =
        library.playlists().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            // Favoriting is also a positive signal for recommendations.
            if (library.toggleFavorite(item)) recommendations.record(item, InteractionType.LIKE)
        }
    }

    fun addToPlaylist(playlistId: Long, item: MediaItem, onResult: (added: Boolean) -> Unit = {}) {
        viewModelScope.launch { onResult(library.addToPlaylist(playlistId, item)) }
    }

    fun createPlaylistAndAdd(name: String, item: MediaItem) {
        viewModelScope.launch {
            val id = library.createPlaylist(name)
            library.addToPlaylist(id, item)
        }
    }

    fun moreLikeThis(item: MediaItem) {
        viewModelScope.launch { recommendations.record(item, InteractionType.MORE_LIKE_THIS) }
    }

    fun notInterested(item: MediaItem) {
        viewModelScope.launch { recommendations.record(item, InteractionType.NOT_INTERESTED) }
    }
}
