package com.example.core

/**
 * Explicit data provenance status so demo or offline data is never disguised as live quotes.
 */
enum class DataStatus(val label: String) {
    LIVE("LIVE"),
    CACHED("CACHED"),
    DEMO("DEMO"),
    NO_DATA("NO DATA"),
    RATE_LIMITED("RATE LIMIT"),
    ERROR("ERROR")
}

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T, val status: DataStatus = DataStatus.LIVE) : ApiResult<T>
    data class RateLimited(val message: String, val retryAfterSeconds: Int = 60) : ApiResult<Nothing>
    data class NotConfigured(val message: String) : ApiResult<Nothing>
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>
}

object TradingConstants {
    const val DISCLAIMER_SHORT =
        "Edukatif • Bukan saran investasi pasti • Selalu gunakan Stop Loss"
    const val DISCLAIMER_FULL =
        "Trading Forex, Emas, dan Logam Mulia membawa risiko kerugian modal yang tinggi. " +
            "Seluruh analisis AI, level support/resistance, serta skenario entry/SL/TP hanya " +
            "bersifat informasi dan edukasi, bukan jaminan hasil atau saran keuangan pasti."
    const val FREE_DAILY_AI_LIMIT = 5
    const val REWARDED_AD_BONUS_AI = 3
    const val PREMIUM_DAILY_AI_LIMIT = 100
    const val TWELVE_DATA_BASE_URL = "https://api.twelvedata.com/"
    const val TWELVE_DATA_DEFAULT_RATE_LIMIT_PER_MIN = 8
    const val QUOTE_CACHE_TTL_MS = 60_000L
    const val CANDLE_CACHE_TTL_MS = 180_000L
}
