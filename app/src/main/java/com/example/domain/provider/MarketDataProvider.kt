package com.example.domain.provider

import com.example.core.ApiResult
import com.example.domain.model.Candle
import com.example.domain.model.MarketQuote
import com.example.domain.model.RateLimitState
import com.example.domain.model.Timeframe

/**
 * Hybrid Data Provider abstraction so new feeds (e.g., Polygon, Finnhub, AlphaVantage, OANDA)
 * can be plugged in without modifying repositories, ViewModels, or UI screens.
 */
interface MarketDataProvider {
    val providerName: String

    suspend fun isConfigured(): Boolean

    suspend fun getRateLimitState(): RateLimitState

    suspend fun fetchQuote(symbol: String): ApiResult<MarketQuote>

    suspend fun fetchQuotes(symbols: List<String>): ApiResult<List<MarketQuote>>

    suspend fun fetchTimeSeries(
        symbol: String,
        timeframe: Timeframe,
        outputSize: Int = timeframe.defaultOutputSize
    ): ApiResult<List<Candle>>
}
