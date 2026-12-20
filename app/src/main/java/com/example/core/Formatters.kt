package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)

    fun formatPrice(price: Double?, decimals: Int = 5): String {
        if (price == null || price.isNaN() || price.isInfinite()) return "—"
        val pattern = when {
            decimals <= 0 -> "#,##0"
            else -> "#,##0.${"0".repeat(decimals)}"
        }
        return DecimalFormat(pattern, usSymbols).format(price)
    }

    fun formatChange(change: Double?, decimals: Int = 5): String {
        if (change == null || change.isNaN() || change.isInfinite()) return "—"
        val sign = if (change > 0) "+" else if (change < 0) "-" else ""
        return "$sign${formatPrice(abs(change), decimals)}"
    }

    fun formatPercent(percent: Double?): String {
        if (percent == null || percent.isNaN() || percent.isInfinite()) return "—"
        val sign = if (percent > 0) "+" else if (percent < 0) "-" else ""
        return "$sign${DecimalFormat("0.00", usSymbols).format(abs(percent))}%"
    }

    fun formatRatio(ratio: Double?): String {
        if (ratio == null || ratio.isNaN() || ratio.isInfinite()) return "—"
        return "1:${DecimalFormat("0.0", usSymbols).format(ratio)}"
    }

    fun formatTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        val sdf = SimpleDateFormat("dd MMM HH:mm", Locale("id", "ID"))
        return sdf.format(Date(epochMillis))
    }

    fun formatTodayKey(epochMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(epochMillis))
    }

    fun maskApiKey(raw: String): String {
        if (raw.isBlank()) return "Belum dikonfigurasi"
        if (raw.length <= 6) return "••••••"
        return "${raw.take(4)}••••${raw.takeLast(3)}"
    }

    fun decimalsForSymbol(symbol: String): Int = when {
        symbol.startsWith("XAU") || symbol.startsWith("XPT") || symbol.startsWith("XPD") -> 2
        symbol.startsWith("XAG") -> 3
        symbol.endsWith("JPY") || symbol.endsWith("IDR") -> 3
        else -> 5
    }
}
