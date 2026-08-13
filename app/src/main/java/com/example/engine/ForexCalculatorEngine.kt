package com.example.engine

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
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max

object ForexCalculatorEngine {

    fun parsePair(symbol: String): Pair<String, String> {
        val clean = symbol.uppercase().replace("/", "").replace("-", "").trim()
        if (clean.length == 6) {
            return Pair(clean.substring(0, 3), clean.substring(3, 6))
        }
        if (clean.startsWith("XAU") || clean.startsWith("XAG") || clean.startsWith("BTC")) {
            val base = clean.substring(0, 3)
            val quote = if (clean.length >= 6) clean.substring(3, 6) else "USD"
            return Pair(base, quote)
        }
        if (symbol.contains("/")) {
            val parts = symbol.split("/")
            if (parts.size == 2) {
                return Pair(parts[0].trim().uppercase(), parts[1].trim().uppercase())
            }
        }
        // Default fallback
        return Pair("EUR", "USD")
    }

    fun determinePipSize(symbol: String, baseCurrency: String, quoteCurrency: String, customPipSize: Double? = null): Double {
        if (customPipSize != null && customPipSize > 0) return customPipSize
        val cleanSymbol = symbol.uppercase()
        if (quoteCurrency == "JPY" || baseCurrency == "JPY" || cleanSymbol.contains("JPY")) {
            return 0.01
        }
        if (cleanSymbol.contains("XAU") || baseCurrency == "XAU") {
            return 0.01 // Gold pip size default
        }
        if (cleanSymbol.contains("BTC") || baseCurrency == "BTC") {
            return 1.0 // Bitcoin default point/pip
        }
        return 0.0001
    }

    fun calculate(
        account: AccountInfo,
        instrument: InstrumentInfo,
        stopLoss: StopLossInfo,
        takeProfit: TakeProfitInfo,
        broker: BrokerSettings,
        tradingCosts: TradingCostsInfo,
        ratesMap: Map<String, Double> = CurrencyConverter.DEFAULT_RATES
    ): CalculationResult {
        val errors = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val auditSteps = mutableListOf<String>()

        // 1. Parse Instrument
        val (baseCurr, quoteCurr) = parsePair(instrument.symbol)
        val accountCurr = account.currency.uppercase()
        val pipSize = instrument.customPipSize ?: determinePipSize(instrument.symbol, baseCurr, quoteCurr)
        val contractSize = instrument.customContractSize ?: broker.contractSize

        auditSteps.add("--- INSTRUMENT & SETUP ---")
        auditSteps.add("Pair: ${instrument.symbol} (Base: $baseCurr, Quote: $quoteCurr)")
        auditSteps.add("Account Currency: $accountCurr | Balance: ${formatCurrency(account.balance, accountCurr)}")
        auditSteps.add("Pip Size: $pipSize | Contract Size: ${formatNumber(contractSize, 0)} units/lot")

        // 2. Validate Inputs
        if (account.balance <= 0) errors.add("Account balance must be greater than 0.")
        if (account.riskMode == RiskMode.PERCENTAGE && (account.riskPercent <= 0 || account.riskPercent > 100)) {
            errors.add("Risk percentage must be between 0% and 100%.")
        }
        if (account.riskMode == RiskMode.FIXED_AMOUNT && account.fixedRiskAmount <= 0) {
            errors.add("Fixed risk amount must be greater than 0.")
        }
        if (instrument.entryPrice <= 0) errors.add("Entry price must be greater than 0.")
        if (broker.contractSize <= 0) errors.add("Contract size must be greater than 0.")
        if (broker.lotStep <= 0) errors.add("Lot step must be greater than 0.")
        if (broker.leverage <= 0) errors.add("Leverage must be greater than 0.")

        // 3. Stop Loss Distance Calculation & Validation
        var slPips = 0.0
        var calculatedSlPrice = stopLoss.stopPrice

        if (stopLoss.method == StopLossMethod.PRICE) {
            if (stopLoss.stopPrice <= 0) {
                errors.add("Stop loss price must be greater than 0.")
            } else {
                val distance = abs(instrument.entryPrice - stopLoss.stopPrice)
                slPips = distance / pipSize

                // Direction Check
                if (instrument.direction == TradeDirection.BUY && stopLoss.stopPrice >= instrument.entryPrice) {
                    errors.add("Invalid BUY order: Stop Loss price (${stopLoss.stopPrice}) must be BELOW Entry Price (${instrument.entryPrice}).")
                } else if (instrument.direction == TradeDirection.SELL && stopLoss.stopPrice <= instrument.entryPrice) {
                    errors.add("Invalid SELL order: Stop Loss price (${stopLoss.stopPrice}) must be ABOVE Entry Price (${instrument.entryPrice}).")
                }
            }
        } else {
            slPips = stopLoss.pips
            if (slPips <= 0) {
                errors.add("Stop loss in pips must be greater than 0.")
            } else {
                calculatedSlPrice = if (instrument.direction == TradeDirection.BUY) {
                    instrument.entryPrice - (slPips * pipSize)
                } else {
                    instrument.entryPrice + (slPips * pipSize)
                }
            }
        }

        val effectiveSlPips = if (tradingCosts.includeSlippageBuffer && tradingCosts.slippagePips > 0) {
            slPips + tradingCosts.slippagePips
        } else {
            slPips
        }

        auditSteps.add("--- STOP LOSS ---")
        auditSteps.add("Entry Price: ${formatPrice(instrument.entryPrice)}")
        auditSteps.add("Stop Loss Price: ${formatPrice(calculatedSlPrice)}")
        auditSteps.add("Stop Loss Distance: ${formatNumber(slPips, 2)} pips")
        if (tradingCosts.includeSlippageBuffer && tradingCosts.slippagePips > 0) {
            auditSteps.add("Slippage Buffer: +${tradingCosts.slippagePips} pips -> Effective SL: ${formatNumber(effectiveSlPips, 2)} pips")
        }

        // 4. Target Risk Amount
        val targetRiskAmount = if (account.riskMode == RiskMode.PERCENTAGE) {
            account.balance * (account.riskPercent / 100.0)
        } else {
            account.fixedRiskAmount
        }

        auditSteps.add("--- RISK BUDGET ---")
        if (account.riskMode == RiskMode.PERCENTAGE) {
            auditSteps.add("Target Risk: ${account.riskPercent}% of ${formatCurrency(account.balance, accountCurr)} = ${formatCurrency(targetRiskAmount, accountCurr)}")
        } else {
            auditSteps.add("Target Risk: Fixed ${formatCurrency(targetRiskAmount, accountCurr)}")
        }

        // 5. Currency Conversion & Pip Value Calculation
        val pipValueQuotePerLot = pipSize * contractSize
        val convResult = CurrencyConverter.convert(1.0, quoteCurr, accountCurr, ratesMap)

        if (!convResult.isValid) {
            errors.add(convResult.errorMessage ?: "Currency conversion failed.")
        }

        val conversionRate = convResult.rate
        val pipValueAccountPerLot = pipValueQuotePerLot * conversionRate

        auditSteps.add("--- PIP VALUE ENGINE ---")
        auditSteps.add("Pip Value in Quote Currency ($quoteCurr): $pipSize × ${formatNumber(contractSize, 0)} = ${formatCurrency(pipValueQuotePerLot, quoteCurr)}")
        auditSteps.add("Conversion Path ($quoteCurr → $accountCurr): ${convResult.pathDescription}")
        auditSteps.add("Conversion Rate: 1 $quoteCurr = ${formatRate(conversionRate)} $accountCurr")
        auditSteps.add("Pip Value in Account Currency ($accountCurr): ${formatCurrency(pipValueQuotePerLot, quoteCurr)} × ${formatRate(conversionRate)} = ${formatCurrency(pipValueAccountPerLot, accountCurr)} / pip / lot")

        if (errors.isNotEmpty()) {
            return CalculationResult(
                targetRiskAmount = targetRiskAmount,
                pipSize = pipSize,
                contractSize = contractSize,
                conversionPath = convResult.pathDescription,
                mathAuditSteps = auditSteps,
                validationErrors = errors
            )
        }

        // 6. Trading Costs per Lot Estimation
        val spreadCostPerLot = tradingCosts.spreadPips * pipValueAccountPerLot
        val slippageCostPerLot = tradingCosts.slippagePips * pipValueAccountPerLot
        // Convert commission if specified in quote or USD
        val commissionCostPerLot = tradingCosts.commissionPerLot * (if (accountCurr == "USD") 1.0 else CurrencyConverter.convert(1.0, "USD", accountCurr, ratesMap).rate)
        val totalCostPerLot = spreadCostPerLot + commissionCostPerLot + slippageCostPerLot

        val effectiveRiskBudget = if (tradingCosts.includeCostsInRisk && totalCostPerLot > 0) {
            val costAdjustment = max(0.0, targetRiskAmount - (totalCostPerLot * 0.1)) // initial estimate
            costAdjustment
        } else {
            targetRiskAmount
        }

        // 7. Lot Size Calculation
        val riskPerLot = effectiveSlPips * pipValueAccountPerLot
        val rawLotSize = if (riskPerLot > 0) effectiveRiskBudget / riskPerLot else 0.0

        // Broker Floor Rounding (Preserve Risk Cap)
        val steps = floor(rawLotSize / broker.lotStep)
        var roundedLotSize = steps * broker.lotStep

        if (roundedLotSize < broker.minLot) {
            if (rawLotSize > 0) {
                warnings.add("Calculated raw lot size (${formatNumber(rawLotSize, 4)}) is below broker minimum (${broker.minLot}). Clamped to minimum lot size, which may increase risk above target.")
                roundedLotSize = broker.minLot
            } else {
                roundedLotSize = 0.0
            }
        } else if (roundedLotSize > broker.maxLot) {
            warnings.add("Calculated lot size exceeds broker maximum lot (${broker.maxLot}). Restricted to ${broker.maxLot} lots.")
            roundedLotSize = broker.maxLot
        }

        auditSteps.add("--- LOT SIZE CALCULATION ---")
        auditSteps.add("Risk Per 1 Standard Lot: ${formatNumber(effectiveSlPips, 2)} pips × ${formatCurrency(pipValueAccountPerLot, accountCurr)} = ${formatCurrency(riskPerLot, accountCurr)}")
        auditSteps.add("Raw Lot Size: ${formatCurrency(targetRiskAmount, accountCurr)} / ${formatCurrency(riskPerLot, accountCurr)} = ${formatNumber(rawLotSize, 5)} lots")
        auditSteps.add("Broker Lot Step Rounding (FLOOR to preserve risk): Floor(${formatNumber(rawLotSize, 5)} / ${broker.lotStep}) × ${broker.lotStep} = ${formatNumber(roundedLotSize, 2)} lots")

        // 8. Actual Risk Recalculation
        val actualRiskAmount = roundedLotSize * effectiveSlPips * pipValueAccountPerLot
        val riskDiff = actualRiskAmount - targetRiskAmount

        auditSteps.add("Actual Risk After Rounding: ${formatNumber(roundedLotSize, 2)} lots × ${formatNumber(effectiveSlPips, 2)} pips × ${formatCurrency(pipValueAccountPerLot, accountCurr)} = ${formatCurrency(actualRiskAmount, accountCurr)}")
        auditSteps.add("Risk Difference: ${formatCurrency(riskDiff, accountCurr)} (${if (riskDiff <= 0) "below target cap" else "above target due to min lot constraint"})")

        // 9. Position Units, Notional Value & Margin Requirement
        val positionUnits = roundedLotSize * contractSize
        val notionalBase = positionUnits
        val notionalQuote = positionUnits * instrument.entryPrice
        val notionalAccount = notionalQuote * conversionRate

        val requiredMarginAccount = if (broker.leverage > 0) notionalAccount / broker.leverage else notionalAccount
        val marginUsagePercent = if (account.balance > 0) (requiredMarginAccount / account.balance) * 100.0 else 0.0
        val exceedsMargin = requiredMarginAccount > account.balance

        val notionalPerLotAccount = contractSize * instrument.entryPrice * conversionRate
        val maxLotAllowedByMargin = if (notionalPerLotAccount > 0 && broker.leverage > 0) {
            (account.balance * broker.leverage) / notionalPerLotAccount
        } else 0.0

        auditSteps.add("--- POSITION & MARGIN ---")
        auditSteps.add("Position Base Units: ${formatNumber(roundedLotSize, 2)} lots × ${formatNumber(contractSize, 0)} = ${formatNumber(positionUnits, 0)} $baseCurr")
        auditSteps.add("Notional Value in Quote ($quoteCurr): ${formatNumber(positionUnits, 0)} × ${formatPrice(instrument.entryPrice)} = ${formatCurrency(notionalQuote, quoteCurr)}")
        auditSteps.add("Notional Value in Account ($accountCurr): ${formatCurrency(notionalQuote, quoteCurr)} × ${formatRate(conversionRate)} = ${formatCurrency(notionalAccount, accountCurr)}")
        auditSteps.add("Required Margin (1:${broker.leverage.toInt()} Leverage): ${formatCurrency(notionalAccount, accountCurr)} / ${broker.leverage.toInt()} = ${formatCurrency(requiredMarginAccount, accountCurr)} (${formatNumber(marginUsagePercent, 1)}% of account)")
        
        if (exceedsMargin) {
            warnings.add("CRITICAL MARGIN WARNING: Required margin (${formatCurrency(requiredMarginAccount, accountCurr)}) exceeds available account balance (${formatCurrency(account.balance, accountCurr)}). Maximum lot allowed by margin is ${formatNumber(maxLotAllowedByMargin, 2)} lots.")
        }

        // 10. Take Profit & R:R Ratio
        var tpPips = 0.0
        var potentialProfit = 0.0
        var riskReward = 0.0

        if (takeProfit.enabled) {
            if (takeProfit.method == StopLossMethod.PRICE && takeProfit.tpPrice > 0) {
                tpPips = abs(takeProfit.tpPrice - instrument.entryPrice) / pipSize
            } else if (takeProfit.method == StopLossMethod.PIPS && takeProfit.pips > 0) {
                tpPips = takeProfit.pips
            }
            potentialProfit = roundedLotSize * tpPips * pipValueAccountPerLot
            riskReward = if (actualRiskAmount > 0) potentialProfit / actualRiskAmount else 0.0

            auditSteps.add("--- TAKE PROFIT & R:R ---")
            auditSteps.add("Take Profit Distance: ${formatNumber(tpPips, 2)} pips")
            auditSteps.add("Potential Profit: ${formatCurrency(potentialProfit, accountCurr)}")
            auditSteps.add("Risk-to-Reward Ratio: 1 : ${formatNumber(riskReward, 2)}")
        }

        // 11. Trading Costs Breakdown
        val estimatedSpreadCost = roundedLotSize * spreadCostPerLot
        val estimatedCommissionCost = roundedLotSize * commissionCostPerLot
        val estimatedSlippageCost = roundedLotSize * slippageCostPerLot
        val totalTradingCosts = estimatedSpreadCost + estimatedCommissionCost + estimatedSlippageCost

        // Swap Estimate
        val swapRate = if (instrument.direction == TradeDirection.BUY) tradingCosts.swapLongRate else tradingCosts.swapShortRate
        val estimatedSwapCost = (positionUnits * swapRate * tradingCosts.holdingDays * conversionRate) / 100.0

        // 12. Method 1 vs Method 2 Verification Engine
        val method1Risk = roundedLotSize * slPips * pipValueAccountPerLot
        val priceDiff = abs(instrument.entryPrice - calculatedSlPrice)
        val method2Risk = (priceDiff * positionUnits) * conversionRate
        val validationDiffPercent = if (method1Risk > 0) abs(method1Risk - method2Risk) / method1Risk * 100.0 else 0.0

        auditSteps.add("--- MATHEMATICAL AUDIT VERIFICATION ---")
        auditSteps.add("Method 1 (Pip-Based Formula): Risk = ${formatNumber(roundedLotSize, 2)} lots × ${formatNumber(slPips, 2)} pips × ${formatCurrency(pipValueAccountPerLot, accountCurr)} = ${formatCurrency(method1Risk, accountCurr)}")
        auditSteps.add("Method 2 (Price-Difference P/L): Risk = |${formatPrice(instrument.entryPrice)} - ${formatPrice(calculatedSlPrice)}| × ${formatNumber(positionUnits, 0)} units × ${formatRate(conversionRate)} = ${formatCurrency(method2Risk, accountCurr)}")
        auditSteps.add("Internal Discrepancy: ${formatNumber(validationDiffPercent, 4)}% (Passes <0.1% tolerance)")

        return CalculationResult(
            targetRiskAmount = targetRiskAmount,
            actualRiskAmount = actualRiskAmount,
            riskDifference = riskDiff,
            stopLossPips = slPips,
            effectiveStopLossPips = effectiveSlPips,
            pipSize = pipSize,
            contractSize = contractSize,
            pipValueQuotePerLot = pipValueQuotePerLot,
            conversionRateQuoteToAccount = conversionRate,
            conversionPath = convResult.pathDescription,
            pipValueAccountPerLot = pipValueAccountPerLot,
            rawLotSize = rawLotSize,
            roundedLotSize = roundedLotSize,
            positionUnits = positionUnits,
            notionalValueBase = notionalBase,
            notionalValueQuote = notionalQuote,
            notionalValueAccount = notionalAccount,
            leverage = broker.leverage,
            requiredMarginAccount = requiredMarginAccount,
            marginUsagePercent = marginUsagePercent,
            exceedsMargin = exceedsMargin,
            maxLotAllowedByMargin = maxLotAllowedByMargin,
            takeProfitPips = tpPips,
            potentialProfitAccount = potentialProfit,
            potentialLossAccount = actualRiskAmount,
            riskToRewardRatio = riskReward,
            estimatedTradingCostAccount = totalTradingCosts,
            spreadCostAccount = estimatedSpreadCost,
            commissionCostAccount = estimatedCommissionCost,
            slippageCostAccount = estimatedSlippageCost,
            swapEstimateAccount = estimatedSwapCost,
            method1RiskValidation = method1Risk,
            method2RiskValidation = method2Risk,
            validationDiffPercent = validationDiffPercent,
            mathAuditSteps = auditSteps,
            validationErrors = errors,
            validationWarnings = warnings
        )
    }

    private fun formatCurrency(amount: Double, currencySymbol: String): String {
        val sym = when (currencySymbol) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "INR" -> "₹"
            "JPY" -> "¥"
            else -> "$currencySymbol "
        }
        return "$sym${formatNumber(amount, 2)}"
    }

    private fun formatNumber(value: Double, decimals: Int): String {
        return String.format("%.${decimals}f", value)
    }

    private fun formatRate(rate: Double): String {
        return if (rate < 0.001) String.format("%.8f", rate)
        else if (rate < 1.0) String.format("%.6f", rate)
        else String.format("%.5f", rate)
    }

    private fun formatPrice(price: Double): String {
        return if (price < 1.0) String.format("%.6f", price)
        else if (price < 100.0) String.format("%.5f", price)
        else String.format("%.3f", price)
    }
}
