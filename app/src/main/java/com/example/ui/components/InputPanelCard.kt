package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AccountInfo
import com.example.model.BrokerSettings
import com.example.model.InstrumentInfo
import com.example.model.RiskMode
import com.example.model.StopLossInfo
import com.example.model.StopLossMethod
import com.example.model.TakeProfitInfo
import com.example.model.TradeDirection
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BuyGreen
import com.example.ui.theme.BuyGreenContainer
import com.example.ui.theme.CardBorderDark
import com.example.ui.theme.CardDark
import com.example.ui.theme.PrimaryEmerald
import com.example.ui.theme.SellRed
import com.example.ui.theme.SellRedContainer
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InputPanelCard(
    account: AccountInfo,
    instrument: InstrumentInfo,
    stopLoss: StopLossInfo,
    takeProfit: TakeProfitInfo,
    broker: BrokerSettings,
    onUpdateBalance: (Double) -> Unit,
    onUpdateCurrency: (String) -> Unit,
    onUpdateRiskMode: (RiskMode) -> Unit,
    onUpdateRiskPercent: (Double) -> Unit,
    onUpdateFixedRisk: (Double) -> Unit,
    onSelectPair: (String) -> Unit,
    onUpdateDirection: (TradeDirection) -> Unit,
    onUpdateEntryPrice: (Double) -> Unit,
    onUpdateStopLossMethod: (StopLossMethod) -> Unit,
    onUpdateStopLossPrice: (Double) -> Unit,
    onUpdateStopLossPips: (Double) -> Unit,
    onUpdateTakeProfitEnabled: (Boolean) -> Unit,
    onUpdateTakeProfitPrice: (Double) -> Unit,
    onUpdateTakeProfitPips: (Double) -> Unit,
    onUpdateContractPreset: (Double) -> Unit,
    onUpdateLeverage: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val commonPairs = listOf(
        "EUR/USD", "GBP/USD", "USD/JPY", "USD/CHF",
        "AUD/USD", "NZD/USD", "USD/CAD", "EUR/GBP",
        "EUR/JPY", "GBP/JPY", "USD/INR", "XAU/USD"
    )

    val currencies = listOf("USD", "EUR", "GBP", "INR", "JPY", "AUD", "CAD", "CHF", "NZD", "SGD")

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("input_panel_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Account & Risk
            Text("1. ACCOUNT & RISK", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                var balanceText by remember { mutableStateOf(account.balance.toCleanString()) }
                LaunchedEffect(account.balance) {
                    if (balanceText.toDoubleOrNull() != account.balance) {
                        balanceText = account.balance.toCleanString()
                    }
                }
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = {
                        balanceText = it
                        it.toDoubleOrNull()?.let { b -> if (b > 0) onUpdateBalance(b) }
                    },
                    label = { Text("Account Balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("account_balance_input"),
                    colors = outlinedTextFieldColors()
                )

                // Currency selector dropdown chips
                Column(modifier = Modifier.weight(1f)) {
                    Text("Currency", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        currencies.take(5).forEach { curr ->
                            FilterChip(
                                selected = account.currency == curr,
                                onClick = { onUpdateCurrency(curr) },
                                label = { Text(curr, style = MaterialTheme.typography.labelSmall) },
                                colors = filterChipColors()
                            )
                        }
                    }
                }
            }

            // More currency chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                currencies.drop(5).forEach { curr ->
                    FilterChip(
                        selected = account.currency == curr,
                        onClick = { onUpdateCurrency(curr) },
                        label = { Text(curr, style = MaterialTheme.typography.labelSmall) },
                        colors = filterChipColors()
                    )
                }
            }

            // Risk Mode Selector
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = account.riskMode == RiskMode.PERCENTAGE,
                    onClick = { onUpdateRiskMode(RiskMode.PERCENTAGE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = segmentedButtonColors()
                ) {
                    Text("Risk Percentage (%)")
                }
                SegmentedButton(
                    selected = account.riskMode == RiskMode.FIXED_AMOUNT,
                    onClick = { onUpdateRiskMode(RiskMode.FIXED_AMOUNT) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = segmentedButtonColors()
                ) {
                    Text("Fixed Amount (${account.currency})")
                }
            }

            // Risk Value Input
            if (account.riskMode == RiskMode.PERCENTAGE) {
                var riskPercentText by remember { mutableStateOf(account.riskPercent.toCleanString()) }
                LaunchedEffect(account.riskPercent) {
                    if (riskPercentText.toDoubleOrNull() != account.riskPercent) {
                        riskPercentText = account.riskPercent.toCleanString()
                    }
                }
                OutlinedTextField(
                    value = riskPercentText,
                    onValueChange = {
                        riskPercentText = it
                        it.toDoubleOrNull()?.let { p -> onUpdateRiskPercent(p) }
                    },
                    label = { Text("Risk Percentage (%)") },
                    supportingText = {
                        val calcRisk = account.balance * (account.riskPercent / 100.0)
                        Text("Calculated Risk: ${account.currency} ${String.format("%.2f", calcRisk)}", color = AccentGold)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("risk_percent_input"),
                    colors = outlinedTextFieldColors()
                )
            } else {
                var fixedRiskText by remember { mutableStateOf(account.fixedRiskAmount.toCleanString()) }
                LaunchedEffect(account.fixedRiskAmount) {
                    if (fixedRiskText.toDoubleOrNull() != account.fixedRiskAmount) {
                        fixedRiskText = account.fixedRiskAmount.toCleanString()
                    }
                }
                OutlinedTextField(
                    value = fixedRiskText,
                    onValueChange = {
                        fixedRiskText = it
                        it.toDoubleOrNull()?.let { r -> onUpdateFixedRisk(r) }
                    },
                    label = { Text("Fixed Monetary Risk (${account.currency})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fixed_risk_input"),
                    colors = outlinedTextFieldColors()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Section 2: Instrument & Order Direction
            Text("2. FOREX PAIR & DIRECTION", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

            // Currency Pair Selector Chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                commonPairs.forEach { pair ->
                    FilterChip(
                        selected = instrument.symbol == pair,
                        onClick = { onSelectPair(pair) },
                        label = { Text(pair, fontWeight = FontWeight.Bold) },
                        colors = filterChipColors()
                    )
                }
            }

            // Direction Toggle: BUY vs SELL
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = { onUpdateDirection(TradeDirection.BUY) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (instrument.direction == TradeDirection.BUY) BuyGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, if (instrument.direction == TradeDirection.BUY) BuyGreen else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("buy_direction_btn")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ArrowUpward, contentDescription = "BUY", tint = if (instrument.direction == TradeDirection.BUY) BuyGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("BUY (Long)", fontWeight = FontWeight.Bold, color = if (instrument.direction == TradeDirection.BUY) BuyGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Surface(
                    onClick = { onUpdateDirection(TradeDirection.SELL) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (instrument.direction == TradeDirection.SELL) SellRedContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, if (instrument.direction == TradeDirection.SELL) SellRed else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sell_direction_btn")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ArrowDownward, contentDescription = "SELL", tint = if (instrument.direction == TradeDirection.SELL) SellRed else MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SELL (Short)", fontWeight = FontWeight.Bold, color = if (instrument.direction == TradeDirection.SELL) SellRed else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Entry Price
            var entryText by remember { mutableStateOf(instrument.entryPrice.toCleanString()) }
            LaunchedEffect(instrument.entryPrice) {
                if (entryText.toDoubleOrNull() != instrument.entryPrice) {
                    entryText = instrument.entryPrice.toCleanString()
                }
            }
            OutlinedTextField(
                value = entryText,
                onValueChange = {
                    entryText = it
                    it.toDoubleOrNull()?.let { ep -> if (ep > 0) onUpdateEntryPrice(ep) }
                },
                label = { Text("Entry Price (${instrument.symbol})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_price_input"),
                colors = outlinedTextFieldColors()
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Section 3: Stop Loss
            Text("3. STOP LOSS & TAKE PROFIT", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = stopLoss.method == StopLossMethod.PIPS,
                    onClick = { onUpdateStopLossMethod(StopLossMethod.PIPS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = segmentedButtonColors()
                ) {
                    Text("By Stop Distance (Pips)")
                }
                SegmentedButton(
                    selected = stopLoss.method == StopLossMethod.PRICE,
                    onClick = { onUpdateStopLossMethod(StopLossMethod.PRICE) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = segmentedButtonColors()
                ) {
                    Text("By Stop Price")
                }
            }

            if (stopLoss.method == StopLossMethod.PIPS) {
                var slPipsText by remember { mutableStateOf(stopLoss.pips.toCleanString()) }
                LaunchedEffect(stopLoss.pips) {
                    if (slPipsText.toDoubleOrNull() != stopLoss.pips) {
                        slPipsText = stopLoss.pips.toCleanString()
                    }
                }
                OutlinedTextField(
                    value = slPipsText,
                    onValueChange = {
                        slPipsText = it
                        it.toDoubleOrNull()?.let { p -> if (p > 0) onUpdateStopLossPips(p) }
                    },
                    label = { Text("Stop Loss (Pips)") },
                    supportingText = { Text("Calculated SL Price: ${String.format("%.5f", stopLoss.stopPrice)}", color = AccentGold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stop_loss_pips_input"),
                    colors = outlinedTextFieldColors()
                )
            } else {
                var slPriceText by remember { mutableStateOf(stopLoss.stopPrice.toCleanString()) }
                LaunchedEffect(stopLoss.stopPrice) {
                    if (slPriceText.toDoubleOrNull() != stopLoss.stopPrice) {
                        slPriceText = stopLoss.stopPrice.toCleanString()
                    }
                }
                OutlinedTextField(
                    value = slPriceText,
                    onValueChange = {
                        slPriceText = it
                        it.toDoubleOrNull()?.let { sp -> if (sp > 0) onUpdateStopLossPrice(sp) }
                    },
                    label = { Text("Stop Loss Price") },
                    supportingText = { Text("Calculated SL Distance: ${String.format("%.1f", stopLoss.pips)} pips", color = AccentGold) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("stop_loss_price_input"),
                    colors = outlinedTextFieldColors()
                )
            }

            // Take Profit Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Enable Take Profit", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Switch(
                    checked = takeProfit.enabled,
                    onCheckedChange = onUpdateTakeProfitEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }

            AnimatedVisibility(visible = takeProfit.enabled) {
                var tpPipsText by remember { mutableStateOf(takeProfit.pips.toCleanString()) }
                LaunchedEffect(takeProfit.pips) {
                    if (tpPipsText.toDoubleOrNull() != takeProfit.pips) {
                        tpPipsText = takeProfit.pips.toCleanString()
                    }
                }
                OutlinedTextField(
                    value = tpPipsText,
                    onValueChange = {
                        tpPipsText = it
                        it.toDoubleOrNull()?.let { tp -> if (tp > 0) onUpdateTakeProfitPips(tp) }
                    },
                    label = { Text("Take Profit (Pips)") },
                    supportingText = { Text("Calculated TP Price: ${String.format("%.5f", takeProfit.tpPrice)}", color = MaterialTheme.colorScheme.primary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("take_profit_pips_input"),
                    colors = outlinedTextFieldColors()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Section 4: Broker Settings & Leverage
            Text("4. BROKER & LEVERAGE", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)

            Text("Contract Size Presets", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = broker.contractSize == 100000.0,
                    onClick = { onUpdateContractPreset(100000.0) },
                    label = { Text("Standard (100k)") },
                    colors = filterChipColors()
                )
                FilterChip(
                    selected = broker.contractSize == 10000.0,
                    onClick = { onUpdateContractPreset(10000.0) },
                    label = { Text("Mini (10k)") },
                    colors = filterChipColors()
                )
                FilterChip(
                    selected = broker.contractSize == 1000.0,
                    onClick = { onUpdateContractPreset(1000.0) },
                    label = { Text("Micro (1k)") },
                    colors = filterChipColors()
                )
            }

            Text("Account Leverage", style = MaterialTheme.typography.labelSmall, color = TextSecondaryDark)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(10.0, 30.0, 50.0, 100.0, 200.0, 500.0).forEach { lev ->
                    FilterChip(
                        selected = broker.leverage == lev,
                        onClick = { onUpdateLeverage(lev) },
                        label = { Text("1:${lev.toInt()}") },
                        colors = filterChipColors()
                    )
                }
            }
        }
    }
}

@Composable
private fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
)

@Composable
private fun filterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    containerColor = MaterialTheme.colorScheme.surfaceVariant,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
private fun segmentedButtonColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    inactiveContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

private fun Double.toCleanString(): String {
    return if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()
}

