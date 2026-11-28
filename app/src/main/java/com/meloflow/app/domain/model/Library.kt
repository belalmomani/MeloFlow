package com.meloflow.app.domain.model

data class Playlist(val id: Long, val name: String, val itemCount: Int)

/** One row of watch history. [item] is a metadata snapshot: it has no playback source until re-resolved. */
data class HistoryEntry(
    val item: MediaItem,
    val watchedAt: Long,
    val positionMs: Long,
    val durationMs: Long
) {
    /** Worth offering under "Continue watching": started for a few seconds, not (nearly) finished. */
    val isResumable: Boolean
        get() = positionMs >= MIN_RESUME_MS && (durationMs <= 0 || positionMs < durationMs * FINISHED_FRACTION)

    private companion object {
        const val MIN_RESUME_MS = 5_000L
        const val FINISHED_FRACTION = 0.95
    }
}
