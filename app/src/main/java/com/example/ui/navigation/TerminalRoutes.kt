package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.outlined.Diamond
import androidx.compose.ui.graphics.vector.ImageVector

enum class TerminalDestination(
    val route: String,
    val label: String,
    val fullTitle: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD(
        route = "dashboard",
        label = "Home",
        fullTitle = "AI Forex Intelligence",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard
    ),
    FOREX(
        route = "forex",
        label = "Forex",
        fullTitle = "Forex Market",
        selectedIcon = Icons.Filled.CurrencyExchange,
        unselectedIcon = Icons.Outlined.CurrencyExchange
    ),
    METALS(
        route = "metals",
        label = "Metals",
        fullTitle = "Gold & Metals",
        selectedIcon = Icons.Rounded.Diamond,
        unselectedIcon = Icons.Outlined.Diamond
    ),
    AI_ANALYST(
        route = "ai_analyst",
        label = "AI",
        fullTitle = "AI Analyst",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    CHART(
        route = "chart",
        label = "Chart",
        fullTitle = "Technical Chart",
        selectedIcon = Icons.Filled.CandlestickChart,
        unselectedIcon = Icons.Outlined.CandlestickChart
    ),
    NEWS(
        route = "news",
        label = "News",
        fullTitle = "Market News",
        selectedIcon = Icons.Filled.Newspaper,
        unselectedIcon = Icons.Outlined.Newspaper
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        fullTitle = "Settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    );

    companion object {
        val bottomBarItems = listOf(DASHBOARD, FOREX, METALS, AI_ANALYST, CHART)
        val drawerItems = entries.toList()
        fun fromRoute(route: String?): TerminalDestination =
            entries.firstOrNull { it.route == route } ?: DASHBOARD
    }
}
