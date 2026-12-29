package com.example

import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.preferences.AppThemeMode
import com.example.service.AppActionsHelper
import com.example.ui.components.FizzoBottomBar
import com.example.ui.components.FizzoDestination
import com.example.ui.screens.AppLoadingScreen
import com.example.ui.screens.GalleryScannerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QrCreatorScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.ScannerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.FizzoScannerTheme
import com.example.ui.viewmodel.ScanViewModel

import androidx.compose.runtime.CompositionLocalProvider
import com.example.service.FloatingScannerService
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.Translations
import com.example.ui.screens.AppTourScreen
import com.example.ui.screens.FirstLaunchLanguageScreen

private data class OverlayOpenRequest(
    val scanId: Long,
    val rawValue: String,
    val format: String,
    val token: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {

    private var pendingOverlayRequest by mutableStateOf<OverlayOpenRequest?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOverlayIntent(intent)
        setContent {
            val context = LocalContext.current
            val scanViewModel: ScanViewModel = viewModel(
                factory = ScanViewModel.Factory(context.applicationContext as Application)
            )
            val settings by scanViewModel.settings.collectAsStateWithLifecycle()

            val isDarkTheme = when (settings.themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
            }

            val appStrings = remember(settings.languageCode) {
                Translations.get(settings.languageCode)
            }

            var isAppLoading by remember { mutableStateOf(pendingOverlayRequest == null) }
            var onboardingStep by remember { mutableStateOf("LANGUAGE") } // "LANGUAGE" -> "TOUR"

            LaunchedEffect(pendingOverlayRequest) {
                if (pendingOverlayRequest != null) {
                    isAppLoading = false
                }
            }

            FizzoScannerTheme(darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalAppStrings provides appStrings) {
                    Crossfade(
                        targetState = when {
                            isAppLoading -> "LOADING"
                            settings.isFirstLaunch && onboardingStep == "LANGUAGE" -> "ONBOARDING_LANGUAGE"
                            settings.isFirstLaunch && onboardingStep == "TOUR" -> "ONBOARDING_TOUR"
                            !settings.hasSeenAppTour -> "ONBOARDING_TOUR"
                            else -> "MAIN_APP"
                        },
                        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
                        label = "app_flow_crossfade"
                    ) { state ->
                        when (state) {
                            "LOADING" -> {
                                AppLoadingScreen(
                                    onLoadingComplete = { isAppLoading = false }
                                )
                            }
                            "ONBOARDING_LANGUAGE" -> {
                                FirstLaunchLanguageScreen(
                                    initialLanguageCode = settings.languageCode,
                                    onLanguageSelected = { selectedCode ->
                                        scanViewModel.setLanguage(selectedCode)
                                        onboardingStep = "TOUR"
                                    }
                                )
                            }
                            "ONBOARDING_TOUR" -> {
                                AppTourScreen(
                                    onFinishTour = {
                                        scanViewModel.completeFirstLaunch(settings.languageCode)
                                        scanViewModel.setHasSeenAppTour(true)
                                    },
                                    onSkipTour = {
                                        scanViewModel.completeFirstLaunch(settings.languageCode)
                                        scanViewModel.setHasSeenAppTour(true)
                                    }
                                )
                            }
                            else -> {
                                FizzoApp(
                                    viewModel = scanViewModel,
                                    pendingOverlayRequest = pendingOverlayRequest,
                                    onConsumeOverlayRequest = { pendingOverlayRequest = null }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOverlayIntent(intent)
    }

    private fun handleOverlayIntent(intent: Intent?) {
        val raw = intent?.getStringExtra(FloatingScannerService.EXTRA_OPEN_SCAN_RAW)
        val scanId = intent?.getLongExtra(FloatingScannerService.EXTRA_OPEN_SCAN_ID, -1L) ?: -1L
        val format = intent?.getStringExtra(FloatingScannerService.EXTRA_OPEN_SCAN_FORMAT) ?: "QR Code"
        if (!raw.isNullOrBlank() || scanId > 0L) {
            pendingOverlayRequest = OverlayOpenRequest(
                scanId = scanId,
                rawValue = raw.orEmpty(),
                format = format
            )
            intent?.removeExtra(FloatingScannerService.EXTRA_OPEN_SCAN_RAW)
            intent?.removeExtra(FloatingScannerService.EXTRA_OPEN_SCAN_ID)
            intent?.removeExtra(FloatingScannerService.EXTRA_OPEN_SCAN_FORMAT)
        }
    }
}

@Composable
private fun FizzoApp(
    viewModel: ScanViewModel,
    pendingOverlayRequest: OverlayOpenRequest? = null,
    onConsumeOverlayRequest: () -> Unit = {}
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: FizzoDestination.HOME.route

    LaunchedEffect(pendingOverlayRequest) {
        val req = pendingOverlayRequest ?: return@LaunchedEffect
        viewModel.openOverlayResult(req.scanId, req.rawValue, req.format) {
            navController.navigate("result") {
                launchSingleTop = true
            }
            onConsumeOverlayRequest()
        }
    }

    val recentScans by viewModel.recentScans.collectAsStateWithLifecycle()
    val historyScans by viewModel.historyScans.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentResult by viewModel.currentResult.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryScanState.collectAsStateWithLifecycle()
    var isEditingSpecificQr by remember { mutableStateOf(false) }

    val showBottomBar = (currentRoute in listOf(
        FizzoDestination.HOME.route,
        FizzoDestination.CREATE.route,
        FizzoDestination.HISTORY.route,
        FizzoDestination.SETTINGS.route
    )) && !(currentRoute == FizzoDestination.CREATE.route && isEditingSpecificQr)

    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val strings = LocalAppStrings.current
    var lastBackPressTime by remember { mutableStateOf(0L) }

    BackHandler(enabled = !(currentRoute == FizzoDestination.CREATE.route && isEditingSpecificQr)) {
        if (currentRoute != FizzoDestination.HOME.route) {
            // First press from any other page navigates back to Home page
            if (!navController.popBackStack(FizzoDestination.HOME.route, inclusive = false)) {
                navController.navigate(FizzoDestination.HOME.route) {
                    popUpTo(0)
                    launchSingleTop = true
                }
            }
        } else {
            // When already on Home page: double press within 2s exits the app
            val now = System.currentTimeMillis()
            if (now - lastBackPressTime < 2000L) {
                activity?.finish()
            } else {
                lastBackPressTime = now
                Toast.makeText(context, strings.pressBackAgainToExit, Toast.LENGTH_SHORT).show()
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                FizzoBottomBar(
                    currentRoute = currentRoute,
                    onNavigateToDestination = { destination ->
                        if (destination == FizzoDestination.HOME) {
                            if (currentRoute != FizzoDestination.HOME.route) {
                                if (!navController.popBackStack(FizzoDestination.HOME.route, inclusive = false)) {
                                    navController.navigate(FizzoDestination.HOME.route) {
                                        popUpTo(0)
                                        launchSingleTop = true
                                    }
                                }
                            }
                        } else if (currentRoute != destination.route) {
                            navController.navigate(destination.route) {
                                popUpTo(FizzoDestination.HOME.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = FizzoDestination.HOME.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                            initialOffset = { it / 4 }
                        )
            },
            exitTransition = {
                fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                            targetOffset = { it / 4 }
                        )
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing)) +
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                            initialOffset = { it / 4 }
                        )
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                            targetOffset = { it / 4 }
                        )
            }
        ) {
            composable(FizzoDestination.HOME.route) {
                HomeScreen(
                    onStartScan = { navController.navigate("scanner") },
                    onOpenGallery = { navController.navigate("gallery") },
                    onNavigateToCreate = {
                        navController.navigate(FizzoDestination.CREATE.route) {
                            popUpTo(FizzoDestination.HOME.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenTour = {
                        navController.navigate("tour")
                    }
                )
            }

            composable(FizzoDestination.CREATE.route) {
                QrCreatorScreen(
                    onSaveToHistory = { rawValue, title, scanType, subtitle, onResult ->
                        viewModel.saveGeneratedQrToHistory(rawValue, title, scanType, subtitle, onResult)
                    },
                    onActiveEditorChange = { isActive ->
                        isEditingSpecificQr = isActive
                    }
                )
            }

            composable(FizzoDestination.HISTORY.route) {
                HistoryScreen(
                    scans = historyScans,
                    searchQuery = searchQuery,
                    onSearchQueryChange = viewModel::setSearchQuery,
                    sortOrder = sortOrder,
                    onToggleSortOrder = {
                        val next = if (sortOrder == com.example.ui.viewmodel.HistorySortOrder.NEWEST_FIRST) {
                            com.example.ui.viewmodel.HistorySortOrder.OLDEST_FIRST
                        } else {
                            com.example.ui.viewmodel.HistorySortOrder.NEWEST_FIRST
                        }
                        viewModel.setSortOrder(next)
                    },
                    onItemClick = { item ->
                        viewModel.openScanItemResult(item) {
                            navController.navigate("result")
                        }
                    },
                    onDeleteItem = viewModel::deleteScanItem,
                    onClearAllHistory = viewModel::clearAllHistory,
                    onStartScan = { navController.navigate("scanner") },
                    onCreateQr = {
                        navController.navigate(FizzoDestination.CREATE.route) {
                            popUpTo(FizzoDestination.HOME.route) { saveState = true }
                        }
                    },
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(FizzoDestination.HOME.route) {
                                popUpTo(FizzoDestination.HOME.route) { inclusive = true }
                            }
                        }
                    }
                )
            }

            composable(FizzoDestination.SETTINGS.route) {
                SettingsScreen(
                    settings = settings,
                    onSoundToggle = viewModel::setScanSound,
                    onVibrationToggle = viewModel::setVibration,
                    onAutoOpenUrlsToggle = viewModel::setAutoOpenUrls,
                    onSaveHistoryToggle = viewModel::setSaveHistory,
                    onThemeModeChange = viewModel::setThemeMode,
                    onLanguageChange = viewModel::setLanguage,
                    onClearHistory = viewModel::clearAllHistory,
                    onExportCsv = {
                        AppActionsHelper.exportScansToCsv(context, historyScans)
                    }
                )
            }

            composable(
                route = "tour",
                enterTransition = {
                    fadeIn(animationSpec = tween(240)) +
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Up,
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Down,
                                animationSpec = tween(240, easing = FastOutSlowInEasing)
                            )
                }
            ) {
                AppTourScreen(
                    onFinishTour = { navController.popBackStack() },
                    onSkipTour = { navController.popBackStack() },
                    isModalOrReplay = true
                )
            }

            composable(
                route = "scanner",
                enterTransition = {
                    fadeIn(animationSpec = tween(260)) +
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Up,
                                animationSpec = tween(280, easing = FastOutSlowInEasing),
                                initialOffset = { it / 3 }
                            )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Down,
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                targetOffset = { it / 3 }
                            )
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Down,
                                animationSpec = tween(240, easing = FastOutSlowInEasing),
                                targetOffset = { it / 3 }
                            )
                }
            ) {
                ScannerScreen(
                    onBarcodeScanned = { barcode ->
                        viewModel.onBarcodeScanned(barcode) {
                            navController.navigate("result") {
                                popUpTo("scanner") { inclusive = true }
                            }
                        }
                    },
                    onOpenGallery = {
                        navController.navigate("gallery") {
                            popUpTo("scanner") { inclusive = true }
                        }
                    },
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = "gallery",
                enterTransition = {
                    fadeIn(animationSpec = tween(240)) +
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(260, easing = FastOutSlowInEasing)
                            )
                }
            ) {
                GalleryScannerScreen(
                    galleryState = galleryState,
                    onImageSelected = { uri ->
                        viewModel.scanGalleryImage(uri) {
                            navController.navigate("result") {
                                popUpTo("gallery") { inclusive = true }
                            }
                        }
                    },
                    onResetState = viewModel::resetGalleryState,
                    onBackClick = {
                        viewModel.resetGalleryState()
                        navController.popBackStack()
                    }
                )
            }

            composable(
                route = "result",
                enterTransition = {
                    fadeIn(animationSpec = tween(240)) +
                            slideIntoContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Up,
                                animationSpec = tween(280, easing = FastOutSlowInEasing),
                                initialOffset = { it / 4 }
                            )
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(180))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(220))
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(180)) +
                            slideOutOfContainer(
                                towards = AnimatedContentTransitionScope.SlideDirection.Down,
                                animationSpec = tween(260, easing = FastOutSlowInEasing),
                                targetOffset = { it / 4 }
                            )
                }
            ) {
                val activeResult = currentResult
                if (activeResult != null) {
                    val (details, scanItem) = activeResult
                    ResultScreen(
                        details = details,
                        scanItem = scanItem,
                        onBackClick = { navController.popBackStack() },
                        onDeleteClick = if (scanItem != null && scanItem.id > 0) {
                            {
                                viewModel.deleteScanItem(scanItem.id)
                                navController.popBackStack()
                            }
                        } else null
                    )
                } else {
                    // Fallback to Home if result is null
                    HomeScreen(
                        onStartScan = { navController.navigate("scanner") },
                        onOpenGallery = { navController.navigate("gallery") },
                        onNavigateToCreate = {
                            navController.navigate(FizzoDestination.CREATE.route) {
                                popUpTo(FizzoDestination.HOME.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        }
    }
}
