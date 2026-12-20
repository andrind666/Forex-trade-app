package com.example.data.repository

import com.example.core.DataStatus
import com.example.domain.model.Candle
import com.example.domain.model.MarketQuote
import com.example.domain.model.Timeframe
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Deterministic DEMO dataset used STRICTLY when the user explicitly toggles Demo Preview Mode.
 * Every record produced here carries DataStatus.DEMO and source = "DEMO (Bukan Live)" so it is
 * never presented as real market pricing.
 */
object DemoPreviewFactory {

    private val baselinePrices: Map<String, Double> = mapOf(
        "EUR/USD" to 1.08420,
        "GBP/USD" to 1.26740,
        "USD/JPY" to 154.320,
        "USD/CHF" to 0.88210,
        "AUD/USD" to 0.65480,
        "USD/CAD" to 1.38750,
        "NZD/USD" to 0.59820,
        "EUR/GBP" to 0.85540,
        "EUR/JPY" to 167.310,
        "GBP/JPY" to 195.580,
        "EUR/AUD" to 1.65570,
        "AUD/JPY" to 101.050,
        "GBP/CAD" to 1.75850,
        "CHF/JPY" to 174.940,
        "USD/SGD" to 1.33920,
        "USD/IDR" to 15840.00,
        "USD/ZAR" to 18.14500,
        "USD/MXN" to 19.92400,
        "USD/TRY" to 34.28500,
        "EUR/PLN" to 4.31250,
        "XAU/USD" to 2648.50,
        "XAG/USD" to 31.420,
        "XPT/USD" to 968.40,
        "XPD/USD" to 1012.75
    )

    fun buildDemoCandles(symbol: String, timeframe: Timeframe, count: Int = 60): List<Candle> {
        val base = baselinePrices[symbol] ?: 1.0
        val stepVol = when {
            symbol.startsWith("XAU") -> base * 0.0028
            symbol.startsWith("XAG") || symbol.startsWith("XPT") || symbol.startsWith("XPD") -> base * 0.0042
            symbol.endsWith("IDR") -> base * 0.0018
            symbol.endsWith("TRY") -> base * 0.0035
            else -> base * 0.0014
        }
        val seed = (symbol.hashCode() + timeframe.ordinal * 31).toDouble()
        val now = System.currentTimeMillis()
        val intervalMs = when (timeframe) {
            Timeframe.M1 -> 60_000L
            Timeframe.M5 -> 300_000L
            Timeframe.M15 -> 900_000L
            Timeframe.M30 -> 1_800_000L
            Timeframe.H1 -> 3_600_000L
            Timeframe.H4 -> 14_400_000L
            Timeframe.D1 -> 86_400_000L
            Timeframe.W1 -> 604_800_000L
            Timeframe.MN -> 2_592_000_000L
        }

        val candles = mutableListOf<Candle>()
        var prevClose = base * (0.992 + (sin(seed) * 0.004))
        for (i in 0 until count) {
            val phase = (i * 0.31) + seed * 0.05
            val wave = sin(phase) * stepVol + cos(phase * 0.43) * stepVol * 0.65
            val open = prevClose
            val close = max(base * 0.5, open + wave + stepVol * 0.08 * sin(i * 0.7))
            val bodyTop = max(open, close)
            val bodyBottom = min(open, close)
            val wickUp = stepVol * (0.25 + 0.35 * ((sin(i * 1.9 + seed) + 1.0) / 2.0))
            val wickDown = stepVol * (0.25 + 0.35 * ((cos(i * 1.7 + seed) + 1.0) / 2.0))
            val high = bodyTop + wickUp
            val low = max(base * 0.4, bodyBottom - wickDown)
            val ts = now - ((count - i) * intervalMs)

            candles.add(
                Candle(
                    symbol = symbol,
                    timeframe = timeframe.label,
                    timestampLabel = "DEMO #$i",
                    epochMillis = ts,
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = (1200 + (i % 17) * 145).toLong(),
                    status = DataStatus.DEMO
                )
            )
            prevClose = close
        }
        return candles
    }

    fun buildDemoQuote(symbol: String): MarketQuote {
        val candles = buildDemoCandles(symbol, Timeframe.H1, count = 25)
        val last = candles.last()
        val prev = candles.first()
        val change = last.close - prev.open
        val percent = if (prev.open != 0.0) (change / prev.open) * 100.0 else 0.0
        return MarketQuote(
            symbol = symbol,
            price = last.close,
            open = prev.open,
            high = candles.maxOf { it.high },
            low = candles.minOf { it.low },
            previousClose = prev.open,
            change = change,
            percentChange = percent,
            volume = candles.sumOf { it.volume ?: 0L },
            updatedAt = System.currentTimeMillis(),
            status = DataStatus.DEMO,
            source = "DEMO Preview (Bukan Harga Live)"
        )
    }
}
