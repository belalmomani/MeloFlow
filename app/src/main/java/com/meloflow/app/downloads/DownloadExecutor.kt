package com.meloflow.app.downloads

import com.meloflow.app.domain.model.DownloadFailure
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.repository.DownloadRepository
import java.io.File
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Runs one download to completion (or a classified stop). Framework-free so it is unit-testable. */
class DownloadExecutor @Inject constructor(
    private val repository: DownloadRepository,
    private val downloader: HttpFileDownloader
) {
    enum class Outcome { COMPLETED, RETRY, FAILED, STOPPED }

    /** [attempt] is the 0-based retry count (WorkManager's runAttemptCount). */
    suspend fun run(
        mediaId: String,
        attempt: Int,
        onProgress: suspend (downloaded: Long, total: Long?) -> Unit = { _, _ -> }
    ): Outcome {
        val download = repository.get(mediaId) ?: return Outcome.STOPPED
        if (download.state != DownloadState.QUEUED && download.state != DownloadState.DOWNLOADING) {
            return Outcome.STOPPED // paused / cancelled / already finished while waiting
        }
        repository.transition(
            mediaId,
            to = DownloadState.DOWNLOADING,
            from = setOf(DownloadState.QUEUED, DownloadState.DOWNLOADING)
        )

        val finalFile = File(download.filePath)
        val partFile = File(download.filePath + PART_SUFFIX)
        return try {
            downloader.download(download.sourceUri, partFile) { done, total ->
                repository.updateProgress(mediaId, done, total)
                onProgress(done, total)
            }
            if (finalFile.exists()) finalFile.delete()
            if (!partFile.renameTo(finalFile)) {
                partFile.copyTo(finalFile, overwrite = true)
                partFile.delete()
            }
            if (repository.markCompleted(mediaId, finalFile.length())) {
                Outcome.COMPLETED
            } else {
                finalFile.delete() // cancelled or deleted while finishing
                Outcome.STOPPED
            }
        } catch (e: CancellationException) {
            throw e // the manager already set PAUSED/CANCELLED
        } catch (e: DownloadException) {
            if (e.retryable && attempt + 1 < MAX_ATTEMPTS) {
                repository.transition(mediaId, DownloadState.QUEUED, setOf(DownloadState.DOWNLOADING))
                Outcome.RETRY
            } else {
                repository.markFailed(mediaId, e.failure)
                Outcome.FAILED
            }
        } catch (e: Exception) {
            repository.markFailed(mediaId, DownloadFailure.UNKNOWN)
            Outcome.FAILED
        }
    }

    companion object {
        const val PART_SUFFIX = ".part"
        const val MAX_ATTEMPTS = 5
    }
}
