package com.meloflow.app.downloads

import com.meloflow.app.domain.model.Download
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.repository.DownloadRepository
import com.meloflow.app.domain.repository.MediaSourceRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * The single entry point for download operations. UI -> ViewModel -> DownloadManager.
 * It only ever downloads [DownloadOption]s that the media source itself returned, so nothing here can
 * download an unauthorized URL, and it never touches DRM or protected streams.
 */
@Singleton
class DownloadManager @Inject constructor(
    private val repository: DownloadRepository,
    private val mediaSource: MediaSourceRepository,
    private val scheduler: DownloadScheduler,
    private val storage: DownloadStorage
) {
    val downloads: Flow<List<Download>> = repository.observeAll()

    /** Empty list = downloading is not allowed for this item. */
    suspend fun optionsFor(item: MediaItem): Result<List<DownloadOption>> = mediaSource.getDownloadOptions(item)

    suspend fun start(item: MediaItem, option: DownloadOption) {
        val existing = repository.get(item.id)
        if (existing != null && existing.state in NO_RESTART) return
        existing?.let { storage.delete(it.filePath) } // leftovers from a cancelled/failed/paused attempt
        repository.enqueue(item, option, storage.targetFor(item.id, option.id).absolutePath)
        scheduler.schedule(item.id)
    }

    suspend fun pause(mediaId: String) {
        if (repository.transition(mediaId, DownloadState.PAUSED, setOf(DownloadState.QUEUED, DownloadState.DOWNLOADING))) {
            scheduler.cancel(mediaId)
        }
    }

    /** Also used to retry a failed download. Continues from the partial file when the server allows it. */
    suspend fun resume(mediaId: String) {
        if (repository.transition(mediaId, DownloadState.QUEUED, setOf(DownloadState.PAUSED, DownloadState.FAILED))) {
            scheduler.schedule(mediaId)
        }
    }

    suspend fun cancel(mediaId: String) {
        val download = repository.get(mediaId) ?: return
        val cancellable = setOf(DownloadState.QUEUED, DownloadState.DOWNLOADING, DownloadState.PAUSED, DownloadState.FAILED)
        if (repository.transition(mediaId, DownloadState.CANCELLED, cancellable)) {
            scheduler.cancel(mediaId)
            storage.delete(download.filePath)
        }
    }

    /** Removes the record and the file (completed or not). */
    suspend fun delete(mediaId: String) {
        scheduler.cancel(mediaId)
        repository.get(mediaId)?.let { storage.delete(it.filePath) }
        repository.delete(mediaId)
    }

    private companion object {
        val NO_RESTART = setOf(DownloadState.QUEUED, DownloadState.DOWNLOADING, DownloadState.COMPLETED)
    }
}
