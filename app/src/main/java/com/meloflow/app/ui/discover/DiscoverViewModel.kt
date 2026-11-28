package com.meloflow.app.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.model.Genre
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.MusicCatalog
import com.meloflow.app.domain.repository.MediaSourceRepository
import com.meloflow.app.domain.repository.PreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface DiscoverResults {
    data object Idle : DiscoverResults
    data object Loading : DiscoverResults
    data object Error : DiscoverResults
    data class Items(val items: List<MediaItem>) : DiscoverResults
}

data class DiscoverUiState(
    val genres: List<Genre> = emptyList(),
    val selectedId: String? = null,
    val results: DiscoverResults = DiscoverResults.Idle
)

/** Browse by genre; the genre list follows the user's music-language preference. */
@HiltViewModel
class DiscoverViewModel @Inject constructor(
    private val source: MediaSourceRepository,
    preferences: PreferencesRepository
) : ViewModel() {

    private val _state = MutableStateFlow(DiscoverUiState())
    val state: StateFlow<DiscoverUiState> = _state.asStateFlow()
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.preferences.collect { prefs ->
                _state.update { it.copy(genres = MusicCatalog.genresFor(prefs.musicLanguage)) }
            }
        }
    }

    fun select(genre: Genre) = load(genre)

    fun retry() {
        _state.value.let { s -> s.genres.firstOrNull { it.id == s.selectedId } }?.let(::load)
    }

    private fun load(genre: Genre) {
        loadJob?.cancel()
        _state.update { it.copy(selectedId = genre.id, results = DiscoverResults.Loading) }
        loadJob = viewModelScope.launch {
            val results = source.search(genre.labelEn).fold(
                onSuccess = { items -> DiscoverResults.Items(items.filter { genre.id in it.genreIds }) },
                onFailure = { DiscoverResults.Error }
            )
            _state.update { if (it.selectedId == genre.id) it.copy(results = results) else it }
        }
    }
}
