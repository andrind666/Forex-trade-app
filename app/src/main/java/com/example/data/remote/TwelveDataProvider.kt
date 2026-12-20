package com.example.data.remote

import com.example.core.ApiResult
import com.example.core.DataStatus
import com.example.core.TradingConstants
import com.example.data.local.prefs.SettingsDataStore
import com.example.domain.model.Candle
import com.example.domain.model.MarketQuote
import com.example.domain.model.RateLimitState
import com.example.domain.model.Timeframe
import com.example.domain.provider.MarketDataProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TwelveDataProvider @Inject constructor(
    private val apiService: TwelveDataApiService,
    private val settingsDataStore: SettingsDataStore
) : MarketDataProvider {

    override val providerName: String = "Twelve Data"

    private val rateMutex = Mutex()
    private val requestTimestamps = ArrayDeque<Long>()
    private val maxPerMinute = TradingConstants.TWELVE_DATA_DEFAULT_RATE_LIMIT_PER_MIN

    private suspend fun getApiKey(): String {
        return settingsDataStore.getSnapshot().twelveDataApiKey.trim()
    }

    override suspend fun isConfigured(): Boolean = getApiKey().isNotBlank()

    override suspend fun getRateLimitState(): RateLimitState = rateMutex.withLock {
        pruneExpiredLocked(System.currentTimeMillis())
        val count = requestTimestamps.size
        val oldest = requestTimestamps.peekFirst()
        val resetIn = if (count >= maxPerMinute && oldest != null) {
            (((oldest + 60_000L) - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(1)
        } else {
            0
        }
        RateLimitState(
            requestsThisMinute = count,
            maxPerMinute = maxPerMinute,
            isThrottled = count >= maxPerMinute,
            resetInSeconds = resetIn
        )
    }

    private suspend fun tryAcquireSlot(): RateLimitState? = rateMutex.withLock {
        val now = System.currentTimeMillis()
        pruneExpiredLocked(now)
        if (requestTimestamps.size >= maxPerMinute) {
            val oldest = requestTimestamps.peekFirst() ?: now
            val waitSeconds = (((oldest + 60_000L) - now) / 1000L).toInt().coerceAtLeast(1)
            return RateLimitState(
                requestsThisMinute = requestTimestamps.size,
                maxPerMinute = maxPerMinute,
                isThrottled = true,
                resetInSeconds = waitSeconds
            )
        }
        requestTimestamps.addLast(now)
        return null
    }

    private fun pruneExpiredLocked(now: Long) {
        while (requestTimestamps.isNotEmpty()) {
            val first = requestTimestamps.peekFirst() ?: break
            if (now - first >= 60_000L) {
                requestTimestamps.pollFirst()
            } else {
                break
            }
        }
    }

    override suspend fun fetchQuote(symbol: String): ApiResult<MarketQuote> {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return ApiResult.NotConfigured(
                "API Key Twelve Data belum diatur. Buka menu Settings untuk menghubungkan data live."
            )
        }
        val throttled = tryAcquireSlot()
        if (throttled != null) {
            return ApiResult.RateLimited(
                message = "Batas request API (${throttled.maxPerMinute}/menit) tercapai. " +
                    "Menampilkan cache lokal. Coba lagi dalam ${throttled.resetInSeconds} dtk.",
                retryAfterSeconds = throttled.resetInSeconds
            )
        }

        return try {
            val dto = apiService.getQuote(symbol = symbol, apiKey = apiKey)
            if (dto.status == "error" || (dto.code != null && dto.code >= 400)) {
                return if (dto.code == 429) {
                    ApiResult.RateLimited(dto.message ?: "Rate limit Twelve Data tercapai.", 60)
                } else {
                    ApiResult.Error(dto.message ?: "Respons error dari Twelve Data.", dto.code)
                }
            }
            val price = dto.close?.toDoubleOrNull()
                ?: return ApiResult.Error("Data harga tidak lengkap untuk $symbol.")
            val open = dto.open?.toDoubleOrNull() ?: price
            val high = dto.high?.toDoubleOrNull() ?: price
            val low = dto.low?.toDoubleOrNull() ?: price
            val prevClose = dto.previousClose?.toDoubleOrNull() ?: open
            val change = dto.change?.toDoubleOrNull() ?: (price - prevClose)
            val percent = dto.percentChange?.toDoubleOrNull()
                ?: if (prevClose != 0.0) ((price - prevClose) / prevClose) * 100.0 else 0.0

            ApiResult.Success(
                MarketQuote(
                    symbol = symbol,
                    price = price,
                    open = open,
                    high = high,
                    low = low,
                    previousClose = prevClose,
                    change = change,
                    percentChange = percent,
                    volume = dto.volume?.toLongOrNull(),
                    updatedAt = (dto.timestamp?.times(1000L)) ?: System.currentTimeMillis(),
                    status = DataStatus.LIVE,
                    source = providerName
                ),
                status = DataStatus.LIVE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 429) {
                ApiResult.RateLimited("HTTP 429: Rate limit Twelve Data tercapai.", 60)
            } else {
                ApiResult.Error("HTTP ${e.code()}: Gagal memuat quote $symbol.", e.code())
            }
        } catch (e: IOException) {
            ApiResult.Error("Koneksi jaringan bermasalah. Menggunakan data offline bila tersedia.")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Kesalahan tidak diketahui saat memuat $symbol.")
        }
    }

    override suspend fun fetchQuotes(symbols: List<String>): ApiResult<List<MarketQuote>> {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return ApiResult.NotConfigured(
                "API Key Twelve Data belum diatur. Buka menu Settings untuk menghubungkan data live."
            )
        }
        val results = mutableListOf<MarketQuote>()
        var lastError: ApiResult<Nothing>? = null
        for (symbol in symbols) {
            when (val res = fetchQuote(symbol)) {
                is ApiResult.Success -> results.add(res.data)
                is ApiResult.RateLimited -> {
                    lastError = res
                    break
                }
                is ApiResult.NotConfigured -> return res
                is ApiResult.Error -> lastError = res
            }
        }
        return if (results.isNotEmpty()) {
            ApiResult.Success(results, DataStatus.LIVE)
        } else {
            lastError ?: ApiResult.Error("Tidak ada quote yang berhasil dimuat.")
        }
    }

    override suspend fun fetchTimeSeries(
        symbol: String,
        timeframe: Timeframe,
        outputSize: Int
    ): ApiResult<List<Candle>> {
        val apiKey = getApiKey()
        if (apiKey.isBlank()) {
            return ApiResult.NotConfigured(
                "API Key Twelve Data belum diatur. Atur di menu Settings untuk memuat candlestick live."
            )
        }
        val throttled = tryAcquireSlot()
        if (throttled != null) {
            return ApiResult.RateLimited(
                message = "Batas request API (${throttled.maxPerMinute}/menit) tercapai. " +
                    "Coba lagi dalam ${throttled.resetInSeconds} dtk.",
                retryAfterSeconds = throttled.resetInSeconds
            )
        }

        return try {
            val response = apiService.getTimeSeries(
                symbol = symbol,
                interval = timeframe.twelveDataInterval,
                outputSize = outputSize,
                apiKey = apiKey
            )
            if (response.status == "error" || (response.code != null && response.code >= 400)) {
                return if (response.code == 429) {
                    ApiResult.RateLimited(response.message ?: "Rate limit Twelve Data tercapai.", 60)
                } else {
                    ApiResult.Error(
                        response.message ?: "Respons error time series untuk $symbol.",
                        response.code
                    )
                }
            }
            val values = response.values.orEmpty()
            if (values.isEmpty()) {
                return ApiResult.Error("Data historis kosong untuk $symbol (${timeframe.label}).")
            }
            val candles = values.mapIndexedNotNull { idx, dto ->
                val open = dto.open?.toDoubleOrNull() ?: return@mapIndexedNotNull null
                val high = dto.high?.toDoubleOrNull() ?: return@mapIndexedNotNull null
                val low = dto.low?.toDoubleOrNull() ?: return@mapIndexedNotNull null
                val close = dto.close?.toDoubleOrNull() ?: return@mapIndexedNotNull null
                val rawDate = dto.datetime.orEmpty()
                Candle(
                    symbol = symbol,
                    timeframe = timeframe.label,
                    timestampLabel = rawDate,
                    epochMillis = parseDatetime(rawDate, fallbackOffset = idx.toLong()),
                    open = open,
                    high = high,
                    low = low,
                    close = close,
                    volume = dto.volume?.toLongOrNull(),
                    status = DataStatus.LIVE
                )
            }.sortedBy { it.epochMillis }

            ApiResult.Success(candles, DataStatus.LIVE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 429) {
                ApiResult.RateLimited("HTTP 429: Rate limit Twelve Data tercapai.", 60)
            } else {
                ApiResult.Error("HTTP ${e.code()}: Gagal memuat chart $symbol.", e.code())
            }
        } catch (e: IOException) {
            ApiResult.Error("Koneksi jaringan bermasalah. Menampilkan candle lokal bila tersedia.")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Gagal memproses time series $symbol.")
        }
    }

    private fun parseDatetime(raw: String, fallbackOffset: Long): Long {
        val patterns = listOf("yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd")
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(raw)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
                // Try next pattern
            }
        }
        return System.currentTimeMillis() - (fallbackOffset * 60_000L)
    }
}
