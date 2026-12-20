package com.example.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "instruments")
data class InstrumentEntity(
    @PrimaryKey val symbol: String,
    val displayName: String,
    val baseCurrency: String,
    val quoteCurrency: String,
    val category: String,
    val decimals: Int,
    val pipSize: Double,
    val isFavorite: Boolean,
    val description: String
)

@Entity(tableName = "quote_cache")
data class QuoteCacheEntity(
    @PrimaryKey val symbol: String,
    val price: Double,
    val open: Double,
    val high: Double,
    val low: Double,
    val previousClose: Double,
    val change: Double,
    val percentChange: Double,
    val volume: Long?,
    val updatedAt: Long,
    val status: String,
    val source: String
)

@Entity(
    tableName = "candle_cache",
    primaryKeys = ["symbol", "timeframe", "epochMillis"]
)
data class CandleCacheEntity(
    val symbol: String,
    val timeframe: String,
    val epochMillis: Long,
    val timestampLabel: String,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Long?,
    val status: String,
    val cachedAt: Long
)

@Entity(tableName = "ai_analysis_history")
data class AiAnalysisEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val timeframe: String,
    val trendBias: String,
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

@Entity(tableName = "news_cache")
data class NewsCacheEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val category: String,
    val impact: String,
    val affectedCurrencies: String,
    val source: String,
    val publishedAt: Long,
    val isAiGenerated: Boolean
)
