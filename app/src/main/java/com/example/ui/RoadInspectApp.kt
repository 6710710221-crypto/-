package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.screens.CaseDetailScreen
import com.example.ui.screens.CasesScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.QrAndSheetsScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.theme.AmberBright

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_CASES = "cases"
private const val ROUTE_REPORT = "report"
private const val ROUTE_QR_SHEETS = "qr_sheets"
private const val ROUTE_CASE_DETAIL = "case_detail/{reportId}"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val mainDestinations = listOf(
    NavDestinationItem(
        route = ROUTE_DASHBOARD,
        label = "แดชบอร์ด",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    NavDestinationItem(
        route = ROUTE_CASES,
        label = "รายการเคส",
        selectedIcon = Icons.Filled.ListAlt,
        unselectedIcon = Icons.Outlined.ListAlt,
        testTag = "nav_cases"
    ),
    NavDestinationItem(
        route = ROUTE_REPORT,
        label = "แจ้งซ่อม",
        selectedIcon = Icons.Filled.AddAPhoto,
        unselectedIcon = Icons.Outlined.AddAPhoto,
        testTag = "nav_report"
    ),
    NavDestinationItem(
        route = ROUTE_QR_SHEETS,
        label = "QR & ชีต",
        selectedIcon = Icons.Filled.QrCode2,
        unselectedIcon = Icons.Outlined.QrCode2,
        testTag = "nav_qr_sheets"
    )
)

@Composable
fun RoadInspectApp(
    viewModel: RoadViewModel,
    deepLinkDestination: String? = null
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = mainDestinations.any { it.route == currentRoute }

    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val allReports by viewModel.allReports.collectAsStateWithLifecycle()
    val filteredReports by viewModel.filteredReports.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsStateWithLifecycle()
    val urgentOnly by viewModel.selectedUrgencyOnly.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val isTestingConnection by viewModel.isTestingConnection.collectAsStateWithLifecycle()
    val lastConnectionMessage by viewModel.lastConnectionMessage.collectAsStateWithLifecycle()

    var qrSheetsInitialTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(deepLinkDestination) {
        if (!deepLinkDestination.isNullOrBlank()) {
            when {
                deepLinkDestination == "report" -> {
                    navController.navigate(ROUTE_REPORT) { launchSingleTop = true }
                }
                deepLinkDestination.startsWith("case/") -> {
                    val id = deepLinkDestination.removePrefix("case/").toLongOrNull()
                    if (id != null) {
                        navController.navigate("case_detail/$id") { launchSingleTop = true }
                    }
                }
            }
        }
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && isTopLevel) {
                NavigationRail(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    mainDestinations.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("${item.testTag}_rail")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && isTopLevel) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            mainDestinations.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label) },
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentRoute == ROUTE_CASES) {
                        FloatingActionButton(
                            onClick = { navigateTopLevel(ROUTE_REPORT) },
                            containerColor = AmberBright,
                            contentColor = Color(0xFF0F172A),
                            modifier = Modifier.testTag("cases_fab_report")
                        ) {
                            Icon(Icons.Filled.AddAPhoto, contentDescription = "แจ้งซ่อมใหม่")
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
                        startDestination = ROUTE_DASHBOARD
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                summary = summary,
                                reports = allReports,
                                settings = settings,
                                isSyncing = isSyncing,
                                onNavigateToReport = { navigateTopLevel(ROUTE_REPORT) },
                                onNavigateToCases = { navigateTopLevel(ROUTE_CASES) },
                                onNavigateToQr = {
                                    qrSheetsInitialTab = 0
                                    navigateTopLevel(ROUTE_QR_SHEETS)
                                },
                                onNavigateToSheets = {
                                    qrSheetsInitialTab = 1
                                    navigateTopLevel(ROUTE_QR_SHEETS)
                                },
                                onSyncAll = { viewModel.syncAllUnsynced() },
                                onOpenCaseDetail = { id ->
                                    navController.navigate("case_detail/$id")
                                }
                            )
                        }

                        composable(ROUTE_CASES) {
                            CasesScreen(
                                reports = filteredReports,
                                searchQuery = searchQuery,
                                selectedStatus = selectedStatus,
                                urgentOnly = urgentOnly,
                                onSearchChange = viewModel::setSearchQuery,
                                onStatusSelected = viewModel::setStatusFilter,
                                onToggleUrgent = viewModel::toggleUrgentOnly,
                                onOpenCaseDetail = { id ->
                                    navController.navigate("case_detail/$id")
                                },
                                onNavigateToReport = { navigateTopLevel(ROUTE_REPORT) }
                            )
                        }

                        composable(ROUTE_REPORT) {
                            ReportScreen(
                                defaultReporterName = settings.defaultInspectorName,
                                createCameraFile = viewModel::createCameraOutputFile,
                                onImportPickedPhoto = viewModel::importPickedPhoto,
                                onSubmitReport = { type, urgency, road, desc, name, phone, lat, lng, acc, addr, photo ->
                                    viewModel.submitReport(
                                        damageType = type,
                                        urgency = urgency,
                                        roadName = road,
                                        description = desc,
                                        reporterName = name,
                                        reporterPhone = phone,
                                        latitude = lat,
                                        longitude = lng,
                                        gpsAccuracyMeters = acc,
                                        addressText = addr,
                                        photoPath = photo,
                                        onSuccess = { newId ->
                                            navController.navigate("case_detail/$newId")
                                        }
                                    )
                                }
                            )
                        }

                        composable(ROUTE_QR_SHEETS) {
                            QrAndSheetsScreen(
                                initialTab = qrSheetsInitialTab,
                                settings = settings,
                                summary = summary,
                                isSyncing = isSyncing,
                                isTestingConnection = isTestingConnection,
                                lastConnectionMessage = lastConnectionMessage,
                                onSaveQrUrl = viewModel::saveAppQrUrl,
                                onSaveSheetsSettings = viewModel::saveSheetsSettings,
                                onTestConnection = viewModel::testSheetsConnection,
                                onSyncAll = viewModel::syncAllUnsynced,
                                onExportCsvFile = viewModel::exportCsvFile,
                                onBuildCsvString = viewModel::buildCsvString,
                                onShowMessage = viewModel::emitMessage
                            )
                        }

                        composable(
                            route = ROUTE_CASE_DETAIL,
                            arguments = listOf(navArgument("reportId") { type = NavType.LongType })
                        ) { entry ->
                            val reportId = entry.arguments?.getLong("reportId") ?: 0L
                            val detailFlow = remember(reportId) { viewModel.observeReportDetail(reportId) }
                            val detail by detailFlow.collectAsStateWithLifecycle(initialValue = null)

                            CaseDetailScreen(
                                detail = detail,
                                defaultActorName = settings.defaultInspectorName,
                                isSyncing = isSyncing,
                                sheetsConfigured = settings.appsScriptUrl.startsWith("https://"),
                                createCameraFile = viewModel::createCameraOutputFile,
                                onImportPickedPhoto = viewModel::importPickedPhoto,
                                onAddProgress = { status, note, actor, photo ->
                                    viewModel.addProgressUpdate(reportId, status, note, actor, photo)
                                },
                                onSyncReport = { viewModel.syncSingleReport(reportId) },
                                onDeleteReport = {
                                    viewModel.deleteReport(reportId) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() },
                                onShowMessage = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }
    }
}
