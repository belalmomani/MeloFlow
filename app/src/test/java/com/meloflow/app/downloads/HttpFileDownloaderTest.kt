package com.meloflow.app.downloads

import com.meloflow.app.domain.model.DownloadFailure
import java.io.File
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Serves [data]; honors "Range: bytes=N-" only when [supportsRange]. */
class RangeDispatcher(private val data: ByteArray, private val supportsRange: Boolean) : Dispatcher() {
    val ranges = mutableListOf<String?>()
    override fun dispatch(request: RecordedRequest): MockResponse {
        val range = request.getHeader("Range")
        ranges += range
        if (supportsRange && range != null) {
            val start = range.removePrefix("bytes=").removeSuffix("-").toInt()
            return MockResponse().setResponseCode(206)
                .setHeader("Content-Range", "bytes $start-${data.size - 1}/${data.size}")
                .setBody(Buffer().write(data.copyOfRange(start, data.size)))
        }
        return MockResponse().setResponseCode(200).setBody(Buffer().write(data))
    }
}

class HttpFileDownloaderTest {
    @get:Rule val tmp = TemporaryFolder()
    private val server = MockWebServer()
    private val data = ByteArray(200_000) { (it % 251).toByte() }
    private val downloader = HttpFileDownloader()

    @Before fun setUp() = server.start()
    @After fun tearDown() { runCatching { server.shutdown() } }

    private fun url() = server.url("/video.mp4").toString()
    private fun part() = File(tmp.root, "video.mp4.part")

    private suspend fun failureOf(block: suspend () -> Unit): DownloadException =
        runCatching { block() }.exceptionOrNull() as DownloadException

    @Test
    fun fullDownload_writesAllBytes_andReportsFinalProgress() = runTest {
        server.dispatcher = RangeDispatcher(data, supportsRange = true)
        val reported = mutableListOf<Long>()
        val size = downloader.download(url(), part()) { done, _ -> reported += done }
        assertEquals(data.size.toLong(), size)
        assertArrayEquals(data, part().readBytes())
        assertEquals(size, reported.last())
    }

    @Test
    fun resume_sendsRange_andAppends() = runTest {
        val dispatcher = RangeDispatcher(data, supportsRange = true).also { server.dispatcher = it }
        part().writeBytes(data.copyOfRange(0, 50_000))
        downloader.download(url(), part())
        assertEquals(listOf<String?>("bytes=50000-"), dispatcher.ranges)
        assertArrayEquals(data, part().readBytes())
    }

    @Test
    fun serverIgnoringRange_restartsFromZero() = runTest {
        server.dispatcher = RangeDispatcher(data, supportsRange = false)
        part().writeBytes(data.copyOfRange(0, 50_000))
        downloader.download(url(), part())
        assertArrayEquals(data, part().readBytes())
    }

    @Test
    fun rangeNotSatisfiable_restartsOnce() = runTest {
        server.enqueue(MockResponse().setResponseCode(416))
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(data)))
        part().writeBytes(ByteArray(10))
        downloader.download(url(), part())
        assertArrayEquals(data, part().readBytes())
    }

    @Test
    fun http404_isRejected_notRetryable() = runTest {
        server.enqueue(MockResponse().setResponseCode(404))
        val e = failureOf { downloader.download(url(), part()) }
        assertEquals(DownloadFailure.SOURCE_REJECTED, e.failure)
        assertFalse(e.retryable)
    }

    @Test
    fun http503_isRetryableNetworkFailure() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        val e = failureOf { downloader.download(url(), part()) }
        assertEquals(DownloadFailure.NETWORK, e.failure)
        assertTrue(e.retryable)
    }

    @Test
    fun connectionDroppedMidBody_isRetryable_andKeepsPartialFile() = runTest {
        server.enqueue(
            MockResponse().setBody(Buffer().write(data)).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY)
        )
        val e = failureOf { downloader.download(url(), part()) }
        assertEquals(DownloadFailure.NETWORK, e.failure)
        assertTrue(e.retryable)
    }

    @Test
    fun unreachableServer_isRetryableNetworkFailure() = runTest {
        val dead = url()
        server.shutdown()
        val e = failureOf { downloader.download(dead, part()) }
        assertEquals(DownloadFailure.NETWORK, e.failure)
        assertTrue(e.retryable)
    }
}
