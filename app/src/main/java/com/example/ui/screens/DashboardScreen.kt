package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DataStatus
import com.example.core.Formatters
import com.example.data.local.prefs.AppPreferences
import com.example.domain.model.AiAnalysisReport
import com.example.domain.model.InstrumentWithQuote
import com.example.domain.model.ProviderDiagnostics
import com.example.ui.components.AdMobTestBannerSlot
import com.example.ui.components.DataStatusBadge
import com.example.ui.components.InstrumentRowCard
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.TrendBiasPill
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.TerminalTheme

@Composable
fun DashboardScreen(
    instruments: List<InstrumentWithQuote>,
    diagnostics: ProviderDiagnostics,
    preferences: AppPreferences,
    latestAiReport: AiAnalysisReport?,
    isRefreshing: Boolean,
    onRefreshClick: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onOpenChart: (String) -> Unit,
    onOpenAiAnalyst: (String) -> Unit,
    onOpenForex: () -> Unit,
    onOpenMetals: () -> Unit,
    onOpenSettings: () -> Unit,
    onEnableDemoMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val gold = instruments.firstOrNull { it.instrument.symbol == "XAU/USD" }
    val favorites = instruments.filter { it.instrument.isFavorite }
    val priced = instruments.filter { it.quote != null }
    val gainers = priced.sortedByDescending { it.quote?.percentChange ?: 0.0 }.take(2)
    val losers = priced.sortedBy { it.quote?.percentChange ?: 0.0 }.take(2)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Provider Connection & Market Status Banner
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
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "STATUS DATA MARKET",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = diagnostics.providerName +
                                    if (diagnostics.lastStatus == DataStatus.DEMO) " • Mode DEMO" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        DataStatusBadge(status = diagnostics.lastStatus)
                    }

                    Text(
                        text = when {
                            diagnostics.isApiKeyConfigured && diagnostics.lastSyncTime > 0L ->
                                "Sinkronisasi terakhir: ${Formatters.formatTimestamp(diagnostics.lastSyncTime)} • " +
                                    "Rate ${diagnostics.rateLimitState.requestsThisMinute}/${diagnostics.rateLimitState.maxPerMinute}/mnt"
                            preferences.demoModeEnabled ->
                                "Menampilkan dataset DEMO untuk preview chart & indikator. Harga ini BUKAN harga pasar live."
                            else ->
                                "API Key Twelve Data belum dikonfigurasi. Tidak ada harga palsu yang ditampilkan — status saat ini NO DATA."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!diagnostics.isApiKeyConfigured && !preferences.demoModeEnabled) {
                            Button(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_config_api_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Atur API Key")
                            }
                            OutlinedButton(
                                onClick = onEnableDemoMode,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_enable_demo_button"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = tc.gold)
                            ) {
                                Text("Preview DEMO")
                            }
                        } else {
                            OutlinedButton(
                                onClick = onRefreshClick,
                                enabled = !isRefreshing,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_refresh_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isRefreshing) "Memuat..." else "Refresh Quote")
                            }
                            Button(
                                onClick = { onOpenAiAnalyst("XAU/USD") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_ai_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("AI Analyst")
                            }
                        }
                    }
                }
            }
        }

        // Gold (XAU/USD) Spotlight Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gold_spotlight_card")
                    .clickable { onOpenChart("XAU/USD") },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.45f)),
                color = tc.goldContainer.copy(alpha = 0.35f)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    tc.goldContainer.copy(alpha = 0.85f),
                                    tc.cardSurface
                                )
                            )
                        )
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "GOLD SPOT • XAU/USD",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tc.gold
                                )
                                Text(
                                    text = "Ringkasan Kondisi Emas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            DataStatusBadge(status = gold?.quote?.status ?: DataStatus.NO_DATA)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = gold?.quote?.let { Formatters.formatPrice(it.price, 2) } ?: "NO DATA",
                                style = MonoPriceLarge,
                                color = if (gold?.quote != null) MaterialTheme.colorScheme.onSurface else tc.neutral
                            )
                            gold?.quote?.let { q ->
                                val cColor = if (q.percentChange >= 0) tc.bullish else tc.bearish
                                Text(
                                    text = "${Formatters.formatChange(q.change, 2)} (${Formatters.formatPercent(q.percentChange)})",
                                    style = MonoPriceSmall,
                                    color = cColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenChart("XAU/USD") },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.4f))
                            ) {
                                Icon(Icons.Filled.CandlestickChart, contentDescription = null, modifier = Modifier.size(16.dp), tint = tc.gold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Chart Emas", color = tc.gold)
                            }
                            OutlinedButton(
                                onClick = onOpenMetals,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, tc.border)
                            ) {
                                Text("Semua Logam")
                            }
                        }
                    }
                }
            }
        }

        // Market Overview KPIs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OverviewStatCard(
                    label = "Instrumen",
                    value = "${instruments.size}",
                    sub = "Forex + Metals",
                    modifier = Modifier.weight(1f)
                )
                OverviewStatCard(
                    label = "Watchlist",
                    value = "${favorites.size}",
                    sub = "Favorit",
                    modifier = Modifier.weight(1f)
                )
                OverviewStatCard(
                    label = "Kuota AI",
                    value = "${preferences.remainingAiQuota}",
                    sub = if (preferences.isPremiumUnlocked) "PREMIUM" else "FREE",
                    accentGold = preferences.isPremiumUnlocked,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Top Gainers & Losers
        item {
            SectionHeader(title = "Top Gainers & Losers", actionLabel = "Forex", onAction = onOpenForex)
        }
        item {
            if (priced.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = tc.cardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, tc.borderSubtle)
                ) {
                    Text(
                        text = "Belum ada data pergerakan harga. Hubungkan API Key Twelve Data atau aktifkan Preview DEMO di Settings.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MoverColumn(
                        title = "Top Gainers",
                        isGainer = true,
                        items = gainers,
                        onItemClick = onOpenChart,
                        modifier = Modifier.weight(1f)
                    )
                    MoverColumn(
                        title = "Top Losers",
                        isGainer = false,
                        items = losers,
                        onItemClick = onOpenChart,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // AI Signal Summary
        item {
            SectionHeader(
                title = "Ringkasan Sinyal AI",
                actionLabel = "Buka AI",
                onAction = { onOpenAiAnalyst(latestAiReport?.symbol ?: "XAU/USD") }
            )
        }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAiAnalyst(latestAiReport?.symbol ?: "XAU/USD") },
                color = tc.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                if (latestAiReport == null) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Belum ada laporan AI tersimpan",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Ketuk untuk menjalankan analisis teknikal AI otomatis lengkap dengan Stop Loss & Take Profit.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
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
                                text = "${latestAiReport.symbol} • ${latestAiReport.timeframe}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TrendBiasPill(bias = latestAiReport.trendBias)
                        }
                        Text(
                            text = latestAiReport.probabilityNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "SL: ${latestAiReport.stopLoss}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.bearish,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "R:R ${latestAiReport.riskRewardRatio}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.bullish
                            )
                        }
                    }
                }
            }
        }

        // Watchlist Instruments
        item {
            SectionHeader(title = "Instrumen Favorit", actionLabel = "Lihat Semua", onAction = onOpenForex)
        }
        items(favorites, key = { it.instrument.symbol }) { item ->
            InstrumentRowCard(
                item = item,
                onClick = { onOpenChart(item.instrument.symbol) },
                onToggleFavorite = { onToggleFavorite(item.instrument.symbol, item.instrument.isFavorite) }
            )
        }

        // AdMob Test Banner (Free users only)
        item {
            AdMobTestBannerSlot(isPremium = preferences.isPremiumUnlocked)
        }

        // Risk Disclaimer
        item {
            RiskDisclaimerBanner(compact = true)
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun OverviewStatCard(
    label: String,
    value: String,
    sub: String,
    accentGold: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    Surface(
        modifier = modifier,
        color = tc.cardSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tc.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MonoPriceMedium,
                color = if (accentGold) tc.gold else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = if (accentGold) tc.gold else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun MoverColumn(
    title: String,
    isGainer: Boolean,
    items: List<InstrumentWithQuote>,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val color = if (isGainer) tc.bullish else tc.bearish
    Surface(
        modifier = modifier,
        color = tc.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tc.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (isGainer) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = color
                )
            }
            items.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onItemClick(item.instrument.symbol) }
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.instrument.symbol,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = Formatters.formatPercent(item.quote?.percentChange),
                        style = MonoPriceSmall,
                        color = color
                    )
                }
            }
        }
    }
}
