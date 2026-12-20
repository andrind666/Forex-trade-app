package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class TwelveDataQuoteDto(
    val symbol: String? = null,
    val name: String? = null,
    val open: String? = null,
    val high: String? = null,
    val low: String? = null,
    val close: String? = null,
    @Json(name = "previous_close") val previousClose: String? = null,
    val change: String? = null,
    @Json(name = "percent_change") val percentChange: String? = null,
    val volume: String? = null,
    val timestamp: Long? = null,
    val status: String? = null,
    val code: Int? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class TwelveDataCandleDto(
    val datetime: String? = null,
    val open: String? = null,
    val high: String? = null,
    val low: String? = null,
    val close: String? = null,
    val volume: String? = null
)

@JsonClass(generateAdapter = true)
data class TwelveDataTimeSeriesDto(
    val status: String? = null,
    val code: Int? = null,
    val message: String? = null,
    val values: List<TwelveDataCandleDto>? = null
)

interface TwelveDataApiService {
    @GET("quote")
    suspend fun getQuote(
        @Query("symbol") symbol: String,
        @Query("apikey") apiKey: String
    ): TwelveDataQuoteDto

    @GET("time_series")
    suspend fun getTimeSeries(
        @Query("symbol") symbol: String,
        @Query("interval") interval: String,
        @Query("outputsize") outputSize: Int,
        @Query("apikey") apiKey: String
    ): TwelveDataTimeSeriesDto
}
