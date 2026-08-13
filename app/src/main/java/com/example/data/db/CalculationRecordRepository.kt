package com.example.data.db

import kotlinx.coroutines.flow.Flow

class CalculationRecordRepository(private val dao: CalculationRecordDao) {
    val allRecords: Flow<List<CalculationRecordEntity>> = dao.getAllRecords()

    suspend fun saveRecord(record: CalculationRecordEntity) {
        dao.insertRecord(record)
    }

    suspend fun deleteRecord(id: Long) {
        dao.deleteRecordById(id)
    }

    suspend fun clearAll() {
        dao.deleteAllRecords()
    }
}
