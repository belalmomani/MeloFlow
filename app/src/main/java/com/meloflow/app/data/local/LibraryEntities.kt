package com.meloflow.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Metadata snapshot of any item the user saved, watched or searched; never playback URLs. */
@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationMs: Long?,
    val language: String,
    /** Comma-joined genre ids. */
    val genreIds: String,
    val sourceId: String
)

@Entity(tableName = "favorites")
data class FavoriteEntity(@PrimaryKey val mediaId: String, val addedAt: Long)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val mediaId: String,
    val watchedAt: Long,
    val positionMs: Long,
    val durationMs: Long
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlistId", "mediaId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistItemEntity(
    val playlistId: Long,
    val mediaId: String,
    val position: Int,
    val addedAt: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(@PrimaryKey val term: String, val lastUsedAt: Long)
