package com.meloflow.app.downloads

import com.meloflow.app.domain.model.DownloadOption
import com.meloflow.app.domain.model.DownloadState
import com.meloflow.app.domain.model.MediaItem
import com.meloflow.app.testing.FakeDownloadRepository
import com.meloflow.app.testing.FakeMediaSourceRepository
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private class FakeScheduler : DownloadScheduler {
    val scheduled = mutableListOf<String>()
    val cancelled = mutableListOf<String>()
    override fun schedule(mediaId: String) { scheduled += mediaId }
    override fun cancel(mediaId: String) { cancelled += mediaId }
}

private class FakeStorage(private val dir: File) : DownloadStorage {
    override fun targetFor(mediaId: String, optionId: String) = File(dir, "$mediaId-$optionId.mp4")
    override fun delete(path: String) { File(path).delete(); File("$path.part").delete() }
}

class DownloadManagerTest {
    @get:Rule val tmp = TemporaryFolder()
    private val repo = FakeDownloadRepository()
    private val scheduler = FakeScheduler()
    private val item = MediaItem(id = "m1", title = "t", artist = "a", sourceId = "s")
    private val option = DownloadOption("original", null, "https://example.test/v.mp4", null)

    private fun manager(source: FakeMediaSourceRepository = FakeMediaSourceRepository()) =
        DownloadManager(repo, source, scheduler, FakeStorage(tmp.root))

    @Test
    fun start_enqueuesAndSchedules() = runTest {
        manager().start(item, option)
        val d = repo.get("m1")!!
        assertEquals(DownloadState.QUEUED, d.state)
        assertEquals(File(tmp.root, "m1-original.mp4").absolutePath, d.filePath)
        assertEquals(listOf("m1"), scheduler.scheduled)
    }

    @Test
    fun start_ignoredWhileActiveOrCompleted() = runTest {
        val m = manager()
        m.start(item, option)
        m.start(item, option)
        assertEquals(1, scheduler.scheduled.size)
        repo.markCompleted("m1", 10)
        m.start(item, option)
        assertEquals(1, scheduler.scheduled.size)
    }

    @Test
    fun pause_thenResume() = runTest {
        val m = manager()
        m.start(item, option)
        repo.transition("m1", DownloadState.DOWNLOADING, setOf(DownloadState.QUEUED))
        m.pause("m1")
        assertEquals(DownloadState.PAUSED, repo.get("m1")!!.state)
        assertEquals(listOf("m1"), scheduler.cancelled)
        m.resume("m1")
        assertEquals(DownloadState.QUEUED, repo.get("m1")!!.state)
        assertEquals(2, scheduler.scheduled.size)
    }

    @Test
    fun resume_ignoredForCompleted() = runTest {
        val m = manager()
        m.start(item, option)
        repo.markCompleted("m1", 10)
        m.resume("m1")
        assertEquals(DownloadState.COMPLETED, repo.get("m1")!!.state)
        assertEquals(1, scheduler.scheduled.size)
    }

    @Test
    fun cancel_marksCancelled_andDeletesPartialFile() = runTest {
        val m = manager()
        m.start(item, option)
        val part = File(repo.get("m1")!!.filePath + ".part").also { it.writeText("partial") }
        m.cancel("m1")
        assertEquals(DownloadState.CANCELLED, repo.get("m1")!!.state)
        assertFalse(part.exists())
        assertTrue("m1" in scheduler.cancelled)
    }

    @Test
    fun delete_removesRecordAndFile() = runTest {
        val m = manager()
        m.start(item, option)
        val file = File(repo.get("m1")!!.filePath).also { it.writeText("data") }
        repo.markCompleted("m1", 4)
        m.delete("m1")
        assertEquals(null, repo.get("m1"))
        assertFalse(file.exists())
    }

    @Test
    fun options_comeOnlyFromTheMediaSource() = runTest {
        assertTrue(manager().optionsFor(item).getOrThrow().isEmpty())
        val withOptions = FakeMediaSourceRepository(downloadOptions = Result.success(listOf(option)))
        assertEquals(listOf(option), manager(withOptions).optionsFor(item).getOrThrow())
    }
}
