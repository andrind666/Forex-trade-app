package com.example.data.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "RewardedAdController"

enum class RewardedAdState {
    IDLE,
    LOADING,
    READY,
    SHOWING,
    UNAVAILABLE
}

@Singleton
class RewardedAdController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var rewardedAd: RewardedAd? = null
    private var isInitialized = false

    private val _adState = MutableStateFlow(RewardedAdState.IDLE)
    val adState: StateFlow<RewardedAdState> = _adState.asStateFlow()

    fun initializeSdk() {
        if (isInitialized) return
        isInitialized = true
        try {
            MobileAds.initialize(context) {
                Log.d(TAG, "Google Mobile Ads SDK initialized (Test Mode).")
                preload()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Mobile Ads SDK", e)
            _adState.value = RewardedAdState.UNAVAILABLE
        }
    }

    fun preload() {
        if (_adState.value == RewardedAdState.LOADING || rewardedAd != null) return
        _adState.value = RewardedAdState.LOADING
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            MonetizationConfig.ADMOB_TEST_REWARDED_ID,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    _adState.value = RewardedAdState.READY
                    Log.d(TAG, "Test Rewarded Ad loaded.")
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    _adState.value = RewardedAdState.UNAVAILABLE
                    Log.w(TAG, "Test Rewarded Ad failed to load: ${error.message}")
                }
            }
        )
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            preload()
            onUnavailable("Iklan Rewarded Test sedang disiapkan atau tidak ada jaringan. Coba lagi sebentar.")
            return
        }
        _adState.value = RewardedAdState.SHOWING
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _adState.value = RewardedAdState.IDLE
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _adState.value = RewardedAdState.UNAVAILABLE
                onUnavailable("Gagal menampilkan iklan: ${error.message}")
                preload()
            }
        }
        ad.show(activity) {
            Log.d(TAG, "User earned rewarded ad bonus.")
            onRewardEarned()
        }
    }
}
