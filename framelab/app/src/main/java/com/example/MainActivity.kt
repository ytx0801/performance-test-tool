package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.service.FloatingMonitorService
import com.example.ui.MainViewModel
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OverlayConfigScreen
import com.example.ui.screens.ReportDetailScreen
import com.example.ui.screens.ReportsListScreen
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CarbonVoid
import com.example.ui.theme.CyanElectric
import com.example.ui.theme.CyanMuted
import com.example.ui.theme.FrameLabTheme
import com.example.ui.theme.TextSecondaryDark

private object AppRoutes {
    const val DASHBOARD = "dashboard"
    const val OVERLAY = "overlay"
    const val REPORTS = "reports"
    const val REPORT_DETAIL = "report_detail/{reportId}"

    fun reportDetail(reportId: Long) = "report_detail/$reportId"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = AppRoutes.DASHBOARD,
        label = "控制台",
        selectedIcon = Icons.Rounded.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard",
    ),
    TopLevelDestination(
        route = AppRoutes.OVERLAY,
        label = "悬浮窗",
        selectedIcon = Icons.Rounded.Layers,
        unselectedIcon = Icons.Outlined.Layers,
        testTag = "nav_overlay",
    ),
    TopLevelDestination(
        route = AppRoutes.REPORTS,
        label = "测试报告",
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_reports",
    ),
)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var pendingReportIdFromIntent by mutableStateOf<Long?>(null)
    private var autoStartOverlayAfterPermission = false

    private val overlayPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshOverlayPermission()
        if (autoStartOverlayAfterPermission && Settings.canDrawOverlays(this)) {
            autoStartOverlayAfterPermission = false
            viewModel.toggleOverlay(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        handleIncomingIntent(intent)

        setContent {
            FrameLabTheme(darkTheme = true) {
                FrameLabAppContent(
                    viewModel = viewModel,
                    pendingReportIdFromIntent = pendingReportIdFromIntent,
                    onConsumeIntentReportId = { pendingReportIdFromIntent = null },
                    onRequestOverlayPermission = { autoStart ->
                        autoStartOverlayAfterPermission = autoStart
                        val permIntent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName"),
                        )
                        overlayPermissionLauncher.launch(permIntent)
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val reportId = intent?.getLongExtra(FloatingMonitorService.EXTRA_OPEN_REPORT_ID, -1L) ?: -1L
        if (reportId > 0L) {
            pendingReportIdFromIntent = reportId
            intent?.removeExtra(FloatingMonitorService.EXTRA_OPEN_REPORT_ID)
        }
    }
}

@Composable
private fun FrameLabAppContent(
    viewModel: MainViewModel,
    pendingReportIdFromIntent: Long?,
    onConsumeIntentReportId: () -> Unit,
    onRequestOverlayPermission: (autoStart: Boolean) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val hardwareInfo by viewModel.hardwareInfo.collectAsStateWithLifecycle()
    val snapshot by viewModel.liveSnapshot.collectAsStateWithLifecycle()
    val fpsHistory by viewModel.recentFpsHistory.collectAsStateWithLifecycle()
    val isRecording by viewModel.isRecording.collectAsStateWithLifecycle()
    val isOverlayRunning by viewModel.isOverlayRunning.collectAsStateWithLifecycle()
    val recordingElapsedMs by viewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val recordedSampleCount by viewModel.recordedSampleCount.collectAsStateWithLifecycle()
    val selectedGameName by viewModel.selectedGameName.collectAsStateWithLifecycle()
    val overlayConfig by viewModel.overlayConfig.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val latestCompletedReportId by viewModel.latestCompletedReportId.collectAsStateWithLifecycle()
    val isSavingReport by viewModel.isSavingReport.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshOverlayPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Automatically open newly generated report when recording stops
    LaunchedEffect(latestCompletedReportId) {
        val id = latestCompletedReportId
        if (id != null && id > 0L) {
            viewModel.consumeCompletedReportId()
            navController.navigate(AppRoutes.reportDetail(id)) {
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(pendingReportIdFromIntent) {
        val id = pendingReportIdFromIntent
        if (id != null && id > 0L) {
            onConsumeIntentReportId()
            viewModel.consumeCompletedReportId()
            navController.navigate(AppRoutes.reportDetail(id)) {
                launchSingleTop = true
            }
        }
    }

    val showTopLevelChrome = currentRoute != AppRoutes.REPORT_DETAIL

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(CarbonVoid),
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = CarbonVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        tonalElevation = 0.dp,
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(AppRoutes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanElectric,
                                    selectedTextColor = CyanElectric,
                                    indicatorColor = CyanMuted,
                                    unselectedIconColor = TextSecondaryDark,
                                    unselectedTextColor = TextSecondaryDark,
                                ),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (showTopLevelChrome && useNavRail) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(AppRoutes.DASHBOARD) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanElectric,
                                    selectedTextColor = CyanElectric,
                                    indicatorColor = CyanMuted,
                                    unselectedIconColor = TextSecondaryDark,
                                    unselectedTextColor = TextSecondaryDark,
                                ),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f),
                ) {
                    composable(AppRoutes.DASHBOARD) {
                        DashboardScreen(
                            hardwareInfo = hardwareInfo,
                            snapshot = snapshot,
                            fpsHistory = fpsHistory,
                            overlayConfig = overlayConfig,
                            hasOverlayPermission = hasOverlayPermission,
                            isOverlayRunning = isOverlayRunning,
                            isRecording = isRecording,
                            isSavingReport = isSavingReport,
                            recordingElapsedMs = recordingElapsedMs,
                            recordedSampleCount = recordedSampleCount,
                            selectedGameName = selectedGameName,
                            onRequestOverlayPermission = { onRequestOverlayPermission(true) },
                            onToggleOverlay = viewModel::toggleOverlay,
                            onToggleRecording = viewModel::toggleRecording,
                            onSelectGameName = viewModel::selectGameName,
                            onSelectTargetFps = { target ->
                                viewModel.updateOverlayConfig { it.copy(targetFps = target) }
                            },
                            onNavigateToOverlaySettings = {
                                navController.navigate(AppRoutes.OVERLAY) {
                                    popUpTo(AppRoutes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        )
                    }

                    composable(AppRoutes.OVERLAY) {
                        OverlayConfigScreen(
                            snapshot = snapshot,
                            fpsHistory = fpsHistory,
                            config = overlayConfig,
                            hasOverlayPermission = hasOverlayPermission,
                            isOverlayRunning = isOverlayRunning,
                            isRecording = isRecording,
                            elapsedMs = recordingElapsedMs,
                            gameName = selectedGameName,
                            onRequestOverlayPermission = { onRequestOverlayPermission(true) },
                            onToggleOverlay = viewModel::toggleOverlay,
                            onToggleRecording = viewModel::toggleRecording,
                            onCycleMode = viewModel::cycleOverlayMode,
                            onUpdateConfig = viewModel::updateOverlayConfig,
                        )
                    }

                    composable(AppRoutes.REPORTS) {
                        ReportsListScreen(
                            sessions = allSessions,
                            onOpenReport = { reportId ->
                                navController.navigate(AppRoutes.reportDetail(reportId))
                            },
                            onDeleteReport = viewModel::deleteReport,
                            onGoToDashboard = {
                                navController.navigate(AppRoutes.DASHBOARD) {
                                    popUpTo(AppRoutes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }

                    composable(
                        route = AppRoutes.REPORT_DETAIL,
                        arguments = listOf(
                            navArgument("reportId") { type = NavType.LongType },
                        ),
                    ) { entry ->
                        val reportId = entry.arguments?.getLong("reportId") ?: 0L
                        val session by viewModel.getSessionFlow(reportId)
                            .collectAsStateWithLifecycle(initialValue = null)
                        val samples by viewModel.getSamplesFlow(reportId)
                            .collectAsStateWithLifecycle(initialValue = emptyList())

                        ReportDetailScreen(
                            session = session,
                            samples = samples,
                            onBack = { navController.popBackStack() },
                            onDelete = viewModel::deleteReport,
                            buildShareText = viewModel::buildShareReportText,
                        )
                    }
                }
            }
        }
    }
}
