package com.meloflow.app.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meloflow.app.domain.model.Download
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.downloads.DownloadManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val manager: DownloadManager
) : ViewModel() {

    val downloads: StateFlow<List<Download>> =
        manager.downloads.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val byId: StateFlow<Map<String, Download>> =
        manager.downloads.map { list -> list.associateBy { it.mediaId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    suspend fun options(item: MediaItem): Result<List<DownloadOption>> = manager.optionsFor(item)

    fun start(item: MediaItem, option: DownloadOption) { viewModelScope.launch { manager.start(item, option) } }
    fun pause(mediaId: String) { viewModelScope.launch { manager.pause(mediaId) } }
    fun resume(mediaId: String) { viewModelScope.launch { manager.resume(mediaId) } }
    fun cancel(mediaId: String) { viewModelScope.launch { manager.cancel(mediaId) } }
    fun delete(mediaId: String) { viewModelScope.launch { manager.delete(mediaId) } }
}
