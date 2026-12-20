package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiAnalystService
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.repository.MarketRepository
import com.example.domain.model.AiAnalysisReport
import com.example.domain.model.NewsCategory
import com.example.domain.model.NewsItem
import com.example.domain.model.Timeframe
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "AiNewsViewModel"

sealed interface AiAnalystUiState {
    data object Idle : AiAnalystUiState
    data class Loading(val statusText: String) : AiAnalystUiState
    data class Success(val report: AiAnalysisReport) : AiAnalystUiState
    data class Error(val message: String) : AiAnalystUiState
}

sealed interface NewsBriefUiState {
    data object Idle : NewsBriefUiState
    data class Loading(val statusText: String) : NewsBriefUiState
    data class Success(val message: String) : NewsBriefUiState
    data class Error(val message: String) : NewsBriefUiState
}

@HiltViewModel
class AiNewsViewModel @Inject constructor(
    private val repository: MarketRepository,
    private val aiService: AiAnalystService,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val recentAnalyses: StateFlow<List<AiAnalysisReport>> = repository.recentAnalyses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val newsItems: StateFlow<List<NewsItem>> = repository.cachedNews
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _analystState = MutableStateFlow<AiAnalystUiState>(AiAnalystUiState.Idle)
    val analystState: StateFlow<AiAnalystUiState> = _analystState.asStateFlow()

    private val _newsBriefState = MutableStateFlow<NewsBriefUiState>(NewsBriefUiState.Idle)
    val newsBriefState: StateFlow<NewsBriefUiState> = _newsBriefState.asStateFlow()

    private val _selectedNewsCategory = MutableStateFlow<NewsCategory?>(null)
    val selectedNewsCategory: StateFlow<NewsCategory?> = _selectedNewsCategory.asStateFlow()

    fun selectNewsCategory(category: NewsCategory?) {
        _selectedNewsCategory.value = category
    }

    fun runAiAnalysis(symbol: String, timeframe: Timeframe) {
        viewModelScope.launch {
            val allowed = settingsDataStore.consumeAiCredit()
            if (!allowed) {
                _analystState.value = AiAnalystUiState.Error(
                    "Kuota analisis AI harian habis. Tonton Rewarded Ad (Test Mode) untuk +3 kuota atau upgrade ke Premium."
                )
                return@launch
            }

            _analystState.value = AiAnalystUiState.Loading("Menyiapkan data teknikal $symbol (${timeframe.label})...")
            try {
                val series = repository.loadTimeSeries(symbol, timeframe, forceRefresh = false)
                val report = aiService.analyzeInstrument(
                    symbol = symbol,
                    timeframe = timeframe,
                    candles = series.candles,
                    indicators = series.indicators,
                    dataStatus = series.status,
                    onStatusUpdate = { status ->
                        _analystState.value = AiAnalystUiState.Loading(status)
                    }
                )
                val savedId = repository.saveAnalysis(report)
                _analystState.value = AiAnalystUiState.Success(report.copy(id = savedId))
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI analysis timed out", e)
                _analystState.value = AiAnalystUiState.Error(
                    "Permintaan AI melebihi batas waktu. Periksa koneksi jaringan lalu coba lagi."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _analystState.value = AiAnalystUiState.Error(
                    e.localizedMessage ?: "Analisis AI gagal diproses. Pastikan Firebase AI Logic aktif."
                )
            }
        }
    }

    fun deleteAnalysis(id: Long) {
        viewModelScope.launch {
            repository.deleteAnalysis(id)
        }
    }

    fun generateMacroNewsBrief() {
        viewModelScope.launch {
            _newsBriefState.value = NewsBriefUiState.Loading("Menyusun briefing makro via AI Analyst...")
            try {
                val items = aiService.generateMacroBriefing(
                    focusCategory = _selectedNewsCategory.value,
                    onStatusUpdate = { status ->
                        _newsBriefState.value = NewsBriefUiState.Loading(status)
                    }
                )
                repository.saveNewsItems(items)
                _newsBriefState.value = NewsBriefUiState.Success("${items.size} poin briefing makro tersimpan offline.")
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Macro brief timed out", e)
                _newsBriefState.value = NewsBriefUiState.Error("Pembuatan briefing timeout. Silakan coba lagi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Macro brief failed", e)
                _newsBriefState.value = NewsBriefUiState.Error(
                    e.localizedMessage ?: "Gagal menyusun briefing makro dari AI."
                )
            }
        }
    }
}
