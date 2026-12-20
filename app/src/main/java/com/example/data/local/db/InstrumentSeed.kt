package com.example.data.local.db

import com.example.domain.model.InstrumentCategory

/**
 * Static metadata catalog for Forex pairs and Precious Metals.
 * Contains ZERO fabricated prices — quotes are fetched from configured MarketDataProvider
 * or stay explicitly in NO DATA state until API Key is set or Demo Preview is toggled by user.
 */
object InstrumentSeed {
    val defaultCatalog: List<InstrumentEntity> = listOf(
        // Major Forex Pairs
        InstrumentEntity("EUR/USD", "Euro / US Dollar", "EUR", "USD", InstrumentCategory.MAJOR.name, 5, 0.0001, true, "Pasangan mata uang paling likuid di dunia."),
        InstrumentEntity("GBP/USD", "British Pound / US Dollar", "GBP", "USD", InstrumentCategory.MAJOR.name, 5, 0.0001, true, "Dikenal sebagai Cable, sensitif terhadap kebijakan BoE & Fed."),
        InstrumentEntity("USD/JPY", "US Dollar / Japanese Yen", "USD", "JPY", InstrumentCategory.MAJOR.name, 3, 0.01, true, "Barometer selisih imbal hasil obligasi AS-Jepang."),
        InstrumentEntity("USD/CHF", "US Dollar / Swiss Franc", "USD", "CHF", InstrumentCategory.MAJOR.name, 5, 0.0001, false, "Safe-haven klasik yang berkorelasi terbalik dengan EUR/USD."),
        InstrumentEntity("AUD/USD", "Australian Dollar / US Dollar", "AUD", "USD", InstrumentCategory.MAJOR.name, 5, 0.0001, false, "Mata uang komoditas terkait ekonomi China & bijih besi."),
        InstrumentEntity("USD/CAD", "US Dollar / Canadian Dollar", "USD", "CAD", InstrumentCategory.MAJOR.name, 5, 0.0001, false, "Dikenal sebagai Loonie, dipengaruhi harga minyak mentah."),
        InstrumentEntity("NZD/USD", "New Zealand Dollar / US Dollar", "NZD", "USD", InstrumentCategory.MAJOR.name, 5, 0.0001, false, "Sensitif terhadap ekspor agrikultur & kebijakan RBNZ."),

        // Minor Forex Pairs
        InstrumentEntity("EUR/GBP", "Euro / British Pound", "EUR", "GBP", InstrumentCategory.MINOR.name, 5, 0.0001, false, "Cross pair utama Eropa dengan volatilitas stabil."),
        InstrumentEntity("EUR/JPY", "Euro / Japanese Yen", "EUR", "JPY", InstrumentCategory.MINOR.name, 3, 0.01, false, "Indikator risk-on / risk-off sesi Eropa dan Asia."),
        InstrumentEntity("GBP/JPY", "British Pound / Japanese Yen", "GBP", "JPY", InstrumentCategory.MINOR.name, 3, 0.01, false, "Volatilitas intraday tinggi untuk trader momentum."),
        InstrumentEntity("EUR/AUD", "Euro / Australian Dollar", "EUR", "AUD", InstrumentCategory.MINOR.name, 5, 0.0001, false, "Cross pair dengan rentang pergerakan harian lebar."),
        InstrumentEntity("AUD/JPY", "Australian Dollar / Japanese Yen", "AUD", "JPY", InstrumentCategory.MINOR.name, 3, 0.01, false, "Korelasi kuat dengan sentimen pasar ekuitas global."),
        InstrumentEntity("GBP/CAD", "British Pound / Canadian Dollar", "GBP", "CAD", InstrumentCategory.MINOR.name, 5, 0.0001, false, "Gabungan volatilitas Sterling dan faktor minyak CAD."),
        InstrumentEntity("CHF/JPY", "Swiss Franc / Japanese Yen", "CHF", "JPY", InstrumentCategory.MINOR.name, 3, 0.01, false, "Pasangan dua mata uang safe-haven utama."),

        // Exotic Forex Pairs
        InstrumentEntity("USD/SGD", "US Dollar / Singapore Dollar", "USD", "SGD", InstrumentCategory.EXOTIC.name, 5, 0.0001, false, "Pasangan likuid Asia Tenggara dengan kebijakan MAS."),
        InstrumentEntity("USD/IDR", "US Dollar / Indonesian Rupiah", "USD", "IDR", InstrumentCategory.EXOTIC.name, 2, 1.0, false, "Nilai tukar acuan USD terhadap Rupiah Indonesia."),
        InstrumentEntity("USD/ZAR", "US Dollar / South African Rand", "USD", "ZAR", InstrumentCategory.EXOTIC.name, 5, 0.0001, false, "Mata uang emerging market terkait komoditas emas."),
        InstrumentEntity("USD/MXN", "US Dollar / Mexican Peso", "USD", "MXN", InstrumentCategory.EXOTIC.name, 5, 0.0001, false, "Populer untuk carry trade Amerika Utara."),
        InstrumentEntity("USD/TRY", "US Dollar / Turkish Lira", "USD", "TRY", InstrumentCategory.EXOTIC.name, 5, 0.0001, false, "Volatilitas makro sangat tinggi — waspadai spread lebar."),
        InstrumentEntity("EUR/PLN", "Euro / Polish Zloty", "EUR", "PLN", InstrumentCategory.EXOTIC.name, 5, 0.0001, false, "Indikator ekonomi Eropa Tengah terhadap zona Euro."),

        // Gold & Precious Metals
        InstrumentEntity("XAU/USD", "Gold Spot / US Dollar", "XAU", "USD", InstrumentCategory.METAL.name, 2, 0.1, true, "Emas spot global, aset safe-haven & lindung nilai inflasi."),
        InstrumentEntity("XAG/USD", "Silver Spot / US Dollar", "XAG", "USD", InstrumentCategory.METAL.name, 3, 0.01, true, "Perak spot dengan kombinasi fungsi moneter & industri."),
        InstrumentEntity("XPT/USD", "Platinum Spot / US Dollar", "XPT", "USD", InstrumentCategory.METAL.name, 2, 0.1, false, "Logam mulia langka untuk otomotif dan industri hijau."),
        InstrumentEntity("XPD/USD", "Palladium Spot / US Dollar", "XPD", "USD", InstrumentCategory.METAL.name, 2, 0.1, false, "Logam strategis dengan suplai terbatas global.")
    )
}
