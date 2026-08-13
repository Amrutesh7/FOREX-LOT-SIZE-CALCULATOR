package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationRecordDao {
    @Query("SELECT * FROM calculation_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<CalculationRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: CalculationRecordEntity)

    @Query("DELETE FROM calculation_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)

    @Query("DELETE FROM calculation_records")
    suspend fun deleteAllRecords()
}
