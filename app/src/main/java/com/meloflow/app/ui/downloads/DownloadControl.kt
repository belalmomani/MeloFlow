package com.meloflow.app.ui.downloads

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import kotlinx.coroutines.launch

/**
 * Download button for one item. It asks the media source what is authorized: if nothing is, the button
 * stays honest and shows why instead of offering a fake quality.
 */
@Composable
fun DownloadControl(
    item: MediaItem,
    modifier: Modifier = Modifier,
    viewModel: DownloadsViewModel = hiltViewModel()
) {
    val byId by viewModel.byId.collectAsStateWithLifecycle()
    val download = byId[item.id]?.takeIf { it.state != DownloadState.CANCELLED }
    val scope = rememberCoroutineScope()
    var options by remember(item.id) { mutableStateOf<List<DownloadOption>?>(null) }
    var message by remember(item.id) { mutableStateOf<Int?>(null) }
    var checking by remember(item.id) { mutableStateOf(false) }

    Column(modifier.fillMaxWidth()) {
        if (download == null) {
            OutlinedButton(
                enabled = !checking,
                onClick = {
                    scope.launch {
                        checking = true
                        message = null
                        viewModel.options(item).fold(
                            onSuccess = { list -> if (list.isEmpty()) message = R.string.download_unavailable else options = list },
                            onFailure = { message = R.string.download_check_failed }
                        )
                        checking = false
                    }
                }
            ) {
                Icon(Icons.Filled.Download, contentDescription = null)
                Text(stringResource(R.string.download_action), modifier = Modifier.padding(start = 8.dp))
            }
            message?.let {
                Text(
                    stringResource(it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            DownloadStatus(
                download = download,
                onPause = { viewModel.pause(item.id) },
                onResume = { viewModel.resume(item.id) },
                onCancel = { viewModel.cancel(item.id) },
                onDelete = { viewModel.delete(item.id) }
            )
        }
    }

    options?.let { list ->
        AlertDialog(
            onDismissRequest = { options = null },
            title = { Text(stringResource(R.string.download_choose_quality)) },
            text = {
                Column {
                    list.forEach { option ->
                        val label = option.heightPx?.let { "${it}p" } ?: stringResource(R.string.download_original)
                        val size = option.sizeBytes?.let { " • ${formatBytes(it)}" }.orEmpty()
                        Text(
                            label + size,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.start(item, option); options = null }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { options = null }) { Text(stringResource(R.string.dialog_cancel)) } }
        )
    }
}
