package com.example.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DataStatus
import com.example.data.local.prefs.AppPreferences
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.monetization.BillingManager
import com.example.data.monetization.BillingUiState
import com.example.data.monetization.RewardedAdController
import com.example.data.monetization.RewardedAdState
import com.example.data.repository.MarketRepository
import com.example.domain.model.Candle
import com.example.domain.model.InstrumentCategory
import com.example.domain.model.InstrumentWithQuote
import com.example.domain.model.ProviderDiagnostics
import com.example.domain.model.TechnicalIndicators
import com.example.domain.model.Timeframe
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ChartUiState {
    data object Loading : ChartUiState
    data class Ready(
        val symbol: String,
        val timeframe: Timeframe,
        val candles: List<Candle>,
        val indicators: TechnicalIndicators,
        val status: DataStatus,
        val message: String? = null
    ) : ChartUiState
}

@HiltViewModel
class MainTerminalViewModel @Inject constructor(
    private val repository: MarketRepository,
    private val settingsDataStore: SettingsDataStore,
    private val billingManager: BillingManager,
    private val rewardedAdController: RewardedAdController
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = settingsDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val instruments: StateFlow<List<InstrumentWithQuote>> = repository.instrumentsWithQuotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val diagnostics: StateFlow<ProviderDiagnostics> = repository.diagnostics

    val billingState: StateFlow<BillingUiState> = billingManager.uiState

    val rewardedAdState: StateFlow<RewardedAdState> = rewardedAdController.adState

    private val _selectedSymbol = MutableStateFlow("XAU/USD")
    val selectedSymbol: StateFlow<String> = _selectedSymbol.asStateFlow()

    private val _selectedTimeframe = MutableStateFlow(Timeframe.H1)
    val selectedTimeframe: StateFlow<Timeframe> = _selectedTimeframe.asStateFlow()

    private val _forexSearchQuery = MutableStateFlow("")
    val forexSearchQuery: StateFlow<String> = _forexSearchQuery.asStateFlow()

    private val _forexCategoryFilter = MutableStateFlow<InstrumentCategory?>(null)
    val forexCategoryFilter: StateFlow<InstrumentCategory?> = _forexCategoryFilter.asStateFlow()

    private val _showWatchlistOnly = MutableStateFlow(false)
    val showWatchlistOnly: StateFlow<Boolean> = _showWatchlistOnly.asStateFlow()

    private val _chartState = MutableStateFlow<ChartUiState>(ChartUiState.Loading)
    val chartState: StateFlow<ChartUiState> = _chartState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureCatalogSeeded()
            billingManager.startConnection()
            loadChart(symbol = _selectedSymbol.value, timeframe = _selectedTimeframe.value)
        }
    }

    fun selectSymbol(symbol: String, refreshChart: Boolean = true) {
        _selectedSymbol.value = symbol
        if (refreshChart) {
            loadChart(symbol, _selectedTimeframe.value)
        }
    }

    fun selectTimeframe(timeframe: Timeframe) {
        _selectedTimeframe.value = timeframe
        loadChart(_selectedSymbol.value, timeframe)
    }

    fun updateForexSearch(query: String) {
        _forexSearchQuery.value = query
    }

    fun selectForexCategory(category: InstrumentCategory?) {
        _forexCategoryFilter.value = category
        _showWatchlistOnly.value = false
    }

    fun toggleWatchlistFilter() {
        _showWatchlistOnly.value = !_showWatchlistOnly.value
        if (_showWatchlistOnly.value) {
            _forexCategoryFilter.value = null
        }
    }

    fun toggleFavorite(symbol: String, currentFavorite: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(symbol, currentFavorite)
        }
    }

    fun refreshMarketData(force: Boolean = true) {
        viewModelScope.launch {
            _isRefreshing.value = true
            val (_, msg) = repository.refreshWatchlistQuotes(force = force)
            _toastMessage.value = msg
            _isRefreshing.value = false
        }
    }

    fun loadChart(
        symbol: String = _selectedSymbol.value,
        timeframe: Timeframe = _selectedTimeframe.value,
        forceRefresh: Boolean = false
    ) {
        viewModelScope.launch {
            _chartState.value = ChartUiState.Loading
            val outcome = repository.loadTimeSeries(symbol, timeframe, forceRefresh)
            _chartState.value = ChartUiState.Ready(
                symbol = symbol,
                timeframe = timeframe,
                candles = outcome.candles,
                indicators = outcome.indicators,
                status = outcome.status,
                message = outcome.message
            )
        }
    }

    fun saveApiKey(apiKey: String) {
        viewModelScope.launch {
            settingsDataStore.setTwelveDataApiKey(apiKey)
            repository.refreshDiagnostics()
            _toastMessage.value = if (apiKey.isBlank()) {
                "API Key dihapus. Aplikasi berjalan dalam mode offline / NO DATA."
            } else {
                "API Key Twelve Data tersimpan di perangkat."
            }
            if (apiKey.isNotBlank()) {
                refreshMarketData(force = true)
                loadChart(forceRefresh = true)
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setDarkTheme(enabled)
        }
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDemoMode(enabled)
            _toastMessage.value = if (enabled) {
                "Mode Preview DEMO aktif — seluruh harga diberi label DEMO (bukan live)."
            } else {
                "Mode Preview DEMO dimatikan."
            }
            loadChart(forceRefresh = false)
        }
    }

    fun clearLocalCache() {
        viewModelScope.launch {
            repository.clearAllCache()
            loadChart(forceRefresh = false)
            _toastMessage.value = "Cache quote & candle lokal berhasil dibersihkan."
        }
    }

    fun startSubscription(activity: Activity, productId: String) {
        val error = billingManager.launchSubscriptionFlow(activity, productId)
        if (error != null) {
            _toastMessage.value = error
        }
    }

    fun watchRewardedAdForBonus(activity: Activity) {
        rewardedAdController.showRewardedAd(
            activity = activity,
            onRewardEarned = {
                viewModelScope.launch {
                    settingsDataStore.grantRewardedBonusCredits()
                    _toastMessage.value = "+3 kuota analisis AI ditambahkan dari Rewarded Ad (Test Mode)."
                }
            },
            onUnavailable = { message ->
                _toastMessage.value = message
            }
        )
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
