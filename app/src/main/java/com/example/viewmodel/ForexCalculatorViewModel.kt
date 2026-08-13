package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.CalculationRecordEntity
import com.example.data.db.CalculationRecordRepository
import com.example.engine.CurrencyConverter
import com.example.engine.ForexCalculatorEngine
import com.example.model.AccountInfo
import com.example.model.BrokerSettings
import com.example.model.CalculationResult
import com.example.model.InstrumentInfo
import com.example.model.RiskMode
import com.example.model.StopLossInfo
import com.example.model.StopLossMethod
import com.example.model.TakeProfitInfo
import com.example.model.TradeDirection
import com.example.model.TradingCostsInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ForexCalculatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CalculationRecordRepository(
        AppDatabase.getInstance(application).calculationRecordDao()
    )

    val savedRecords: StateFlow<List<CalculationRecordEntity>> = repository.allRecords
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Input States
    val accountInfo = MutableStateFlow(
        AccountInfo(
            balance = 10000.0,
            currency = "USD",
            riskMode = RiskMode.PERCENTAGE,
            riskPercent = 1.0,
            fixedRiskAmount = 100.0
        )
    )

    val instrumentInfo = MutableStateFlow(
        InstrumentInfo(
            symbol = "EUR/USD",
            baseCurrency = "EUR",
            quoteCurrency = "USD",
            entryPrice = 1.16500,
            direction = TradeDirection.BUY
        )
    )

    val stopLossInfo = MutableStateFlow(
        StopLossInfo(
            method = StopLossMethod.PIPS,
            stopPrice = 1.16200,
            pips = 30.0
        )
    )

    val takeProfitInfo = MutableStateFlow(
        TakeProfitInfo(
            enabled = true,
            method = StopLossMethod.PIPS,
            tpPrice = 1.17100,
            pips = 60.0
        )
    )

    val brokerSettings = MutableStateFlow(
        BrokerSettings(
            contractSize = 100000.0,
            minLot = 0.01,
            maxLot = 100.0,
            lotStep = 0.01,
            leverage = 100.0
        )
    )

    val tradingCostsInfo = MutableStateFlow(
        TradingCostsInfo(
            spreadPips = 1.0,
            commissionPerLot = 7.0,
            slippagePips = 0.0,
            includeCostsInRisk = false,
            includeSlippageBuffer = false,
            swapLongRate = -1.5,
            swapShortRate = 0.5,
            holdingDays = 1
        )
    )

    val ratesMap = MutableStateFlow(CurrencyConverter.DEFAULT_RATES)
    val rateSourceTimestamp = MutableStateFlow(formatCurrentTime())

    // Combined Calculation Result StateFlow
    val calculationResult: StateFlow<CalculationResult> = combine(
        accountInfo,
        instrumentInfo,
        stopLossInfo,
        takeProfitInfo,
        brokerSettings,
        tradingCostsInfo,
        ratesMap
    ) { flows ->
        val account = flows[0] as AccountInfo
        val instrument = flows[1] as InstrumentInfo
        val sl = flows[2] as StopLossInfo
        val tp = flows[3] as TakeProfitInfo
        val broker = flows[4] as BrokerSettings
        val costs = flows[5] as TradingCostsInfo
        @Suppress("UNCHECKED_CAST")
        val rates = flows[6] as Map<String, Double>

        ForexCalculatorEngine.calculate(
            account = account,
            instrument = instrument,
            stopLoss = sl,
            takeProfit = tp,
            broker = broker,
            tradingCosts = costs,
            ratesMap = rates
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CalculationResult()
    )

    fun selectPair(pairSymbol: String) {
        val (base, quote) = ForexCalculatorEngine.parsePair(pairSymbol)
        val defaultPrice = ratesMap.value[base + quote]
            ?: if (ratesMap.value.containsKey(quote + base) && ratesMap.value.getValue(quote + base) > 0) {
                1.0 / ratesMap.value.getValue(quote + base)
            } else when (pairSymbol) {
                "EUR/USD" -> 1.16500
                "GBP/USD" -> 1.35000
                "USD/JPY" -> 150.00
                "EUR/GBP" -> 0.86300
                "USD/INR" -> 85.00
                "XAU/USD" -> 2500.00
                else -> 1.0000
            }

        instrumentInfo.value = instrumentInfo.value.copy(
            symbol = pairSymbol,
            baseCurrency = base,
            quoteCurrency = quote,
            entryPrice = defaultPrice
        )

        // Update default Stop Loss price based on direction
        val pipSize = ForexCalculatorEngine.determinePipSize(pairSymbol, base, quote)
        val currentSlPips = stopLossInfo.value.pips
        val newSlPrice = if (instrumentInfo.value.direction == TradeDirection.BUY) {
            defaultPrice - (currentSlPips * pipSize)
        } else {
            defaultPrice + (currentSlPips * pipSize)
        }

        stopLossInfo.value = stopLossInfo.value.copy(stopPrice = newSlPrice)
    }

    fun updateAccountBalance(balance: Double) {
        accountInfo.value = accountInfo.value.copy(balance = balance)
    }

    fun updateAccountCurrency(currency: String) {
        accountInfo.value = accountInfo.value.copy(currency = currency.uppercase())
    }

    fun updateRiskMode(mode: RiskMode) {
        accountInfo.value = accountInfo.value.copy(riskMode = mode)
    }

    fun updateRiskPercent(percent: Double) {
        accountInfo.value = accountInfo.value.copy(riskPercent = percent)
    }

    fun updateFixedRiskAmount(amount: Double) {
        accountInfo.value = accountInfo.value.copy(fixedRiskAmount = amount)
    }

    fun updateTradeDirection(direction: TradeDirection) {
        instrumentInfo.value = instrumentInfo.value.copy(direction = direction)
        val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
        val slPips = stopLossInfo.value.pips
        val entry = instrumentInfo.value.entryPrice
        val newSlPrice = if (direction == TradeDirection.BUY) entry - (slPips * pipSize) else entry + (slPips * pipSize)
        stopLossInfo.value = stopLossInfo.value.copy(stopPrice = newSlPrice)
    }

    fun updateEntryPrice(price: Double) {
        instrumentInfo.value = instrumentInfo.value.copy(entryPrice = price)
        if (stopLossInfo.value.method == StopLossMethod.PIPS) {
            val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
            val slPips = stopLossInfo.value.pips
            val newSlPrice = if (instrumentInfo.value.direction == TradeDirection.BUY) price - (slPips * pipSize) else price + (slPips * pipSize)
            stopLossInfo.value = stopLossInfo.value.copy(stopPrice = newSlPrice)
        } else if (price > 0 && stopLossInfo.value.stopPrice > 0) {
            val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
            val pips = kotlin.math.abs(price - stopLossInfo.value.stopPrice) / pipSize
            stopLossInfo.value = stopLossInfo.value.copy(pips = pips)
        }
    }

    fun updateStopLossMethod(method: StopLossMethod) {
        stopLossInfo.value = stopLossInfo.value.copy(method = method)
    }

    fun updateStopLossPrice(price: Double) {
        val entry = instrumentInfo.value.entryPrice
        val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
        val computedPips = if (entry > 0 && price > 0 && pipSize > 0) kotlin.math.abs(entry - price) / pipSize else stopLossInfo.value.pips
        stopLossInfo.value = stopLossInfo.value.copy(stopPrice = price, pips = computedPips)
    }

    fun updateStopLossPips(pips: Double) {
        val entry = instrumentInfo.value.entryPrice
        val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
        val newSlPrice = if (instrumentInfo.value.direction == TradeDirection.BUY) entry - (pips * pipSize) else entry + (pips * pipSize)
        stopLossInfo.value = stopLossInfo.value.copy(pips = pips, stopPrice = newSlPrice)
    }

    fun updateTakeProfitEnabled(enabled: Boolean) {
        takeProfitInfo.value = takeProfitInfo.value.copy(enabled = enabled)
    }

    fun updateTakeProfitPrice(price: Double) {
        val entry = instrumentInfo.value.entryPrice
        val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
        val computedPips = if (entry > 0 && price > 0 && pipSize > 0) kotlin.math.abs(price - entry) / pipSize else takeProfitInfo.value.pips
        takeProfitInfo.value = takeProfitInfo.value.copy(tpPrice = price, pips = computedPips)
    }

    fun updateTakeProfitPips(pips: Double) {
        val entry = instrumentInfo.value.entryPrice
        val pipSize = ForexCalculatorEngine.determinePipSize(instrumentInfo.value.symbol, instrumentInfo.value.baseCurrency, instrumentInfo.value.quoteCurrency)
        val newTpPrice = if (instrumentInfo.value.direction == TradeDirection.BUY) entry + (pips * pipSize) else entry - (pips * pipSize)
        takeProfitInfo.value = takeProfitInfo.value.copy(pips = pips, tpPrice = newTpPrice)
    }

    fun updateContractPreset(contractSize: Double, minLot: Double = 0.01, lotStep: Double = 0.01) {
        brokerSettings.value = brokerSettings.value.copy(
            contractSize = contractSize,
            minLot = minLot,
            lotStep = lotStep
        )
    }

    fun updateLeverage(leverage: Double) {
        brokerSettings.value = brokerSettings.value.copy(leverage = leverage)
    }

    fun updateBrokerSettings(broker: BrokerSettings) {
        brokerSettings.value = broker
    }

    fun updateTradingCosts(costs: TradingCostsInfo) {
        tradingCostsInfo.value = costs
    }

    fun updateCustomRate(pairKey: String, newRate: Double) {
        val updated = ratesMap.value.toMutableMap()
        updated[pairKey.uppercase()] = newRate
        ratesMap.value = updated
        rateSourceTimestamp.value = "Manual update @ ${formatCurrentTime()}"
    }

    fun loadPresetScenario(scenarioId: Int) {
        when (scenarioId) {
            1 -> {
                // Test 1: $10,000, 1% Risk, EUR/USD, Entry 1.16500, SL 1.16200 (30 pips), 100k contract
                accountInfo.value = AccountInfo(balance = 10000.0, currency = "USD", riskMode = RiskMode.PERCENTAGE, riskPercent = 1.0)
                selectPair("EUR/USD")
                updateEntryPrice(1.16500)
                updateStopLossMethod(StopLossMethod.PRICE)
                updateStopLossPrice(1.16200)
                updateContractPreset(100000.0)
            }
            2 -> {
                // Test 2: $10,000, 1% Risk, USD/JPY, Price 150.00, SL 30 pips, 100k contract
                accountInfo.value = AccountInfo(balance = 10000.0, currency = "USD", riskMode = RiskMode.PERCENTAGE, riskPercent = 1.0)
                selectPair("USD/JPY")
                updateEntryPrice(150.00)
                updateStopLossMethod(StopLossMethod.PIPS)
                updateStopLossPips(30.0)
                updateContractPreset(100000.0)
            }
            3 -> {
                // Test 3: $10,000, 1% Risk, EUR/GBP, GBP/USD = 1.3500, SL 20 pips
                val currentRates = ratesMap.value.toMutableMap()
                currentRates["GBPUSD"] = 1.35000
                ratesMap.value = currentRates

                accountInfo.value = AccountInfo(balance = 10000.0, currency = "USD", riskMode = RiskMode.PERCENTAGE, riskPercent = 1.0)
                selectPair("EUR/GBP")
                updateEntryPrice(0.86300)
                updateStopLossMethod(StopLossMethod.PIPS)
                updateStopLossPips(20.0)
                updateContractPreset(100000.0)
            }
            4 -> {
                // Test 4: ₹100,000, 1% Risk, EUR/USD, USD/INR = 85.00, SL 20 pips
                val currentRates = ratesMap.value.toMutableMap()
                currentRates["USDINR"] = 85.0000
                currentRates["EURUSD"] = 1.16500
                ratesMap.value = currentRates

                accountInfo.value = AccountInfo(balance = 100000.0, currency = "INR", riskMode = RiskMode.PERCENTAGE, riskPercent = 1.0)
                selectPair("EUR/USD")
                updateEntryPrice(1.16500)
                updateStopLossMethod(StopLossMethod.PIPS)
                updateStopLossPips(20.0)
                updateContractPreset(100000.0)
            }
        }
    }

    private fun formatCurrentTime(): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date())
    }

    fun saveCurrentCalculation(notes: String = "") {
        viewModelScope.launch {
            val calcResult = calculationResult.value
            val acc = accountInfo.value
            val inst = instrumentInfo.value
            val sl = stopLossInfo.value
            val tp = takeProfitInfo.value

            val record = CalculationRecordEntity(
                symbol = inst.symbol,
                direction = inst.direction.name,
                accountBalance = acc.balance,
                accountCurrency = acc.currency,
                riskPercent = if (acc.riskMode == RiskMode.PERCENTAGE) acc.riskPercent else (if (acc.balance > 0) acc.fixedRiskAmount / acc.balance * 100.0 else 0.0),
                riskAmount = calcResult.targetRiskAmount,
                entryPrice = inst.entryPrice,
                stopLossPips = calcResult.stopLossPips,
                takeProfitPips = if (tp.enabled) tp.pips else 0.0,
                recommendedLots = calcResult.roundedLotSize,
                requiredMargin = calcResult.requiredMarginAccount,
                riskToRewardRatio = calcResult.riskToRewardRatio,
                notes = notes
            )
            repository.saveRecord(record)
        }
    }

    fun deleteRecord(id: Long) {
        viewModelScope.launch {
            repository.deleteRecord(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
        }
    }

    fun loadSavedRecord(record: CalculationRecordEntity) {
        accountInfo.value = accountInfo.value.copy(
            balance = record.accountBalance,
            currency = record.accountCurrency,
            riskMode = RiskMode.PERCENTAGE,
            riskPercent = record.riskPercent
        )
        val (base, quote) = ForexCalculatorEngine.parsePair(record.symbol)
        instrumentInfo.value = instrumentInfo.value.copy(
            symbol = record.symbol,
            baseCurrency = base,
            quoteCurrency = quote,
            entryPrice = record.entryPrice,
            direction = try { TradeDirection.valueOf(record.direction) } catch (e: Exception) { TradeDirection.BUY }
        )
        stopLossInfo.value = stopLossInfo.value.copy(
            method = StopLossMethod.PIPS,
            pips = record.stopLossPips
        )
        if (record.takeProfitPips > 0) {
            takeProfitInfo.value = takeProfitInfo.value.copy(
                enabled = true,
                method = StopLossMethod.PIPS,
                pips = record.takeProfitPips
            )
        }
    }
}

