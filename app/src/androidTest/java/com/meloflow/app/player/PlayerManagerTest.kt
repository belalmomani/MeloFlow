package com.meloflow.app.player

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.meloflow.app.domain.model.HistoryEntry
import com.meloflow.app.domain.model.InteractionType
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.PlaybackSource
import com.meloflow.app.domain.model.Playlist
import com.meloflow.app.domain.repository.LibraryRepository
import com.meloflow.app.domain.repository.RecommendationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private class NoOpRecommendations : RecommendationRepository {
    override fun ranked(candidates: List<MediaItem>): Flow<List<MediaItem>> = flowOf(candidates)
    override suspend fun record(item: MediaItem, type: InteractionType, watchedMs: Long) = Unit
    override suspend fun clearHistory() = Unit
}

private class NoOpLibrary : LibraryRepository {
    override fun favoriteIds() = MutableStateFlow(emptySet<String>())
    override fun favorites() = MutableStateFlow(emptyList<MediaItem>())
    override suspend fun toggleFavorite(item: MediaItem) = false
    override fun history() = MutableStateFlow(emptyList<HistoryEntry>())
    override suspend fun recordProgress(item: MediaItem, positionMs: Long, durationMs: Long) = Unit
    override suspend fun clearHistory() = Unit
    override fun playlists() = MutableStateFlow(emptyList<Playlist>())
    override fun playlist(id: Long) = MutableStateFlow<Playlist?>(null)
    override fun playlistItems(id: Long) = MutableStateFlow(emptyList<MediaItem>())
    override suspend fun createPlaylist(name: String) = 0L
    override suspend fun renamePlaylist(id: Long, name: String) = Unit
    override suspend fun deletePlaylist(id: Long) = Unit
    override suspend fun addToPlaylist(playlistId: Long, item: MediaItem) = true
    override suspend fun removeFromPlaylist(playlistId: Long, mediaId: String) = Unit
    override suspend fun searchLocal(query: String) = emptyList<MediaItem>()
}

/** Needs a device/emulator: ExoPlayer is created for real. No network is required (or wanted). */
@RunWith(AndroidJUnit4::class)
class PlayerManagerTest {
    private lateinit var manager: PlayerManager
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    private fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    private fun item(id: String, uri: String?) = MediaItem(
        id = id, title = id, artist = "a", sourceId = "s",
        playbackSource = uri?.let { PlaybackSource.Url(it, "video/mp4") }
    )

    private fun waitFor(timeoutMs: Long = 20_000, condition: () -> Boolean) {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (condition()) return
            Thread.sleep(100)
        }
        throw AssertionError("Condition not met within ${timeoutMs}ms; state=${manager.state.value}")
    }

    @Before fun setUp() = onMain { manager = PlayerManager(context, NoOpRecommendations(), NoOpLibrary()) }
    @After fun tearDown() = onMain { manager.close() }

    @Test
    fun itemWithoutSource_showsNoSourceError_andCreatesNoPlayer() {
        onMain { manager.play(item("x", null)) }
        val s = manager.state.value
        assertEquals(PlaybackStatus.ERROR, s.status)
        assertEquals(PlaybackError.NO_SOURCE, s.error)
        assertNull(manager.player)
    }

    @Test
    fun unreachableSource_endsInErrorState() {
        onMain { manager.play(item("bad", "https://does-not-exist.invalid/video.mp4")) }
        waitFor { manager.state.value.status == PlaybackStatus.ERROR }
        assertNotNull(manager.state.value.error)
        assertTrue(manager.state.value.error != PlaybackError.NO_SOURCE)
    }

    @Test
    fun playingSameItemAgain_reusesTheSamePlayer() {
        val a = item("a", "https://does-not-exist.invalid/a.mp4")
        onMain { manager.play(a) }
        val first = manager.player
        assertNotNull(first)
        onMain { manager.play(a) }
        assertSame(first, manager.player)
    }

    @Test
    fun close_resetsStateAndReleasesThePlayer() {
        onMain { manager.play(item("a", "https://does-not-exist.invalid/a.mp4")) }
        onMain { manager.close() }
        assertEquals(PlaybackUiState(), manager.state.value)
        waitFor(5_000) { manager.player == null }
    }
}
