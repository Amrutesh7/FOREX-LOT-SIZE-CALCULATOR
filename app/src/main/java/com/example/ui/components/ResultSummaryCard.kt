package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CalculationResult
import com.example.ui.theme.AccentGold
import com.example.ui.theme.CardBorderDark
import com.example.ui.theme.CardDark
import com.example.ui.theme.ErrorRose
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.PrimaryEmerald
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark

@Composable
fun ResultSummaryCard(
    result: CalculationResult,
    accountCurrency: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (result.exceedsMargin) ErrorRose else MaterialTheme.colorScheme.primary,
                RoundedCornerShape(24.dp)
            )
            .testTag("result_summary_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Tag
            Text(
                text = "RECOMMENDED POSITION SIZE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Main Hero Lot Display
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = String.format("%.2f", result.roundedLotSize),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 44.sp),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("recommended_lot_size_text")
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "LOTS",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            Text(
                text = "(${formatLargeNumber(result.positionUnits)} units)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Margin Error Warning Banner
            AnimatedVisibility(visible = result.exceedsMargin, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = ErrorRose.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ErrorRose),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("margin_exceeded_warning")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Margin Warning", tint = ErrorRose)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "MARGIN EXCEEDED",
                                style = MaterialTheme.typography.labelLarge,
                                color = ErrorRose,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Required margin (${formatCurr(result.requiredMarginAccount, accountCurrency)}) exceeds account balance. Max lot allowed by margin: ${String.format("%.2f", result.maxLotAllowedByMargin)} lots.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Input Validation Warnings
            if (result.validationWarnings.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    result.validationWarnings.forEach { warn ->
                        Text(
                            text = "• $warn",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarningAmber,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }

            // Grid Metrics
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Target Risk vs Actual Risk
                MetricRow(
                    label = "Target Risk",
                    value = formatCurr(result.targetRiskAmount, accountCurrency),
                    subLabel = "Actual: ${formatCurr(result.actualRiskAmount, accountCurrency)} (${if (result.riskDifference <= 0) "${formatCurr(kotlin.math.abs(result.riskDifference), accountCurrency)} below cap" else "above cap"})"
                )

                // Row 2: Pip Value
                MetricRow(
                    label = "Pip Value (per lot)",
                    value = "${formatCurr(result.pipValueAccountPerLot, accountCurrency)} / pip",
                    subLabel = "Quote pip val: ${formatCurr(result.pipValueQuotePerLot, "")}"
                )

                // Row 3: Stop Loss Distance
                MetricRow(
                    label = "Stop Loss Distance",
                    value = "${String.format("%.1f", result.stopLossPips)} pips",
                    subLabel = if (result.effectiveStopLossPips != result.stopLossPips) "Effective SL: ${String.format("%.1f", result.effectiveStopLossPips)} pips (with slippage)" else null
                )

                // Row 4: Required Margin & Usage
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Required Margin", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatCurr(result.requiredMarginAccount, accountCurrency),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (result.exceedsMargin) ErrorRose else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (result.marginUsagePercent / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (result.exceedsMargin) ErrorRose else if (result.marginUsagePercent > 50) WarningAmber else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = "Margin Usage: ${String.format("%.1f", result.marginUsagePercent)}% (Leverage 1:${result.leverage.toInt()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.End).padding(top = 2.dp)
                    )
                }

                // Row 5: Potential Profit & Loss / R:R Ratio
                if (result.potentialProfitAccount > 0) {
                    MetricRow(
                        label = "Potential Profit / Loss",
                        value = "${formatCurr(result.potentialProfitAccount, accountCurrency)} / ${formatCurr(result.potentialLossAccount, accountCurrency)}",
                        subLabel = "Risk-to-Reward Ratio: 1 : ${String.format("%.2f", result.riskToRewardRatio)}"
                    )
                }

                // Row 6: Conversion Path Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Conversion Path",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = result.conversionPath,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricRow(
    label: String,
    value: String,
    subLabel: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (subLabel != null) {
                Text(subLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    }
}

private fun formatCurr(amount: Double, currencySymbol: String): String {
    val sym = when (currencySymbol) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "INR" -> "₹"
        "JPY" -> "¥"
        "" -> ""
        else -> "$currencySymbol "
    }
    return "$sym${String.format("%.2f", amount)}"
}

private fun formatLargeNumber(num: Double): String {
    return if (num >= 1_000_000) {
        String.format("%.2fM", num / 1_000_000)
    } else if (num >= 1_000) {
        String.format("%.0fk", num / 1_000)
    } else {
        String.format("%.0f", num)
    }
}
