package com.meloflow.app.downloads

import com.meloflow.app.domain.model.DownloadFailure
import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.downloads.DownloadExecutor.Outcome
import com.meloflow.app.testing.FakeDownloadRepository
import java.io.File
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadExecutorTest {
    @get:Rule val tmp = TemporaryFolder()
    private val server = MockWebServer()
    private val repo = FakeDownloadRepository()
    private val executor = DownloadExecutor(repo, HttpFileDownloader())
    private val item = MediaItem(id = "m1", title = "t", artist = "a", sourceId = "s")
    private val data = ByteArray(300_000) { (it % 199).toByte() }

    @Before fun setUp() = server.start()
    @After fun tearDown() { runCatching { server.shutdown() } }

    private suspend fun enqueue(): File {
        val file = File(tmp.root, "m1.mp4")
        repo.enqueue(item, DownloadOption("original", null, server.url("/v.mp4").toString(), null), file.absolutePath)
        return file
    }

    @Test
    fun success_completesAndMovesPartToFinalFile() = runTest {
        server.enqueue(MockResponse().setBody(Buffer().write(data)))
        val file = enqueue()
        assertEquals(Outcome.COMPLETED, executor.run("m1", attempt = 0))
        assertArrayEquals(data, file.readBytes())
        assertFalse(File(file.path + ".part").exists())
        val d = repo.get("m1")!!
        assertEquals(DownloadState.COMPLETED, d.state)
        assertEquals(data.size.toLong(), d.totalBytes)
    }

    @Test
    fun pausedDownload_isNotStarted() = runTest {
        enqueue()
        repo.transition("m1", DownloadState.PAUSED, setOf(DownloadState.QUEUED))
        assertEquals(Outcome.STOPPED, executor.run("m1", 0))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun networkError_retriesThenFails() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(MockResponse().setResponseCode(503))
        enqueue()
        assertEquals(Outcome.RETRY, executor.run("m1", attempt = 0))
        assertEquals(DownloadState.QUEUED, repo.get("m1")!!.state)
        assertEquals(Outcome.FAILED, executor.run("m1", attempt = DownloadExecutor.MAX_ATTEMPTS - 1))
        val d = repo.get("m1")!!
        assertEquals(DownloadState.FAILED, d.state)
        assertEquals(DownloadFailure.NETWORK, d.failure)
    }

    @Test
    fun sourceRejection_failsImmediately() = runTest {
        server.enqueue(MockResponse().setResponseCode(403))
        enqueue()
        assertEquals(Outcome.FAILED, executor.run("m1", 0))
        assertEquals(DownloadFailure.SOURCE_REJECTED, repo.get("m1")!!.failure)
    }

    @Test
    fun unknownDownload_isStopped() = runTest {
        assertEquals(Outcome.STOPPED, executor.run("missing", 0))
    }
}
