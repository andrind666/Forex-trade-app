package com.example.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface InstrumentDao {
    @Query("SELECT * FROM instruments ORDER BY category ASC, symbol ASC")
    fun observeAll(): Flow<List<InstrumentEntity>>

    @Query("SELECT * FROM instruments WHERE symbol = :symbol LIMIT 1")
    suspend fun getBySymbol(symbol: String): InstrumentEntity?

    @Query("SELECT COUNT(*) FROM instruments")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<InstrumentEntity>)

    @Query("UPDATE instruments SET isFavorite = :favorite WHERE symbol = :symbol")
    suspend fun updateFavorite(symbol: String, favorite: Boolean)
}

@Dao
interface QuoteDao {
    @Query("SELECT * FROM quote_cache")
    fun observeAll(): Flow<List<QuoteCacheEntity>>

    @Query("SELECT * FROM quote_cache WHERE symbol = :symbol LIMIT 1")
    suspend fun getQuote(symbol: String): QuoteCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(quote: QuoteCacheEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(quotes: List<QuoteCacheEntity>)

    @Query("DELETE FROM quote_cache WHERE status = 'DEMO'")
    suspend fun deleteDemoQuotes()

    @Query("DELETE FROM quote_cache")
    suspend fun clearAll()
}

@Dao
interface CandleDao {
    @Query(
        "SELECT * FROM candle_cache WHERE symbol = :symbol AND timeframe = :timeframe " +
            "ORDER BY epochMillis ASC"
    )
    fun observeCandles(symbol: String, timeframe: String): Flow<List<CandleCacheEntity>>

    @Query(
        "SELECT * FROM candle_cache WHERE symbol = :symbol AND timeframe = :timeframe " +
            "ORDER BY epochMillis ASC"
    )
    suspend fun getCandles(symbol: String, timeframe: String): List<CandleCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(candles: List<CandleCacheEntity>)

    @Query("DELETE FROM candle_cache WHERE symbol = :symbol AND timeframe = :timeframe")
    suspend fun deleteSeries(symbol: String, timeframe: String)

    @Query("DELETE FROM candle_cache WHERE status = 'DEMO'")
    suspend fun deleteDemoCandles()

    @Query("DELETE FROM candle_cache")
    suspend fun clearAll()
}

@Dao
interface AiAnalysisDao {
    @Query("SELECT * FROM ai_analysis_history ORDER BY createdAt DESC LIMIT 30")
    fun observeRecent(): Flow<List<AiAnalysisEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: AiAnalysisEntity): Long

    @Query("DELETE FROM ai_analysis_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ai_analysis_history")
    suspend fun clearAll()
}

@Dao
interface NewsDao {
    @Query("SELECT * FROM news_cache ORDER BY publishedAt DESC LIMIT 50")
    fun observeAll(): Flow<List<NewsCacheEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<NewsCacheEntity>)

    @Query("DELETE FROM news_cache")
    suspend fun clearAll()
}
