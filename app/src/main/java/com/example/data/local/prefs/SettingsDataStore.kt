package com.example.data.local.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.Formatters
import com.example.core.TradingConstants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ai_forex_settings"
)

data class AppPreferences(
    val twelveDataApiKey: String = "",
    val activeProviderName: String = "Twelve Data",
    val isDarkTheme: Boolean = true,
    val demoModeEnabled: Boolean = false,
    val adMobTestModeEnabled: Boolean = true,
    val isPremiumUnlocked: Boolean = false,
    val dailyAiUsed: Int = 0,
    val bonusAiCredits: Int = 0,
    val lastAiUsageDate: String = "",
    val lastSyncEpochMillis: Long = 0L
) {
    val dailyAiLimit: Int
        get() = if (isPremiumUnlocked) {
            TradingConstants.PREMIUM_DAILY_AI_LIMIT
        } else {
            TradingConstants.FREE_DAILY_AI_LIMIT + bonusAiCredits
        }

    val remainingAiQuota: Int
        get() = (dailyAiLimit - dailyAiUsed).coerceAtLeast(0)
}

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val TWELVE_DATA_API_KEY = stringPreferencesKey("twelve_data_api_key")
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DEMO_MODE = booleanPreferencesKey("demo_mode_enabled")
        val ADMOB_TEST_MODE = booleanPreferencesKey("admob_test_mode")
        val PREMIUM_UNLOCKED = booleanPreferencesKey("premium_unlocked")
        val DAILY_AI_USED = intPreferencesKey("daily_ai_used")
        val BONUS_AI_CREDITS = intPreferencesKey("bonus_ai_credits")
        val LAST_AI_DATE = stringPreferencesKey("last_ai_date")
        val LAST_SYNC_TIME = longPreferencesKey("last_sync_time")
    }

    val preferencesFlow: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        val today = Formatters.formatTodayKey()
        val storedDate = prefs[Keys.LAST_AI_DATE].orEmpty()
        val isNewDay = storedDate != today
        AppPreferences(
            twelveDataApiKey = prefs[Keys.TWELVE_DATA_API_KEY].orEmpty(),
            activeProviderName = prefs[Keys.ACTIVE_PROVIDER] ?: "Twelve Data",
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            demoModeEnabled = prefs[Keys.DEMO_MODE] ?: false,
            adMobTestModeEnabled = prefs[Keys.ADMOB_TEST_MODE] ?: true,
            isPremiumUnlocked = prefs[Keys.PREMIUM_UNLOCKED] ?: false,
            dailyAiUsed = if (isNewDay) 0 else (prefs[Keys.DAILY_AI_USED] ?: 0),
            bonusAiCredits = if (isNewDay) 0 else (prefs[Keys.BONUS_AI_CREDITS] ?: 0),
            lastAiUsageDate = if (isNewDay) today else storedDate,
            lastSyncEpochMillis = prefs[Keys.LAST_SYNC_TIME] ?: 0L
        )
    }

    suspend fun getSnapshot(): AppPreferences = preferencesFlow.first()

    suspend fun setTwelveDataApiKey(apiKey: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TWELVE_DATA_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setDemoMode(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.DEMO_MODE] = enabled
        }
    }

    suspend fun setPremiumUnlocked(unlocked: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.PREMIUM_UNLOCKED] = unlocked
        }
    }

    suspend fun setLastSyncTime(epochMillis: Long) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_TIME] = epochMillis
        }
    }

    suspend fun consumeAiCredit(): Boolean {
        var allowed = false
        val today = Formatters.formatTodayKey()
        context.settingsDataStore.edit { prefs ->
            val storedDate = prefs[Keys.LAST_AI_DATE].orEmpty()
            val used = if (storedDate == today) (prefs[Keys.DAILY_AI_USED] ?: 0) else 0
            val bonus = if (storedDate == today) (prefs[Keys.BONUS_AI_CREDITS] ?: 0) else 0
            val isPremium = prefs[Keys.PREMIUM_UNLOCKED] ?: false
            val limit = if (isPremium) {
                TradingConstants.PREMIUM_DAILY_AI_LIMIT
            } else {
                TradingConstants.FREE_DAILY_AI_LIMIT + bonus
            }
            if (used < limit) {
                prefs[Keys.LAST_AI_DATE] = today
                prefs[Keys.DAILY_AI_USED] = used + 1
                prefs[Keys.BONUS_AI_CREDITS] = bonus
                allowed = true
            }
        }
        return allowed
    }

    suspend fun grantRewardedBonusCredits(amount: Int = TradingConstants.REWARDED_AD_BONUS_AI) {
        val today = Formatters.formatTodayKey()
        context.settingsDataStore.edit { prefs ->
            val storedDate = prefs[Keys.LAST_AI_DATE].orEmpty()
            val currentBonus = if (storedDate == today) (prefs[Keys.BONUS_AI_CREDITS] ?: 0) else 0
            val currentUsed = if (storedDate == today) (prefs[Keys.DAILY_AI_USED] ?: 0) else 0
            prefs[Keys.LAST_AI_DATE] = today
            prefs[Keys.DAILY_AI_USED] = currentUsed
            prefs[Keys.BONUS_AI_CREDITS] = currentBonus + amount
        }
    }
}
