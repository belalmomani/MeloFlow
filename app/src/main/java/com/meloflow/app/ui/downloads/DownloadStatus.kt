package com.meloflow.app.ui.downloads

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.meloflow.app.R
import com.meloflow.app.domain.model.Download
import com.meloflow.app.domain.model.DownloadFailure
import com.meloflow.app.domain.model.DownloadState

/** State line, progress bar and the buttons that make sense for the current state. */
@Composable
fun DownloadStatus(
    download: Download,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxWidth()) {
        Text(statusText(download), style = MaterialTheme.typography.bodyMedium)
        when (download.state) {
            DownloadState.QUEUED, DownloadState.DOWNLOADING, DownloadState.PAUSED -> {
                val progress = download.progress
                if (progress != null) {
                    LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                } else if (download.state == DownloadState.DOWNLOADING) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                }
            }
            else -> Unit
        }
        Row {
            when (download.state) {
                DownloadState.QUEUED, DownloadState.DOWNLOADING -> {
                    TextButton(onClick = onPause) { Text(stringResource(R.string.download_pause)) }
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.download_cancel)) }
                }
                DownloadState.PAUSED -> {
                    TextButton(onClick = onResume) { Text(stringResource(R.string.download_resume)) }
                    TextButton(onClick = onCancel) { Text(stringResource(R.string.download_cancel)) }
                }
                DownloadState.FAILED -> {
                    TextButton(onClick = onResume) { Text(stringResource(R.string.download_retry)) }
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.download_delete)) }
                }
                DownloadState.COMPLETED, DownloadState.CANCELLED ->
                    TextButton(onClick = onDelete) { Text(stringResource(R.string.download_delete)) }
            }
        }
    }
}

@Composable
private fun statusText(d: Download): String {
    val label = stringResource(
        when (d.state) {
            DownloadState.QUEUED -> R.string.download_status_queued
            DownloadState.DOWNLOADING -> R.string.download_status_downloading
            DownloadState.PAUSED -> R.string.download_status_paused
            DownloadState.COMPLETED -> R.string.download_status_completed
            DownloadState.CANCELLED -> R.string.download_status_cancelled
            DownloadState.FAILED -> when (d.failure) {
                DownloadFailure.NETWORK -> R.string.download_failed_network
                DownloadFailure.STORAGE_FULL -> R.string.download_failed_storage
                DownloadFailure.SOURCE_REJECTED -> R.string.download_failed_rejected
                else -> R.string.download_failed_unknown
            }
        }
    )
    val size = when (d.state) {
        DownloadState.COMPLETED -> d.totalBytes?.let { formatBytes(it) }
        DownloadState.QUEUED, DownloadState.DOWNLOADING, DownloadState.PAUSED ->
            if (d.downloadedBytes > 0) {
                d.totalBytes?.let { "${formatBytes(d.downloadedBytes)} / ${formatBytes(it)}" } ?: formatBytes(d.downloadedBytes)
            } else null
        else -> null
    }
    return listOfNotNull(label, size).joinToString(" • ")
}
