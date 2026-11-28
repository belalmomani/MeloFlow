package com.meloflow.app.ui.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.ui.components.ConfirmDialog
import com.meloflow.app.ui.components.MediaCardWithActions
import com.meloflow.app.ui.components.NamePlaylistDialog

@Composable
fun PlaylistScreen(
    onBack: () -> Unit,
    onPlay: (MediaItem, List<MediaItem>) -> Unit,
    viewModel: PlaylistViewModel = hiltViewModel()
) {
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.player_back))
            }
            Text(
                playlist?.name.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (playlist != null) {
                IconButton(onClick = { showRename = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.playlist_rename))
                }
                IconButton(onClick = { showDelete = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.playlist_delete))
                }
            }
        }

        if (items.isEmpty()) {
            Text(
                stringResource(R.string.playlist_empty),
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Button(onClick = { onPlay(items.first(), items) }, modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(stringResource(R.string.playlist_play_all))
            }
            Spacer(Modifier.padding(4.dp))
            LazyColumn(Modifier.fillMaxSize()) {
                items(items, key = { it.id }) { item ->
                    MediaCardWithActions(
                        item,
                        onPlay = { onPlay(item, items) },
                        onRemoveFromPlaylist = { viewModel.remove(item.id) }
                    )
                }
            }
        }
    }

    if (showRename) {
        NamePlaylistDialog(
            title = stringResource(R.string.playlist_rename),
            initialName = playlist?.name.orEmpty(),
            confirmLabel = stringResource(R.string.dialog_save),
            onConfirm = viewModel::rename,
            onDismiss = { showRename = false }
        )
    }
    if (showDelete) {
        ConfirmDialog(
            title = stringResource(R.string.playlist_delete),
            body = stringResource(R.string.settings_confirm_body),
            onConfirm = { viewModel.delete(onDone = onBack) },
            onDismiss = { showDelete = false }
        )
    }
}
