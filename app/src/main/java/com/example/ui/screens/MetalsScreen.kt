package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DataStatus
import com.example.core.Formatters
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.InstrumentWithQuote
import com.example.ui.components.DataStatusBadge
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.theme.MonoPriceLarge
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.TerminalTheme

@Composable
fun MetalsScreen(
    instruments: List<InstrumentWithQuote>,
    onToggleFavorite: (String, Boolean) -> Unit,
    onOpenChart: (String) -> Unit,
    onOpenAiAnalyst: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val metals = instruments.filter { it.instrument.category == InstrumentCategory.METAL }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.gold_metals_hero),
                    contentDescription = stringResource(R.string.cd_gold_hero),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.85f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "GOLD & PRECIOUS METALS",
                        style = MaterialTheme.typography.labelLarge,
                        color = tc.gold
                    )
                    Text(
                        text = "XAU • XAG • XPT • XPD Spot Terminal",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }

        items(metals, key = { it.instrument.symbol }) { item ->
            val inst = item.instrument
            val quote = item.quote
            val isGold = inst.symbol == "XAU/USD"

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenChart(inst.symbol) },
                color = tc.cardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isGold) tc.gold.copy(alpha = 0.55f) else tc.border
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = inst.symbol,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (isGold) tc.gold else MaterialTheme.colorScheme.onSurface
                                )
                                DataStatusBadge(status = quote?.status ?: DataStatus.NO_DATA)
                            }
                            Text(
                                text = inst.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onToggleFavorite(inst.symbol, inst.isFavorite) }) {
                            Icon(
                                imageVector = if (inst.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = stringResource(R.string.cd_toggle_watchlist),
                                tint = if (inst.isFavorite) tc.gold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = quote?.let { Formatters.formatPrice(it.price, inst.decimals) } ?: "NO DATA",
                            style = MonoPriceLarge,
                            color = if (quote != null) MaterialTheme.colorScheme.onSurface else tc.neutral
                        )
                        if (quote != null) {
                            val color = if (quote.percentChange >= 0) tc.bullish else tc.bearish
                            Text(
                                text = Formatters.formatPercent(quote.percentChange),
                                style = MonoPriceSmall,
                                color = color
                            )
                        }
                    }

                    Text(
                        text = inst.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onOpenChart(inst.symbol) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Filled.CandlestickChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Chart")
                        }
                        Button(
                            onClick = { onOpenAiAnalyst(inst.symbol) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            colors = if (isGold) {
                                ButtonDefaults.buttonColors(
                                    containerColor = tc.gold,
                                    contentColor = Color.Black
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            }
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI Analyst")
                        }
                    }
                }
            }
        }

        item {
            RiskDisclaimerBanner(compact = true)
        }
    }
}
