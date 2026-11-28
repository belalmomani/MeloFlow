package com.meloflow.app.ui.components

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meloflow.app.R
import com.meloflow.app.domain.model.MediaItem

/** A [MediaCard] wired to favorites, playlists and recommendation feedback. */
@Composable
fun MediaCardWithActions(
    item: MediaItem,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    onRemoveFromPlaylist: (() -> Unit)? = null,
    actions: MediaActionsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val favoriteIds by actions.favoriteIds.collectAsStateWithLifecycle()
    val playlists by actions.playlists.collectAsStateWithLifecycle()
    var showPlaylistDialog by remember { mutableStateOf(false) }

    MediaCard(
        item = item,
        modifier = modifier,
        onClick = onPlay,
        isFavorite = item.id in favoriteIds,
        onToggleFavorite = { actions.toggleFavorite(item) },
        onAddToPlaylist = { showPlaylistDialog = true },
        onMoreLikeThis = {
            actions.moreLikeThis(item)
            Toast.makeText(context, R.string.feedback_more_like_this, Toast.LENGTH_SHORT).show()
        },
        onNotInterested = {
            actions.notInterested(item)
            Toast.makeText(context, R.string.feedback_not_interested, Toast.LENGTH_SHORT).show()
        },
        onRemoveFromPlaylist = onRemoveFromPlaylist
    )

    if (showPlaylistDialog) {
        AddToPlaylistDialog(
            playlists = playlists,
            onSelect = { id ->
                actions.addToPlaylist(id, item) { added ->
                    Toast.makeText(
                        context,
                        if (added) R.string.feedback_added_to_playlist else R.string.feedback_already_in_playlist,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onCreate = { name -> actions.createPlaylistAndAdd(name, item) },
            onDismiss = { showPlaylistDialog = false }
        )
    }
}
