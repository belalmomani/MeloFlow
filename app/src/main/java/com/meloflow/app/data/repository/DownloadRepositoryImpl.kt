package com.meloflow.app.data.repository

import com.meloflow.app.data.local.DownloadDao
import com.meloflow.app.data.local.DownloadEntity
import com.meloflow.app.data.local.DownloadWithMedia
import com.meloflow.app.data.local.LibraryDao
import com.meloflow.app.data.local.toEntity
import com.meloflow.app.data.local.toMediaItem
import com.meloflow.app.domain.Clock
import com.meloflow.app.domain.model.Download
import com.meloflow.app.domain.model.DownloadFailure
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.repository.DownloadRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DownloadRepositoryImpl @Inject constructor(
    private val dao: DownloadDao,
    private val libraryDao: LibraryDao,
    private val clock: Clock
) : DownloadRepository {

    override fun observeAll(): Flow<List<Download>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun get(mediaId: String): Download? = dao.get(mediaId)?.toDomain()

    override suspend fun enqueue(item: MediaItem, option: DownloadOption, filePath: String) {
        libraryDao.upsertMedia(item.toEntity())
        val now = clock.nowMs()
        dao.upsert(
            DownloadEntity(
                mediaId = item.id,
                optionId = option.id,
                heightPx = option.heightPx,
                sourceUri = option.uri,
                state = DownloadState.QUEUED.name,
                downloadedBytes = 0L,
                totalBytes = option.sizeBytes,
                failure = null,
                filePath = filePath,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    override suspend fun transition(
        mediaId: String,
        to: DownloadState,
        from: Set<DownloadState>,
        failure: DownloadFailure?
    ): Boolean = dao.transition(mediaId, to.name, from.map { it.name }, failure?.name, clock.nowMs()) > 0

    override suspend fun updateProgress(mediaId: String, downloadedBytes: Long, totalBytes: Long?) {
        dao.updateProgress(mediaId, downloadedBytes, totalBytes, clock.nowMs())
    }

    override suspend fun markCompleted(mediaId: String, bytes: Long): Boolean =
        dao.markCompleted(mediaId, bytes, clock.nowMs()) > 0

    override suspend fun markFailed(mediaId: String, failure: DownloadFailure): Boolean =
        dao.markFailed(mediaId, failure.name, clock.nowMs()) > 0

    override suspend fun delete(mediaId: String) = dao.delete(mediaId)

    private fun DownloadWithMedia.toDomain() = Download(
        mediaId = download.mediaId,
        item = media.toMediaItem(),
        optionId = download.optionId,
        heightPx = download.heightPx,
        sourceUri = download.sourceUri,
        state = runCatching { DownloadState.valueOf(download.state) }.getOrDefault(DownloadState.FAILED),
        downloadedBytes = download.downloadedBytes,
        totalBytes = download.totalBytes,
        failure = download.failure?.let { runCatching { DownloadFailure.valueOf(it) }.getOrNull() },
        filePath = download.filePath,
        updatedAt = download.updatedAt
    )
}
