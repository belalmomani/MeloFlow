package com.meloflow.app.ui.downloads

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import java.io.File

/** Works with no network: everything here comes from the local database and local files. */
@Composable
fun DownloadsScreen(
    onPlay: (MediaItem, List<MediaItem>) -> Unit,
    viewModel: DownloadsViewModel = hiltViewModel()
) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.title_downloads),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(16.dp)
        )
        if (downloads.isEmpty()) {
            Text(
                stringResource(R.string.downloads_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(downloads, key = { it.mediaId }) { download ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Column(
                        Modifier.fillMaxWidth().then(
                            if (download.state == DownloadState.COMPLETED) {
                                Modifier.clickable {
                                    if (!File(download.filePath).exists()) {
                                        Toast.makeText(context, R.string.download_file_missing, Toast.LENGTH_LONG).show()
                                    } else {
                                        val queue = downloads
                                            .filter { it.state == DownloadState.COMPLETED && File(it.filePath).exists() }
                                            .mapNotNull { it.toPlayableItem() }
                                        download.toPlayableItem()?.let { onPlay(it, queue) }
                                    }
                                }
                            } else Modifier
                        )
                    ) {
                        Text(download.item.title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            download.item.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DownloadStatus(
                        download = download,
                        onPause = { viewModel.pause(download.mediaId) },
                        onResume = { viewModel.resume(download.mediaId) },
                        onCancel = { viewModel.cancel(download.mediaId) },
                        onDelete = { viewModel.delete(download.mediaId) }
                    )
                }
                HorizontalDivider()
            }
        }
    }
}
