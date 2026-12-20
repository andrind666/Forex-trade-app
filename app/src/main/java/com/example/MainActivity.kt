package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.data.monetization.RewardedAdController
import com.example.ui.navigation.TerminalDestination
import com.example.ui.screens.AiAnalystScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ForexMarketScreen
import com.example.ui.screens.MarketNewsScreen
import com.example.ui.screens.MetalsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TechnicalChartScreen
import com.example.ui.theme.AiForexTheme
import com.example.ui.theme.TerminalTheme
import com.example.ui.viewmodel.AiNewsViewModel
import com.example.ui.viewmodel.MainTerminalViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var rewardedAdController: RewardedAdController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI or ViewModels.
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge full bleed rendering.
        enableEdgeToEdge()

        // STEP 3: Initialize Google Mobile Ads SDK (Test Mode IDs configured in Manifest).
        rewardedAdController.initializeSdk()

        setContent {
            AiForexAppRoot()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiForexAppRoot(
    mainVm: MainTerminalViewModel = hiltViewModel(),
    aiNewsVm: AiNewsViewModel = hiltViewModel()
) {
    val preferences by mainVm.preferences.collectAsStateWithLifecycle()
    val instruments by mainVm.instruments.collectAsStateWithLifecycle()
    val diagnostics by mainVm.diagnostics.collectAsStateWithLifecycle()
    val billingState by mainVm.billingState.collectAsStateWithLifecycle()
    val selectedSymbol by mainVm.selectedSymbol.collectAsStateWithLifecycle()
    val selectedTimeframe by mainVm.selectedTimeframe.collectAsStateWithLifecycle()
    val forexSearchQuery by mainVm.forexSearchQuery.collectAsStateWithLifecycle()
    val forexCategoryFilter by mainVm.forexCategoryFilter.collectAsStateWithLifecycle()
    val showWatchlistOnly by mainVm.showWatchlistOnly.collectAsStateWithLifecycle()
    val chartState by mainVm.chartState.collectAsStateWithLifecycle()
    val isRefreshing by mainVm.isRefreshing.collectAsStateWithLifecycle()
    val toastMessage by mainVm.toastMessage.collectAsStateWithLifecycle()

    val recentAnalyses by aiNewsVm.recentAnalyses.collectAsStateWithLifecycle()
    val analystState by aiNewsVm.analystState.collectAsStateWithLifecycle()
    val newsItems by aiNewsVm.newsItems.collectAsStateWithLifecycle()
    val newsBriefState by aiNewsVm.newsBriefState.collectAsStateWithLifecycle()
    val selectedNewsCategory by aiNewsVm.selectedNewsCategory.collectAsStateWithLifecycle()

    AiForexTheme(darkTheme = preferences.isDarkTheme) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = TerminalDestination.fromRoute(backStackEntry?.destination?.route)
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(toastMessage) {
            toastMessage?.let { msg ->
                snackbarHostState.showSnackbar(msg)
                mainVm.clearToast()
            }
        }

        fun navigateTo(dest: TerminalDestination) {
            navController.navigate(dest.route) {
                popUpTo(TerminalDestination.DASHBOARD.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = {
                ModalDrawerSheet {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_forex_logo),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (preferences.isPremiumUnlocked) "Premium Terminal" else "Free Trading Terminal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TerminalTheme.colors.gold
                                )
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    TerminalDestination.drawerItems.forEach { dest ->
                        val selected = currentDestination == dest
                        NavigationDrawerItem(
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.fullTitle
                                )
                            },
                            label = { Text(dest.fullTitle) },
                            selected = selected,
                            onClick = {
                                scope.launch { drawerState.close() }
                                navigateTo(dest)
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        ) {
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(
                                    imageVector = Icons.Filled.Menu,
                                    contentDescription = stringResource(R.string.cd_open_menu)
                                )
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = currentDestination.fullTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        },
                        actions = {
                            if (currentDestination != TerminalDestination.NEWS) {
                                IconButton(onClick = { navigateTo(TerminalDestination.NEWS) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Newspaper,
                                        contentDescription = stringResource(R.string.nav_news)
                                    )
                                }
                            }
                            if (currentDestination != TerminalDestination.SETTINGS) {
                                IconButton(onClick = { navigateTo(TerminalDestination.SETTINGS) }) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = stringResource(R.string.cd_open_settings)
                                    )
                                }
                            }
                        }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        TerminalDestination.bottomBarItems.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.fullTitle
                                    )
                                },
                                label = { Text(dest.label, maxLines = 1) }
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = TerminalDestination.DASHBOARD.route
                    ) {
                        composable(TerminalDestination.DASHBOARD.route) {
                            DashboardScreen(
                                instruments = instruments,
                                diagnostics = diagnostics,
                                preferences = preferences,
                                latestAiReport = recentAnalyses.firstOrNull(),
                                isRefreshing = isRefreshing,
                                onRefreshClick = { mainVm.refreshMarketData(force = true) },
                                onToggleFavorite = mainVm::toggleFavorite,
                                onOpenChart = { sym ->
                                    mainVm.selectSymbol(sym)
                                    navigateTo(TerminalDestination.CHART)
                                },
                                onOpenAiAnalyst = { sym ->
                                    mainVm.selectSymbol(sym, refreshChart = false)
                                    navigateTo(TerminalDestination.AI_ANALYST)
                                },
                                onOpenForex = { navigateTo(TerminalDestination.FOREX) },
                                onOpenMetals = { navigateTo(TerminalDestination.METALS) },
                                onOpenSettings = { navigateTo(TerminalDestination.SETTINGS) },
                                onEnableDemoMode = { mainVm.setDemoMode(true) }
                            )
                        }

                        composable(TerminalDestination.FOREX.route) {
                            ForexMarketScreen(
                                instruments = instruments,
                                searchQuery = forexSearchQuery,
                                selectedCategory = forexCategoryFilter,
                                showWatchlistOnly = showWatchlistOnly,
                                isPremium = preferences.isPremiumUnlocked,
                                onSearchChange = mainVm::updateForexSearch,
                                onSelectCategory = mainVm::selectForexCategory,
                                onToggleWatchlistFilter = mainVm::toggleWatchlistFilter,
                                onToggleFavorite = mainVm::toggleFavorite,
                                onOpenChart = { sym ->
                                    mainVm.selectSymbol(sym)
                                    navigateTo(TerminalDestination.CHART)
                                }
                            )
                        }

                        composable(TerminalDestination.METALS.route) {
                            MetalsScreen(
                                instruments = instruments,
                                onToggleFavorite = mainVm::toggleFavorite,
                                onOpenChart = { sym ->
                                    mainVm.selectSymbol(sym)
                                    navigateTo(TerminalDestination.CHART)
                                },
                                onOpenAiAnalyst = { sym ->
                                    mainVm.selectSymbol(sym, refreshChart = false)
                                    navigateTo(TerminalDestination.AI_ANALYST)
                                }
                            )
                        }

                        composable(TerminalDestination.AI_ANALYST.route) {
                            AiAnalystScreen(
                                instruments = instruments,
                                selectedSymbol = selectedSymbol,
                                selectedTimeframe = selectedTimeframe,
                                preferences = preferences,
                                analystState = analystState,
                                recentReports = recentAnalyses,
                                onSelectSymbol = { sym -> mainVm.selectSymbol(sym, refreshChart = false) },
                                onSelectTimeframe = { tf -> mainVm.selectTimeframe(tf) },
                                onRunAnalysis = { aiNewsVm.runAiAnalysis(selectedSymbol, selectedTimeframe) },
                                onWatchRewardedAd = mainVm::watchRewardedAdForBonus,
                                onDeleteReport = aiNewsVm::deleteAnalysis
                            )
                        }

                        composable(TerminalDestination.CHART.route) {
                            TechnicalChartScreen(
                                instruments = instruments,
                                selectedSymbol = selectedSymbol,
                                selectedTimeframe = selectedTimeframe,
                                chartState = chartState,
                                onSelectSymbol = { sym -> mainVm.selectSymbol(sym) },
                                onSelectTimeframe = mainVm::selectTimeframe,
                                onRefreshChart = { mainVm.loadChart(forceRefresh = true) },
                                onOpenAiAnalyst = { sym ->
                                    mainVm.selectSymbol(sym, refreshChart = false)
                                    navigateTo(TerminalDestination.AI_ANALYST)
                                },
                                onOpenSettings = { navigateTo(TerminalDestination.SETTINGS) },
                                onEnableDemoMode = { mainVm.setDemoMode(true) }
                            )
                        }

                        composable(TerminalDestination.NEWS.route) {
                            MarketNewsScreen(
                                newsItems = newsItems,
                                selectedCategory = selectedNewsCategory,
                                briefState = newsBriefState,
                                isPremium = preferences.isPremiumUnlocked,
                                onSelectCategory = aiNewsVm::selectNewsCategory,
                                onGenerateBrief = aiNewsVm::generateMacroNewsBrief
                            )
                        }

                        composable(TerminalDestination.SETTINGS.route) {
                            SettingsScreen(
                                preferences = preferences,
                                diagnostics = diagnostics,
                                billingState = billingState,
                                onSaveApiKey = mainVm::saveApiKey,
                                onToggleDarkTheme = mainVm::setDarkTheme,
                                onToggleDemoMode = mainVm::setDemoMode,
                                onClearCache = mainVm::clearLocalCache,
                                onSubscribeClick = mainVm::startSubscription
                            )
                        }
                    }
                }
            }
        }
    }
}
