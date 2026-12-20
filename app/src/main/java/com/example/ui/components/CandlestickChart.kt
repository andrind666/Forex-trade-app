package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.core.Formatters
import com.example.domain.model.Candle
import com.example.domain.model.TechnicalIndicators
import com.example.ui.theme.MonoPriceSmall
import com.example.ui.theme.TerminalTheme
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun CandlestickChartCanvas(
    candles: List<Candle>,
    indicators: TechnicalIndicators,
    decimals: Int,
    showSma20: Boolean,
    showEma50: Boolean,
    showSupportResistance: Boolean,
    showTrendline: Boolean,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val primaryColor = MaterialTheme.colorScheme.primary
    val textMuted = MaterialTheme.colorScheme.onSurfaceVariant

    var selectedIndex by remember(candles) { mutableStateOf<Int?>(null) }

    val minPrice = remember(candles, indicators) {
        if (candles.isEmpty()) 0.0 else candles.minOf { it.low }
    }
    val maxPrice = remember(candles, indicators) {
        if (candles.isEmpty()) 1.0 else candles.maxOf { it.high }
    }
    val pad = (maxPrice - minPrice).let { if (it <= 0.0) 0.001 else it * 0.08 }
    val chartLow = minPrice - pad
    val chartHigh = maxPrice + pad
    val priceRange = (chartHigh - chartLow).coerceAtLeast(1e-6)

    val activeCandle = selectedIndex?.let { candles.getOrNull(it) } ?: candles.lastOrNull()

    Column(modifier = modifier.fillMaxWidth()) {
        if (activeCandle != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OhlcChip("O", Formatters.formatPrice(activeCandle.open, decimals))
                    OhlcChip("H", Formatters.formatPrice(activeCandle.high, decimals), tc.bullish)
                    OhlcChip("L", Formatters.formatPrice(activeCandle.low, decimals), tc.bearish)
                    OhlcChip("C", Formatters.formatPrice(activeCandle.close, decimals))
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .background(MaterialTheme.colorScheme.background, RoundedCornerShape(12.dp))
                .padding(4.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(candles) {
                        detectTapGestures { offset ->
                            if (candles.isNotEmpty()) {
                                val chartWidth = size.width - 68f
                                val step = chartWidth / candles.size.toFloat()
                                val tapped = (offset.x / step).toInt().coerceIn(0, candles.lastIndex)
                                selectedIndex = tapped
                            }
                        }
                    }
            ) {
                if (candles.isEmpty()) return@Canvas

                val priceAxisWidth = 68.dp.toPx()
                val plotWidth = (size.width - priceAxisWidth).coerceAtLeast(1f)
                val plotHeight = size.height
                val step = plotWidth / candles.size.toFloat()
                val bodyWidth = (step * 0.62f).coerceIn(2f, 18f)

                fun yForPrice(price: Double): Float {
                    val ratio = ((chartHigh - price) / priceRange).toFloat()
                    return ratio * plotHeight
                }

                // Subtle horizontal grid lines
                val gridLines = 5
                for (i in 0 until gridLines) {
                    val y = (plotHeight / (gridLines - 1)) * i
                    drawLine(
                        color = tc.borderSubtle,
                        start = Offset(0f, y),
                        end = Offset(plotWidth, y),
                        strokeWidth = 1f
                    )
                }

                // Support & Resistance dashed lines
                if (showSupportResistance) {
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                    indicators.supportLevels.forEach { lvl ->
                        val y = yForPrice(lvl)
                        if (y in 0f..plotHeight) {
                            drawLine(
                                color = tc.bullish.copy(alpha = 0.7f),
                                start = Offset(0f, y),
                                end = Offset(plotWidth, y),
                                strokeWidth = 2f,
                                pathEffect = dashEffect
                            )
                        }
                    }
                    indicators.resistanceLevels.forEach { lvl ->
                        val y = yForPrice(lvl)
                        if (y in 0f..plotHeight) {
                            drawLine(
                                color = tc.bearish.copy(alpha = 0.7f),
                                start = Offset(0f, y),
                                end = Offset(plotWidth, y),
                                strokeWidth = 2f,
                                pathEffect = dashEffect
                            )
                        }
                    }
                }

                // Candlesticks
                candles.forEachIndexed { idx, candle ->
                    val centerX = idx * step + step / 2f
                    val isBull = candle.close >= candle.open
                    val color = if (isBull) tc.bullish else tc.bearish

                    val highY = yForPrice(candle.high)
                    val lowY = yForPrice(candle.low)
                    drawLine(
                        color = color,
                        start = Offset(centerX, highY),
                        end = Offset(centerX, lowY),
                        strokeWidth = 1.6f
                    )

                    val openY = yForPrice(candle.open)
                    val closeY = yForPrice(candle.close)
                    val topY = min(openY, closeY)
                    val rectHeight = max(abs(closeY - openY), 2f)

                    drawRect(
                        color = color,
                        topLeft = Offset(centerX - bodyWidth / 2f, topY),
                        size = Size(bodyWidth, rectHeight)
                    )
                }

                // SMA 20
                if (showSma20 && indicators.sma20.isNotEmpty()) {
                    val path = Path()
                    var started = false
                    indicators.sma20.forEachIndexed { idx, value ->
                        if (value != null) {
                            val x = idx * step + step / 2f
                            val y = yForPrice(value)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                    }
                    drawPath(path = path, color = tc.gold, style = Stroke(width = 2.4f))
                }

                // EMA 50
                if (showEma50 && indicators.ema50.isNotEmpty()) {
                    val path = Path()
                    var started = false
                    indicators.ema50.forEachIndexed { idx, value ->
                        if (value != null) {
                            val x = idx * step + step / 2f
                            val y = yForPrice(value)
                            if (!started) {
                                path.moveTo(x, y)
                                started = true
                            } else {
                                path.lineTo(x, y)
                            }
                        }
                    }
                    drawPath(path = path, color = primaryColor, style = Stroke(width = 2.4f))
                }

                // Linear regression trendline
                if (showTrendline) {
                    val tl = indicators.trendline
                    if (tl != null) {
                        val startX = tl.startIndex * step + step / 2f
                        val endX = tl.endIndex * step + step / 2f
                        drawLine(
                            color = tc.accentCyan.copy(alpha = 0.85f),
                            start = Offset(startX, yForPrice(tl.startPrice)),
                            end = Offset(endX, yForPrice(tl.endPrice)),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 6f), 0f)
                        )
                    }
                }

                // Selected candle crosshair
                selectedIndex?.let { idx ->
                    val x = idx * step + step / 2f
                    drawLine(
                        color = textMuted.copy(alpha = 0.6f),
                        start = Offset(x, 0f),
                        end = Offset(x, plotHeight),
                        strokeWidth = 1.2f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                }

                // Last price horizontal marker
                val lastClose = candles.last().close
                val lastY = yForPrice(lastClose)
                val lastColor = if (candles.last().close >= candles.last().open) tc.bullish else tc.bearish
                drawLine(
                    color = lastColor.copy(alpha = 0.55f),
                    start = Offset(0f, lastY),
                    end = Offset(plotWidth + 6f, lastY),
                    strokeWidth = 1.5f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
                )
            }

            // Right-side price axis labels
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .height(262.dp)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                for (i in 0 until 5) {
                    val price = chartHigh - (priceRange / 4.0) * i
                    Text(
                        text = Formatters.formatPrice(price, decimals),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Compact legend row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showSma20) LegendDot("SMA20", tc.gold)
            if (showEma50) LegendDot("EMA50", primaryColor)
            if (showSupportResistance) {
                LegendDot("S/R", tc.bullish)
            }
            if (showTrendline) LegendDot("Trend", tc.accentCyan)
        }
    }
}

@Composable
private fun OhlcChip(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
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

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(4.dp)
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}
