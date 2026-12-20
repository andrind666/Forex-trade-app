package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.DataStatus
import com.example.core.Formatters
import com.example.domain.model.NewsCategory
import com.example.domain.model.NewsImpact
import com.example.domain.model.NewsItem
import com.example.ui.components.AdMobTestBannerSlot
import com.example.ui.components.DataStatusBadge
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.theme.TerminalTheme
import com.example.ui.viewmodel.NewsBriefUiState

@Composable
fun MarketNewsScreen(
    newsItems: List<NewsItem>,
    selectedCategory: NewsCategory?,
    briefState: NewsBriefUiState,
    isPremium: Boolean,
    onSelectCategory: (NewsCategory?) -> Unit,
    onGenerateBrief: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val filtered = if (selectedCategory == null) newsItems else newsItems.filter { it.category == selectedCategory }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Feed Berita Ekonomi & Makro",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Belum ada API breaking news eksternal yang terhubung.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        DataStatusBadge(status = DataStatus.NO_DATA)
                    }

                    Text(
                        text = "Untuk menjaga akurasi, aplikasi tidak menampilkan berita fiktif. " +
                            "Gunakan AI Macro Briefing untuk mempelajari katalis bank sentral, inflasi, dan geopolitik.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onGenerateBrief,
                        enabled = briefState !is NewsBriefUiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_macro_brief_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        if (briefState is NewsBriefUiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(briefState.statusText)
                        } else {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Susun AI Macro Briefing")
                        }
                    }

                    if (briefState is NewsBriefUiState.Error) {
                        Text(
                            text = briefState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.bearish
                        )
                    }
                    if (briefState is NewsBriefUiState.Success) {
                        Text(
                            text = briefState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.bullish
                        )
                    }
                }
            }
        }

        // Categories: Economic, Central Bank, Inflation, Geopolitics
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("Semua") }
                )
                NewsCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat.displayName) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Newspaper,
                        contentDescription = null,
                        tint = tc.neutral,
                        modifier = Modifier.size(36.dp)
                    )
                    Text(
                        text = "Belum ada briefing tersimpan untuk kategori ini.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { item ->
                NewsCard(item = item)
            }
        }

        item {
            AdMobTestBannerSlot(isPremium = isPremium)
            Spacer(modifier = Modifier.height(6.dp))
            RiskDisclaimerBanner(compact = true)
        }
    }
}

@Composable
private fun NewsCard(item: NewsItem) {
    val tc = TerminalTheme.colors
    val (impactBg, impactFg) = when (item.impact) {
        NewsImpact.HIGH -> tc.bearishContainer to tc.bearish
        NewsImpact.MEDIUM -> tc.warningContainer to tc.warning
        NewsImpact.LOW -> tc.neutralContainer to tc.neutral
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tc.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tc.borderSubtle)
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
                Surface(color = impactBg, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "${item.impact.displayName} • ${item.category.displayName.uppercase()}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = impactFg
                    )
                }
                Text(
                    text = Formatters.formatTimestamp(item.publishedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = item.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Dampak: ${item.affectedCurrencies}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.source,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
