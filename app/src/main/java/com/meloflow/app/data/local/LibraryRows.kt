package com.meloflow.app.data.local

import androidx.room.Embedded

data class HistoryRow(
    @Embedded val media: MediaItemEntity,
    val watchedAt: Long,
    val positionMs: Long,
    val durationMs: Long
)

data class PlaylistRow(val id: Long, val name: String, val itemCount: Int)
