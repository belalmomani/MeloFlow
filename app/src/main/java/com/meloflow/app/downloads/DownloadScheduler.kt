package com.meloflow.app.downloads

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject

interface DownloadScheduler {
    fun schedule(mediaId: String)
    fun cancel(mediaId: String)
}

/** WorkManager survives process death and waits for a network connection by itself. */
class WorkManagerDownloadScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) : DownloadScheduler {

    override fun schedule(mediaId: String) {
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setInputData(workDataOf(DownloadWorker.KEY_MEDIA_ID to mediaId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(workName(mediaId), ExistingWorkPolicy.REPLACE, request)
    }

    override fun cancel(mediaId: String) {
        WorkManager.getInstance(context).cancelUniqueWork(workName(mediaId))
    }

    private fun workName(mediaId: String) = "download-$mediaId"
}
