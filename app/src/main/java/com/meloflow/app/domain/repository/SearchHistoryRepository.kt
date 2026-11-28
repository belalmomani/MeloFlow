package com.meloflow.app.domain.repository

import kotlinx.coroutines.flow.Flow

interface SearchHistoryRepository {
    /** Most recent first. */
    fun recent(limit: Int): Flow<List<String>>
    suspend fun add(query: String)
    suspend fun remove(query: String)
    suspend fun clear()
}
