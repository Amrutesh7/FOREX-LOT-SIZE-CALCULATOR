package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Dialog
import com.example.model.BrokerSettings
import com.example.model.TradingCostsInfo

@Composable
fun BrokerSettingsDialog(
    broker: BrokerSettings,
    tradingCosts: TradingCostsInfo,
    ratesMap: Map<String, Double>,
    rateTimestamp: String,
    onSaveBroker: (BrokerSettings) -> Unit,
    onSaveCosts: (TradingCostsInfo) -> Unit,
    onUpdateCustomRate: (String, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var minLotText by remember { mutableStateOf(broker.minLot.toString()) }
    var maxLotText by remember { mutableStateOf(broker.maxLot.toString()) }
    var lotStepText by remember { mutableStateOf(broker.lotStep.toString()) }
    var contractSizeText by remember { mutableStateOf(broker.contractSize.toString()) }
    var spreadText by remember { mutableStateOf(tradingCosts.spreadPips.toString()) }
    var commissionText by remember { mutableStateOf(tradingCosts.commissionPerLot.toString()) }
    var slippageText by remember { mutableStateOf(tradingCosts.slippagePips.toString()) }

    var selectedRatePair by remember { mutableStateOf("USDINR") }
    var customRateText by remember { mutableStateOf(ratesMap[selectedRatePair]?.toString() ?: "85.0") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().testTag("broker_settings_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "ADVANCED BROKER & EXCHANGE RATES",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                // Lot Precision
                Text("Lot Precision & Limits", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = minLotText,
                        onValueChange = { minLotText = it },
                        label = { Text("Min Lot") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                    OutlinedTextField(
                        value = lotStepText,
                        onValueChange = { lotStepText = it },
                        label = { Text("Lot Step") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                    OutlinedTextField(
                        value = maxLotText,
                        onValueChange = { maxLotText = it },
                        label = { Text("Max Lot") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                }

                OutlinedTextField(
                    value = contractSizeText,
                    onValueChange = { contractSizeText = it },
                    label = { Text("Contract Units per Lot") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors()
                )

                // Trading Costs
                Text("Trading Costs (Spread, Commission, Slippage)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = spreadText,
                        onValueChange = { spreadText = it },
                        label = { Text("Spread (Pips)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                    OutlinedTextField(
                        value = commissionText,
                        onValueChange = { commissionText = it },
                        label = { Text("Commission ($/lot)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                }

                // Exchange Rates
                Text("Manual Exchange Rate Override", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text("Last updated: $rateTimestamp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = selectedRatePair,
                        onValueChange = {
                            selectedRatePair = it.uppercase()
                            ratesMap[it.uppercase()]?.let { r -> customRateText = r.toString() }
                        },
                        label = { Text("Pair (e.g. USDINR)") },
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                    OutlinedTextField(
                        value = customRateText,
                        onValueChange = { customRateText = it },
                        label = { Text("Rate") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        colors = textFieldColors()
                    )
                    Button(
                        onClick = {
                            customRateText.toDoubleOrNull()?.let { r ->
                                if (r > 0) onUpdateCustomRate(selectedRatePair, r)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Set")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val newMin = minLotText.toDoubleOrNull() ?: broker.minLot
                            val newMax = maxLotText.toDoubleOrNull() ?: broker.maxLot
                            val newStep = lotStepText.toDoubleOrNull() ?: broker.lotStep
                            val newContract = contractSizeText.toDoubleOrNull() ?: broker.contractSize

                            val newSpread = spreadText.toDoubleOrNull() ?: tradingCosts.spreadPips
                            val newComm = commissionText.toDoubleOrNull() ?: tradingCosts.commissionPerLot

                            onSaveBroker(
                                broker.copy(
                                    minLot = newMin,
                                    maxLot = newMax,
                                    lotStep = newStep,
                                    contractSize = newContract
                                )
                            )
                            onSaveCosts(
                                tradingCosts.copy(
                                    spreadPips = newSpread,
                                    commissionPerLot = newComm
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("Save & Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
)

