package com.meloflow.app.domain.repository

import com.meloflow.app.domain.model.Artist
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.MediaItem

/**
 * One content provider. Real providers implement this and respect their own terms.
 * TODO(later): an aggregating implementation that merges several providers.
 */
interface MediaSourceRepository {
    val sourceId: String

    /** True for sample data. The UI must disclose this to the user. */
    val isDemo: Boolean

    suspend fun getFeatured(): Result<List<MediaItem>>
    /** Matches title, artist or genre. */
    suspend fun search(query: String): Result<List<MediaItem>>
    suspend fun getById(id: String): Result<MediaItem?>

    /** Batch resolve (e.g. library snapshots back to playable items). Missing ids are simply absent. */
    suspend fun getByIds(ids: List<String>): Result<List<MediaItem>>
    suspend fun searchArtists(query: String): Result<List<Artist>>

    /**
     * Downloads this provider explicitly authorizes for [item]. Empty means downloading is not allowed.
     * The default is "none": providers must opt in, and must only list what they actually serve.
     */
    suspend fun getDownloadOptions(item: MediaItem): Result<List<DownloadOption>> = Result.success(emptyList())
}
