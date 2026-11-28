package com.meloflow.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.meloflow.app.data.local.AppDatabase
import com.meloflow.app.data.local.FavoriteEntity
import com.meloflow.app.data.local.MediaItemEntity
import com.meloflow.app.data.local.PlaylistEntity
import com.meloflow.app.data.local.PlaylistItemEntity
import com.meloflow.app.data.local.SearchHistoryEntity
import com.meloflow.app.data.local.WatchHistoryEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Instrumented (needs a device/emulator). */
@RunWith(AndroidJUnit4::class)
class LibraryDaoTest {
    private lateinit var db: AppDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After fun tearDown() = db.close()

    private fun media(id: String, title: String = id) = MediaItemEntity(id, title, "artist", null, null, "NONE", "g", "s")

    @Test
    fun favorites_joinAndOrderNewestFirst() = runBlocking {
        val dao = db.libraryDao()
        dao.upsertMedia(media("a")); dao.upsertMedia(media("b"))
        dao.insertFavorite(FavoriteEntity("a", 1)); dao.insertFavorite(FavoriteEntity("b", 2))
        assertEquals(listOf("b", "a"), dao.observeFavorites().first().map { it.id })
        dao.deleteFavorite("b")
        assertEquals(listOf("a"), dao.observeFavoriteIds().first())
    }

    @Test
    fun history_isUpsertedPerItem_andClearable() = runBlocking {
        val dao = db.libraryDao()
        dao.upsertMedia(media("a"))
        dao.upsertHistory(WatchHistoryEntity("a", 1, 1_000, 10_000))
        dao.upsertHistory(WatchHistoryEntity("a", 2, 5_000, 10_000))
        val rows = dao.observeHistory().first()
        assertEquals(1, rows.size)
        assertEquals(5_000L, rows[0].positionMs)
        dao.clearHistory()
        assertEquals(0, dao.observeHistory().first().size)
    }

    @Test
    fun playlist_itemsKeepOrder_ignoreDuplicates_andCascadeOnDelete() = runBlocking {
        val dao = db.libraryDao()
        dao.upsertMedia(media("a")); dao.upsertMedia(media("b"))
        val id = dao.insertPlaylist(PlaylistEntity(name = "p", createdAt = 1, updatedAt = 1))
        assertEquals(0, dao.nextPosition(id))
        dao.insertPlaylistItem(PlaylistItemEntity(id, "a", 0, 1))
        dao.insertPlaylistItem(PlaylistItemEntity(id, "b", dao.nextPosition(id), 2))
        assertEquals(-1L, dao.insertPlaylistItem(PlaylistItemEntity(id, "a", 5, 3)))
        assertEquals(listOf("a", "b"), dao.observePlaylistItems(id).first().map { it.id })
        assertEquals(2, dao.observePlaylists().first().single().itemCount)
        dao.deletePlaylist(id)
        assertEquals(0, dao.observePlaylistItems(id).first().size)
    }

    @Test
    fun localSearch_matchesTitleOrArtist() = runBlocking {
        val dao = db.libraryDao()
        dao.upsertMedia(media("a", "Moonlight")); dao.upsertMedia(media("b", "Sunrise"))
        assertEquals(listOf("a"), dao.searchLocal("moon").map { it.id })
    }

    @Test
    fun searchHistory_recentFirst_trimAndClear() = runBlocking {
        val dao = db.searchHistoryDao()
        (1..5).forEach { dao.upsert(SearchHistoryEntity("t$it", it.toLong())) }
        assertEquals(listOf("t5", "t4"), dao.observeRecent(2).first())
        dao.trimTo(3)
        assertEquals(listOf("t5", "t4", "t3"), dao.observeRecent(10).first())
        dao.clear()
        assertEquals(0, dao.observeRecent(10).first().size)
    }
}
