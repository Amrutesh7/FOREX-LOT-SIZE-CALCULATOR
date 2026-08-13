package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AccountInfo
import com.example.model.CalculationResult
import com.example.model.InstrumentInfo
import com.example.ui.theme.BuyGreen
import com.example.ui.theme.SellRed

@Composable
fun RiskSummaryTable(
    account: AccountInfo,
    instrument: InstrumentInfo,
    result: CalculationResult,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("risk_summary_table"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "RISK & POSITION MATRIX",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                TableRow("Account Balance", "${account.currency} ${String.format("%.2f", account.balance)}")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Target Risk", if (account.riskMode == com.example.model.RiskMode.PERCENTAGE) "${account.riskPercent}% (${account.currency} ${String.format("%.2f", result.targetRiskAmount)})" else "${account.currency} ${String.format("%.2f", result.targetRiskAmount)}")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Pair & Direction", "${instrument.symbol} (${instrument.direction.name})", highlightValueColor = if (instrument.direction == com.example.model.TradeDirection.BUY) BuyGreen else SellRed)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Entry Price", String.format("%.5f", instrument.entryPrice))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Stop Loss Distance", "${String.format("%.1f", result.stopLossPips)} pips")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Pip Value (per lot)", "${account.currency} ${String.format("%.2f", result.pipValueAccountPerLot)}")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Raw Calculated Lot", String.format("%.5f lots", result.rawLotSize))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Final Broker Lot", "${String.format("%.2f", result.roundedLotSize)} LOTS", highlightValueColor = MaterialTheme.colorScheme.primary, isBold = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Actual Risk", "${account.currency} ${String.format("%.2f", result.actualRiskAmount)}", highlightValueColor = MaterialTheme.colorScheme.primary)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Required Margin", "${account.currency} ${String.format("%.2f", result.requiredMarginAccount)}")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                TableRow("Account Notional", "${account.currency} ${String.format("%.2f", result.notionalValueAccount)}")
            }
        }
    }
}

@Composable
private fun TableRow(
    label: String,
    value: String,
    isHeader: Boolean = false,
    isBold: Boolean = false,
    highlightValueColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isHeader) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isHeader) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (isHeader || isBold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = highlightValueColor ?: MaterialTheme.colorScheme.onSurface,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium
        )
    }
}

