package com.meloflow.app.domain.repository

import com.meloflow.app.domain.model.Download
import com.meloflow.app.domain.model.DownloadFailure
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import kotlinx.coroutines.flow.Flow

/** Persistence of download state. UI never touches it directly; it goes through DownloadManager. */
interface DownloadRepository {
    fun observeAll(): Flow<List<Download>>
    suspend fun get(mediaId: String): Download?

    /** Creates (or replaces) the download in QUEUED state. */
    suspend fun enqueue(item: MediaItem, option: DownloadOption, filePath: String)

    /** Atomic compare-and-set on state. @return true if the transition happened. */
    suspend fun transition(
        mediaId: String,
        to: DownloadState,
        from: Set<DownloadState>,
        failure: DownloadFailure? = null
    ): Boolean

    /** Only applied while DOWNLOADING, so a late update cannot overwrite PAUSED/CANCELLED. */
    suspend fun updateProgress(mediaId: String, downloadedBytes: Long, totalBytes: Long?)

    /** @return false if the download was cancelled/deleted meanwhile. */
    suspend fun markCompleted(mediaId: String, bytes: Long): Boolean
    suspend fun markFailed(mediaId: String, failure: DownloadFailure): Boolean
    suspend fun delete(mediaId: String)
}
