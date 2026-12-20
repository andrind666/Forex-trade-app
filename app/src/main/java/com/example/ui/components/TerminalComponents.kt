package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DataStatus
import com.example.core.Formatters
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.InstrumentWithQuote
import com.example.domain.model.TrendBias
import com.example.ui.theme.MonoPriceMedium
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.TerminalTheme

@Composable
fun DataStatusBadge(
    status: DataStatus,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val (bg, fg) = when (status) {
        DataStatus.LIVE -> tc.bullishContainer to tc.bullish
        DataStatus.CACHED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
        DataStatus.DEMO -> tc.goldContainer to tc.gold
        DataStatus.RATE_LIMITED -> tc.warningContainer to tc.warning
        DataStatus.ERROR -> tc.bearishContainer to tc.bearish
        DataStatus.NO_DATA -> tc.neutralContainer to tc.neutral
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TrendBiasPill(
    bias: TrendBias,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val (bg, fg) = when (bias) {
        TrendBias.BULLISH -> tc.bullishContainer to tc.bullish
        TrendBias.BEARISH -> tc.bearishContainer to tc.bearish
        TrendBias.SIDEWAYS -> tc.neutralContainer to tc.neutral
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = bias.displayName,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RiskDisclaimerBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val tc = TerminalTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tc.warningContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, tc.warning.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = tc.warning,
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.risk_disclaimer_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = tc.warning
                )
                Text(
                    text = stringResource(R.string.risk_disclaimer_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (compact) 2 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun InstrumentRowCard(
    item: InstrumentWithQuote,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val instrument = item.instrument
    val quote = item.quote
    val isMetal = instrument.category == InstrumentCategory.METAL

    val changeColor = when {
        quote == null -> tc.neutral
        quote.percentChange > 0 -> tc.bullish
        quote.percentChange < 0 -> tc.bearish
        else -> tc.neutral
    }

    val badgeBg = if (isMetal) tc.goldContainer else MaterialTheme.colorScheme.primaryContainer
    val badgeFg = if (isMetal) tc.gold else MaterialTheme.colorScheme.primary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("instrument_row_${instrument.symbol.replace("/", "_")}")
            .clickable(onClick = onClick),
        color = tc.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tc.borderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = instrument.baseCurrency.take(3),
                    style = MaterialTheme.typography.labelLarge,
                    color = badgeFg
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = instrument.symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = tc.cardElevated,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = instrument.category.displayName.uppercase(),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = instrument.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (quote != null) {
                        Formatters.formatPrice(quote.price, instrument.decimals)
                    } else {
                        "NO DATA"
                    },
                    style = if (quote != null) MonoPriceMedium else MaterialTheme.typography.labelMedium,
                    color = if (quote != null) MaterialTheme.colorScheme.onSurface else tc.neutral
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (quote != null) {
                        if (quote.status == DataStatus.DEMO) {
                            Text(
                                text = "DEMO",
                                style = MaterialTheme.typography.labelSmall,
                                color = tc.gold
                            )
                        }
                        Text(
                            text = Formatters.formatPercent(quote.percentChange),
                            style = MonoPriceSmall,
                            color = changeColor
                        )
                    } else {
                        Text(
                            text = "Tap chart",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("fav_${instrument.symbol.replace("/", "_")}")
            ) {
                Icon(
                    imageVector = if (instrument.isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(R.string.cd_toggle_watchlist),
                    tint = if (instrument.isFavorite) tc.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
