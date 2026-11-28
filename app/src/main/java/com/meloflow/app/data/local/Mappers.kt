package com.meloflow.app.data.local

import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.MediaLanguage

fun MediaItem.toEntity() = MediaItemEntity(
    id = id,
    title = title,
    artist = artist,
    thumbnailUrl = thumbnailUrl,
    durationMs = durationMs,
    language = language.name,
    genreIds = genreIds.joinToString(","),
    sourceId = sourceId
)

/** Snapshot only: no playback source, qualities or license. Re-resolve through the provider to play. */
fun MediaItemEntity.toMediaItem() = MediaItem(
    id = id,
    title = title,
    artist = artist,
    thumbnailUrl = thumbnailUrl,
    durationMs = durationMs,
    language = runCatching { MediaLanguage.valueOf(language) }.getOrDefault(MediaLanguage.NONE),
    genreIds = genreIds.split(",").filter { it.isNotEmpty() },
    sourceId = sourceId
)
