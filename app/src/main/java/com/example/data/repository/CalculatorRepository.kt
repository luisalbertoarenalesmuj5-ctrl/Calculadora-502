package com.example.data.repository

import com.example.data.local.CalcHistoryDao
import com.example.data.local.CalcHistoryEntity
import kotlinx.coroutines.flow.Flow

class CalculatorRepository(private val dao: CalcHistoryDao) {
    val history: Flow<List<CalcHistoryEntity>> = dao.observeHistory()

    suspend fun saveCalculation(expression: String, result: String) {
        dao.insert(CalcHistoryEntity(expression = expression, result = result))
    }

    suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearHistory() {
        dao.clearAll()
    }
}
