package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.data.local.prefs.AppPreferences
import com.example.domain.model.AiAnalysisReport
import com.example.domain.model.InstrumentWithQuote
import com.example.domain.model.Timeframe
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendBiasPill
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.TerminalTheme
import com.example.ui.viewmodel.AiAnalystUiState

@Composable
fun AiAnalystScreen(
    instruments: List<InstrumentWithQuote>,
    selectedSymbol: String,
    selectedTimeframe: Timeframe,
    preferences: AppPreferences,
    analystState: AiAnalystUiState,
    recentReports: List<AiAnalysisReport>,
    onSelectSymbol: (String) -> Unit,
    onSelectTimeframe: (Timeframe) -> Unit,
    onRunAnalysis: () -> Unit,
    onWatchRewardedAd: (Activity) -> Unit,
    onDeleteReport: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val context = LocalContext.current
    val activity = context as? Activity
    val quickSymbols = listOf("XAU/USD", "EUR/USD", "GBP/USD", "USD/JPY", "XAG/USD", "USD/IDR") +
        instruments.map { it.instrument.symbol }.filter { it !in listOf("XAU/USD", "EUR/USD", "GBP/USD", "USD/JPY", "XAG/USD", "USD/IDR") }.take(4)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Quota & Rewarded Ad Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = tc.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, tc.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (preferences.isPremiumUnlocked) "KUOTA AI • PREMIUM" else "KUOTA AI HARIAN • FREE",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (preferences.isPremiumUnlocked) tc.gold else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${preferences.remainingAiQuota} / ${preferences.dailyAiLimit} tersisa",
                            style = MonoPriceSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LinearProgressIndicator(
                        progress = {
                            if (preferences.dailyAiLimit == 0) 0f
                            else (preferences.remainingAiQuota.toFloat() / preferences.dailyAiLimit.toFloat()).coerceIn(0f, 1f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = if (preferences.isPremiumUnlocked) tc.gold else MaterialTheme.colorScheme.primary,
                        trackColor = tc.cardElevated
                    )
                    if (!preferences.isPremiumUnlocked && activity != null) {
                        OutlinedButton(
                            onClick = { onWatchRewardedAd(activity) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("watch_rewarded_ad_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Tonton Rewarded Ad (Test) • +3 Kuota AI")
                        }
                    }
                }
            }
        }

        // Symbol & Timeframe Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih Instrumen",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                            label = { Text(sym) }
                        )
                    }
                }

                Text(
                    text = "Pilih Timeframe",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                            label = { Text(tf.label) }
                        )
                    }
                }

                Button(
                    onClick = onRunAnalysis,
                    enabled = analystState !is AiAnalystUiState.Loading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("run_ai_analysis_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (analystState is AiAnalystUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Menganalisis $selectedSymbol...")
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Jalankan Analisis AI ($selectedSymbol ${selectedTimeframe.label})")
                    }
                }
            }
        }

        // Active AI State
        item {
            when (analystState) {
                is AiAnalystUiState.Idle -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = tc.cardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tc.borderSubtle)
                    ) {
                        Text(
                            text = "Fitur Stop Loss, Take Profit, dan Manajemen Risiko selalu terbuka GRATIS bagi semua pengguna. " +
                                "Jika API Key market data belum diisi, AI menyusun kerangka struktur harga tanpa mengarang angka live.",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is AiAnalystUiState.Loading -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text(
                                text = analystState.statusText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                is AiAnalystUiState.Error -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = tc.bearishContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, tc.bearish.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = analystState.message,
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = tc.bearish
                        )
                    }
                }
                is AiAnalystUiState.Success -> {
                    AiReportCard(report = analystState.report, onDelete = null)
                }
            }
        }

        // Risk Disclaimer always displayed
        item {
            RiskDisclaimerBanner(compact = false)
        }

        // Saved History
        if (recentReports.isNotEmpty()) {
            item {
                SectionHeader(title = "Riwayat Analisis Lokal (Room)")
            }
            items(recentReports, key = { it.id }) { report ->
                AiReportCard(
                    report = report,
                    onDelete = { onDeleteReport(report.id) }
                )
            }
        }
    }
}

@Composable
private fun AiReportCard(
    report: AiAnalysisReport,
    onDelete: (() -> Unit)?
) {
    val tc = TerminalTheme.colors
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${report.symbol} • ${report.timeframe}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${report.dataStatusLabel} • ${Formatters.formatTimestamp(report.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TrendBiasPill(bias = report.trendBias)
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Hapus riwayat",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = report.probabilityNote,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )

            // Trade Plan Grid — Stop Loss & Risk Management always visible for Free & Premium!
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LevelBox("Entry Zone", report.entryZone, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                LevelBox("Stop Loss", report.stopLoss, tc.bearish, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LevelBox("Take Profit 1", report.takeProfit1, tc.bullish, Modifier.weight(1f))
                LevelBox("Take Profit 2", report.takeProfit2, tc.bullish, Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LevelBox("Support", report.supportLevels, tc.accentCyan, Modifier.weight(1f))
                LevelBox("Resistance", report.resistanceLevels, tc.gold, Modifier.weight(1f))
            }

            Text(
                text = "Rasio Risk/Reward: ${report.riskRewardRatio}",
                style = MaterialTheme.typography.labelLarge,
                color = tc.bullish
            )

            Text(
                text = "Alasan Analisis:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = report.rationale,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Risiko Utama: ${report.keyRisks}",
                style = MaterialTheme.typography.bodySmall,
                color = tc.warning
            )
        }
    }
}

@Composable
private fun LevelBox(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    Surface(
        modifier = modifier,
        color = tc.cardElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
