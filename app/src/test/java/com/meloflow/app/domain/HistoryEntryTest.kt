package com.meloflow.app.domain

import com.meloflow.app.domain.model.HistoryEntry
import com.meloflow.app.domain.model.MediaItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryEntryTest {
    private val item = MediaItem(id = "1", title = "t", artist = "a", sourceId = "s")
    private fun entry(position: Long, duration: Long) = HistoryEntry(item, 0L, position, duration)

    @Test fun veryShortWatch_isNotResumable() = assertFalse(entry(2_000, 100_000).isResumable)
    @Test fun midway_isResumable() = assertTrue(entry(50_000, 100_000).isResumable)
    @Test fun nearlyFinished_isNotResumable() = assertFalse(entry(96_000, 100_000).isResumable)
    @Test fun unknownDuration_withProgress_isResumable() = assertTrue(entry(30_000, 0).isResumable)
}
