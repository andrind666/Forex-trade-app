package com.example.data.ai

import android.util.Log
import com.example.core.DataStatus
import com.example.core.Formatters
import com.example.domain.model.AiAnalysisReport
import com.example.domain.model.Candle
import com.example.domain.model.NewsCategory
import com.example.domain.model.NewsImpact
import com.example.domain.model.NewsItem
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.Timeframe
import com.example.domain.model.TrendBias
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "AiAnalystService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

@Singleton
class AiAnalystService @Inject constructor() {

    private val analystSystemInstruction = content {
        text(
            "Anda adalah analis teknikal Forex dan Logam Mulia profesional berbahasa Indonesia. " +
                "Berikan analisis objektif, terukur, dan terstruktur berdasarkan data teknikal yang dikirimkan. " +
                "DILARANG keras mengklaim prediksi pasti benar atau menjamin keuntungan. " +
                "Selalu sertakan manajemen risiko yang jelas (Entry Zone, Stop Loss, Take Profit, Risk/Reward). " +
                "Jika data harga live tidak tersedia (status NO DATA), fokuskan pada kerangka analisis struktur " +
                "harga, level psikologis yang perlu dipantau, dan pemicu konfirmasi — jangan mengarang harga live."
        )
    }

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "trendBias" to Schema.enumeration(
                values = listOf("BULLISH", "BEARISH", "SIDEWAYS"),
                description = "Bias tren dominan berdasarkan data teknikal"
            ),
            "probabilityNote" to Schema.string(
                description = "Catatan probabilitas singkat yang realistis tanpa klaim kepastian, misal: Bias naik moderat selama bertahan di atas support kunci"
            ),
            "entryZone" to Schema.string(
                description = "Area entry potensial atau kondisi pemicu konfirmasi"
            ),
            "stopLoss" to Schema.string(
                description = "Level Stop Loss atau aturan invalidasi risiko"
            ),
            "takeProfit1" to Schema.string(
                description = "Target Take Profit pertama"
            ),
            "takeProfit2" to Schema.string(
                description = "Target Take Profit kedua"
            ),
            "riskRewardRatio" to Schema.string(
                description = "Estimasi rasio risiko terhadap imbal hasil, misal 1:2.0"
            ),
            "supportLevels" to Schema.string(
                description = "Level-level support penting"
            ),
            "resistanceLevels" to Schema.string(
                description = "Level-level resistance penting"
            ),
            "rationale" to Schema.string(
                description = "Penjelasan teknikal menyeluruh alasan analisis dalam Bahasa Indonesia"
            ),
            "keyRisks" to Schema.string(
                description = "Risiko utama dan berita makro yang dapat membatalkan skenario"
            )
        )
    )

    private val newsBriefingSchema = Schema.obj(
        properties = mapOf(
            "items" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Judul topik makro atau katalis pasar"),
                        "summary" to Schema.string(description = "Ringkasan dampak terhadap mata uang dan emas"),
                        "category" to Schema.enumeration(
                            values = listOf("ECONOMIC", "CENTRAL_BANK", "INFLATION", "GEOPOLITICS")
                        ),
                        "impact" to Schema.enumeration(
                            values = listOf("HIGH", "MEDIUM", "LOW")
                        ),
                        "affectedCurrencies" to Schema.string(
                            description = "Kode mata uang/logam terdampak dipisahkan koma, misal: USD, XAU, EUR"
                        )
                    )
                ),
                description = "Daftar 4 katalis makro utama untuk dipantau trader Forex dan Emas"
            )
        )
    )

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun newsConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = newsBriefingSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = analysisConfig(ThinkingLevel.LOW),
            systemInstruction = analystSystemInstruction
        )
    }

    private val fallbackAnalysisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = analysisConfig(ThinkingLevel.MINIMAL),
            systemInstruction = analystSystemInstruction
        )
    }

    private val primaryNewsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL_NAME,
            generationConfig = newsConfig(ThinkingLevel.LOW),
            systemInstruction = analystSystemInstruction
        )
    }

    private val fallbackNewsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL_NAME,
            generationConfig = newsConfig(ThinkingLevel.MINIMAL),
            systemInstruction = analystSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL_NAME) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL_NAME) }
    }

    suspend fun analyzeInstrument(
        symbol: String,
        timeframe: Timeframe,
        candles: List<Candle>,
        indicators: TechnicalIndicators,
        dataStatus: DataStatus,
        onStatusUpdate: (String) -> Unit = {}
    ): AiAnalysisReport {
        val decimals = Formatters.decimalsForSymbol(symbol)
        val prompt = buildAnalysisPrompt(symbol, timeframe, candles, indicators, dataStatus, decimals)

        val (jsonString, modelUsed) = runWithFallback(
            primary = primaryAnalysisModel,
            fallback = fallbackAnalysisModel
        ) { model, modelName ->
            onStatusUpdate("Menyusun analisis ($modelName)...")
            val buffer = StringBuilder()
            var receivedContent = false
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    receivedContent = true
                    buffer.append(delta)
                    onStatusUpdate("Menerima struktur analisis teknikal...")
                }
            }
            if (!receivedContent || buffer.isBlank()) {
                throw IllegalStateException("Model AI mengembalikan respons kosong.")
            }
            buffer.toString() to modelName
        }

        val json = JSONObject(jsonString)
        val bias = runCatching { TrendBias.valueOf(json.optString("trendBias", "SIDEWAYS")) }
            .getOrDefault(TrendBias.SIDEWAYS)

        return AiAnalysisReport(
            symbol = symbol,
            timeframe = timeframe.label,
            trendBias = bias,
            probabilityNote = json.optString("probabilityNote", "Menunggu konfirmasi struktur harga."),
            entryZone = json.optString("entryZone", "—"),
            stopLoss = json.optString("stopLoss", "Gunakan batas invalidasi swing terdekat."),
            takeProfit1 = json.optString("takeProfit1", "—"),
            takeProfit2 = json.optString("takeProfit2", "—"),
            riskRewardRatio = json.optString("riskRewardRatio", "1:2.0"),
            supportLevels = json.optString("supportLevels", "—"),
            resistanceLevels = json.optString("resistanceLevels", "—"),
            rationale = json.optString("rationale", ""),
            keyRisks = json.optString("keyRisks", "Volatilitas berita ekonomi dan pelebaran spread."),
            dataStatusLabel = dataStatus.label,
            modelUsed = modelUsed,
            createdAt = System.currentTimeMillis()
        )
    }

    suspend fun generateMacroBriefing(
        focusCategory: NewsCategory?,
        onStatusUpdate: (String) -> Unit = {}
    ): List<NewsItem> {
        val categoryHint = focusCategory?.displayName ?: "ekonomi global, bank sentral, inflasi, dan geopolitik"
        val prompt = """
            Buatkan 4 poin briefing edukasi katalis pasar (BUKAN berita breaking palsu dengan tanggal spesifik fiktif)
            yang paling relevan untuk trader Forex dan Gold (XAU/USD) dengan fokus pada: $categoryHint.
            Jelaskan mekanisme bagaimana indikator/peristiwa tersebut mempengaruhi USD, EUR, GBP, JPY, dan Emas.
            Gunakan Bahasa Indonesia yang ringkas, profesional, dan objektif.
        """.trimIndent()

        val (jsonString, modelUsed) = runWithFallback(
            primary = primaryNewsModel,
            fallback = fallbackNewsModel
        ) { model, modelName ->
            onStatusUpdate("Menyusun briefing makro ($modelName)...")
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            if (buffer.isBlank()) {
                throw IllegalStateException("Respons briefing AI kosong.")
            }
            buffer.toString() to modelName
        }

        val root = JSONObject(jsonString)
        val array = root.getJSONArray("items")
        val now = System.currentTimeMillis()
        return (0 until array.length()).map { idx ->
            val obj = array.getJSONObject(idx)
            val category = runCatching { NewsCategory.valueOf(obj.optString("category", "ECONOMIC")) }
                .getOrDefault(NewsCategory.ECONOMIC)
            val impact = runCatching { NewsImpact.valueOf(obj.optString("impact", "MEDIUM")) }
                .getOrDefault(NewsImpact.MEDIUM)
            NewsItem(
                id = "ai_brief_${now}_$idx",
                title = obj.optString("title", "Katalis Makro Forex"),
                summary = obj.optString("summary", ""),
                category = category,
                impact = impact,
                affectedCurrencies = obj.optString("affectedCurrencies", "USD, XAU"),
                source = "AI Macro Brief • $modelUsed",
                publishedAt = now - (idx * 1000L),
                isAiGenerated = true
            )
        }
    }

    private fun buildAnalysisPrompt(
        symbol: String,
        timeframe: Timeframe,
        candles: List<Candle>,
        indicators: TechnicalIndicators,
        dataStatus: DataStatus,
        decimals: Int
    ): String {
        if (candles.isEmpty()) {
            return """
                Instrumen: $symbol
                Timeframe: ${timeframe.label}
                Status Data Harga: NO DATA (API market data live belum dikonfigurasi)
                
                Tugas:
                Susun kerangka rencana trading dan analisis struktur pasar edukatif untuk $symbol pada timeframe ${timeframe.label}.
                Jangan mengarang angka harga live seolah-olah real-time. Untuk entryZone, stopLoss, takeProfit1, takeProfit2,
                supportLevels, dan resistanceLevels, tuliskan aturan berbasis struktur harga (misal: "Retest swing low H4 terdekat"
                atau "Invalidasi di bawah level support struktural").
            """.trimIndent()
        }

        val last = candles.last()
        val recentSlice = candles.takeLast(12).joinToString("\n") {
            "O:${Formatters.formatPrice(it.open, decimals)} " +
                "H:${Formatters.formatPrice(it.high, decimals)} " +
                "L:${Formatters.formatPrice(it.low, decimals)} " +
                "C:${Formatters.formatPrice(it.close, decimals)}"
        }
        val sma20 = indicators.sma20.lastOrNull()?.let { Formatters.formatPrice(it, decimals) } ?: "N/A"
        val ema50 = indicators.ema50.lastOrNull()?.let { Formatters.formatPrice(it, decimals) } ?: "N/A"
        val rsi = indicators.rsi14?.let { Formatters.formatPrice(it, 1) } ?: "N/A"
        val atr = indicators.atr14?.let { Formatters.formatPrice(it, decimals) } ?: "N/A"
        val supports = indicators.supportLevels.joinToString(", ") { Formatters.formatPrice(it, decimals) }.ifBlank { "Belum terdeteksi" }
        val resistances = indicators.resistanceLevels.joinToString(", ") { Formatters.formatPrice(it, decimals) }.ifBlank { "Belum terdeteksi" }

        return """
            Instrumen: $symbol
            Timeframe: ${timeframe.label}
            Status Data: ${dataStatus.label} (${if (dataStatus == DataStatus.DEMO) "Data simulasi non-live" else "Data Twelve Data"})
            Harga Terakhir: ${Formatters.formatPrice(last.close, decimals)}
            SMA(20): $sma20
            EMA(50): $ema50
            RSI(14): $rsi
            ATR(14): $atr
            Support Pivot: $supports
            Resistance Pivot: $resistances
            Bias Otomatis: ${indicators.detectedBias.displayName}
            
            12 Candle Terakhir (OHLC):
            $recentSlice
            
            Tugas:
            Berikan analisis teknikal profesional lengkap dengan Entry Zone, Stop Loss, TP1, TP2, Risk/Reward,
            Support/Resistance, alasan teknikal, dan risiko utama. Gunakan harga realistis yang konsisten dengan OHLC di atas.
            Sertakan catatan bahwa probabilitas bukan kepastian.
        """.trimIndent()
    }
}
