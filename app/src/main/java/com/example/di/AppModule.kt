package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.BuildConfig
import com.example.core.TradingConstants
import com.example.data.local.db.AiAnalysisDao
import com.example.data.local.db.AiForexDatabase
import com.example.data.local.db.CandleDao
import com.example.data.local.db.InstrumentDao
import com.example.data.local.db.NewsDao
import com.example.data.local.db.QuoteDao
import com.example.data.remote.TwelveDataApiService
import com.example.data.remote.TwelveDataProvider
import com.example.domain.provider.MarketDataProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AiForexDatabase {
        return Room.databaseBuilder(
            context,
            AiForexDatabase::class.java,
            "ai_forex_intelligence.db"
        ).fallbackToDestructiveMigration(true)
            .build()
    }

    @Provides
    fun provideInstrumentDao(db: AiForexDatabase): InstrumentDao = db.instrumentDao()

    @Provides
    fun provideQuoteDao(db: AiForexDatabase): QuoteDao = db.quoteDao()

    @Provides
    fun provideCandleDao(db: AiForexDatabase): CandleDao = db.candleDao()

    @Provides
    fun provideAiAnalysisDao(db: AiForexDatabase): AiAnalysisDao = db.aiAnalysisDao()

    @Provides
    fun provideNewsDao(db: AiForexDatabase): NewsDao = db.newsDao()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideMoshi(): Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit {
        return Retrofit.Builder()
            .baseUrl(TradingConstants.TWELVE_DATA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideTwelveDataApi(retrofit: Retrofit): TwelveDataApiService {
        return retrofit.create(TwelveDataApiService::class.java)
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ProviderBindingModule {

    @Binds
    @Singleton
    abstract fun bindMarketDataProvider(impl: TwelveDataProvider): MarketDataProvider
}
