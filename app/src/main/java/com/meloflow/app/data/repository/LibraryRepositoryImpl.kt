package com.meloflow.app.data.repository

import com.meloflow.app.data.local.FavoriteEntity
import com.meloflow.app.data.local.LibraryDao
import com.meloflow.app.data.local.PlaylistEntity
import com.meloflow.app.data.local.PlaylistItemEntity
import com.meloflow.app.data.local.WatchHistoryEntity
import com.meloflow.app.data.local.toEntity
import com.meloflow.app.data.local.toMediaItem
import com.meloflow.app.domain.Clock
import com.meloflow.app.domain.model.HistoryEntry
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.Playlist
import com.meloflow.app.domain.repository.LibraryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryRepositoryImpl @Inject constructor(
    private val dao: LibraryDao,
    private val clock: Clock
) : LibraryRepository {

    override fun favoriteIds(): Flow<Set<String>> = dao.observeFavoriteIds().map { it.toSet() }

    override fun favorites(): Flow<List<MediaItem>> =
        dao.observeFavorites().map { rows -> rows.map { it.toMediaItem() } }

    override suspend fun toggleFavorite(item: MediaItem): Boolean {
        dao.upsertMedia(item.toEntity())
        return if (dao.isFavorite(item.id)) {
            dao.deleteFavorite(item.id)
            false
        } else {
            dao.insertFavorite(FavoriteEntity(item.id, clock.nowMs()))
            true
        }
    }

    override fun history(): Flow<List<HistoryEntry>> = dao.observeHistory().map { rows ->
        rows.map { HistoryEntry(it.media.toMediaItem(), it.watchedAt, it.positionMs, it.historyDurationMs) }
    }

    override suspend fun recordProgress(item: MediaItem, positionMs: Long, durationMs: Long) {
        dao.upsertMedia(item.toEntity())
        dao.upsertHistory(
            WatchHistoryEntity(
                mediaId = item.id,
                watchedAt = clock.nowMs(),
                positionMs = positionMs.coerceAtLeast(0),
                durationMs = durationMs.coerceAtLeast(0)
            )
        )
    }

    override suspend fun clearHistory() = dao.clearHistory()

    override fun playlists(): Flow<List<Playlist>> =
        dao.observePlaylists().map { rows -> rows.map { Playlist(it.id, it.name, it.itemCount) } }

    override fun playlist(id: Long): Flow<Playlist?> = playlists().map { list -> list.firstOrNull { it.id == id } }

    override fun playlistItems(id: Long): Flow<List<MediaItem>> =
        dao.observePlaylistItems(id).map { rows -> rows.map { it.toMediaItem() } }

    override suspend fun createPlaylist(name: String): Long {
        val clean = cleanName(name)
        val now = clock.nowMs()
        return dao.insertPlaylist(PlaylistEntity(name = clean, createdAt = now, updatedAt = now))
    }

    override suspend fun renamePlaylist(id: Long, name: String) =
        dao.renamePlaylist(id, cleanName(name), clock.nowMs())

    override suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)

    override suspend fun addToPlaylist(playlistId: Long, item: MediaItem): Boolean {
        dao.upsertMedia(item.toEntity())
        val now = clock.nowMs()
        val inserted = dao.insertPlaylistItem(
            PlaylistItemEntity(playlistId, item.id, dao.nextPosition(playlistId), now)
        ) != -1L
        if (inserted) dao.touchPlaylist(playlistId, now)
        return inserted
    }

    override suspend fun removeFromPlaylist(playlistId: Long, mediaId: String) {
        dao.deletePlaylistItem(playlistId, mediaId)
        dao.touchPlaylist(playlistId, clock.nowMs())
    }

    override suspend fun searchLocal(query: String): List<MediaItem> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return dao.searchLocal(q).map { it.toMediaItem() }
    }

    private fun cleanName(name: String): String =
        name.trim().take(MAX_NAME_LENGTH).also { require(it.isNotEmpty()) { "Playlist name must not be blank" } }

    private companion object {
        const val MAX_NAME_LENGTH = 60
    }
}
