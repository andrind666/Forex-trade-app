package com.example.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        InstrumentEntity::class,
        QuoteCacheEntity::class,
        CandleCacheEntity::class,
        AiAnalysisEntity::class,
        NewsCacheEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AiForexDatabase : RoomDatabase() {
    abstract fun instrumentDao(): InstrumentDao
    abstract fun quoteDao(): QuoteDao
    abstract fun candleDao(): CandleDao
    abstract fun aiAnalysisDao(): AiAnalysisDao
    abstract fun newsDao(): NewsDao
}
