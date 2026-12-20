package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdsClick
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.Formatters
import com.example.data.local.prefs.AppPreferences
import com.example.data.monetization.BillingUiState
import com.example.data.monetization.MonetizationConfig
import com.example.domain.model.ProviderDiagnostics
import com.example.ui.components.RiskDisclaimerBanner
import com.example.ui.theme.TerminalTheme

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    diagnostics: ProviderDiagnostics,
    billingState: BillingUiState,
    onSaveApiKey: (String) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onClearCache: () -> Unit,
    onSubscribeClick: (Activity, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = TerminalTheme.colors
    val context = LocalContext.current
    val activity = context as? Activity

    var apiKeyInput by remember(preferences.twelveDataApiKey) {
        mutableStateOf(preferences.twelveDataApiKey)
    }
    var showApiKey by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Twelve Data API Configuration
        item {
            SettingsCard(
                icon = Icons.Filled.Key,
                title = "Konfigurasi API Data Market (Hybrid)",
                subtitle = "Provider aktif: ${diagnostics.providerName}"
            ) {
                Text(
                    text = "Status saat ini: ${Formatters.maskApiKey(preferences.twelveDataApiKey)} • " +
                        "Rate limit: ${diagnostics.rateLimitState.requestsThisMinute}/${diagnostics.rateLimitState.maxPerMinute} req/menit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("twelve_data_api_key_input"),
                    label = { Text("Twelve Data API Key") },
                    placeholder = { Text("Masukkan API Key dari twelvedata.com") },
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = "Tampilkan/Sembunyikan API Key"
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Text(
                    text = "API Key disimpan lokal di perangkat (DataStore Preferences) dan TIDAK pernah ditanam di dalam source code.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onSaveApiKey(apiKeyInput) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_api_key_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Simpan API Key")
                    }
                    OutlinedButton(
                        onClick = {
                            apiKeyInput = ""
                            onSaveApiKey("")
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Hapus")
                    }
                }
            }
        }

        // 2. Demo Mode & Theme Settings
        item {
            SettingsCard(
                icon = Icons.Filled.Palette,
                title = "Tampilan & Mode Data",
                subtitle = "Tema Terminal & Preview"
            ) {
                SettingToggleRow(
                    title = "Tema Dark Trading Terminal",
                    description = "Latar obsidian navy kontras tinggi untuk sesi trading malam.",
                    checked = preferences.isDarkTheme,
                    onCheckedChange = onToggleDarkTheme,
                    testTag = "toggle_dark_theme"
                )
                SettingToggleRow(
                    title = "Mode Preview DEMO (Bukan Live)",
                    description = "Tampilkan simulasi candlestick & quote berlabel DEMO untuk menguji chart sebelum mengisi API Key.",
                    checked = preferences.demoModeEnabled,
                    onCheckedChange = onToggleDemoMode,
                    testTag = "toggle_demo_mode"
                )
                OutlinedButton(
                    onClick = onClearCache,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bersihkan Cache Quote & Candle Room")
                }
            }
        }

        // 3. Google Play Billing Premium
        item {
            SettingsCard(
                icon = Icons.Filled.WorkspacePremium,
                title = "Langganan Premium (Play Billing)",
                subtitle = if (preferences.isPremiumUnlocked) "STATUS: PREMIUM AKTIF" else "STATUS: FREE TIER",
                accent = tc.gold
            ) {
                Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "• FREE: 5 analisis AI/hari + Bonus Rewarded Ad, ada iklan test. Stop Loss & Risk Management tetap GRATIS.\n" +
                        "• PREMIUM: Tanpa iklan, 100 analisis AI/hari, analisis lanjutan prioritas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                billingState.plans.forEach { plan ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = tc.cardElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, tc.gold.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = plan.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tc.gold
                                )
                                Text(
                                    text = "${plan.formattedPrice} ${plan.periodLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = {
                                    activity?.let { onSubscribeClick(it, plan.productId) }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tc.gold,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(if (plan.isAvailableInPlayStore) "Pilih" else "Cek Plan")
                            }
                        }
                    }
                }
            }
        }

        // 4. AdMob Configuration (Test Mode)
        item {
            SettingsCard(
                icon = Icons.Filled.AdsClick,
                title = "Konfigurasi Google AdMob",
                subtitle = "MODE DEVELOPMENT (TEST AD UNIT IDS)"
            ) {
                Text(
                    text = "Selama development, seluruh iklan memakai Test Ad Unit ID resmi Google:\n" +
                        "• Banner: ${MonetizationConfig.ADMOB_TEST_BANNER_ID}\n" +
                        "• Native: ${MonetizationConfig.ADMOB_TEST_NATIVE_ID}\n" +
                        "• Rewarded: ${MonetizationConfig.ADMOB_TEST_REWARDED_ID}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 5. Application Info & Disclaimer
        item {
            SettingsCard(
                icon = Icons.Filled.Info,
                title = "Informasi Aplikasi",
                subtitle = "AI Forex Intelligence v${BuildConfig.VERSION_NAME}"
            ) {
                Text(
                    text = "Arsitektur: MVVM • Hilt DI • Room Database • Retrofit • Hybrid MarketDataProvider • " +
                        "Firebase AI Logic (tanpa API Key Gemini klien) • Min SDK Android 9 (API 28).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            RiskDisclaimerBanner(compact = false)
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    content: @Composable () -> Unit
) {
    val tc = TerminalTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = tc.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, tc.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
