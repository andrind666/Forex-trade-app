# AI Forex Intelligence

Aplikasi Android profesional bertema **Dark Trading Terminal** untuk trader Forex dan Logam Mulia (Gold, Silver, Platinum, Palladium).

> **Disclaimer Risiko Trading:** Trading Forex dan Logam Mulia memiliki risiko kerugian tinggi. Analisis AI, indikator teknikal, serta level support/resistance bersifat edukatif, bukan jaminan keuntungan atau saran investasi pasti. Selalu gunakan Stop Loss dan manajemen risiko.

---

## Arsitektur & Teknologi (Tahap 1)

- **Bahasa & UI:** Kotlin + Jetpack Compose + Material 3 (Dark Trading Terminal & Light Theme toggle)
- **Arsitektur:** MVVM + Repository Pattern + Clean Modular Layers
- **Dependency Injection:** Hilt (`dagger.hilt`)
- **Database Lokal:** Room Database (instruments, quote cache, historical candles, AI analysis history, news briefings)
- **Preferences:** Jetpack DataStore Preferences
- **Networking:** Retrofit + OkHttp + Moshi (`MarketDataProvider` interface untuk Hybrid Provider)
- **Market Data Provider Awal:** Twelve Data API (dengan sliding-window rate limiter & offline fallback)
- **AI Analyst:** Firebase AI Logic (`gemini-4-hydrogen` dengan failover otomatis ke `gemini-3.5-flash-lite`, **tanpa API Key Gemini di sisi klien**)
- **Monetisasi (Test Mode):**
  - Google AdMob Banner, Native, & Rewarded Ads (menggunakan official Google Test Ad Unit IDs)
  - Google Play Billing 9.x (struktur langganan Premium Bulanan & Tahunan)
- **Minimum SDK:** Android 9 (API 28)

---

## Struktur Modul Utama

```
app/src/main/java/com/example/
├── AiForexApplication.kt          # Hilt root Application
├── MainActivity.kt                # App Check init, Edge-to-Edge, Drawer & Bottom Navigation
├── core/
│   ├── AppCheckHelper.kt          # Firebase App Check (Debug token / Release reCAPTCHA)
│   ├── Formatters.kt              # Formatter harga tabular, persen, rasio, mask API Key
│   └── MarketStatus.kt            # DataStatus (LIVE, CACHED, DEMO, NO_DATA, RATE_LIMIT, ERROR)
├── domain/
│   ├── model/MarketModels.kt      # Model instrumen, quote, candle, timeframe, AI report, news
│   ├── provider/MarketDataProvider.kt  # Interface Hybrid Data Provider
│   └── analysis/TechnicalCalculator.kt # Kalkulasi SMA20, EMA50, RSI14, ATR14, S/R, Trendline
├── data/
│   ├── local/db/                  # Room Entities, DAOs, AiForexDatabase, InstrumentSeed
│   ├── local/prefs/               # SettingsDataStore
│   ├── remote/                    # TwelveDataApiService & TwelveDataProvider
│   ├── ai/AiAnalystService.kt     # Firebase AI Logic (structured JSON + streaming + failover)
│   ├── monetization/              # MonetizationConfig, AdMobManager, BillingManager
│   └── repository/                # MarketRepository & DemoPreviewFactory (opt-in)
├── di/AppModule.kt                # Hilt Modules
└── ui/
    ├── theme/                     # Color, Type (Space Grotesk, Inter, JetBrains Mono), Theme
    ├── navigation/                # 7 TerminalDestination routes
    ├── components/                # Status badges, CandlestickChartCanvas, AdMob wrappers
    ├── viewmodel/                 # MainTerminalViewModel & AiNewsViewModel
    └── screens/                   # Dashboard, Forex, Metals, AI Analyst, Chart, News, Settings
```

---

## Konfigurasi Twelve Data API Key

Tidak ada API Key yang ditanam di source code.

1. Dapatkan API Key gratis di [twelvedata.com](https://twelvedata.com).
2. Buka aplikasi **AI Forex Intelligence**.
3. Masuk ke menu **Settings → Konfigurasi API Data Market**.
4. Masukkan Twelve Data API Key lalu ketuk **Simpan API Key**.

**Perilaku Transparan Data:**
- Jika API Key belum diisi, aplikasi menampilkan status **`NO DATA`** (tidak ada harga palsu yang disamarkan sebagai harga live).
- Pengguna dapat mengaktifkan **Mode Preview DEMO** secara sadar di Dashboard, Chart, atau Settings untuk menguji tampilan candlestick dan indikator; seluruh data tersebut berlabel **`DEMO`**.
- Ketika offline atau terkena rate limit (8 req/mnt pada paket gratis Twelve Data), aplikasi otomatis menampilkan data cache terakhir dari Room dengan status **`CACHED`** / **`RATE LIMIT`**.

---

## Konfigurasi Monetisasi (Development → Production)

Selama tahap development, seluruh unit iklan menggunakan **Test Ad Unit ID resmi Google** di `AndroidManifest.xml` dan `MonetizationConfig.kt`.

Sebelum publikasi produksi ke Google Play:
1. Ganti `com.google.android.gms.ads.APPLICATION_ID` di `AndroidManifest.xml`.
2. Ganti ID Banner, Native, dan Rewarded di `MonetizationConfig.kt`.
3. Daftarkan product ID langganan di Google Play Console:
   - `ai_forex_premium_monthly`
   - `ai_forex_premium_yearly`

---

## Cara Build APK Lokal

```bash
./gradlew assembleDebug
```

File APK hasil build berada di:
```
app/build/outputs/apk/debug/app-debug.apk
```

---

## Cara Mendapatkan APK via GitHub Actions

1. Push repository ini ke branch `main` atau `master` di GitHub.
2. Buka tab **Actions** pada repository GitHub Anda.
3. Pilih workflow **Android Build (Debug APK)** (dapat juga dijalankan manual melalui tombol **Run workflow**).
4. Setelah status workflow berubah menjadi hijau (sukses), buka halaman run tersebut.
5. Gulir ke bagian **Artifacts**, lalu unduh **`ai-forex-intelligence-debug-apk`**.
6. Ekstrak file ZIP tersebut untuk mendapatkan `app-debug.apk` dan install pada perangkat Android (Android 9 / API 28 ke atas).
