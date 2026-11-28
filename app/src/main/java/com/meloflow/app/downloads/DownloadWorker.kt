package com.meloflow.app.downloads

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.meloflow.app.R
import com.meloflow.app.domain.repository.DownloadRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DownloadWorkerEntryPoint {
    fun executor(): DownloadExecutor
    fun repository(): DownloadRepository
}

/** Thin WorkManager wrapper: all logic lives in [DownloadExecutor]. */
class DownloadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val mediaId = inputData.getString(KEY_MEDIA_ID) ?: return Result.failure()
        val deps = EntryPointAccessors.fromApplication(applicationContext, DownloadWorkerEntryPoint::class.java)
        val title = deps.repository().get(mediaId)?.item?.title.orEmpty()

        promote(mediaId, title, downloaded = 0, total = null)
        var lastNotifyMs = 0L
        val outcome = deps.executor().run(mediaId, runAttemptCount) { downloaded, total ->
            val now = System.currentTimeMillis()
            if (now - lastNotifyMs >= NOTIFY_INTERVAL_MS) {
                lastNotifyMs = now
                promote(mediaId, title, downloaded, total)
            }
        }
        return when (outcome) {
            DownloadExecutor.Outcome.RETRY -> Result.retry()
            DownloadExecutor.Outcome.FAILED -> Result.failure()
            DownloadExecutor.Outcome.COMPLETED, DownloadExecutor.Outcome.STOPPED -> Result.success()
        }
    }

    /** Keeps the download alive in the background with a progress notification. */
    private suspend fun promote(mediaId: String, title: String, downloaded: Long, total: Long?) {
        try {
            setForeground(foregroundInfo(mediaId, title, downloaded, total))
        } catch (e: IllegalStateException) {
            // Foreground start not allowed right now; continue as ordinary background work.
        }
    }

    private fun foregroundInfo(mediaId: String, title: String, downloaded: Long, total: Long?): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.notif_channel_downloads),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val percent = total?.takeIf { it > 0 }?.let { (downloaded * 100 / it).toInt() }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(applicationContext.getString(R.string.notif_downloading))
            .setContentText(title)
            .setProgress(100, percent ?: 0, percent == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        val id = mediaId.hashCode()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    companion object {
        const val KEY_MEDIA_ID = "media_id"
        private const val CHANNEL_ID = "downloads"
        private const val NOTIFY_INTERVAL_MS = 1_000L
    }
}
