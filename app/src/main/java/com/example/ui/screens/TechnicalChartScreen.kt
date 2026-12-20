package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DataStatus
import com.example.core.Formatters
import com.example.domain.model.InstrumentWithQuote
import com.example.domain.model.Timeframe
import com.example.ui.components.CandlestickChartCanvas
import com.example.ui.components.DataStatusBadge
import com.example.ui.components.TrendBiasPill
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.TerminalTheme
import com.example.ui.viewmodel.ChartUiState

@Composable
fun TechnicalChartScreen(
    instruments: List<InstrumentWithQuote>,
    selectedSymbol: String,
    selectedTimeframe: Timeframe,
    chartState: ChartUiState,
    onSelectSymbol: (String) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRefreshChart: () -> Unit,
    onOpenAiAnalyst: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onEnableDemoMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    var showSma20 by rememberSaveable { mutableStateOf(true) }
    var showEma50 by rememberSaveable { mutableStateOf(true) }
    var showSr by rememberSaveable { mutableStateOf(true) }
    var showTrendline by rememberSaveable { mutableStateOf(true) }

    val decimals = Formatters.decimalsForSymbol(selectedSymbol)
    val quickSymbols = listOf("XAU/USD", "EUR/USD", "GBP/USD", "USD/JPY", "XAG/USD") +
        instruments.map { it.instrument.symbol }
            .filter { it !in listOf("XAU/USD", "EUR/USD", "GBP/USD", "USD/JPY", "XAG/USD") }
            .take(5)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Instrument Switcher
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickSymbols.distinct().forEach { sym ->
                    FilterChip(
                        selected = sym == selectedSymbol,
                        onClick = { onSelectSymbol(sym) },
                        label = { Text(sym) },
                        modifier = Modifier.testTag("chart_sym_${sym.replace("/", "_")}")
                    )
                }
            }
        }

        // All 9 Timeframes: M1, M5, M15, M30, H1, H4, D1, W1, MN
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Timeframe.entries.forEach { tf ->
                    FilterChip(
                        selected = tf == selectedTimeframe,
                        onClick = { onSelectTimeframe(tf) },
                        label = { Text(tf.label) },
                        modifier = Modifier.testTag("chart_tf_${tf.label}")
                    )
                }
            }
        }

        // Main Chart Container
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = tc.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, tc.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$selectedSymbol • ${selectedTimeframe.label}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val ready = chartState as? ChartUiState.Ready
                            val lastClose = ready?.candles?.lastOrNull()?.close
                            Text(
                                text = if (lastClose != null) Formatters.formatPrice(lastClose, decimals) else "NO DATA",
                                style = MonoPriceLarge,
                                color = if (lastClose != null) MaterialTheme.colorScheme.onSurface else tc.neutral
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (chartState is ChartUiState.Ready) {
                                DataStatusBadge(status = chartState.status)
                            }
                            IconButton(onClick = onRefreshChart) {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh_data)
                                )
                            }
                        }
                    }

                    when (chartState) {
                        is ChartUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(270.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                        is ChartUiState.Ready -> {
                            if (chartState.candles.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp, horizontal = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CandlestickChart,
                                        contentDescription = null,
                                        tint = tc.neutral,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "Belum Ada Data Candlestick",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = chartState.message
                                            ?: "Masukkan API Key Twelve Data di Settings atau aktifkan Preview DEMO untuk melihat simulasi candlestick.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(onClick = onOpenSettings, shape = RoundedCornerShape(10.dp)) {
                                            Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Atur API Key")
                                        }
                                        OutlinedButton(onClick = onEnableDemoMode, shape = RoundedCornerShape(10.dp)) {
                                            Text("Preview DEMO", color = tc.gold)
                                        }
                                    }
                                }
                            } else {
                                if (chartState.status == DataStatus.DEMO) {
                                    Text(
                                        text = "DEMO • Data simulasi struktur chart (BUKAN harga live).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tc.gold
                                    )
                                }
                                CandlestickChartCanvas(
                                    candles = chartState.candles,
                                    indicators = chartState.indicators,
                                    decimals = decimals,
                                    showSma20 = showSma20,
                                    showEma50 = showEma50,
                                    showSupportResistance = showSr,
                                    showTrendline = showTrendline
                                )
                            }
                        }
                    }

                    // Indicator toggles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(selected = showSma20, onClick = { showSma20 = !showSma20 }, label = { Text("SMA 20") })
                        FilterChip(selected = showEma50, onClick = { showEma50 = !showEma50 }, label = { Text("EMA 50") })
                        FilterChip(selected = showSr, onClick = { showSr = !showSr }, label = { Text("Support/Res") })
                        FilterChip(selected = showTrendline, onClick = { showTrendline = !showTrendline }, label = { Text("Trendline") })
                    }
                }
            }
        }

        // Indicator Summary Card
        if (chartState is ChartUiState.Ready && chartState.candles.isNotEmpty()) {
            val ind = chartState.indicators
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = tc.cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, tc.borderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pembacaan Indikator Otomatis",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TrendBiasPill(bias = ind.detectedBias)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IndicatorMiniCard("RSI (14)", ind.rsi14?.let { Formatters.formatPrice(it, 1) } ?: "—", Modifier.weight(1f))
                            IndicatorMiniCard("ATR (14)", ind.atr14?.let { Formatters.formatPrice(it, decimals) } ?: "—", Modifier.weight(1f))
                            IndicatorMiniCard("SMA 20", ind.sma20.lastOrNull()?.let { Formatters.formatPrice(it, decimals) } ?: "—", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IndicatorMiniCard(
                                "Support Pivot",
                                ind.supportLevels.firstOrNull()?.let { Formatters.formatPrice(it, decimals) } ?: "—",
                                Modifier.weight(1f),
                                tc.bullish
                            )
                            IndicatorMiniCard(
                                "Resistance Pivot",
                                ind.resistanceLevels.firstOrNull()?.let { Formatters.formatPrice(it, decimals) } ?: "—",
                                Modifier.weight(1f),
                                tc.bearish
                            )
                        }
                    }
                }
            }
        }

        // Direct handoff to AI Analyst
        item {
            Button(
                onClick = { onOpenAiAnalyst(selectedSymbol) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("chart_analyze_ai_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Analisa $selectedSymbol (${selectedTimeframe.label}) dengan AI")
            }
        }
    }
}

@Composable
private fun IndicatorMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    val tc = TerminalTheme.colors
    Surface(
        modifier = modifier,
        color = tc.cardElevated,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoPriceSmall,
                color = valueColor
            )
        }
    }
}
