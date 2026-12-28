package com.meloflow.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.repository.LibraryRepository
import com.meloflow.app.domain.repository.MediaSourceRepository
import com.meloflow.app.domain.repository.SearchHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface SearchResultsState {
    data object Idle : SearchResultsState
    data object Loading : SearchResultsState
    /** [fromSavedItemsOnly] is true when the provider was unreachable and only saved items were searched. */
    data class Results(
        val items: List<MediaItem>,
        val fromSavedItemsOnly: Boolean,
        /** Why the provider failed (only when [fromSavedItemsOnly]). */
        val errorDetail: String? = null
    ) : SearchResultsState
}

data class SearchUiState(
    val query: String = "",
    val showSuggestions: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val recent: List<String> = emptyList(),
    val results: SearchResultsState = SearchResultsState.Idle
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val source: MediaSourceRepository,
    private val history: SearchHistoryRepository,
    private val library: LibraryRepository
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            history.recent(RECENT_LIMIT).collect { recent -> _state.update { it.copy(recent = recent) } }
        }
    }

    fun onQueryChange(text: String) {
        suggestionJob?.cancel()
        if (text.isBlank()) {
            searchJob?.cancel()
            _state.update {
                it.copy(query = text, showSuggestions = false, suggestions = emptyList(), results = SearchResultsState.Idle)
            }
            return
        }
        _state.update { it.copy(query = text, showSuggestions = true) }
        suggestionJob = viewModelScope.launch {
            delay(SUGGESTION_DEBOUNCE_MS)
            val suggestions = buildSuggestions(text.trim())
            _state.update { if (it.query == text) it.copy(suggestions = suggestions) else it }
        }
    }

    fun submit(text: String = _state.value.query) {
        val q = text.trim()
        if (q.isEmpty()) return
        suggestionJob?.cancel()
        searchJob?.cancel()
        _state.update {
            it.copy(query = q, showSuggestions = false, suggestions = emptyList(), results = SearchResultsState.Loading)
        }
        searchJob = viewModelScope.launch {
            history.add(q)
            val results = source.search(q).fold(
                onSuccess = { SearchResultsState.Results(it, fromSavedItemsOnly = false) },
                onFailure = { e ->
                    SearchResultsState.Results(library.searchLocal(q), fromSavedItemsOnly = true, errorDetail = e.message?.take(160))
                }
            )
            _state.update { it.copy(results = results) }
        }
    }

    fun onSuggestionClick(term: String) = submit(term)

    fun removeRecent(term: String) {
        viewModelScope.launch { history.remove(term) }
    }

    fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }

    private suspend fun buildSuggestions(q: String): List<String> {
        val fromHistory = _state.value.recent.filter { it.contains(q, ignoreCase = true) }
        val fromArtists = source.searchArtists(q).getOrDefault(emptyList()).map { it.name }
        return (fromHistory + fromArtists)
            .filter { !it.equals(q, ignoreCase = true) }
            .distinctBy { it.lowercase() }
            .take(MAX_SUGGESTIONS)
    }

    private companion object {
        const val RECENT_LIMIT = 10
        const val MAX_SUGGESTIONS = 6
        const val SUGGESTION_DEBOUNCE_MS = 250L
    }
}
