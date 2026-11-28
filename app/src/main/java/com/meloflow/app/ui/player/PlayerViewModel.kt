package com.meloflow.app.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.Player
import com.meloflow.app.domain.model.InteractionType
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.repository.MediaSourceRepository
import com.meloflow.app.domain.repository.RecommendationRepository
import com.meloflow.app.player.PlaybackUiState
import com.meloflow.app.player.PlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Thin UI facade. Playback lives in the singleton [PlayerManager], so nothing is released in onCleared. */
@HiltViewModel
class PlayerViewModel @Inject constructor(
    private val manager: PlayerManager,
    private val recommendations: RecommendationRepository,
    private val mediaSource: MediaSourceRepository
) : ViewModel() {

    val state: StateFlow<PlaybackUiState> = manager.state
    val player: Player? get() = manager.player

    /** For items that come straight from a provider (they carry a playback source). */
    fun play(item: MediaItem, queue: List<MediaItem> = listOf(item), startPositionMs: Long = 0L) =
        manager.play(item, queue, startPositionMs = startPositionMs)

    /**
     * For library snapshots (favorites, history, playlists): re-resolve playable items from the provider first.
     * Items the provider can no longer resolve stay as snapshots and show the "no playback source" state.
     */
    fun playResolving(item: MediaItem, queue: List<MediaItem>, startPositionMs: Long = 0L) {
        viewModelScope.launch {
            val resolved = mediaSource.getByIds(queue.map { it.id }).getOrNull().orEmpty().associateBy { it.id }
            manager.play(
                item = resolved[item.id] ?: item,
                queue = queue.map { resolved[it.id] ?: it },
                startPositionMs = startPositionMs
            )
        }
    }

    fun togglePlayPause() = manager.togglePlayPause()
    fun pause() = manager.pause()
    fun next() = manager.next()
    fun previous() = manager.previous()
    fun seekTo(positionMs: Long) = manager.seekTo(positionMs)
    fun seekBy(deltaMs: Long) = manager.seekBy(deltaMs)
    fun setVolume(volume: Float) = manager.setVolume(volume)
    fun retry() = manager.retry()
    fun close() = manager.close()

    fun moreLikeThis() = recordCurrent(InteractionType.MORE_LIKE_THIS)
    fun notInterested() = recordCurrent(InteractionType.NOT_INTERESTED)

    private fun recordCurrent(type: InteractionType) {
        val item = state.value.currentItem ?: return
        viewModelScope.launch { recommendations.record(item, type) }
    }
}
