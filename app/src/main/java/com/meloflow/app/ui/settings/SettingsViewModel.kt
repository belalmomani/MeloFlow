package com.meloflow.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.repository.LibraryRepository
import com.meloflow.app.domain.repository.RecommendationRepository
import com.meloflow.app.domain.repository.SearchHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val library: LibraryRepository,
    private val searchHistory: SearchHistoryRepository,
    private val recommendations: RecommendationRepository
) : ViewModel() {

    fun clearWatchHistory() {
        viewModelScope.launch { library.clearHistory() }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { searchHistory.clear() }
    }

    /** Forgets everything the recommendation engine learned from behavior (likes, skips, watch time). */
    fun resetRecommendations() {
        viewModelScope.launch { recommendations.clearHistory() }
    }
}
