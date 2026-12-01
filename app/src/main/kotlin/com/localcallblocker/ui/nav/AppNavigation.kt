package com.localcallblocker.ui.nav

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.localcallblocker.ui.dashboard.DashboardScreen
import com.localcallblocker.ui.diagnostics.DiagnosticsScreen
import com.localcallblocker.ui.journal.JournalScreen
import com.localcallblocker.ui.profiles.ProfilesScreen
import com.localcallblocker.ui.quarantine.QuarantineScreen
import com.localcallblocker.ui.rules.RuleEditorScreen
import com.localcallblocker.ui.rules.RulesScreen
import com.localcallblocker.ui.settings.SettingsScreen

sealed class TopDestination(val route: String, val label: String, val icon: ImageVector) {
    data object Dashboard : TopDestination("dashboard", "Tableau", Icons.Filled.Dashboard)
    data object Journal : TopDestination("journal", "Journal", Icons.AutoMirrored.Filled.List)
    data object Rules : TopDestination("rules", "Règles", Icons.Filled.Rule)
    data object Settings : TopDestination("settings", "Réglages", Icons.Filled.Settings)
}

private val topDestinations = listOf(
    TopDestination.Dashboard,
    TopDestination.Journal,
    TopDestination.Rules,
    TopDestination.Settings,
)

object Routes {
    const val RULE_EDITOR = "rule_editor"
    const val DIAGNOSTICS = "diagnostics"
    const val PROFILES = "profiles"
    const val QUARANTINE = "quarantine"
    fun ruleEditor(id: Long) = "$RULE_EDITOR?id=$id"
}

@Composable
fun AppNavigation(navController: NavHostController = rememberNavController()) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.hierarchy?.firstOrNull()?.route

    val showBottomBar = topDestinations.any { it.route == currentRoute }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    topDestinations.forEach { dest ->
                        val selected = backStackEntry?.destination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = dest.label) },
                            label = { Text(dest.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopDestination.Dashboard.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(TopDestination.Dashboard.route) {
                DashboardScreen(
                    onOpenDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) },
                )
            }
            composable(TopDestination.Journal.route) {
                JournalScreen(
                    onViewRule = { ruleId -> navController.navigate(Routes.ruleEditor(ruleId)) },
                )
            }
            composable(TopDestination.Rules.route) {
                RulesScreen(
                    onAddRule = { navController.navigate(Routes.ruleEditor(0L)) },
                    onEditRule = { id -> navController.navigate(Routes.ruleEditor(id)) },
                )
            }
            composable(TopDestination.Settings.route) {
                SettingsScreen(
                    onOpenDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) },
                    onOpenProfiles = { navController.navigate(Routes.PROFILES) },
                    onOpenQuarantine = { navController.navigate(Routes.QUARANTINE) },
                )
            }
            composable(Routes.PROFILES) {
                ProfilesScreen(onBack = { navController.popBackStack() })
            }
            composable(Routes.QUARANTINE) {
                QuarantineScreen(onBack = { navController.popBackStack() })
            }
            composable("${Routes.RULE_EDITOR}?id={id}") { entry ->
                val id = entry.arguments?.getString("id")?.toLongOrNull() ?: 0L
                RuleEditorScreen(ruleId = id, onDone = { navController.popBackStack() })
            }
            composable(Routes.DIAGNOSTICS) {
                DiagnosticsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
