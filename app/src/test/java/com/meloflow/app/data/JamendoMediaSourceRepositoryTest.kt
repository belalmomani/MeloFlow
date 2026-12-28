package com.meloflow.app.data

import com.meloflow.app.data.repository.JamendoMediaSourceRepository
import com.meloflow.app.data.repository.ccLicenseName
import com.meloflow.app.domain.model.MediaLanguage
import com.meloflow.app.domain.model.PlaybackSource
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class JamendoMediaSourceRepositoryTest {
    private val server = MockWebServer()
    @Before fun setUp() = server.start()
    @After fun tearDown() { runCatching { server.shutdown() } }

    private fun repo(clientId: String = "test-id") =
        JamendoMediaSourceRepository(clientId, server.url("/v3.0").toString().trimEnd('/'))

    private fun track(
        id: String = "1532771",
        lang: String = "en",
        vocal: String = "vocal",
        allowed: Boolean = true
    ) = """
        {"id":"$id","name":"Moon Song","duration":199,"artist_name":"Some Artist",
         "license_ccurl":"https://creativecommons.org/licenses/by-nc-sa/3.0/",
         "audio":"https://prod.storage.test/?trackid=$id&format=mp31",
         "audiodownload":"https://prod.storage.test/download/track/$id/mp32/",
         "audiodownload_allowed":$allowed,"image":"https://img.test/$id.jpg",
         "musicinfo":{"vocalinstrumental":"$vocal","lang":"$lang","tags":{"genres":["electronic","unknowngenre"]}}}
    """.trimIndent()

    private fun ok(vararg tracks: String) = MockResponse().setBody(
        """{"headers":{"status":"success","code":0,"error_message":""},"results":[${tracks.joinToString(",")}]}"""
    )

    @Test
    fun search_mapsTracksToMediaItems_andSendsClientIdAndQuery() = runTest {
        server.enqueue(ok(track()))
        val item = repo().search("moon light").getOrThrow().single()
        assertEquals("1532771", item.id)
        assertEquals("Moon Song", item.title)
        assertEquals("Some Artist", item.artist)
        assertEquals(199_000L, item.durationMs)
        assertEquals("https://img.test/1532771.jpg", item.thumbnailUrl)
        assertEquals(MediaLanguage.FOREIGN, item.language)
        assertEquals(listOf("electronic"), item.genreIds) // unknown tags are dropped
        assertTrue(item.isDownloadAllowed)
        assertEquals("CC BY-NC-SA 3.0", item.licenseInformation!!.name)
        val source = item.playbackSource as PlaybackSource.Url
        assertEquals("audio/mpeg", source.mimeType)
        val path = server.takeRequest().path!!
        assertTrue(path, path.startsWith("/v3.0/tracks/?"))
        assertTrue(path, "client_id=test-id" in path)
        assertTrue(path, "search=moon+light" in path)
    }

    @Test
    fun languageAndInstrumentalMapping() = runTest {
        server.enqueue(ok(track(id = "1", lang = "ar"), track(id = "2", vocal = "instrumental", lang = "")))
        val items = repo().getFeatured().getOrThrow()
        assertEquals(MediaLanguage.ARABIC, items[0].language)
        assertEquals(MediaLanguage.NONE, items[1].language)
        assertTrue("instrumental" in items[1].genreIds)
    }

    @Test
    fun apiErrorInsideA200Response_isAFailure() = runTest {
        server.enqueue(MockResponse().setBody("""{"headers":{"status":"failed","code":5,"error_message":"invalid client_id"},"results":[]}"""))
        val r = repo().search("x1")
        assertTrue(r.isFailure)
        assertEquals("invalid client_id", r.exceptionOrNull()!!.message)
    }

    @Test
    fun httpError_isAFailure() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        assertTrue(repo().search("x1").isFailure)
    }

    @Test
    fun notConfigured_failsWithoutAnyRequest() = runTest {
        val r = repo(clientId = "")
        assertFalse(r.isConfigured)
        assertTrue(r.search("moon").isFailure)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun getByIds_sendsPlusSeparatedNumericIds_andIgnoresOthers() = runTest {
        server.enqueue(ok(track(id = "11"), track(id = "22")))
        val items = repo().getByIds(listOf("11", "22", "demo-bbb")).getOrThrow()
        assertEquals(2, items.size)
        val path = server.takeRequest().path!!
        assertTrue(path, "id=11+22" in path)
    }

    @Test
    fun downloadOptions_onlyWhenTheApiAllowsIt() = runTest {
        server.enqueue(ok(track(allowed = true))) // response for getFeatured
        val item = repo().getFeatured().getOrThrow().first()
        server.enqueue(ok(track(allowed = true))) // response for getDownloadOptions
        val options = repo().getDownloadOptions(item).getOrThrow()
        assertEquals(1, options.size)
        assertTrue(options.single().uri.contains("/download/track/"))

        server.enqueue(ok(track(allowed = false)))
        assertTrue(repo().getDownloadOptions(item).getOrThrow().isEmpty())
    }

    @Test
    fun searchArtists_parsesNamesAndImages() = runTest {
        server.enqueue(MockResponse().setBody(
            """{"headers":{"status":"success","code":0,"error_message":""},"results":[{"id":"9","name":"Moon Band","image":"https://img.test/a.jpg"}]}"""
        ))
        val artist = repo().searchArtists("moon").getOrThrow().single()
        assertEquals("Moon Band", artist.name)
        assertEquals("https://img.test/a.jpg", artist.imageUrl)
        assertTrue("namesearch=moon" in server.takeRequest().path!!)
    }

    @Test
    fun ccLicenseName_isReadable() {
        assertEquals("CC BY 4.0", ccLicenseName("http://creativecommons.org/licenses/by/4.0/"))
        assertEquals("Creative Commons", ccLicenseName(""))
    }
}
