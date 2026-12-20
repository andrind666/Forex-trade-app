package com.example.ui.components

import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.monetization.MonetizationConfig
import com.example.ui.theme.TerminalTheme
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * AdMob Banner wrapper using official Google TEST Banner unit ID.
 * Automatically hidden when the user has an active Premium subscription.
 */
@Composable
fun AdMobTestBannerSlot(
    isPremium: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPremium) return
    val tc = TerminalTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tc.cardSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tc.borderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "AD • TEST MODE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = MonetizationConfig.ADMOB_TEST_BANNER_ID
                        runCatching { loadAd(AdRequest.Builder().build()) }
                    }
                }
            )
        }
    }
}

/**
 * AdMob Native Ad wrapper using official Google TEST Native unit ID.
 * Shows an honest test-mode placeholder label while loading or when offline.
 */
@Composable
fun AdMobTestNativeSlot(
    isPremium: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPremium) return
    val tc = TerminalTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = tc.cardSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, tc.border)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = tc.goldContainer,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "NATIVE AD • TEST",
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = tc.gold
                    )
                }
                Text(
                    text = "Upgrade Premium untuk tanpa iklan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx ->
                    val container = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(0, 4, 0, 4)
                    }
                    val placeholder = TextView(ctx).apply {
                        text = "AdMob Native Test Slot (${MonetizationConfig.ADMOB_TEST_NATIVE_ID.takeLast(10)})"
                        textSize = 12f
                        setTextColor(0xFF94A3B8.toInt())
                    }
                    container.addView(placeholder)

                    val adLoader = AdLoader.Builder(ctx, MonetizationConfig.ADMOB_TEST_NATIVE_ID)
                        .forNativeAd { nativeAd ->
                            val adView = NativeAdView(ctx)
                            val row = LinearLayout(ctx).apply {
                                orientation = LinearLayout.HORIZONTAL
                                gravity = Gravity.CENTER_VERTICAL
                            }
                            val textCol = LinearLayout(ctx).apply {
                                orientation = LinearLayout.VERTICAL
                                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                            }
                            val headline = TextView(ctx).apply {
                                text = nativeAd.headline.orEmpty()
                                textSize = 13f
                                setTextColor(0xFFF1F5F9.toInt())
                            }
                            val body = TextView(ctx).apply {
                                text = nativeAd.body.orEmpty()
                                textSize = 11f
                                setTextColor(0xFF94A3B8.toInt())
                                maxLines = 2
                            }
                            val cta = Button(ctx).apply {
                                text = nativeAd.callToAction ?: "Open"
                                textSize = 11f
                            }
                            textCol.addView(headline)
                            textCol.addView(body)
                            row.addView(textCol)
                            row.addView(cta)
                            adView.addView(row)
                            adView.headlineView = headline
                            adView.bodyView = body
                            adView.callToActionView = cta
                            adView.setNativeAd(nativeAd)

                            container.removeAllViews()
                            container.addView(adView)
                        }
                        .build()

                    runCatching { adLoader.loadAd(AdRequest.Builder().build()) }
                    container
                }
            )
        }
    }
}
