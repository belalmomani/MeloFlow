package com.meloflow.app.downloads

import com.meloflow.app.domain.model.Download
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.domain.model.PlaybackSource
import com.meloflow.app.ui.downloads.formatBytes
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadModelTest {
    private val item = MediaItem(id = "1", title = "t", artist = "a", sourceId = "s")
    private fun download(state: DownloadState, done: Long = 0, total: Long? = null) =
        Download("1", item, "original", null, "https://x/v.mp4", state, done, total, null, "/data/1.mp4", 0)

    @Test fun progress_isNullWithoutTotal() = assertNull(download(DownloadState.DOWNLOADING, 10).progress)
    @Test fun progress_isFraction() = assertEquals(0.5f, download(DownloadState.DOWNLOADING, 50, 100).progress!!, 0f)

    @Test
    fun playableItem_onlyWhenCompleted_andPointsAtLocalFile() {
        assertNull(download(DownloadState.PAUSED).toPlayableItem())
        val playable = download(DownloadState.COMPLETED).toPlayableItem()
        assertNotNull(playable)
        assertEquals("file:///data/1.mp4", (playable!!.playbackSource as PlaybackSource.Url).uri)
    }

    @Test
    fun formatBytes_scalesUnits() {
        assertEquals("512 B", formatBytes(512, Locale.US))
        assertEquals("1.0 KB", formatBytes(1024, Locale.US))
        assertEquals("1.5 MB", formatBytes(1_572_864, Locale.US))
    }
}
