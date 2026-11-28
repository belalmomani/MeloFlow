package com.meloflow.app.domain.model

enum class DownloadState { QUEUED, DOWNLOADING, PAUSED, COMPLETED, FAILED, CANCELLED }

enum class DownloadFailure { NETWORK, STORAGE_FULL, SOURCE_REJECTED, UNKNOWN }

/**
 * A download the provider explicitly authorizes. Providers return only what they really serve:
 * never invent resolutions. [heightPx] is null for a single "original file".
 */
data class DownloadOption(
    val id: String,
    val heightPx: Int?,
    val uri: String,
    val sizeBytes: Long?
)

data class Download(
    val mediaId: String,
    /** Metadata snapshot; has no playback source of its own. */
    val item: MediaItem,
    val optionId: String,
    val heightPx: Int?,
    val sourceUri: String,
    val state: DownloadState,
    val downloadedBytes: Long,
    val totalBytes: Long?,
    val failure: DownloadFailure?,
    val filePath: String,
    val updatedAt: Long
) {
    /** Null when the total size is unknown. */
    val progress: Float?
        get() = totalBytes?.takeIf { it > 0 }?.let { (downloadedBytes.toFloat() / it).coerceIn(0f, 1f) }

    val isActive: Boolean get() = state == DownloadState.QUEUED || state == DownloadState.DOWNLOADING

    /** For offline playback: the snapshot pointed at the local file. Null until completed. */
    fun toPlayableItem(): MediaItem? =
        if (state == DownloadState.COMPLETED) {
            item.copy(playbackSource = PlaybackSource.Url("file://$filePath", "video/mp4"))
        } else null
}
