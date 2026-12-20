package com.example.domain.analysis

import com.example.domain.model.Candle
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.TrendBias
import com.example.domain.model.TrendlinePoints
import kotlin.math.abs
import kotlin.math.max

/**
 * Deterministic technical indicator math operating strictly on supplied Candle series.
 * Returns empty / null values when insufficient candles exist rather than fabricating readings.
 */
object TechnicalCalculator {

    fun calculate(candles: List<Candle>): TechnicalIndicators {
        if (candles.isEmpty()) return TechnicalIndicators()

        val closes = candles.map { it.close }
        val sma20 = calculateSma(closes, 20)
        val ema50 = calculateEma(closes, 50)
        val rsi14 = calculateRsi(closes, 14)
        val atr14 = calculateAtr(candles, 14)
        val (supports, resistances) = detectSupportResistance(candles)
        val trendline = calculateTrendline(closes)
        val bias = inferBias(closes, sma20, ema50, trendline)

        return TechnicalIndicators(
            sma20 = sma20,
            ema50 = ema50,
            rsi14 = rsi14,
            atr14 = atr14,
            supportLevels = supports,
            resistanceLevels = resistances,
            trendline = trendline,
            detectedBias = bias
        )
    }

    private fun calculateSma(values: List<Double>, period: Int): List<Double?> {
        if (values.size < period) return List(values.size) { null }
        val result = MutableList<Double?>(values.size) { null }
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) sum -= values[i - period]
            if (i >= period - 1) {
                result[i] = sum / period
            }
        }
        return result
    }

    private fun calculateEma(values: List<Double>, period: Int): List<Double?> {
        if (values.isEmpty()) return emptyList()
        val effectivePeriod = if (values.size < period) max(5, values.size / 2) else period
        if (values.size < effectivePeriod) return List(values.size) { null }
        val result = MutableList<Double?>(values.size) { null }
        val multiplier = 2.0 / (effectivePeriod + 1.0)
        val initialSma = values.take(effectivePeriod).average()
        result[effectivePeriod - 1] = initialSma
        var prevEma = initialSma
        for (i in effectivePeriod until values.size) {
            val current = (values[i] - prevEma) * multiplier + prevEma
            result[i] = current
            prevEma = current
        }
        return result
    }

    private fun calculateRsi(closes: List<Double>, period: Int): Double? {
        if (closes.size <= period) return null
        var avgGain = 0.0
        var avgLoss = 0.0
        for (i in 1..period) {
            val diff = closes[i] - closes[i - 1]
            if (diff > 0) avgGain += diff else avgLoss += abs(diff)
        }
        avgGain /= period
        avgLoss /= period
        for (i in (period + 1) until closes.size) {
            val diff = closes[i] - closes[i - 1]
            val gain = if (diff > 0) diff else 0.0
            val loss = if (diff < 0) abs(diff) else 0.0
            avgGain = ((avgGain * (period - 1)) + gain) / period
            avgLoss = ((avgLoss * (period - 1)) + loss) / period
        }
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return 100.0 - (100.0 / (1.0 + rs))
    }

    private fun calculateAtr(candles: List<Candle>, period: Int): Double? {
        if (candles.size <= period) return null
        val trueRanges = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val cur = candles[i]
            val prevClose = candles[i - 1].close
            val tr = max(
                cur.high - cur.low,
                max(abs(cur.high - prevClose), abs(cur.low - prevClose))
            )
            trueRanges.add(tr)
        }
        if (trueRanges.size < period) return null
        return trueRanges.takeLast(period).average()
    }

    private fun detectSupportResistance(candles: List<Candle>): Pair<List<Double>, List<Double>> {
        if (candles.size < 10) return Pair(emptyList(), emptyList())
        val lastClose = candles.last().close
        val window = 2
        val pivotLows = mutableListOf<Double>()
        val pivotHighs = mutableListOf<Double>()

        for (i in window until (candles.size - window)) {
            val current = candles[i]
            val isLow = (1..window).all {
                current.low <= candles[i - it].low && current.low <= candles[i + it].low
            }
            val isHigh = (1..window).all {
                current.high >= candles[i - it].high && current.high >= candles[i + it].high
            }
            if (isLow) pivotLows.add(current.low)
            if (isHigh) pivotHighs.add(current.high)
        }

        val supports = clusterLevels(pivotLows.filter { it <= lastClose })
            .sortedDescending()
            .take(2)
            .ifEmpty { listOf(candles.minOf { it.low }) }

        val resistances = clusterLevels(pivotHighs.filter { it >= lastClose })
            .sorted()
            .take(2)
            .ifEmpty { listOf(candles.maxOf { it.high }) }

        return Pair(supports, resistances)
    }

    private fun clusterLevels(levels: List<Double>): List<Double> {
        if (levels.isEmpty()) return emptyList()
        val sorted = levels.sorted()
        val range = max(sorted.last() - sorted.first(), sorted.last() * 0.001)
        val threshold = range * 0.08
        val clusters = mutableListOf<MutableList<Double>>()
        for (lvl in sorted) {
            val existing = clusters.lastOrNull()
            if (existing == null || abs(lvl - existing.average()) > threshold) {
                clusters.add(mutableListOf(lvl))
            } else {
                existing.add(lvl)
            }
        }
        return clusters.map { it.average() }
    }

    private fun calculateTrendline(closes: List<Double>): TrendlinePoints? {
        if (closes.size < 6) return null
        val lookback = minOf(closes.size, 40)
        val startIdx = closes.size - lookback
        val slice = closes.subList(startIdx, closes.size)
        val n = slice.size.toDouble()
        val sumX = (0 until slice.size).sumOf { it.toDouble() }
        val sumY = slice.sum()
        val sumXY = slice.indices.sumOf { it * slice[it] }
        val sumX2 = slice.indices.sumOf { (it * it).toDouble() }
        val denom = n * sumX2 - sumX * sumX
        if (abs(denom) < 1e-12) return null
        val slope = (n * sumXY - sumX * sumY) / denom
        val intercept = (sumY - slope * sumX) / n
        return TrendlinePoints(
            startIndex = startIdx,
            startPrice = intercept,
            endIndex = closes.lastIndex,
            endPrice = intercept + slope * (slice.size - 1),
            slopePerBar = slope
        )
    }

    private fun inferBias(
        closes: List<Double>,
        sma20: List<Double?>,
        ema50: List<Double?>,
        trendline: TrendlinePoints?
    ): TrendBias {
        val last = closes.lastOrNull() ?: return TrendBias.SIDEWAYS
        val s20 = sma20.lastOrNull()
        val e50 = ema50.lastOrNull()
        val slope = trendline?.slopePerBar ?: 0.0
        val relativeSlope = if (last > 0) slope / last else 0.0

        var score = 0
        if (s20 != null) {
            if (last > s20) score += 1 else score -= 1
        }
        if (e50 != null) {
            if (last > e50) score += 1 else score -= 1
        }
        if (relativeSlope > 0.00015) score += 1
        if (relativeSlope < -0.00015) score -= 1

        return when {
            score >= 2 -> TrendBias.BULLISH
            score <= -2 -> TrendBias.BEARISH
            else -> TrendBias.SIDEWAYS
        }
    }
}
