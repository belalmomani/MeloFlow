package com.meloflow.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.meloflow.app.data.local.AppDatabase
import com.meloflow.app.data.local.DownloadEntity
import com.meloflow.app.data.local.MediaItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented (needs a device/emulator). */
@RunWith(AndroidJUnit4::class)
class DownloadDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After fun tearDown() = db.close()

    private suspend fun seed(state: String = "QUEUED") {
        db.libraryDao().upsertMedia(MediaItemEntity("m1", "t", "a", null, null, "NONE", "", "s"))
        db.downloadDao().upsert(DownloadEntity("m1", "original", null, "https://x/v.mp4", state, 0, null, null, "/f.mp4", 1, 1))
    }

    @Test
    fun observeAll_joinsMediaSnapshot() = runBlocking {
        seed()
        val row = db.downloadDao().observeAll().first().single()
        assertEquals("t", row.media.title)
        assertEquals("QUEUED", row.download.state)
    }

    @Test
    fun transition_isCompareAndSet() = runBlocking {
        seed("PAUSED")
        val dao = db.downloadDao()
        assertEquals(0, dao.transition("m1", "DOWNLOADING", listOf("QUEUED"), null, 2))
        assertEquals(1, dao.transition("m1", "QUEUED", listOf("PAUSED", "FAILED"), null, 3))
        assertEquals("QUEUED", dao.get("m1")!!.download.state)
    }

    @Test
    fun progress_isAppliedOnlyWhileDownloading() = runBlocking {
        seed("PAUSED")
        val dao = db.downloadDao()
        assertEquals(0, dao.updateProgress("m1", 500, 1000, 2))
        dao.transition("m1", "DOWNLOADING", listOf("PAUSED"), null, 3)
        assertEquals(1, dao.updateProgress("m1", 500, 1000, 4))
        assertEquals(500L, dao.get("m1")!!.download.downloadedBytes)
    }

    @Test
    fun completeAndFail_respectCurrentState() = runBlocking {
        seed("DOWNLOADING")
        val dao = db.downloadDao()
        assertEquals(1, dao.markFailed("m1", "NETWORK", 2))
        assertEquals(0, dao.markFailed("m1", "UNKNOWN", 3)) // already FAILED
        dao.transition("m1", "CANCELLED", listOf("FAILED"), null, 4)
        assertEquals(0, dao.markCompleted("m1", 10, 5)) // cancelled downloads cannot complete
    }
}
