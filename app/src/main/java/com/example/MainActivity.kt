package com.example

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.domain.model.WeddingEvent
import com.example.ui.WeddingFinderViewModel
import com.example.ui.components.GlassBackdrop
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.PrivacyAndTechSheet
import com.example.ui.components.WeddingDetailSheet
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.WeddingFinderTheme
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_SEARCH = "search"
const val ROUTE_MAP = "map"
const val ROUTE_CALENDAR = "calendar"

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            WeddingFinderTheme {
                WeddingFinderApp()
            }
        }
    }
}

@Composable
fun WeddingFinderApp(
    viewModel: WeddingFinderViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showLocationSheet by remember { mutableStateOf(false) }
    var showPrivacySheet by remember { mutableStateOf(false) }
    var selectedEventForDetail by remember { mutableStateOf<WeddingEvent?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(granted)
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "GPS permission declined. Using manual city selection instead."
                )
            }
        }
    }

    val requestGpsOrDetect = {
        if (uiState.hasLocationPermission) {
            viewModel.detectGpsAndRefresh()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val destinations = remember {
        listOf(
            NavDestinationItem(
                ROUTE_DASHBOARD,
                "Dashboard",
                Icons.Rounded.Dashboard,
                Icons.Outlined.Dashboard
            ),
            NavDestinationItem(
                ROUTE_SEARCH,
                "Search",
                Icons.Rounded.Search,
                Icons.Outlined.Search
            ),
            NavDestinationItem(
                ROUTE_MAP,
                "Map",
                Icons.Rounded.Map,
                Icons.Outlined.Map
            ),
            NavDestinationItem(
                ROUTE_CALENDAR,
                "Calendar",
                Icons.Rounded.CalendarMonth,
                Icons.Outlined.CalendarMonth
            )
        )
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    GlassBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            modifier = Modifier.testTag("bottom_navigation_bar")
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            modifier = Modifier.testTag("navigation_rail")
                        ) {
                            destinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 920.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                uiState = uiState,
                                onOpenLocationPicker = { showLocationSheet = true },
                                onOpenPrivacySheet = { showPrivacySheet = true },
                                onSelectDateFilter = { filter -> viewModel.setDateFilter(filter) },
                                onNavigateToMap = { navigateToTab(ROUTE_MAP) },
                                onNavigateToSearch = { navigateToTab(ROUTE_SEARCH) },
                                onNavigateToCalendar = { navigateToTab(ROUTE_CALENDAR) },
                                onRefresh = { viewModel.refreshDiscovery() },
                                onRequestGps = requestGpsOrDetect,
                                onEventClick = { selectedEventForDetail = it }
                            )
                        }

                        composable(ROUTE_SEARCH) {
                            SearchScreen(
                                uiState = uiState,
                                onQueryChange = { viewModel.setSearchQuery(it) },
                                onSearchPublicWeb = { query ->
                                    viewModel.refreshDiscovery(customQuery = query.takeIf { it.isNotBlank() })
                                },
                                onSelectDateFilter = { filter, customIso ->
                                    viewModel.setDateFilter(filter, customIso)
                                },
                                onSelectRadius = { viewModel.setRadiusKm(it) },
                                onSelectVerificationFilter = { viewModel.setVerificationFilter(it) },
                                onEventClick = { selectedEventForDetail = it }
                            )
                        }

                        composable(ROUTE_MAP) {
                            MapScreen(
                                uiState = uiState,
                                onEventClick = { selectedEventForDetail = it },
                                onCenterGps = requestGpsOrDetect
                            )
                        }

                        composable(ROUTE_CALENDAR) {
                            CalendarScreen(
                                uiState = uiState,
                                onSelectDate = { viewModel.selectCalendarDate(it) },
                                onChangeMonth = { viewModel.changeCalendarMonth(it) },
                                onRefresh = { viewModel.refreshDiscovery() },
                                onEventClick = { selectedEventForDetail = it }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLocationSheet) {
        LocationPickerSheet(
            currentLocation = uiState.location,
            currentRadius = uiState.radiusKm,
            searchResults = uiState.manualSearchResults,
            isSearching = uiState.isSearchingManualLocation,
            onRequestGps = requestGpsOrDetect,
            onSearchQuery = { viewModel.searchManualLocation(it) },
            onSelectLocation = { viewModel.selectManualLocation(it) },
            onSelectPreset = { viewModel.selectPresetCity(it) },
            onSelectRadius = { viewModel.setRadiusKm(it) },
            onDismiss = { showLocationSheet = false }
        )
    }

    if (showPrivacySheet) {
        PrivacyAndTechSheet(
            autoRefreshEnabled = uiState.autoRefreshEnabled,
            onToggleAutoRefresh = { viewModel.setAutoRefreshEnabled(it) },
            onClearCache = { viewModel.clearCachedEvents() },
            onDismiss = { showPrivacySheet = false }
        )
    }

    selectedEventForDetail?.let { event ->
        WeddingDetailSheet(
            event = event,
            onDismiss = { selectedEventForDetail = null }
        )
    }
}
