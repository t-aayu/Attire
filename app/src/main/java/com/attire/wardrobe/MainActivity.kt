package com.attire.wardrobe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.attire.wardrobe.core.design.AttireTheme
import com.attire.wardrobe.core.navigation.AttireRoutes
import com.attire.wardrobe.core.navigation.PrimaryDestination
import com.attire.wardrobe.feature.history.HistoryScreen
import com.attire.wardrobe.feature.planner.PlannerScreen
import com.attire.wardrobe.feature.settings.SettingsScreen
import com.attire.wardrobe.feature.settings.SettingsViewModel
import com.attire.wardrobe.feature.today.TodayScreen
import com.attire.wardrobe.feature.wardrobe.WardrobeScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AttireApplication).container
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(container.appearancePreferencesRepository)
            )
            val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()
            val garmentCount by container.wardrobeRepository
                .observeActiveGarmentCount()
                .collectAsStateWithLifecycle(initialValue = 0)

            AttireTheme(
                themeMode = preferences.themeMode,
                useDynamicColor = preferences.useDynamicColor
            ) {
                AttireShell(
                    garmentCount = garmentCount,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttireShell(
    garmentCount: Int,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isSettingsRoute = currentRoute == AttireRoutes.SETTINGS
    val currentPrimary = PrimaryDestination.entries.firstOrNull { it.route == currentRoute }
        ?: PrimaryDestination.TODAY
    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isSettingsRoute) "Settings" else currentPrimary.label
                    )
                },
                navigationIcon = {
                    if (isSettingsRoute) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (!isSettingsRoute) {
                        IconButton(onClick = { navController.navigate(AttireRoutes.SETTINGS) }) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!isSettingsRoute) {
                NavigationBar {
                    PrimaryDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = PrimaryDestination.TODAY.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(PrimaryDestination.TODAY.route) {
                TodayScreen()
            }
            composable(PrimaryDestination.WARDROBE.route) {
                WardrobeScreen(garmentCount = garmentCount)
            }
            composable(PrimaryDestination.PLANNER.route) {
                PlannerScreen()
            }
            composable(PrimaryDestination.HISTORY.route) {
                HistoryScreen()
            }
            composable(AttireRoutes.SETTINGS) {
                SettingsScreen(
                    preferences = preferences,
                    onSelectThemeMode = settingsViewModel::setThemeMode,
                    onToggleDynamicColor = settingsViewModel::setUseDynamicColor,
                    onSelectStyleProfile = settingsViewModel::setDefaultStyleProfile
                )
            }
        }
    }
}
