package ua.kpi.iot_lighting.prac6.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import ua.kpi.iot_lighting.prac6.di.AppContainer
import ua.kpi.iot_lighting.prac6.domain.model.TokenPayload
import ua.kpi.iot_lighting.prac6.ui.screens.about.AboutScreen
import ua.kpi.iot_lighting.prac6.ui.screens.alerts.AlertsScreen
import ua.kpi.iot_lighting.prac6.ui.screens.analytics.AnalyticsScreen
import ua.kpi.iot_lighting.prac6.ui.screens.devices.DeviceListScreen
import ua.kpi.iot_lighting.prac6.ui.screens.files.FilesScreen
import ua.kpi.iot_lighting.prac6.ui.screens.media.DeviceMediaScreen
import ua.kpi.iot_lighting.prac6.ui.screens.monitoring.MonitoringScreen
import ua.kpi.iot_lighting.prac6.ui.screens.system.SystemScreen
import ua.kpi.iot_lighting.prac6.ui.viewmodel.DeviceListViewModel
import ua.kpi.iot_lighting.prac6.ui.viewmodel.viewModelWithFactory

/**
 * Нижня навігація КП6 (ПЗ21-27).
 *
 * Ручний `when(tab)` з КП5 замінений на Navigation Compose: у кожної
 * вкладки власний маршрут, стан зберігається, системний Back працює
 * через NavHost, а екран «Про застосунок» став окремим маршрутом.
 */
enum class AppTab(
    val route: String,
    val title: String,
    val icon: ImageVector,
) {
    DEVICES("devices", "Світильники", Icons.Outlined.Lightbulb),
    MONITORING("monitoring", "Моніторинг", Icons.Outlined.Sensors),
    ANALYTICS("analytics", "Аналітика", Icons.Outlined.BarChart),
    ALERTS("alerts", "Сповіщення", Icons.Outlined.Notifications),
    SYSTEM("system", "Система", Icons.Outlined.Tune),
}

const val ABOUT_ROUTE = "about"
const val FILES_ROUTE = "files"
const val MEDIA_ROUTE = "media/{deviceId}"

fun mediaRoute(deviceId: Long): String = "media/$deviceId"

@Composable
fun MainTabs(
    container: AppContainer,
    session: TokenPayload,
    onLogout: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = AppTab.entries.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    AppTab.entries.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.route,
                            onClick = {
                                navController.navigate(item.route) {
                                    // Вкладки не накопичуються в стеку: повернення
                                    // завжди веде до стартового екрана гілки.
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            NavHost(
                navController = navController,
                startDestination = AppTab.DEVICES.route,
            ) {
                composable(AppTab.DEVICES.route) {
                    DevicesTab(
                        container = container,
                        session = session,
                        onOpenAbout = { navController.navigate(ABOUT_ROUTE) },
                        onOpenMedia = { deviceId -> navController.navigate(mediaRoute(deviceId)) },
                        onLogout = onLogout,
                    )
                }
                composable(AppTab.MONITORING.route) { MonitoringScreen(container) }
                composable(AppTab.ANALYTICS.route) {
                    AnalyticsScreen(
                        container = container,
                        onOpenFiles = { navController.navigate(FILES_ROUTE) },
                    )
                }
                composable(AppTab.ALERTS.route) { AlertsScreen(container) }
                composable(AppTab.SYSTEM.route) { SystemScreen(container) }
                composable(
                    route = MEDIA_ROUTE,
                    arguments = listOf(navArgument("deviceId") { type = NavType.LongType }),
                ) { entry ->
                    DeviceMediaScreen(
                        container = container,
                        deviceId = entry.arguments?.getLong("deviceId") ?: 0L,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(FILES_ROUTE) {
                    FilesScreen(
                        container = container,
                        onBack = { navController.popBackStack() },
                    )
                }
                composable(ABOUT_ROUTE) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun DevicesTab(
    container: AppContainer,
    session: TokenPayload,
    onOpenAbout: () -> Unit,
    onOpenMedia: (Long) -> Unit,
    onLogout: () -> Unit,
) {
    val deviceVm: DeviceListViewModel = viewModelWithFactory {
        DeviceListViewModel(
            lightingRepository = container.lightingRepository,
            weatherRepository = container.weatherRepository,
            authRepository = container.authRepository,
            locationDataSource = container.locationDataSource,
            powerSimulator = container.powerSimulator,
        )
    }
    val uiState by deviceVm.state.collectAsStateWithLifecycle()
    DeviceListScreen(
        uiState = uiState,
        userRole = session.role,
        userEmail = session.subject,
        onSync = deviceVm::syncNow,
        onTogglePower = deviceVm::togglePower,
        onAddDevice = deviceVm::addDevice,
        onDeleteDevice = deviceVm::deleteDevice,
        onOpenMedia = onOpenMedia,
        onSelectDevice = deviceVm::selectDevice,
        onSearchQueryChange = deviceVm::onSearchQueryChange,
        onStatusFilterChange = deviceVm::onStatusFilterChange,
        onZoneSelected = deviceVm::onZoneSelected,
        onMinPowerChange = deviceVm::onMinPowerChange,
        onSortOptionChange = deviceVm::onSortOptionChange,
        onResetFilters = deviceVm::resetFilters,
        onLocationPermissionResult = deviceVm::onLocationPermissionResult,
        onSyncPermissionFromSystem = deviceVm::onAppResume,
        onRefreshLocation = deviceVm::refreshLocation,
        onSetFaultMode = deviceVm::setFaultMode,
        onDismissError = deviceVm::clearError,
        onOpenAbout = onOpenAbout,
        onLogout = onLogout,
    )
}
