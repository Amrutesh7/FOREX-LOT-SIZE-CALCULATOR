package com.example.model

enum class RiskMode {
    PERCENTAGE,
    FIXED_AMOUNT
}

enum class TradeDirection {
    BUY,
    SELL
}

enum class StopLossMethod {
    PRICE,
    PIPS
}

data class AccountInfo(
    val balance: Double = 10000.0,
    val currency: String = "USD",
    val riskMode: RiskMode = RiskMode.PERCENTAGE,
    val riskPercent: Double = 1.0,
    val fixedRiskAmount: Double = 100.0
)

data class InstrumentInfo(
    val symbol: String = "EUR/USD",
    val baseCurrency: String = "EUR",
    val quoteCurrency: String = "USD",
    val entryPrice: Double = 1.16500,
    val direction: TradeDirection = TradeDirection.BUY,
    val customPipSize: Double? = null,
    val customContractSize: Double? = null
)

data class StopLossInfo(
    val method: StopLossMethod = StopLossMethod.PIPS,
    val stopPrice: Double = 1.16200,
    val pips: Double = 30.0
)

data class TakeProfitInfo(
    val enabled: Boolean = false,
    val method: StopLossMethod = StopLossMethod.PIPS,
    val tpPrice: Double = 1.17100,
    val pips: Double = 60.0
)

data class BrokerSettings(
    val contractSize: Double = 100000.0,
    val minLot: Double = 0.01,
    val maxLot: Double = 100.0,
    val lotStep: Double = 0.01,
    val leverage: Double = 100.0
)

data class TradingCostsInfo(
    val spreadPips: Double = 0.0,
    val commissionPerLot: Double = 0.0,
    val slippagePips: Double = 0.0,
    val includeCostsInRisk: Boolean = false,
    val includeSlippageBuffer: Boolean = false,
    val swapLongRate: Double = 0.0,
    val swapShortRate: Double = 0.0,
    val holdingDays: Int = 1
)

data class ConversionResult(
    val rate: Double,
    val pathDescription: String,
    val isValid: Boolean,
    val errorMessage: String? = null
)

data class CalculationResult(
    val targetRiskAmount: Double = 0.0,
    val actualRiskAmount: Double = 0.0,
    val riskDifference: Double = 0.0,
    val stopLossPips: Double = 0.0,
    val effectiveStopLossPips: Double = 0.0,
    val pipSize: Double = 0.0001,
    val contractSize: Double = 100000.0,
    val pipValueQuotePerLot: Double = 0.0,
    val conversionRateQuoteToAccount: Double = 1.0,
    val conversionPath: String = "Direct",
    val pipValueAccountPerLot: Double = 0.0,
    val rawLotSize: Double = 0.0,
    val roundedLotSize: Double = 0.0,
    val positionUnits: Double = 0.0,
    val notionalValueBase: Double = 0.0,
    val notionalValueQuote: Double = 0.0,
    val notionalValueAccount: Double = 0.0,
    val leverage: Double = 100.0,
    val requiredMarginAccount: Double = 0.0,
    val marginUsagePercent: Double = 0.0,
    val exceedsMargin: Boolean = false,
    val maxLotAllowedByMargin: Double = 0.0,
    val takeProfitPips: Double = 0.0,
    val potentialProfitAccount: Double = 0.0,
    val potentialLossAccount: Double = 0.0,
    val riskToRewardRatio: Double = 0.0,
    val estimatedTradingCostAccount: Double = 0.0,
    val spreadCostAccount: Double = 0.0,
    val commissionCostAccount: Double = 0.0,
    val slippageCostAccount: Double = 0.0,
    val swapEstimateAccount: Double = 0.0,
    val method1RiskValidation: Double = 0.0,
    val method2RiskValidation: Double = 0.0,
    val validationDiffPercent: Double = 0.0,
    val mathAuditSteps: List<String> = emptyList(),
    val validationErrors: List<String> = emptyList(),
    val validationWarnings: List<String> = emptyList()
)
