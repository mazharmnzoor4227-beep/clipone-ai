package com.clipone.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.automirrored.filled.VideoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.clipone.app.core.Palette
import com.clipone.app.ui.home.HomeScreen
import com.clipone.app.ui.library.LibraryScreen
import com.clipone.app.ui.processing.ProcessingScreen
import com.clipone.app.ui.result.ResultScreen
import com.clipone.app.ui.settings.SettingsScreen
import com.clipone.app.ui.templates.TemplatesScreen

data class BottomTab(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
val TABS = listOf(
    BottomTab("home", "Home", Icons.Filled.Home),
    BottomTab("library", "Clips", Icons.AutoMirrored.Filled.VideoLibrary),
    BottomTab("templates", "Templates", Icons.Filled.Style),
    BottomTab("settings", "Settings", Icons.Filled.Settings)
)

@Composable
fun ClipOneNavHost() {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    val isTopLevel = TABS.any { it.route == route }

    Scaffold(
        containerColor = Palette.Background,
        bottomBar = {
            if (isTopLevel) {
                NavigationBar(containerColor = Palette.Panel) {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) { popUpTo("home") { saveState = true }; launchSingleTop = true; restoreState = true }
                            },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Palette.Accent,
                                selectedTextColor = Palette.Accent,
                                indicatorColor = Palette.PanelElevated,
                                unselectedIconColor = Palette.TextSecondary,
                                unselectedTextColor = Palette.TextSecondary
                            ),
                            icon = { Icon(tab.icon, contentDescription = tab.label) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") { HomeScreen(
                onJobStarted = { id -> nav.navigate("processing/$id") },
                onOpenSettings = { nav.navigate("settings") },
                onOpenLibrary = { nav.navigate("library") }
            ) }
            composable("processing/{jobId}") { e -> ProcessingScreen(
                jobId = e.arguments?.getString("jobId") ?: "",
                onDone = { id -> nav.navigate("result/$id") { popUpTo("home") } },
                onBack = { nav.popBackStack() }
            ) }
            composable("result/{jobId}") { e -> ResultScreen(
                jobId = e.arguments?.getString("jobId") ?: "",
                onBack = { nav.popBackStack() }
            ) }
            composable("library") { LibraryScreen() }
            composable("templates") { TemplatesScreen() }
            composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
