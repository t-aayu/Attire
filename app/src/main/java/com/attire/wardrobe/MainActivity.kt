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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.attire.wardrobe.core.design.AttireTheme
import com.attire.wardrobe.core.navigation.AttireRoutes
import com.attire.wardrobe.core.navigation.PrimaryDestination
import com.attire.wardrobe.feature.history.HistoryScreen
import com.attire.wardrobe.feature.planner.PlannerScreen
import com.attire.wardrobe.feature.settings.SettingsScreen
import com.attire.wardrobe.feature.settings.SettingsViewModel
import com.attire.wardrobe.feature.settings.WeatherSettingsScreen
import com.attire.wardrobe.feature.settings.WeatherSettingsViewModel
import com.attire.wardrobe.feature.today.ManualOutfitBuilderScreen
import com.attire.wardrobe.feature.today.TemplatesScreen
import com.attire.wardrobe.feature.today.TemplatesViewModel
import com.attire.wardrobe.feature.today.TodayScreen
import com.attire.wardrobe.feature.today.TodayViewModel
import com.attire.wardrobe.feature.wardrobe.GarmentDetailsScreen
import com.attire.wardrobe.feature.wardrobe.GarmentEditorScreen
import com.attire.wardrobe.feature.wardrobe.GarmentEditorViewModel
import com.attire.wardrobe.feature.wardrobe.GarmentSetsScreen
import com.attire.wardrobe.feature.wardrobe.GarmentSetsViewModel
import com.attire.wardrobe.feature.wardrobe.WardrobeScreen
import com.attire.wardrobe.feature.wardrobe.WardrobeViewModel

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

            AttireTheme(
                themeMode = preferences.themeMode,
                useDynamicColor = preferences.useDynamicColor
            ) {
                AttireShell(
                    container = container,
                    settingsViewModel = settingsViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttireShell(
    container: AppContainer,
    settingsViewModel: SettingsViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isPrimaryRoute = PrimaryDestination.entries.any { it.route == currentRoute }
    val isSettingsRoute = currentRoute == AttireRoutes.SETTINGS
    val currentPrimary = PrimaryDestination.entries.firstOrNull { it.route == currentRoute }
        ?: PrimaryDestination.TODAY

    val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

    val todayViewModel: TodayViewModel = viewModel(
        factory = TodayViewModel.Factory(
            wardrobeRepository = container.wardrobeRepository,
            garmentSetRepository = container.garmentSetRepository,
            dressTemplateRepository = container.dressTemplateRepository,
            selectedOutfitRepository = container.selectedOutfitRepository,
            preferencesRepository = container.appearancePreferencesRepository,
            weatherRepository = container.weatherRepository,
            recommendationEngine = container.recommendationEngine,
            interactionEngine = container.outfitInteractionEngine,
            photoStorageManager = container.photoStorageManager
        )
    )
    val todayUiState by todayViewModel.uiState.collectAsStateWithLifecycle()

    val wardrobeViewModel: WardrobeViewModel = viewModel(
        factory = WardrobeViewModel.Factory(
            wardrobeRepository = container.wardrobeRepository,
            garmentSetRepository = container.garmentSetRepository,
            preferencesRepository = container.appearancePreferencesRepository,
            photoStorageManager = container.photoStorageManager
        )
    )
    val wardrobeUiState by wardrobeViewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            if (isPrimaryRoute || isSettingsRoute) {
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
            }
        },
        bottomBar = {
            if (isPrimaryRoute) {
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
                TodayScreen(
                    uiState = todayUiState,
                    photoStorageManager = container.photoStorageManager,
                    onSelectDate = todayViewModel::selectDate,
                    onSelectSegment = todayViewModel::selectSegment,
                    onSelectLocation = todayViewModel::selectLocation,
                    onRefreshWeather = todayViewModel::refreshWeatherNow,
                    onSelectTemplate = todayViewModel::selectTemplate,
                    onSelectStyleProfile = todayViewModel::selectStyleProfile,
                    onSetWeather = todayViewModel::setManualWeather,
                    onUseAutomaticWeather = todayViewModel::useAutomaticWeather,
                    onIgnoreWeather = todayViewModel::ignoreWeather,
                    onGenerateOutfit = todayViewModel::generateOutfit,
                    onSelectAlternative = todayViewModel::selectAlternative,
                    onToggleLock = todayViewModel::toggleLock,
                    onClearLocksAndExclusions = todayViewModel::clearLocksAndExclusions,
                    onOpenSwap = todayViewModel::openSwapSheet,
                    onCloseSwap = todayViewModel::closeSwapSheet,
                    onApplySwap = todayViewModel::applySwap,
                    onUseThisOutfit = todayViewModel::useThisOutfit,
                    onOpenGarmentDetails = { id -> navController.navigate(AttireRoutes.garmentDetails(id)) },
                    onAddGarment = { navController.navigate(AttireRoutes.GARMENT_ADD) },
                    onOpenWardrobe = {
                        navController.navigate(PrimaryDestination.WARDROBE.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenTemplates = { navController.navigate(AttireRoutes.TEMPLATES) },
                    onOpenManualBuilder = { navController.navigate(AttireRoutes.MANUAL_BUILDER) },
                    onOpenWeatherSettings = { navController.navigate(AttireRoutes.WEATHER_SETTINGS) }
                )
            }

            composable(PrimaryDestination.WARDROBE.route) {
                WardrobeScreen(
                    uiState = wardrobeUiState,
                    photoStorageManager = container.photoStorageManager,
                    onSearchQueryChange = wardrobeViewModel::setSearchQuery,
                    onCategoryFilterChange = wardrobeViewModel::setCategoryFilter,
                    onUpdateFilter = wardrobeViewModel::updateFilter,
                    onClearFilters = wardrobeViewModel::clearFilters,
                    onToggleViewMode = wardrobeViewModel::toggleViewMode,
                    onToggleSelection = wardrobeViewModel::toggleSelection,
                    onClearSelection = wardrobeViewModel::clearSelection,
                    onAddGarment = { navController.navigate(AttireRoutes.GARMENT_ADD) },
                    onOpenGarment = { id -> navController.navigate(AttireRoutes.garmentDetails(id)) },
                    onEditGarment = { id -> navController.navigate(AttireRoutes.garmentEdit(id)) },
                    onDuplicateGarment = wardrobeViewModel::duplicateGarment,
                    onToggleFavourite = wardrobeViewModel::toggleFavourite,
                    onUpdateAvailability = wardrobeViewModel::updateAvailability,
                    onArchiveGarments = wardrobeViewModel::archiveGarments,
                    onRestoreGarment = wardrobeViewModel::restoreGarment,
                    onDeleteGarments = wardrobeViewModel::deleteGarmentsPermanently,
                    onOpenSets = { navController.navigate(AttireRoutes.GARMENT_SETS) }
                )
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
                    onSelectStyleProfile = settingsViewModel::setDefaultStyleProfile,
                    onSelectColdTolerance = settingsViewModel::setColdTolerance,
                    onOpenWeatherSettings = { navController.navigate(AttireRoutes.WEATHER_SETTINGS) }
                )
            }

            composable(AttireRoutes.WEATHER_SETTINGS) {
                val weatherVm: WeatherSettingsViewModel = viewModel(
                    factory = WeatherSettingsViewModel.Factory(
                        weatherRepository = container.weatherRepository,
                        preferencesRepository = container.appearancePreferencesRepository
                    )
                )
                val weatherUiState by weatherVm.uiState.collectAsStateWithLifecycle()
                WeatherSettingsScreen(
                    uiState = weatherUiState,
                    viewModel = weatherVm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(AttireRoutes.TEMPLATES) {
                val templatesVm: TemplatesViewModel = viewModel(
                    factory = TemplatesViewModel.Factory(container.dressTemplateRepository)
                )
                val templates by templatesVm.templates.collectAsStateWithLifecycle()
                TemplatesScreen(
                    templates = templates,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveTemplate = templatesVm::saveTemplate,
                    onDuplicateTemplate = templatesVm::duplicateTemplate,
                    onSetDefault = templatesVm::setDefault,
                    onSetArchived = templatesVm::setArchived,
                    onRestoreDefaults = templatesVm::restoreDefaults
                )
            }

            composable(AttireRoutes.MANUAL_BUILDER) {
                ManualOutfitBuilderScreen(
                    todayState = todayUiState,
                    interactionEngine = container.outfitInteractionEngine,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveOutfit = todayViewModel::saveManualOutfit
                )
            }

            composable(AttireRoutes.GARMENT_ADD) {
                val editorVm: GarmentEditorViewModel = viewModel(
                    factory = GarmentEditorViewModel.Factory(
                        garmentId = null,
                        wardrobeRepository = container.wardrobeRepository,
                        garmentSetRepository = container.garmentSetRepository,
                        photoStorageManager = container.photoStorageManager,
                        colorDetector = container.colorDetector
                    )
                )
                val editorState by editorVm.uiState.collectAsStateWithLifecycle()
                GarmentEditorScreen(
                    uiState = editorState,
                    photoStorageManager = container.photoStorageManager,
                    viewModel = editorVm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AttireRoutes.GARMENT_EDIT,
                arguments = listOf(navArgument("garmentId") { type = NavType.StringType })
            ) { backStackEntry ->
                val garmentId = backStackEntry.arguments?.getString("garmentId")
                val editorVm: GarmentEditorViewModel = viewModel(
                    key = "edit_$garmentId",
                    factory = GarmentEditorViewModel.Factory(
                        garmentId = garmentId,
                        wardrobeRepository = container.wardrobeRepository,
                        garmentSetRepository = container.garmentSetRepository,
                        photoStorageManager = container.photoStorageManager,
                        colorDetector = container.colorDetector
                    )
                )
                val editorState by editorVm.uiState.collectAsStateWithLifecycle()
                GarmentEditorScreen(
                    uiState = editorState,
                    photoStorageManager = container.photoStorageManager,
                    viewModel = editorVm,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AttireRoutes.GARMENT_DETAILS,
                arguments = listOf(navArgument("garmentId") { type = NavType.StringType })
            ) { backStackEntry ->
                val garmentId = backStackEntry.arguments?.getString("garmentId").orEmpty()
                val detailItem by container.wardrobeRepository
                    .observeGarmentWithPhotos(garmentId)
                    .collectAsStateWithLifecycle(initialValue = null)
                val sets by container.garmentSetRepository
                    .observeAllSets()
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val associatedSet = detailItem?.garment?.setId?.let { sid ->
                    sets.firstOrNull { it.id == sid }
                }

                GarmentDetailsScreen(
                    garmentWithPhotos = detailItem,
                    associatedSet = associatedSet,
                    photoStorageManager = container.photoStorageManager,
                    onNavigateBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(AttireRoutes.garmentEdit(garmentId)) },
                    onDuplicate = { wardrobeViewModel.duplicateGarment(garmentId) },
                    onToggleFavourite = { current -> wardrobeViewModel.toggleFavourite(garmentId, current) },
                    onChangeAvailability = { status ->
                        wardrobeViewModel.updateAvailability(listOf(garmentId), status)
                    },
                    onArchive = {
                        wardrobeViewModel.archiveGarments(listOf(garmentId))
                        navController.popBackStack()
                    },
                    onRestore = { wardrobeViewModel.restoreGarment(garmentId) },
                    onDeletePermanently = {
                        wardrobeViewModel.deleteGarmentsPermanently(listOf(garmentId))
                        navController.popBackStack()
                    },
                    onOpenSets = { navController.navigate(AttireRoutes.GARMENT_SETS) }
                )
            }

            composable(AttireRoutes.GARMENT_SETS) {
                val setsVm: GarmentSetsViewModel = viewModel(
                    factory = GarmentSetsViewModel.Factory(
                        garmentSetRepository = container.garmentSetRepository,
                        wardrobeRepository = container.wardrobeRepository
                    )
                )
                val setsState by setsVm.uiState.collectAsStateWithLifecycle()
                GarmentSetsScreen(
                    uiState = setsState,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSet = setsVm::saveSet,
                    onDissolveSet = setsVm::dissolveSet
                )
            }
        }
    }
}
