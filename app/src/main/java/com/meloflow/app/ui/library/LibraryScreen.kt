package com.meloflow.app.ui.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.ui.components.ConfirmDialog
import com.meloflow.app.ui.components.MediaCardWithActions
import com.meloflow.app.ui.components.NamePlaylistDialog

@Composable
fun LibraryScreen(
    onPlay: (item: MediaItem, queue: List<MediaItem>, resumeMs: Long) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenDownloads: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        R.string.library_tab_favorites,
        R.string.library_tab_history,
        R.string.library_tab_playlists,
        R.string.library_tab_artists
    )

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.nav_library), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = onOpenDownloads) { Text(stringResource(R.string.title_downloads)) }
        }
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            tabs.forEachIndexed { index, labelRes ->
                Tab(selected = tab == index, onClick = { tab = index }, text = { Text(stringResource(labelRes)) })
            }
        }
        when (tab) {
            0 -> FavoritesTab(viewModel, onPlay)
            1 -> HistoryTab(viewModel, onPlay)
            2 -> PlaylistsTab(viewModel, onOpenPlaylist)
            else -> ArtistsTab(viewModel)
        }
    }
}

@Composable
private fun EmptyText(@androidx.annotation.StringRes res: Int) {
    Text(
        stringResource(res),
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun FavoritesTab(
    viewModel: LibraryViewModel,
    onPlay: (MediaItem, List<MediaItem>, Long) -> Unit
) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    if (favorites.isEmpty()) {
        EmptyText(R.string.library_empty_favorites)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(favorites, key = { it.id }) { item ->
            MediaCardWithActions(item, onPlay = { onPlay(item, favorites, 0L) })
        }
    }
}

@Composable
private fun HistoryTab(
    viewModel: LibraryViewModel,
    onPlay: (MediaItem, List<MediaItem>, Long) -> Unit
) {
    val history by viewModel.history.collectAsStateWithLifecycle()
    val continueWatching by viewModel.continueWatching.collectAsStateWithLifecycle()
    var confirmClear by remember { mutableStateOf(false) }

    if (history.isEmpty()) {
        EmptyText(R.string.library_empty_history)
        return
    }
    val allItems = history.map { it.item }
    val resumeQueue = continueWatching.map { it.item }

    LazyColumn(Modifier.fillMaxSize()) {
        if (continueWatching.isNotEmpty()) {
            item(key = "cw-header") {
                Text(
                    stringResource(R.string.library_continue),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            items(continueWatching, key = { "cw-${it.item.id}" }) { entry ->
                MediaCardWithActions(entry.item, onPlay = { onPlay(entry.item, resumeQueue, entry.positionMs) })
            }
        }
        item(key = "history-header") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.library_tab_history), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { confirmClear = true }) { Text(stringResource(R.string.search_clear_history)) }
            }
        }
        items(history, key = { "h-${it.item.id}" }) { entry ->
            MediaCardWithActions(entry.item, onPlay = { onPlay(entry.item, allItems, 0L) })
        }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = stringResource(R.string.settings_confirm_title),
            body = stringResource(R.string.settings_confirm_body),
            onConfirm = viewModel::clearHistory,
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun PlaylistsTab(viewModel: LibraryViewModel, onOpenPlaylist: (Long) -> Unit) {
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        Button(onClick = { showCreate = true }, modifier = Modifier.padding(16.dp)) {
            Text(stringResource(R.string.library_new_playlist))
        }
        if (playlists.isEmpty()) {
            EmptyText(R.string.library_empty_playlists)
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(playlists, key = { it.id }) { playlist ->
                    Column(
                        Modifier.fillMaxWidth().clickable { onOpenPlaylist(playlist.id) }.padding(16.dp)
                    ) {
                        Text(playlist.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(R.string.playlist_count, playlist.itemCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        NamePlaylistDialog(
            title = stringResource(R.string.library_new_playlist),
            initialName = "",
            confirmLabel = stringResource(R.string.playlist_create),
            onConfirm = viewModel::createPlaylist,
            onDismiss = { showCreate = false }
        )
    }
}

@Composable
private fun ArtistsTab(viewModel: LibraryViewModel) {
    val artists by viewModel.favoriteArtists.collectAsStateWithLifecycle()
    if (artists.isEmpty()) {
        EmptyText(R.string.library_empty_artists)
        return
    }
    LazyColumn(Modifier.fillMaxSize()) {
        items(artists, key = { it }) { name ->
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                IconButton(onClick = { viewModel.removeFavoriteArtist(name) }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_remove))
                }
            }
        }
    }
}
