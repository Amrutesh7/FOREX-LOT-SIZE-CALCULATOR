package com.example.engine

import com.example.model.ConversionResult

object CurrencyConverter {

    /**
     * Default baseline FX exchange rates against major pairs.
     * All rates represented as STANDARD FX pair quotes (BASE/QUOTE).
     */
    val DEFAULT_RATES: Map<String, Double> = mapOf(
        "EURUSD" to 1.16500,
        "GBPUSD" to 1.35000,
        "USDJPY" to 150.000,
        "USDINR" to 85.0000,
        "USDCHF" to 0.88000,
        "AUDUSD" to 0.65000,
        "NZDUSD" to 0.59000,
        "USDCAD" to 1.36000,
        "EURGBP" to 0.86300,
        "EURJPY" to 174.750,
        "GBPJPY" to 202.500,
        "EURCHF" to 0.93800,
        "GBPCHF" to 1.08800,
        "AUDJPY" to 97.5000,
        "NZDJPY" to 88.5000,
        "CADJPY" to 110.290,
        "EURAUD" to 1.79230,
        "EURCAD" to 1.58440,
        "GBPAUD" to 2.07690,
        "XAUUSD" to 2500.00,
        "BTCUSD" to 60000.00,
        "USDSGD" to 1.34000
    )

    fun convert(
        amount: Double,
        fromCurrency: String,
        toCurrency: String,
        ratesMap: Map<String, Double> = DEFAULT_RATES
    ): ConversionResult {
        val from = fromCurrency.trim().uppercase()
        val to = toCurrency.trim().uppercase()

        if (from == to) {
            return ConversionResult(
                rate = 1.0,
                pathDescription = "1 $from = 1.0000 $to (Same currency)",
                isValid = true
            )
        }

        // 1. Direct Pair: FROM/TO (e.g., EUR/USD)
        val directKey = "$from$to"
        if (ratesMap.containsKey(directKey)) {
            val rate = ratesMap.getValue(directKey)
            return ConversionResult(
                rate = rate,
                pathDescription = "Direct $from/$to = ${formatRate(rate)}",
                isValid = true
            )
        }

        // 2. Inverse Pair: TO/FROM (e.g., USD/JPY -> JPY/USD = 1 / 150)
        val inverseKey = "$to$from"
        if (ratesMap.containsKey(inverseKey)) {
            val invRate = ratesMap.getValue(inverseKey)
            if (invRate > 0) {
                val rate = 1.0 / invRate
                return ConversionResult(
                    rate = rate,
                    pathDescription = "Inverse of $to/$from (${formatRate(invRate)}) -> 1 / ${formatRate(invRate)} = ${formatRate(rate)}",
                    isValid = true
                )
            }
        }

        // 3. Triangular through USD: FROM -> USD -> TO
        if (from != "USD" && to != "USD") {
            val fromToUsd = convert(1.0, from, "USD", ratesMap)
            val usdToTarget = convert(1.0, "USD", to, ratesMap)

            if (fromToUsd.isValid && usdToTarget.isValid) {
                val combinedRate = fromToUsd.rate * usdToTarget.rate
                return ConversionResult(
                    rate = combinedRate,
                    pathDescription = "Triangular via USD: ($from -> USD @ ${formatRate(fromToUsd.rate)}) × (USD -> $to @ ${formatRate(usdToTarget.rate)}) = ${formatRate(combinedRate)}",
                    isValid = true
                )
            }
        }

        // 4. Triangular through EUR: FROM -> EUR -> TO
        if (from != "EUR" && to != "EUR") {
            val fromToEur = convert(1.0, from, "EUR", ratesMap)
            val eurToTarget = convert(1.0, "EUR", to, ratesMap)

            if (fromToEur.isValid && eurToTarget.isValid) {
                val combinedRate = fromToEur.rate * eurToTarget.rate
                return ConversionResult(
                    rate = combinedRate,
                    pathDescription = "Triangular via EUR: ($from -> EUR @ ${formatRate(fromToEur.rate)}) × (EUR -> $to @ ${formatRate(eurToTarget.rate)}) = ${formatRate(combinedRate)}",
                    isValid = true
                )
            }
        }

        return ConversionResult(
            rate = 0.0,
            pathDescription = "No valid exchange path from $from to $to",
            isValid = false,
            errorMessage = "Unable to calculate pip value because required currency conversion rate ($from → $to) is unavailable."
        )
    }

    private fun formatRate(rate: Double): String {
        return if (rate < 0.001) String.format("%.8f", rate)
        else if (rate < 1.0) String.format("%.6f", rate)
        else String.format("%.5f", rate)
    }
}
