package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_records")
data class CalculationRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val symbol: String,
    val direction: String,
    val accountBalance: Double,
    val accountCurrency: String,
    val riskPercent: Double,
    val riskAmount: Double,
    val entryPrice: Double,
    val stopLossPips: Double,
    val takeProfitPips: Double = 0.0,
    val recommendedLots: Double,
    val requiredMargin: Double,
    val riskToRewardRatio: Double = 0.0,
    val notes: String = ""
)
