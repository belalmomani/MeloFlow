package com.meloflow.app.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Upsert
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("SELECT term FROM search_history ORDER BY lastUsedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<String>>

    @Query("DELETE FROM search_history WHERE term = :term")
    suspend fun delete(term: String)

    @Query("DELETE FROM search_history")
    suspend fun clear()

    @Query(
        "DELETE FROM search_history WHERE term NOT IN " +
            "(SELECT term FROM search_history ORDER BY lastUsedAt DESC LIMIT :keep)"
    )
    suspend fun trimTo(keep: Int)
}
