package com.meloflow.app.data.local

import androidx.room.Embedded

data class HistoryRow(
    @Embedded val media: MediaItemEntity,
    val watchedAt: Long,
    val positionMs: Long,
    /** Not named durationMs: the embedded media row already has a column with that name. */
    val historyDurationMs: Long
)

data class PlaylistRow(val id: Long, val name: String, val itemCount: Int)
