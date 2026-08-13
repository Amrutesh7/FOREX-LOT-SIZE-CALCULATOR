package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.BrokerSettingsDialog
import com.example.ui.components.CalculationHistoryCard
import com.example.ui.components.InputPanelCard
import com.example.ui.components.MathBreakdownCard
import com.example.ui.components.PresetScenariosBar
import com.example.ui.components.ResultSummaryCard
import com.example.ui.components.RiskSummaryTable
import com.example.ui.theme.AccentGold
import com.example.ui.theme.CardBorderDark
import com.example.ui.theme.DarkSlateBg
import com.example.ui.theme.ForexCalculatorTheme
import com.example.ui.theme.PrimaryEmerald
import com.example.ui.theme.TextPrimaryDark
import com.example.ui.theme.TextSecondaryDark
import com.example.viewmodel.ForexCalculatorViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: ForexCalculatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ForexCalculatorTheme {
                CalculatorScreen(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(viewModel: ForexCalculatorViewModel) {
    val account by viewModel.accountInfo.collectAsStateWithLifecycle()
    val instrument by viewModel.instrumentInfo.collectAsStateWithLifecycle()
    val stopLoss by viewModel.stopLossInfo.collectAsStateWithLifecycle()
    val takeProfit by viewModel.takeProfitInfo.collectAsStateWithLifecycle()
    val broker by viewModel.brokerSettings.collectAsStateWithLifecycle()
    val tradingCosts by viewModel.tradingCostsInfo.collectAsStateWithLifecycle()
    val ratesMap by viewModel.ratesMap.collectAsStateWithLifecycle()
    val rateTimestamp by viewModel.rateSourceTimestamp.collectAsStateWithLifecycle()
    val result by viewModel.calculationResult.collectAsStateWithLifecycle()
    val savedRecords by viewModel.savedRecords.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ShowChart,
                            contentDescription = "App Logo",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Column {
                            Text(
                                text = "Universal Forex Calculator",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Position Size & Risk Engine",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Broker & Rate Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Quick Test Presets
            PresetScenariosBar(
                onSelectScenario = { viewModel.loadPresetScenario(it) }
            )

            // Primary Hero Result Card
            ResultSummaryCard(
                result = result,
                accountCurrency = account.currency
            )

            // Saved Risk Assessments (Room DB)
            CalculationHistoryCard(
                savedRecords = savedRecords,
                onSaveCurrent = { note -> viewModel.saveCurrentCalculation(note) },
                onRestoreRecord = { record -> viewModel.loadSavedRecord(record) },
                onDeleteRecord = { id -> viewModel.deleteRecord(id) },
                onClearAll = { viewModel.clearAllHistory() }
            )

            // Main Inputs Panel
            InputPanelCard(
                account = account,
                instrument = instrument,
                stopLoss = stopLoss,
                takeProfit = takeProfit,
                broker = broker,
                onUpdateBalance = { viewModel.updateAccountBalance(it) },
                onUpdateCurrency = { viewModel.updateAccountCurrency(it) },
                onUpdateRiskMode = { viewModel.updateRiskMode(it) },
                onUpdateRiskPercent = { viewModel.updateRiskPercent(it) },
                onUpdateFixedRisk = { viewModel.updateFixedRiskAmount(it) },
                onSelectPair = { viewModel.selectPair(it) },
                onUpdateDirection = { viewModel.updateTradeDirection(it) },
                onUpdateEntryPrice = { viewModel.updateEntryPrice(it) },
                onUpdateStopLossMethod = { viewModel.updateStopLossMethod(it) },
                onUpdateStopLossPrice = { viewModel.updateStopLossPrice(it) },
                onUpdateStopLossPips = { viewModel.updateStopLossPips(it) },
                onUpdateTakeProfitEnabled = { viewModel.updateTakeProfitEnabled(it) },
                onUpdateTakeProfitPrice = { viewModel.updateTakeProfitPrice(it) },
                onUpdateTakeProfitPips = { viewModel.updateTakeProfitPips(it) },
                onUpdateContractPreset = { viewModel.updateContractPreset(it) },
                onUpdateLeverage = { viewModel.updateLeverage(it) }
            )

            // Step-by-step Mathematical Audit Trail
            MathBreakdownCard(
                result = result
            )

            // Full Risk & Position Matrix Grid
            RiskSummaryTable(
                account = account,
                instrument = instrument,
                result = result
            )

            // Footer Disclaimer
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = "DISCLAIMER: This calculator estimates position size based on inputs and market/broker specifications provided. Actual execution may differ due to spread, slippage, commissions, contract specifications, conversion rates and broker rules. Not financial advice.",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (showSettingsDialog) {
            BrokerSettingsDialog(
                broker = broker,
                tradingCosts = tradingCosts,
                ratesMap = ratesMap,
                rateTimestamp = rateTimestamp,
                onSaveBroker = { viewModel.updateBrokerSettings(it) },
                onSaveCosts = { viewModel.updateTradingCosts(it) },
                onUpdateCustomRate = { pair, rate -> viewModel.updateCustomRate(pair, rate) },
                onDismiss = { showSettingsDialog = false }
            )
        }
    }
}
