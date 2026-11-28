package com.meloflow.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Transaction
    @Query("SELECT * FROM downloads ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DownloadWithMedia>>

    @Transaction
    @Query("SELECT * FROM downloads WHERE mediaId = :mediaId")
    suspend fun get(mediaId: String): DownloadWithMedia?

    @Upsert
    suspend fun upsert(entity: DownloadEntity)

    @Query(
        "UPDATE downloads SET state = :to, failure = :failure, updatedAt = :now " +
            "WHERE mediaId = :mediaId AND state IN (:from)"
    )
    suspend fun transition(mediaId: String, to: String, from: List<String>, failure: String?, now: Long): Int

    @Query(
        "UPDATE downloads SET downloadedBytes = :downloaded, totalBytes = :total, updatedAt = :now " +
            "WHERE mediaId = :mediaId AND state = 'DOWNLOADING'"
    )
    suspend fun updateProgress(mediaId: String, downloaded: Long, total: Long?, now: Long): Int

    @Query(
        "UPDATE downloads SET state = 'COMPLETED', downloadedBytes = :bytes, totalBytes = :bytes, " +
            "failure = NULL, updatedAt = :now " +
            "WHERE mediaId = :mediaId AND state IN ('QUEUED', 'DOWNLOADING', 'PAUSED')"
    )
    suspend fun markCompleted(mediaId: String, bytes: Long, now: Long): Int

    @Query(
        "UPDATE downloads SET state = 'FAILED', failure = :failure, updatedAt = :now " +
            "WHERE mediaId = :mediaId AND state IN ('QUEUED', 'DOWNLOADING')"
    )
    suspend fun markFailed(mediaId: String, failure: String, now: Long): Int

    @Query("DELETE FROM downloads WHERE mediaId = :mediaId")
    suspend fun delete(mediaId: String)
}
