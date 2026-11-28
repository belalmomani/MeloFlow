package com.meloflow.app.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val mediaId: String,
    val optionId: String,
    val heightPx: Int?,
    val sourceUri: String,
    val state: String,
    val downloadedBytes: Long,
    val totalBytes: Long?,
    val failure: String?,
    val filePath: String,
    val createdAt: Long,
    val updatedAt: Long
)

data class DownloadWithMedia(
    @Embedded val download: DownloadEntity,
    @Relation(parentColumn = "mediaId", entityColumn = "id") val media: MediaItemEntity
)
