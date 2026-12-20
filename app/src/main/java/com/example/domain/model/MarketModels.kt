package com.example.domain.model

import com.example.core.DataStatus

enum class InstrumentCategory(val displayName: String) {
    MAJOR("Major"),
    MINOR("Minor"),
    EXOTIC("Exotic"),
    METAL("Metals")
}

enum class Timeframe(val label: String, val twelveDataInterval: String, val defaultOutputSize: Int) {
    M1("M1", "1min", 80),
    M5("M5", "5min", 80),
    M15("M15", "15min", 80),
    M30("M30", "30min", 80),
    H1("H1", "1h", 80),
    H4("H4", "4h", 80),
    D1("D1", "1day", 90),
    W1("W1", "1week", 60),
    MN("MN", "1month", 48)
}

enum class TrendBias(val displayName: String) {
    BULLISH("BULLISH"),
    BEARISH("BEARISH"),
    SIDEWAYS("SIDEWAYS")
}

enum class NewsCategory(val displayName: String) {
    ECONOMIC("Ekonomi"),
    CENTRAL_BANK("Bank Sentral"),
    INFLATION("Inflasi"),
    GEOPOLITICS("Geopolitik")
}

enum class NewsImpact(val displayName: String) {
    HIGH("HIGH"),
    MEDIUM("MEDIUM"),
    LOW("LOW")
}

enum class SubscriptionTier(val displayName: String) {
    FREE("FREE"),
    PREMIUM("PREMIUM")
}

data class Instrument(
    val symbol: String,
    val displayName: String,
    val baseCurrency: String,
    val quoteCurrency: String,
    val category: InstrumentCategory,
    val decimals: Int,
    val pipSize: Double,
    val isFavorite: Boolean = false,
    val description: String = ""
)

data class MarketQuote(
    val symbol: String,
    val price: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val previousClose: Double,
    val change: Double,
    val percentChange: Double,
    val volume: Long? = null,
    val updatedAt: Long,
    val status: DataStatus,
    val source: String
)

data class InstrumentWithQuote(
    val instrument: Instrument,
    val quote: MarketQuote?
)

data class Candle(
    val symbol: String,
    val timeframe: String,
    val timestampLabel: String,
    val epochMillis: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long? = null,
    val status: DataStatus = DataStatus.LIVE
)

data class TrendlinePoints(
    val startIndex: Int,
    val startPrice: Double,
    val endIndex: Int,
    val endPrice: Double,
    val slopePerBar: Double
)

data class TechnicalIndicators(
    val sma20: List<Double?> = emptyList(),
    val ema50: List<Double?> = emptyList(),
    val rsi14: Double? = null,
    val atr14: Double? = null,
    val supportLevels: List<Double> = emptyList(),
    val resistanceLevels: List<Double> = emptyList(),
    val trendline: TrendlinePoints? = null,
    val detectedBias: TrendBias = TrendBias.SIDEWAYS
)

data class AiAnalysisReport(
    val id: Long = 0,
    val symbol: String,
    val timeframe: String,
    val trendBias: TrendBias,
    val probabilityNote: String,
    val entryZone: String,
    val stopLoss: String,
    val takeProfit1: String,
    val takeProfit2: String,
    val riskRewardRatio: String,
    val supportLevels: String,
    val resistanceLevels: String,
    val rationale: String,
    val keyRisks: String,
    val dataStatusLabel: String,
    val modelUsed: String,
    val createdAt: Long
)

data class NewsItem(
    val id: String,
    val title: String,
    val summary: String,
    val category: NewsCategory,
    val impact: NewsImpact,
    val affectedCurrencies: String,
    val source: String,
    val publishedAt: Long,
    val isAiGenerated: Boolean = false
)

data class RateLimitState(
    val requestsThisMinute: Int = 0,
    val maxPerMinute: Int = 8,
    val isThrottled: Boolean = false,
    val resetInSeconds: Int = 0
)

data class ProviderDiagnostics(
    val providerName: String,
    val isApiKeyConfigured: Boolean,
    val lastSyncTime: Long = 0L,
    val lastStatus: DataStatus = DataStatus.NO_DATA,
    val lastErrorMessage: String? = null,
    val rateLimitState: RateLimitState = RateLimitState()
)
