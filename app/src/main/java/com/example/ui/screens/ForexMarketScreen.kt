package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.InstrumentWithQuote
import com.example.ui.components.AdMobTestNativeSlot
import com.example.ui.components.InstrumentRowCard

@Composable
fun ForexMarketScreen(
    instruments: List<InstrumentWithQuote>,
    searchQuery: String,
    selectedCategory: InstrumentCategory?,
    showWatchlistOnly: Boolean,
    isPremium: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (InstrumentCategory?) -> Unit,
    onToggleWatchlistFilter: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    onOpenChart: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val forexOnly = instruments.filter { it.instrument.category != InstrumentCategory.METAL }
    val filtered = forexOnly.filter { item ->
        val matchesWatchlist = !showWatchlistOnly || item.instrument.isFavorite
        val matchesCategory = selectedCategory == null || item.instrument.category == selectedCategory
        val q = searchQuery.trim().lowercase()
        val matchesSearch = q.isEmpty() ||
            item.instrument.symbol.lowercase().contains(q) ||
            item.instrument.displayName.lowercase().contains(q)
        matchesWatchlist && matchesCategory && matchesSearch
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("forex_search_input"),
            placeholder = { Text("Cari pair (EUR/USD, JPY, IDR...)") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null && !showWatchlistOnly,
                onClick = { onSelectCategory(null) },
                label = { Text("Semua (${forexOnly.size})") },
                modifier = Modifier.testTag("filter_all_forex")
            )
            FilterChip(
                selected = showWatchlistOnly,
                onClick = onToggleWatchlistFilter,
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                label = { Text("Watchlist") },
                modifier = Modifier.testTag("filter_watchlist")
            )
            listOf(
                InstrumentCategory.MAJOR,
                InstrumentCategory.MINOR,
                InstrumentCategory.EXOTIC
            ).forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.displayName) },
                    modifier = Modifier.testTag("filter_${cat.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (filtered.isEmpty()) {
                item {
                    Text(
                        text = "Tidak ada instrumen yang cocok dengan filter saat ini.",
                        modifier = Modifier.padding(vertical = 24.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(filtered, key = { it.instrument.symbol }) { item ->
                    InstrumentRowCard(
                        item = item,
                        onClick = { onOpenChart(item.instrument.symbol) },
                        onToggleFavorite = {
                            onToggleFavorite(item.instrument.symbol, item.instrument.isFavorite)
                        }
                    )
                }
            }
            item {
                Spacer(modifier = Modifier.height(4.dp))
                AdMobTestNativeSlot(isPremium = isPremium)
            }
        }
    }
}
