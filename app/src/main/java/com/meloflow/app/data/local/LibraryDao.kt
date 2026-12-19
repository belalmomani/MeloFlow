package com.meloflow.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    @Upsert
    suspend fun upsertMedia(entity: MediaItemEntity)

    // ---- favorites ----
    @Query("SELECT mediaId FROM favorites")
    fun observeFavoriteIds(): Flow<List<String>>

    @Query(
        "SELECT m.* FROM media_items m INNER JOIN favorites f ON f.mediaId = m.id " +
            "ORDER BY f.addedAt DESC"
    )
    fun observeFavorites(): Flow<List<MediaItemEntity>>

    @Query("SELECT COUNT(*) > 0 FROM favorites WHERE mediaId = :mediaId")
    suspend fun isFavorite(mediaId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE mediaId = :mediaId")
    suspend fun deleteFavorite(mediaId: String)

    // ---- history ----
    @Upsert
    suspend fun upsertHistory(entity: WatchHistoryEntity)

    @Query(
        "SELECT m.*, h.watchedAt AS watchedAt, h.positionMs AS positionMs, h.durationMs AS historyDurationMs " +
            "FROM media_items m INNER JOIN watch_history h ON h.mediaId = m.id " +
            "ORDER BY h.watchedAt DESC"
    )
    fun observeHistory(): Flow<List<HistoryRow>>

    @Query("DELETE FROM watch_history")
    suspend fun clearHistory()

    // ---- playlists ----
    @Query(
        "SELECT p.id AS id, p.name AS name, " +
            "(SELECT COUNT(*) FROM playlist_items i WHERE i.playlistId = p.id) AS itemCount " +
            "FROM playlists p ORDER BY p.updatedAt DESC, p.id DESC"
    )
    fun observePlaylists(): Flow<List<PlaylistRow>>

    @Query(
        "SELECT m.* FROM media_items m INNER JOIN playlist_items i ON i.mediaId = m.id " +
            "WHERE i.playlistId = :playlistId ORDER BY i.position ASC"
    )
    fun observePlaylistItems(playlistId: Long): Flow<List<MediaItemEntity>>

    @Insert
    suspend fun insertPlaylist(entity: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name, updatedAt = :now WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String, now: Long)

    @Query("UPDATE playlists SET updatedAt = :now WHERE id = :id")
    suspend fun touchPlaylist(id: Long, now: Long)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_items WHERE playlistId = :playlistId")
    suspend fun nextPosition(playlistId: Long): Int

    /** @return the new row id, or -1 if the item was already in the playlist. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistItem(entity: PlaylistItemEntity): Long

    @Query("DELETE FROM playlist_items WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun deletePlaylistItem(playlistId: Long, mediaId: String)

    // ---- local search ----
    @Query("SELECT * FROM media_items WHERE title LIKE '%' || :query || '%' OR artist LIKE '%' || :query || '%'")
    suspend fun searchLocal(query: String): List<MediaItemEntity>
}
