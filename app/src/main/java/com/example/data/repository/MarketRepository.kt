package com.example.data.repository

import com.example.core.ApiResult
import com.example.core.DataStatus
import com.example.core.TradingConstants
import com.example.data.local.db.AiAnalysisDao
import com.example.data.local.db.AiAnalysisEntity
import com.example.data.local.db.CandleCacheEntity
import com.example.data.local.db.CandleDao
import com.example.data.local.db.InstrumentDao
import com.example.data.local.db.InstrumentEntity
import com.example.data.local.db.InstrumentSeed
import com.example.data.local.db.NewsCacheEntity
import com.example.data.local.db.NewsDao
import com.example.data.local.db.QuoteCacheEntity
import com.example.data.local.db.QuoteDao
import com.example.data.local.prefs.SettingsDataStore
import com.example.domain.analysis.TechnicalCalculator
import com.example.domain.model.AiAnalysisReport
import com.example.domain.model.Candle
import com.example.domain.model.Instrument
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.InstrumentWithQuote
import com.example.domain.model.MarketQuote
import com.example.domain.model.NewsCategory
import com.example.domain.model.NewsImpact
import com.example.domain.model.NewsItem
import com.example.domain.model.ProviderDiagnostics
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.Timeframe
import com.example.domain.model.TrendBias
import com.example.domain.provider.MarketDataProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class SeriesFetchOutcome(
    val candles: List<Candle>,
    val indicators: TechnicalIndicators,
    val status: DataStatus,
    val message: String? = null
)

@Singleton
class MarketRepository @Inject constructor(
    private val instrumentDao: InstrumentDao,
    private val quoteDao: QuoteDao,
    private val candleDao: CandleDao,
    private val aiAnalysisDao: AiAnalysisDao,
    private val newsDao: NewsDao,
    private val settingsDataStore: SettingsDataStore,
    private val marketDataProvider: MarketDataProvider
) {
    private val _diagnostics = MutableStateFlow(
        ProviderDiagnostics(
            providerName = marketDataProvider.providerName,
            isApiKeyConfigured = false,
            lastStatus = DataStatus.NO_DATA
        )
    )
    val diagnostics: StateFlow<ProviderDiagnostics> = _diagnostics.asStateFlow()

    val instrumentsWithQuotes: Flow<List<InstrumentWithQuote>> =
        combine(
            instrumentDao.observeAll(),
            quoteDao.observeAll(),
            settingsDataStore.preferencesFlow
        ) { instruments, quotes, prefs ->
            val quoteMap = quotes.associateBy { it.symbol }
            instruments.map { entity ->
                val cached = quoteMap[entity.symbol]?.toDomain()
                val resolvedQuote = when {
                    cached != null && cached.status != DataStatus.DEMO -> cached
                    prefs.demoModeEnabled -> cached ?: DemoPreviewFactory.buildDemoQuote(entity.symbol)
                    else -> null
                }
                InstrumentWithQuote(entity.toDomain(), resolvedQuote)
            }
        }

    val recentAnalyses: Flow<List<AiAnalysisReport>> =
        aiAnalysisDao.observeRecent().map { list -> list.map { it.toDomain() } }

    val cachedNews: Flow<List<NewsItem>> =
        newsDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun ensureCatalogSeeded() {
        if (instrumentDao.count() == 0) {
            instrumentDao.insertAllIgnore(InstrumentSeed.defaultCatalog)
        }
        refreshDiagnostics()
    }

    suspend fun refreshDiagnostics(
        statusOverride: DataStatus? = null,
        errorOverride: String? = null
    ) {
        val prefs = settingsDataStore.getSnapshot()
        val configured = marketDataProvider.isConfigured()
        val rate = marketDataProvider.getRateLimitState()
        val status = statusOverride ?: when {
            configured && prefs.lastSyncEpochMillis > 0L -> DataStatus.CACHED
            prefs.demoModeEnabled -> DataStatus.DEMO
            else -> DataStatus.NO_DATA
        }
        _diagnostics.value = ProviderDiagnostics(
            providerName = marketDataProvider.providerName,
            isApiKeyConfigured = configured,
            lastSyncTime = prefs.lastSyncEpochMillis,
            lastStatus = status,
            lastErrorMessage = errorOverride,
            rateLimitState = rate
        )
    }

    suspend fun toggleFavorite(symbol: String, currentFavorite: Boolean) {
        instrumentDao.updateFavorite(symbol, !currentFavorite)
    }

    suspend fun setDemoMode(enabled: Boolean) {
        settingsDataStore.setDemoMode(enabled)
        if (!enabled) {
            quoteDao.deleteDemoQuotes()
            candleDao.deleteDemoCandles()
        } else {
            val demoQuotes = InstrumentSeed.defaultCatalog.map {
                DemoPreviewFactory.buildDemoQuote(it.symbol).toEntity()
            }
            quoteDao.upsertAll(demoQuotes)
        }
        refreshDiagnostics()
    }

    suspend fun refreshWatchlistQuotes(force: Boolean = false): Pair<DataStatus, String?> {
        val prefs = settingsDataStore.getSnapshot()
        if (!marketDataProvider.isConfigured()) {
            return if (prefs.demoModeEnabled) {
                val demoQuotes = InstrumentSeed.defaultCatalog.map {
                    DemoPreviewFactory.buildDemoQuote(it.symbol).toEntity()
                }
                quoteDao.upsertAll(demoQuotes)
                refreshDiagnostics(DataStatus.DEMO, null)
                DataStatus.DEMO to "Mode Preview DEMO aktif — harga bukan data pasar live."
            } else {
                refreshDiagnostics(DataStatus.NO_DATA, "API Key Twelve Data belum dikonfigurasi.")
                DataStatus.NO_DATA to "API Key Twelve Data belum diatur di Settings."
            }
        }

        // Prioritize Gold and core Majors to stay safely within free-tier 8 req/min limit.
        val prioritySymbols = listOf("XAU/USD", "EUR/USD", "GBP/USD", "USD/JPY", "XAG/USD")
        val now = System.currentTimeMillis()
        val symbolsToFetch = if (force) {
            prioritySymbols
        } else {
            prioritySymbols.filter { sym ->
                val existing = quoteDao.getQuote(sym)
                existing == null ||
                    existing.status == DataStatus.DEMO.name ||
                    (now - existing.updatedAt) > TradingConstants.QUOTE_CACHE_TTL_MS
            }
        }

        if (symbolsToFetch.isEmpty()) {
            refreshDiagnostics(DataStatus.CACHED, null)
            return DataStatus.CACHED to "Menampilkan quote cache terbaru (hemat kuota API)."
        }

        return when (val result = marketDataProvider.fetchQuotes(symbolsToFetch)) {
            is ApiResult.Success -> {
                quoteDao.upsertAll(result.data.map { it.toEntity() })
                settingsDataStore.setLastSyncTime(now)
                refreshDiagnostics(DataStatus.LIVE, null)
                DataStatus.LIVE to "Berhasil memperbarui ${result.data.size} instrumen dari Twelve Data."
            }
            is ApiResult.RateLimited -> {
                refreshDiagnostics(DataStatus.RATE_LIMITED, result.message)
                DataStatus.RATE_LIMITED to result.message
            }
            is ApiResult.NotConfigured -> {
                refreshDiagnostics(DataStatus.NO_DATA, result.message)
                DataStatus.NO_DATA to result.message
            }
            is ApiResult.Error -> {
                refreshDiagnostics(DataStatus.CACHED, result.message)
                DataStatus.ERROR to result.message
            }
        }
    }

    suspend fun loadTimeSeries(
        symbol: String,
        timeframe: Timeframe,
        forceRefresh: Boolean = false
    ): SeriesFetchOutcome {
        val prefs = settingsDataStore.getSnapshot()
        val cachedEntities = candleDao.getCandles(symbol, timeframe.label)
            .filter { it.status != DataStatus.DEMO.name }
        val now = System.currentTimeMillis()
        val isCacheFresh = cachedEntities.isNotEmpty() &&
            (now - cachedEntities.last().cachedAt) < TradingConstants.CANDLE_CACHE_TTL_MS

        if (!forceRefresh && isCacheFresh) {
            val candles = cachedEntities.map { it.toDomain(DataStatus.CACHED) }
            return SeriesFetchOutcome(
                candles = candles,
                indicators = TechnicalCalculator.calculate(candles),
                status = DataStatus.CACHED,
                message = "Data historis dari cache lokal Room."
            )
        }

        if (!marketDataProvider.isConfigured()) {
            if (cachedEntities.isNotEmpty()) {
                val candles = cachedEntities.map { it.toDomain(DataStatus.CACHED) }
                return SeriesFetchOutcome(
                    candles = candles,
                    indicators = TechnicalCalculator.calculate(candles),
                    status = DataStatus.CACHED,
                    message = "Offline / tanpa API Key — menampilkan candle tersimpan terakhir."
                )
            }
            return if (prefs.demoModeEnabled) {
                val demoCandles = DemoPreviewFactory.buildDemoCandles(symbol, timeframe)
                SeriesFetchOutcome(
                    candles = demoCandles,
                    indicators = TechnicalCalculator.calculate(demoCandles),
                    status = DataStatus.DEMO,
                    message = "DEMO • Data simulasi struktur chart (bukan harga live)."
                )
            } else {
                SeriesFetchOutcome(
                    candles = emptyList(),
                    indicators = TechnicalCalculator.calculate(emptyList()),
                    status = DataStatus.NO_DATA,
                    message = "API Key Twelve Data belum diatur. Konfigurasi di Settings atau aktifkan Mode Preview DEMO."
                )
            }
        }

        return when (val result = marketDataProvider.fetchTimeSeries(symbol, timeframe)) {
            is ApiResult.Success -> {
                candleDao.deleteSeries(symbol, timeframe.label)
                candleDao.upsertAll(result.data.map { it.toEntity(now) })
                settingsDataStore.setLastSyncTime(now)
                refreshDiagnostics(DataStatus.LIVE, null)
                SeriesFetchOutcome(
                    candles = result.data,
                    indicators = TechnicalCalculator.calculate(result.data),
                    status = DataStatus.LIVE,
                    message = "${result.data.size} candle dimuat dari Twelve Data."
                )
            }
            is ApiResult.RateLimited -> {
                refreshDiagnostics(DataStatus.RATE_LIMITED, result.message)
                fallbackSeries(cachedEntities, prefs.demoModeEnabled, symbol, timeframe, DataStatus.RATE_LIMITED, result.message)
            }
            is ApiResult.NotConfigured -> {
                fallbackSeries(cachedEntities, prefs.demoModeEnabled, symbol, timeframe, DataStatus.NO_DATA, result.message)
            }
            is ApiResult.Error -> {
                refreshDiagnostics(DataStatus.ERROR, result.message)
                fallbackSeries(cachedEntities, prefs.demoModeEnabled, symbol, timeframe, DataStatus.ERROR, result.message)
            }
        }
    }

    private fun fallbackSeries(
        cachedEntities: List<CandleCacheEntity>,
        demoEnabled: Boolean,
        symbol: String,
        timeframe: Timeframe,
        errorStatus: DataStatus,
        message: String
    ): SeriesFetchOutcome {
        return when {
            cachedEntities.isNotEmpty() -> {
                val candles = cachedEntities.map { it.toDomain(DataStatus.CACHED) }
                SeriesFetchOutcome(
                    candles = candles,
                    indicators = TechnicalCalculator.calculate(candles),
                    status = DataStatus.CACHED,
                    message = "$message (Menampilkan cache offline)"
                )
            }
            demoEnabled -> {
                val demo = DemoPreviewFactory.buildDemoCandles(symbol, timeframe)
                SeriesFetchOutcome(
                    candles = demo,
                    indicators = TechnicalCalculator.calculate(demo),
                    status = DataStatus.DEMO,
                    message = "$message (Fallback ke DEMO Preview)"
                )
            }
            else -> SeriesFetchOutcome(
                candles = emptyList(),
                indicators = TechnicalCalculator.calculate(emptyList()),
                status = errorStatus,
                message = message
            )
        }
    }

    suspend fun saveAnalysis(report: AiAnalysisReport): Long {
        return aiAnalysisDao.insert(report.toEntity())
    }

    suspend fun deleteAnalysis(id: Long) {
        aiAnalysisDao.deleteById(id)
    }

    suspend fun saveNewsItems(items: List<NewsItem>) {
        newsDao.upsertAll(items.map { it.toEntity() })
    }

    suspend fun clearAllCache() {
        quoteDao.clearAll()
        candleDao.clearAll()
        refreshDiagnostics()
    }

    // Mappers
    private fun InstrumentEntity.toDomain() = Instrument(
        symbol = symbol,
        displayName = displayName,
        baseCurrency = baseCurrency,
        quoteCurrency = quoteCurrency,
        category = runCatching { InstrumentCategory.valueOf(category) }.getOrDefault(InstrumentCategory.MAJOR),
        decimals = decimals,
        pipSize = pipSize,
        isFavorite = isFavorite,
        description = description
    )

    private fun QuoteCacheEntity.toDomain() = MarketQuote(
        symbol = symbol,
        price = price,
        open = open,
        high = high,
        low = low,
        previousClose = previousClose,
        change = change,
        percentChange = percentChange,
        volume = volume,
        updatedAt = updatedAt,
        status = runCatching { DataStatus.valueOf(status) }.getOrDefault(DataStatus.CACHED),
        source = source
    )

    private fun MarketQuote.toEntity() = QuoteCacheEntity(
        symbol = symbol,
        price = price,
        open = open,
        high = high,
        low = low,
        previousClose = previousClose,
        change = change,
        percentChange = percentChange,
        volume = volume,
        updatedAt = updatedAt,
        status = status.name,
        source = source
    )

    private fun CandleCacheEntity.toDomain(overrideStatus: DataStatus? = null) = Candle(
        symbol = symbol,
        timeframe = timeframe,
        timestampLabel = timestampLabel,
        epochMillis = epochMillis,
        open = open,
        high = high,
        low = low,
        close = close,
        volume = volume,
        status = overrideStatus ?: runCatching { DataStatus.valueOf(status) }.getOrDefault(DataStatus.CACHED)
    )

    private fun Candle.toEntity(cachedAt: Long) = CandleCacheEntity(
        symbol = symbol,
        timeframe = timeframe,
        epochMillis = epochMillis,
        timestampLabel = timestampLabel,
        open = open,
        high = high,
        low = low,
        close = close,
        volume = volume,
        status = status.name,
        cachedAt = cachedAt
    )

    private fun AiAnalysisEntity.toDomain() = AiAnalysisReport(
        id = id,
        symbol = symbol,
        timeframe = timeframe,
        trendBias = runCatching { TrendBias.valueOf(trendBias) }.getOrDefault(TrendBias.SIDEWAYS),
        probabilityNote = probabilityNote,
        entryZone = entryZone,
        stopLoss = stopLoss,
        takeProfit1 = takeProfit1,
        takeProfit2 = takeProfit2,
        riskRewardRatio = riskRewardRatio,
        supportLevels = supportLevels,
        resistanceLevels = resistanceLevels,
        rationale = rationale,
        keyRisks = keyRisks,
        dataStatusLabel = dataStatusLabel,
        modelUsed = modelUsed,
        createdAt = createdAt
    )

    private fun AiAnalysisReport.toEntity() = AiAnalysisEntity(
        id = id,
        symbol = symbol,
        timeframe = timeframe,
        trendBias = trendBias.name,
        probabilityNote = probabilityNote,
        entryZone = entryZone,
        stopLoss = stopLoss,
        takeProfit1 = takeProfit1,
        takeProfit2 = takeProfit2,
        riskRewardRatio = riskRewardRatio,
        supportLevels = supportLevels,
        resistanceLevels = resistanceLevels,
        rationale = rationale,
        keyRisks = keyRisks,
        dataStatusLabel = dataStatusLabel,
        modelUsed = modelUsed,
        createdAt = createdAt
    )

    private fun NewsCacheEntity.toDomain() = NewsItem(
        id = id,
        title = title,
        summary = summary,
        category = runCatching { NewsCategory.valueOf(category) }.getOrDefault(NewsCategory.ECONOMIC),
        impact = runCatching { NewsImpact.valueOf(impact) }.getOrDefault(NewsImpact.MEDIUM),
        affectedCurrencies = affectedCurrencies,
        source = source,
        publishedAt = publishedAt,
        isAiGenerated = isAiGenerated
    )

    private fun NewsItem.toEntity() = NewsCacheEntity(
        id = id,
        title = title,
        summary = summary,
        category = category.name,
        impact = impact.name,
        affectedCurrencies = affectedCurrencies,
        source = source,
        publishedAt = publishedAt,
        isAiGenerated = isAiGenerated
    )
}
