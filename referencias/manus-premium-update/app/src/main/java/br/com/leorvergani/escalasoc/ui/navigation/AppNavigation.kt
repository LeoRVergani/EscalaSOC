package br.com.leorvergani.escalasoc.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import br.com.leorvergani.escalasoc.ui.calendar.CalendarScreen
import br.com.leorvergani.escalasoc.ui.home.HomeScreen
import br.com.leorvergani.escalasoc.ui.settings.ImportScaleScreen
import br.com.leorvergani.escalasoc.ui.settings.SettingsScreen
import br.com.leorvergani.escalasoc.ui.theme.*

sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val iconSelected: ImageVector = icon
) {
    data object Home : Screen(
        route        = "home",
        label        = "Início",
        icon         = Icons.Outlined.Home,
        iconSelected = Icons.Filled.Home
    )
    data object Calendar : Screen(
        route        = "calendar",
        label        = "Escala",
        icon         = Icons.Outlined.CalendarMonth,
        iconSelected = Icons.Filled.CalendarMonth
    )
    data object Import : Screen(
        route        = "import",
        label        = "Importar",
        icon         = Icons.Outlined.CloudUpload,
        iconSelected = Icons.Filled.CloudUpload
    )
    data object Settings : Screen(
        route        = "settings",
        label        = "Perfil",
        icon         = Icons.Outlined.Person,
        iconSelected = Icons.Filled.Person
    )
}

private val bottomNavItems = listOf(
    Screen.Home,
    Screen.Calendar,
    Screen.Import,
    Screen.Settings
)

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    val navBackStack  by navController.currentBackStackEntryAsState()
    val currentDest   = navBackStack?.destination

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = SocSurface,
                tonalElevation = 0.dp
            ) {
                bottomNavItems.forEach { screen ->
                    val selected = currentDest?.hierarchy
                        ?.any { it.route == screen.route } == true

                    NavigationBarItem(
                        icon = {
                            Icon(
                                if (selected) screen.iconSelected else screen.icon,
                                contentDescription = screen.label,
                                modifier = Modifier.size(24.dp)
                            )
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
                            selectedIconColor       = SocPrimary,
                            selectedTextColor       = SocPrimary,
                            indicatorColor          = SocPrimary.copy(alpha = 0.1f),
                            unselectedIconColor     = SocOnSurfaceVariant,
                            unselectedTextColor     = SocOnSurfaceVariant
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
            composable(Screen.Import.route)   { ImportScaleScreen() }
            composable(Screen.Settings.route) { SettingsScreen() }
        }
    }
}
