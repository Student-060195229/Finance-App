package com.example.data

import kotlinx.coroutines.flow.Flow

class FinanceRepository(private val historyDao: CalculationHistoryDao) {
    val allHistory: Flow<List<CalculationHistory>> = historyDao.getAllHistory()
    val bookmarks: Flow<List<CalculationHistory>> = historyDao.getBookmarks()

    suspend fun insert(history: CalculationHistory): Long {
        return historyDao.insertHistory(history)
    }

    suspend fun delete(id: Long) {
        historyDao.deleteHistory(id)
    }

    suspend fun toggleBookmark(id: Long, isBookmarked: Boolean) {
        historyDao.updateBookmarkStatus(id, isBookmarked)
    }

    suspend fun clearAll() {
        historyDao.clearHistory()
    }
}
