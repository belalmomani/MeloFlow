package com.meloflow.app.domain.repository

import com.meloflow.app.domain.model.HistoryEntry
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.Playlist
import kotlinx.coroutines.flow.Flow

/** All user-owned local data: favorites, watch history, playlists. Items are stored as metadata snapshots. */
interface LibraryRepository {
    fun favoriteIds(): Flow<Set<String>>
    fun favorites(): Flow<List<MediaItem>>
    /** @return true if the item is now a favorite. */
    suspend fun toggleFavorite(item: MediaItem): Boolean

    fun history(): Flow<List<HistoryEntry>>
    suspend fun recordProgress(item: MediaItem, positionMs: Long, durationMs: Long)
    suspend fun clearHistory()

    fun playlists(): Flow<List<Playlist>>
    fun playlist(id: Long): Flow<Playlist?>
    fun playlistItems(id: Long): Flow<List<MediaItem>>
    suspend fun createPlaylist(name: String): Long
    suspend fun renamePlaylist(id: Long, name: String)
    suspend fun deletePlaylist(id: Long)
    /** @return false if it was already in the playlist. */
    suspend fun addToPlaylist(playlistId: Long, item: MediaItem): Boolean
    suspend fun removeFromPlaylist(playlistId: Long, mediaId: String)

    /** Offline fallback for search: matches saved items by title/artist. */
    suspend fun searchLocal(query: String): List<MediaItem>
}
