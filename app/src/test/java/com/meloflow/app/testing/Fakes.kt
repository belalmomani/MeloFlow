package com.meloflow.app.testing

import com.meloflow.app.domain.Clock
import com.meloflow.app.domain.model.Interaction
import com.meloflow.app.domain.model.UserPreferences
import com.meloflow.app.domain.repository.InteractionRepository
import com.meloflow.app.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeClock(var now: Long = 1_000_000_000L) : Clock {
    override fun nowMs() = now
}

class FakeInteractionRepository : InteractionRepository {
    private val items = MutableStateFlow<List<Interaction>>(emptyList())
    override fun observeAll(): Flow<List<Interaction>> = items.map { list -> list.sortedByDescending { it.timestampMs } }
    override suspend fun record(interaction: Interaction) { items.value = items.value + interaction }
    override suspend fun clearAll() { items.value = emptyList() }
}

class FakePreferences(initial: UserPreferences = UserPreferences()) : PreferencesRepository {
    val current = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = current
    override suspend fun save(preferences: UserPreferences) { current.value = preferences }
    override suspend fun clear() { current.value = UserPreferences() }
}

class FakeSearchHistoryRepository : com.meloflow.app.domain.repository.SearchHistoryRepository {
    private val terms = MutableStateFlow<List<String>>(emptyList())
    fun snapshot(): List<String> = terms.value
    override fun recent(limit: Int): Flow<List<String>> = terms.map { it.take(limit) }
    override suspend fun add(query: String) {
        val q = query.trim()
        if (q.isNotEmpty()) terms.value = listOf(q) + terms.value.filterNot { it.equals(q, ignoreCase = true) }
    }
    override suspend fun remove(query: String) { terms.value = terms.value - query }
    override suspend fun clear() { terms.value = emptyList() }
}

class FakeMediaSourceRepository(
    var searchResult: Result<List<com.meloflow.app.domain.model.MediaItem>> = Result.success(emptyList()),
    var artists: List<com.meloflow.app.domain.model.Artist> = emptyList(),
    var downloadOptions: Result<List<com.meloflow.app.domain.model.DownloadOption>> = Result.success(emptyList())
) : com.meloflow.app.domain.repository.MediaSourceRepository {
    override val sourceId = "fake"
    override val isDemo = false
    override suspend fun getFeatured() = Result.success(emptyList<com.meloflow.app.domain.model.MediaItem>())
    override suspend fun search(query: String) = searchResult
    override suspend fun getById(id: String) = Result.success<com.meloflow.app.domain.model.MediaItem?>(null)
    override suspend fun getByIds(ids: List<String>) = Result.success(emptyList<com.meloflow.app.domain.model.MediaItem>())
    override suspend fun searchArtists(query: String) = Result.success(artists)
    override suspend fun getDownloadOptions(item: com.meloflow.app.domain.model.MediaItem) = downloadOptions
}

/** Only [searchLocal] is meaningful; the rest are inert. */
class FakeLibraryRepository(
    var saved: List<com.meloflow.app.domain.model.MediaItem> = emptyList()
) : com.meloflow.app.domain.repository.LibraryRepository {
    override fun favoriteIds() = MutableStateFlow(emptySet<String>())
    override fun favorites() = MutableStateFlow(emptyList<com.meloflow.app.domain.model.MediaItem>())
    override suspend fun toggleFavorite(item: com.meloflow.app.domain.model.MediaItem) = false
    override fun history() = MutableStateFlow(emptyList<com.meloflow.app.domain.model.HistoryEntry>())
    override suspend fun recordProgress(item: com.meloflow.app.domain.model.MediaItem, positionMs: Long, durationMs: Long) = Unit
    override suspend fun clearHistory() = Unit
    override fun playlists() = MutableStateFlow(emptyList<com.meloflow.app.domain.model.Playlist>())
    override fun playlist(id: Long) = MutableStateFlow<com.meloflow.app.domain.model.Playlist?>(null)
    override fun playlistItems(id: Long) = MutableStateFlow(emptyList<com.meloflow.app.domain.model.MediaItem>())
    override suspend fun createPlaylist(name: String) = 0L
    override suspend fun renamePlaylist(id: Long, name: String) = Unit
    override suspend fun deletePlaylist(id: Long) = Unit
    override suspend fun addToPlaylist(playlistId: Long, item: com.meloflow.app.domain.model.MediaItem) = true
    override suspend fun removeFromPlaylist(playlistId: Long, mediaId: String) = Unit
    override suspend fun searchLocal(query: String) = saved.filter { it.title.contains(query, true) }
}

class FakeDownloadRepository : com.meloflow.app.domain.repository.DownloadRepository {
    private val map = MutableStateFlow<Map<String, com.meloflow.app.domain.model.Download>>(emptyMap())
    private fun update(id: String, f: (com.meloflow.app.domain.model.Download) -> com.meloflow.app.domain.model.Download) {
        map.value[id]?.let { map.value = map.value + (id to f(it)) }
    }

    override fun observeAll() = map.map { it.values.sortedByDescending { d -> d.updatedAt } }
    override suspend fun get(mediaId: String) = map.value[mediaId]

    override suspend fun enqueue(
        item: com.meloflow.app.domain.model.MediaItem,
        option: com.meloflow.app.domain.model.DownloadOption,
        filePath: String
    ) {
        map.value = map.value + (item.id to com.meloflow.app.domain.model.Download(
            item.id, item, option.id, option.heightPx, option.uri,
            com.meloflow.app.domain.model.DownloadState.QUEUED, 0L, option.sizeBytes, null, filePath, 0L
        ))
    }

    override suspend fun transition(
        mediaId: String,
        to: com.meloflow.app.domain.model.DownloadState,
        from: Set<com.meloflow.app.domain.model.DownloadState>,
        failure: com.meloflow.app.domain.model.DownloadFailure?
    ): Boolean {
        val d = map.value[mediaId] ?: return false
        if (d.state !in from) return false
        update(mediaId) { it.copy(state = to, failure = failure) }
        return true
    }

    override suspend fun updateProgress(mediaId: String, downloadedBytes: Long, totalBytes: Long?) {
        if (map.value[mediaId]?.state == com.meloflow.app.domain.model.DownloadState.DOWNLOADING) {
            update(mediaId) { it.copy(downloadedBytes = downloadedBytes, totalBytes = totalBytes) }
        }
    }

    override suspend fun markCompleted(mediaId: String, bytes: Long): Boolean {
        val d = map.value[mediaId] ?: return false
        val completable = setOf(
            com.meloflow.app.domain.model.DownloadState.QUEUED,
            com.meloflow.app.domain.model.DownloadState.DOWNLOADING,
            com.meloflow.app.domain.model.DownloadState.PAUSED
        )
        if (d.state !in completable) return false
        update(mediaId) { it.copy(state = com.meloflow.app.domain.model.DownloadState.COMPLETED, downloadedBytes = bytes, totalBytes = bytes, failure = null) }
        return true
    }

    override suspend fun markFailed(mediaId: String, failure: com.meloflow.app.domain.model.DownloadFailure): Boolean {
        val d = map.value[mediaId] ?: return false
        if (d.state != com.meloflow.app.domain.model.DownloadState.QUEUED &&
            d.state != com.meloflow.app.domain.model.DownloadState.DOWNLOADING
        ) return false
        update(mediaId) { it.copy(state = com.meloflow.app.domain.model.DownloadState.FAILED, failure = failure) }
        return true
    }

    override suspend fun delete(mediaId: String) { map.value = map.value - mediaId }
}
