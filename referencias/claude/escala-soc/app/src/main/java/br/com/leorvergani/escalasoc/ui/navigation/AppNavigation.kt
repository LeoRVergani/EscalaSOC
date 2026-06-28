package br.com.leorvergani.escalasoc.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.leorvergani.escalasoc.ui.alerts.AlertsScreen
import br.com.leorvergani.escalasoc.ui.calendar.CalendarScreen
import br.com.leorvergani.escalasoc.ui.home.HomeScreen
import br.com.leorvergani.escalasoc.ui.settings.SettingsScreen

// ─────────────────────────────────────────────────────────────
//  Destinos de navegação
// ─────────────────────────────────────────────────────────────
sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val iconSelected: ImageVector = icon
) {
    data object Home : Screen(
        route        = "home",
        label        = "Hoje",
        icon         = Icons.Default.Home,
        iconSelected = Icons.Default.Home
    )
    data object Calendar : Screen(
        route        = "calendar",
        label        = "Calendário",
        icon         = Icons.Default.CalendarMonth,
        iconSelected = Icons.Default.CalendarMonth
    )
    data object Alerts : Screen(
        route        = "alerts",
        label        = "Alertas",
        icon         = Icons.Default.Notifications,
        iconSelected = Icons.Default.Notifications
    )
    data object Settings : Screen(
        route        = "settings",
        label        = "Config.",
        icon         = Icons.Default.Settings,
        iconSelected = Icons.Default.Settings
    )
}

private val bottomNavItems = listOf(
    Screen.Home,
    Screen.Calendar,
    Screen.Alerts,
    Screen.Settings
)

// ─────────────────────────────────────────────────────────────
//  AppNavigation — scaffold principal
// ─────────────────────────────────────────────────────────────
@Composable
fun AppNavigation(alertCount: Int = 0) {
    val navController = rememberNavController()
    val navBackStack  by navController.currentBackStackEntryAsState()
    val currentDest   = navBackStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                bottomNavItems.forEach { screen ->
                    val selected = currentDest?.hierarchy
                        ?.any { it.route == screen.route } == true

                    NavigationBarItem(
                        icon = {
                            if (screen is Screen.Alerts && alertCount > 0) {
                                BadgedBox(badge = {
                                    Badge { Text("$alertCount") }
                                }) {
                                    Icon(
                                        if (selected) screen.iconSelected else screen.icon,
                                        contentDescription = screen.label
                                    )
                                }
                            } else {
                                Icon(
                                    if (selected) screen.iconSelected else screen.icon,
                                    contentDescription = screen.label
                                )
                            }
                        },
                        label = {
                            Text(
                                screen.label,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        selected = selected,
                        onClick = {
                            navController.navigate(screen.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState    = true
                            }
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor       = MaterialTheme.colorScheme.primary,
                            selectedTextColor       = MaterialTheme.colorScheme.primary,
                            indicatorColor          = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor     = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor     = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController    = navController,
            startDestination = Screen.Home.route,
            modifier         = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route)     { HomeScreen() }
            composable(Screen.Calendar.route) { CalendarScreen() }
            composable(Screen.Alerts.route)   { AlertsScreen() }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}

private val androidx.compose.ui.unit.Dp.dp: androidx.compose.ui.unit.Dp get() = this
