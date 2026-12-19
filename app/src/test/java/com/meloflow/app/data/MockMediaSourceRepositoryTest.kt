package com.meloflow.app.data

import com.meloflow.app.data.repository.MockMediaSourceRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MockMediaSourceRepositoryTest {
    private val repo = MockMediaSourceRepository()

    @Test
    fun isFlaggedAsDemo() = assertTrue(repo.isDemo)

    @Test
    fun featured_hasUniqueIds_andEveryItemCarriesSourceId() = runTest {
        val items = repo.getFeatured().getOrThrow()
        assertTrue(items.isNotEmpty())
        assertEquals(items.size, items.map { it.id }.toSet().size)
        assertTrue(items.all { it.sourceId == MockMediaSourceRepository.SOURCE_ID })
    }

    @Test
    fun itemsWithoutPlaybackSource_neverAllowDownload() = runTest {
        val noSource = repo.getFeatured().getOrThrow().filter { it.playbackSource == null }
        assertTrue(noSource.isNotEmpty())
        assertTrue(noSource.none { it.isDownloadAllowed })
    }

    @Test
    fun search_matchesTitleOrArtist_caseInsensitive_andBlankIsEmpty() = runTest {
        assertEquals(listOf("demo-bipbop"), repo.search("BIPBOP").getOrThrow().map { it.id })
        assertTrue(repo.search("blender").getOrThrow().size >= 2)
        assertTrue(repo.search("   ").getOrThrow().isEmpty())
        assertTrue(repo.search("zzz-no-match").getOrThrow().isEmpty())
    }

    @Test
    fun search_matchesGenreLabels_inBothLanguages() = runTest {
        assertTrue(repo.search("Tarab").getOrThrow().any { it.id == "demo-ar-1" })
        assertTrue(repo.search("العود").getOrThrow().any { it.id == "demo-ar-2" })
    }

    @Test
    fun getByIds_returnsOnlyKnownIds() = runTest {
        val items = repo.getByIds(listOf("demo-bbb", "missing", "demo-bipbop")).getOrThrow()
        assertEquals(setOf("demo-bbb", "demo-bipbop"), items.map { it.id }.toSet())
    }

    @Test
    fun downloadOptions_onlyForAuthorizedPlayableItems() = runTest {
        val clip = repo.getById("demo-bbb").getOrThrow()!!
        val options = repo.getDownloadOptions(clip).getOrThrow()
        assertEquals(1, options.size)
        assertEquals("original", options.single().id)
        assertTrue(options.single().uri.startsWith("https://"))
        val hls = repo.getById("demo-bbb-hls").getOrThrow()!!
        assertTrue("HLS streams are not single files", repo.getDownloadOptions(hls).getOrThrow().isEmpty())
        val noSource = repo.getById("demo-ar-1").getOrThrow()!!
        assertTrue(repo.getDownloadOptions(noSource).getOrThrow().isEmpty())
    }

    @Test
    fun pastedHttpsLink_becomesPlayableTestItem_neverDownloadable() = runTest {
        val item = repo.search("https://example.org/audio/song.mp3").getOrThrow().single()
        val source = item.playbackSource as com.meloflow.app.domain.model.PlaybackSource.Url
        assertEquals("https://example.org/audio/song.mp3", source.uri)
        assertEquals("audio/mpeg", source.mimeType)
        assertFalse(item.isDownloadAllowed)
        assertTrue(repo.getDownloadOptions(item).getOrThrow().isEmpty())
    }

    @Test
    fun plainHttpLink_isNotTreatedAsPlayable() = runTest {
        assertTrue(repo.search("http://example.org/song.mp3").getOrThrow().isEmpty())
    }

    @Test
    fun getById_returnsItemOrNull() = runTest {
        assertNotNull(repo.getById("demo-bbb").getOrThrow())
        assertNull(repo.getById("missing").getOrThrow())
    }

    @Test
    fun searchArtists_returnsDistinctMatches() = runTest {
        val artists = repo.searchArtists("blender").getOrThrow()
        assertEquals(1, artists.size)
        assertFalse(repo.searchArtists("").getOrThrow().isNotEmpty())
    }
}
