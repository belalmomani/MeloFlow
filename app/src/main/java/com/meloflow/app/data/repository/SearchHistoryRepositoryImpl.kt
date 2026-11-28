package com.meloflow.app.data.repository

import com.meloflow.app.data.local.SearchHistoryDao
import com.meloflow.app.data.local.SearchHistoryEntity
import com.meloflow.app.domain.Clock
import com.meloflow.app.domain.repository.SearchHistoryRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SearchHistoryRepositoryImpl @Inject constructor(
    private val dao: SearchHistoryDao,
    private val clock: Clock
) : SearchHistoryRepository {

    override fun recent(limit: Int): Flow<List<String>> = dao.observeRecent(limit)

    override suspend fun add(query: String) {
        val term = query.trim()
        if (term.isEmpty()) return
        dao.upsert(SearchHistoryEntity(term, clock.nowMs()))
        dao.trimTo(MAX_ROWS)
    }

    override suspend fun remove(query: String) = dao.delete(query)

    override suspend fun clear() = dao.clear()

    private companion object {
        const val MAX_ROWS = 50
    }
}
