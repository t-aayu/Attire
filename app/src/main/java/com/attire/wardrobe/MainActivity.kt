package com.attire.wardrobe

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.attire.wardrobe.automation.WorkScheduler
import com.attire.wardrobe.feature.settings.AutomationAndNotificationsScreen
import com.attire.wardrobe.feature.settings.BackupRestoreScreen
import com.attire.wardrobe.feature.settings.BackupRestoreViewModel
import com.attire.wardrobe.widgets.WidgetUpdater
import java.time.LocalDate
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
import androidx.compose.runtime.remember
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
import com.attire.wardrobe.feature.history.HistoryViewModel
import com.attire.wardrobe.feature.insights.WardrobeInsightsScreen
import com.attire.wardrobe.feature.insights.WardrobeInsightsViewModel
import com.attire.wardrobe.feature.onboarding.WelcomeDialog
import com.attire.wardrobe.feature.onboarding.WhatsNewDialog
import com.attire.wardrobe.feature.planner.PlannerScreen
import com.attire.wardrobe.feature.planner.PlannerViewModel
import com.attire.wardrobe.feature.planner.ScheduleImportScreen
import com.attire.wardrobe.feature.planner.ScheduleImportViewModel
import com.attire.wardrobe.feature.settings.AboutAttireScreen
import com.attire.wardrobe.feature.settings.AppHealthScreen
import com.attire.wardrobe.feature.settings.AttireRulebookScreen
import com.attire.wardrobe.feature.settings.RuleManagementScreen
import com.attire.wardrobe.feature.settings.RuleManagementViewModel
import com.attire.wardrobe.feature.settings.SettingsScreen
import com.attire.wardrobe.feature.settings.SettingsViewModel
import com.attire.wardrobe.feature.settings.WeatherSettingsScreen
import com.attire.wardrobe.feature.settings.WeatherSettingsViewModel
import com.attire.wardrobe.feature.travel.TravelScreen
import com.attire.wardrobe.feature.travel.TravelViewModel
import com.attire.wardrobe.feature.today.FavouriteOutfitsScreen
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
import com.attire.wardrobe.feature.wardrobe.LaundryScreen
import com.attire.wardrobe.feature.wardrobe.LaundryViewModel
import com.attire.wardrobe.feature.wardrobe.WardrobeScreen
import com.attire.wardrobe.feature.wardrobe.WardrobeViewModel
import com.attire.wardrobe.data.repository.WearHistoryRepository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AttireApplication).container
        val launchTarget = intent?.getStringExtra(EXTRA_LAUNCH_TARGET)
        val sharedText = if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            intent.getStringExtra(Intent.EXTRA_TEXT)
        } else {
            null
        }
        setContent {
            val settingsViewModel: SettingsViewModel = viewModel(
                factory = SettingsViewModel.Factory(
                    preferencesRepository = container.appearancePreferencesRepository,
                    feedbackRepository = container.feedbackRepository
                )
            )
            val preferences by settingsViewModel.preferences.collectAsStateWithLifecycle()

            AttireTheme(
                themeMode = preferences.themeMode,
                useDynamicColor = preferences.useDynamicColor
            ) {
                AttireShell(
                    container = container,
                    settingsViewModel = settingsViewModel,
                    initialLaunchTarget = launchTarget,
                    initialSharedText = sharedText
                )
            }
        }
    }

    companion object {
        const val EXTRA_LAUNCH_TARGET = "attire_launch_target"
        const val EXTRA_TARGET_TODAY = "today"
        const val EXTRA_TARGET_PLANNER = "planner"
        const val EXTRA_TARGET_LAUNDRY = "laundry"
        const val EXTRA_TARGET_BACKUP = "backup"

        fun launchIntent(context: Context, target: String): Intent =
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_LAUNCH_TARGET, target)
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttireShell(
    container: AppContainer,
    settingsViewModel: SettingsViewModel,
    initialLaunchTarget: String? = null,
    initialSharedText: String? = null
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
            wearHistoryRepository = container.wearHistoryRepository,
            favouriteOutfitRepository = container.favouriteOutfitRepository,
            feedbackRepository = container.feedbackRepository,
            laundryRepository = container.laundryRepository,
            outfitPlanRepository = container.outfitPlanRepository,
            recommendationEngine = container.recommendationEngine,
            interactionEngine = container.outfitInteractionEngine,
            photoStorageManager = container.photoStorageManager,
            tripRepository = container.tripRepository,
            ruleCustomizationRepository = container.ruleCustomizationRepository,
            maintenanceRepository = container.maintenanceRepository
        )
    )
    val todayUiState by todayViewModel.uiState.collectAsStateWithLifecycle()

    val wardrobeViewModel: WardrobeViewModel = viewModel(
        factory = WardrobeViewModel.Factory(
            wardrobeRepository = container.wardrobeRepository,
            garmentSetRepository = container.garmentSetRepository,
            wearHistoryRepository = container.wearHistoryRepository,
            laundryRepository = container.laundryRepository,
            preferencesRepository = container.appearancePreferencesRepository,
            photoStorageManager = container.photoStorageManager
        )
    )
    val wardrobeUiState by wardrobeViewModel.uiState.collectAsStateWithLifecycle()
    val appContext = LocalContext.current.applicationContext
    val startupScope = androidx.compose.runtime.rememberCoroutineScope()

    LaunchedEffect(Unit) {
        container.backupArchiveManager.recoverInterruptedRestoreIfAny()
        val todayIso = LocalDate.now().toString()
        if (preferences.autoPrepEnabled && preferences.lastAutoPrepDateIso != todayIso) {
            container.dailyPreparationCoordinator.prepareForDate(todayIso)
            WidgetUpdater.refreshAll(appContext)
        }
        when (initialLaunchTarget) {
            "generate" -> todayViewModel.generateOutfit(false)
            "add_garment" -> navController.navigate(AttireRoutes.GARMENT_ADD)
            "history" -> navController.navigate(PrimaryDestination.HISTORY.route)
            MainActivity.EXTRA_TARGET_LAUNDRY -> navController.navigate(AttireRoutes.LAUNDRY)
            MainActivity.EXTRA_TARGET_PLANNER -> navController.navigate(PrimaryDestination.PLANNER.route)
            MainActivity.EXTRA_TARGET_BACKUP -> navController.navigate(AttireRoutes.BACKUP_RESTORE)
        }
        if (!initialSharedText.isNullOrBlank()) {
            navController.navigate(AttireRoutes.SCHEDULE_IMPORT)
        }
    }

    LaunchedEffect(
        preferences.autoPrepEnabled,
        preferences.autoPrepHour,
        preferences.autoPrepMinute,
        preferences.morningReminderEnabled,
        preferences.eveningPlanningReminderEnabled,
        preferences.wearConfirmReminderEnabled,
        preferences.laundryReminderEnabled,
        preferences.autoWeatherEnabled,
        preferences.backgroundWeatherInterval,
        preferences.autoBackupEnabled,
        preferences.autoBackupTreeUri,
        preferences.autoBackupRequireCharging
    ) {
        WorkScheduler.syncSchedules(appContext, preferences)
    }

    LaunchedEffect(
        todayUiState.displayedOutfit?.outfit?.id,
        todayUiState.confirmedWearRecordsForDate.size
    ) {
        WidgetUpdater.refreshAll(appContext)
    }

    if (!preferences.hasCompletedOnboarding && wardrobeUiState.totalActiveCount == 0 && !todayUiState.isLoading) {
        WelcomeDialog(
            onAddFirstGarment = {
                startupScope.launch { container.appearancePreferencesRepository.setHasCompletedOnboarding(true) }
                navController.navigate(AttireRoutes.GARMENT_ADD)
            },
            onSkip = {
                startupScope.launch { container.appearancePreferencesRepository.setHasCompletedOnboarding(true) }
            }
        )
    } else if (preferences.hasCompletedOnboarding && preferences.lastSeenWhatsNewVersion != BuildConfig.VERSION_NAME) {
        WhatsNewDialog(
            versionName = BuildConfig.VERSION_NAME,
            onDismiss = {
                startupScope.launch {
                    container.appearancePreferencesRepository.setLastSeenWhatsNewVersion(BuildConfig.VERSION_NAME)
                }
            }
        )
    }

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
                    onOpenWeatherSettings = { navController.navigate(AttireRoutes.WEATHER_SETTINGS) },
                    onConfirmAsWorn = todayViewModel::confirmOutfitAsWorn,
                    onUndoWearConfirmation = todayViewModel::undoLastWearConfirmation,
                    onApplyPostWearAvailability = todayViewModel::applyPostWearAvailability,
                    onDismissPostWear = todayViewModel::dismissPostWearSheet,
                    onSaveFavouriteOutfit = todayViewModel::saveDisplayedAsFavouriteOutfit,
                    onRecordFeedback = todayViewModel::recordOutfitFeedback,
                    onBlockPairing = todayViewModel::blockGarmentPair,
                    onOpenQuickOutfitCheck = todayViewModel::openQuickOutfitCheck,
                    onDismissQuickOutfitCheck = todayViewModel::dismissQuickOutfitCheck,
                    onApplyQuickOutfitCheck = todayViewModel::applyQuickOutfitCheck,
                    onGenerateActionTapped = todayViewModel::onGenerateActionTapped,
                    onApplyProposedAdjustment = todayViewModel::applyProposedAdjustment,
                    onKeepOriginalFromProposal = todayViewModel::keepOriginalOutfitFromProposal,
                    onRegenerateFromProposal = todayViewModel::regenerateFromProposal,
                    onShowLessPreferredCombinations = todayViewModel::showLessPreferredCombinations,
                    onOpenRulebook = { ruleId -> navController.navigate(AttireRoutes.rulebook(ruleId)) },
                    onOpenHistory = {
                        navController.navigate(PrimaryDestination.HISTORY.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenFavouriteOutfits = { navController.navigate(AttireRoutes.FAVOURITE_OUTFITS) }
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
                    onOpenSets = { navController.navigate(AttireRoutes.GARMENT_SETS) },
                    onOpenLaundry = { navController.navigate(AttireRoutes.LAUNDRY) }
                )
            }

            composable(PrimaryDestination.PLANNER.route) {
                val plannerVm: PlannerViewModel = viewModel(
                    factory = PlannerViewModel.Factory(
                        outfitPlanRepository = container.outfitPlanRepository,
                        wardrobeRepository = container.wardrobeRepository,
                        garmentSetRepository = container.garmentSetRepository,
                        dressTemplateRepository = container.dressTemplateRepository,
                        laundryRepository = container.laundryRepository,
                        wearHistoryRepository = container.wearHistoryRepository,
                        recommendationEngine = container.recommendationEngine,
                        dressScheduleRepository = container.dressScheduleRepository,
                        ruleCustomizationRepository = container.ruleCustomizationRepository
                    )
                )
                val plannerState by plannerVm.uiState.collectAsStateWithLifecycle()
                PlannerScreen(
                    uiState = plannerState,
                    onCreateOrUpdatePlan = plannerVm::createOrUpdatePlan,
                    onConfirmPlanAsWorn = plannerVm::confirmPlanAsWorn,
                    onDeletePlan = plannerVm::deletePlan,
                    onClearStatus = plannerVm::clearStatusMessage,
                    onShiftWeek = plannerVm::shiftWeek,
                    onToggleLockPlan = plannerVm::toggleLockPlan,
                    onGenerateWeek = plannerVm::generateWeeklyPlanPreview,
                    onAcceptWeeklyPreview = plannerVm::acceptWeeklyPreview,
                    onDiscardWeeklyPreview = plannerVm::discardWeeklyPreview,
                    onSaveDressSchedule = plannerVm::saveQuickDressSchedule,
                    onOpenTravel = { navController.navigate(AttireRoutes.TRAVEL) },
                    onOpenScheduleImport = { navController.navigate(AttireRoutes.SCHEDULE_IMPORT) }
                )
            }

            composable(PrimaryDestination.HISTORY.route) {
                val historyVm: HistoryViewModel = viewModel(
                    factory = HistoryViewModel.Factory(
                        wearHistoryRepository = container.wearHistoryRepository,
                        wardrobeRepository = container.wardrobeRepository,
                        dressTemplateRepository = container.dressTemplateRepository,
                        favouriteOutfitRepository = container.favouriteOutfitRepository
                    )
                )
                val historyState by historyVm.uiState.collectAsStateWithLifecycle()
                HistoryScreen(
                    uiState = historyState,
                    photoStorageManager = container.photoStorageManager,
                    onUpdateFilter = historyVm::updateFilter,
                    onClearFilters = historyVm::clearFilters,
                    onSelectMonth = historyVm::selectMonth,
                    onSelectCalendarDate = historyVm::selectCalendarDate,
                    onLogWearRecord = historyVm::logWearRecord,
                    onCopyRecordToDate = historyVm::copyRecordToDate,
                    onDeleteRecord = historyVm::deleteRecord,
                    onSaveAsFavourite = historyVm::saveRecordAsFavourite,
                    onOpenGarmentDetails = { id -> navController.navigate(AttireRoutes.garmentDetails(id)) },
                    onOpenFavouriteOutfits = { navController.navigate(AttireRoutes.FAVOURITE_OUTFITS) },
                    onClearStatus = historyVm::clearStatusMessage
                )
            }

            composable(AttireRoutes.SETTINGS) {
                val preferenceFeedback by settingsViewModel.preferenceFeedback.collectAsStateWithLifecycle()
                val blockedPairings by settingsViewModel.blockedPairings.collectAsStateWithLifecycle()
                SettingsScreen(
                    preferences = preferences,
                    onSelectThemeMode = settingsViewModel::setThemeMode,
                    onToggleDynamicColor = settingsViewModel::setUseDynamicColor,
                    onSelectStyleProfile = settingsViewModel::setDefaultStyleProfile,
                    onSelectColdTolerance = settingsViewModel::setColdTolerance,
                    onOpenWeatherSettings = { navController.navigate(AttireRoutes.WEATHER_SETTINGS) },
                    preferenceFeedback = preferenceFeedback,
                    blockedPairings = blockedPairings,
                    onSelectRotationMode = settingsViewModel::setRotationMode,
                    onTogglePreferenceLearning = settingsViewModel::setPreferenceLearningEnabled,
                    onTogglePostWearPrompt = settingsViewModel::setPostWearPromptEnabled,
                    onDeleteFeedback = settingsViewModel::deleteFeedback,
                    onResetLearnedPreferences = settingsViewModel::resetLearnedPreferences,
                    onOpenAutomationSettings = { navController.navigate(AttireRoutes.AUTOMATION_SETTINGS) },
                    onOpenBackupRestore = { navController.navigate(AttireRoutes.BACKUP_RESTORE) },
                    onOpenInsights = { navController.navigate(AttireRoutes.WARDROBE_INSIGHTS) },
                    onOpenRuleManagement = { navController.navigate(AttireRoutes.RULE_MANAGEMENT) },
                    onOpenRulebook = { ruleId -> navController.navigate(AttireRoutes.rulebook(ruleId)) },
                    onSelectRecommendationStyle = settingsViewModel::setRecommendationStyle,
                    onOpenTravel = { navController.navigate(AttireRoutes.TRAVEL) },
                    onOpenAppHealth = { navController.navigate(AttireRoutes.APP_HEALTH) },
                    onOpenAbout = { navController.navigate(AttireRoutes.ABOUT) },
                    onUpdateReusabilityConfig = settingsViewModel::updateReusabilityConfig,
                    onSetAskDailyOutfitQuestions = settingsViewModel::setAskDailyOutfitQuestions,
                    onSetDefaultLayeringPreference = settingsViewModel::setDefaultLayeringPreference,
                    onUpdateWeatherLayerPreferences = settingsViewModel::updateWeatherLayerPreferences,
                    onConvertLegacyWaistcoats = {
                        startupScope.launch { container.wardrobeRepository.convertWaistcoatsToNehruJackets() }
                    }
                )
            }

            composable(AttireRoutes.APP_HEALTH) {
                AppHealthScreen(
                    preferences = preferences,
                    database = container.database,
                    wardrobeRepository = container.wardrobeRepository,
                    photoStorageManager = container.photoStorageManager
                )
            }

            composable(AttireRoutes.ABOUT) {
                AboutAttireScreen()
            }

            composable(AttireRoutes.TRAVEL) {
                val travelVm: TravelViewModel = viewModel(
                    factory = TravelViewModel.Factory(
                        tripRepository = container.tripRepository,
                        wardrobeRepository = container.wardrobeRepository,
                        garmentSetRepository = container.garmentSetRepository,
                        dressTemplateRepository = container.dressTemplateRepository,
                        laundryRepository = container.laundryRepository,
                        outfitPlanRepository = container.outfitPlanRepository,
                        ruleCustomizationRepository = container.ruleCustomizationRepository,
                        packingAssistantEngine = container.packingAssistantEngine,
                        onTripModeChanged = { WidgetUpdater.refreshAll(appContext) }
                    )
                )
                TravelScreen(viewModel = travelVm)
            }

            composable(AttireRoutes.WARDROBE_INSIGHTS) {
                val insightsVm: WardrobeInsightsViewModel = viewModel(
                    factory = WardrobeInsightsViewModel.Factory(
                        wardrobeRepository = container.wardrobeRepository,
                        garmentSetRepository = container.garmentSetRepository,
                        dressTemplateRepository = container.dressTemplateRepository,
                        wearHistoryRepository = container.wearHistoryRepository,
                        laundryRepository = container.laundryRepository,
                        feedbackRepository = container.feedbackRepository,
                        favouriteOutfitRepository = container.favouriteOutfitRepository,
                        preferencesRepository = container.appearancePreferencesRepository
                    )
                )
                WardrobeInsightsScreen(viewModel = insightsVm)
            }

            composable(AttireRoutes.RULE_MANAGEMENT) {
                val ruleVm: RuleManagementViewModel = viewModel(
                    factory = RuleManagementViewModel.Factory(
                        repository = container.ruleCustomizationRepository
                    )
                )
                RuleManagementScreen(viewModel = ruleVm)
            }

            composable(
                route = AttireRoutes.RULEBOOK,
                arguments = listOf(
                    navArgument("ruleId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                AttireRulebookScreen(
                    initialRuleId = backStackEntry.arguments?.getString("ruleId"),
                    onNavigateBack = { navController.popBackStack() },
                    onOpenRuleManagement = { navController.navigate(AttireRoutes.RULE_MANAGEMENT) }
                )
            }

            composable(AttireRoutes.SCHEDULE_IMPORT) {
                val importVm: ScheduleImportViewModel = viewModel(
                    factory = ScheduleImportViewModel.Factory(
                        dressTemplateRepository = container.dressTemplateRepository,
                        outfitPlanRepository = container.outfitPlanRepository,
                        scheduleImportRepository = container.scheduleImportRepository
                    )
                )
                LaunchedEffect(initialSharedText) {
                    if (!initialSharedText.isNullOrBlank()) {
                        importVm.setInitialSharedText(initialSharedText)
                    }
                }
                ScheduleImportScreen(viewModel = importVm)
            }

            composable(AttireRoutes.AUTOMATION_SETTINGS) {
                AutomationAndNotificationsScreen(
                    preferences = preferences,
                    onBack = { navController.popBackStack() },
                    onSetAutoPrep = settingsViewModel::setAutoPrep,
                    onRunPrepCatchUpNow = {
                        startupScope.launch {
                            container.dailyPreparationCoordinator.prepareForDate()
                            WidgetUpdater.refreshAll(appContext)
                        }
                    },
                    onSetMorningReminder = settingsViewModel::setMorningReminder,
                    onSetEveningReminder = settingsViewModel::setEveningReminder,
                    onSetWearConfirmReminder = settingsViewModel::setWearConfirmReminder,
                    onSetLaundryReminder = settingsViewModel::setLaundryReminder,
                    onSetBackupFailureNotification = settingsViewModel::setBackupFailureNotification,
                    onSetNotificationPrivacy = settingsViewModel::setNotificationPrivacy,
                    onToggleWeekday = settingsViewModel::toggleReminderWeekday,
                    onSetBackgroundWeatherInterval = settingsViewModel::setBackgroundWeatherInterval,
                    onSetWidgetPrivacyMode = settingsViewModel::setWidgetPrivacyMode,
                    onRefreshWidgetsNow = { WidgetUpdater.refreshAll(appContext) }
                )
            }

            composable(AttireRoutes.BACKUP_RESTORE) {
                val backupVm: BackupRestoreViewModel = viewModel(
                    factory = BackupRestoreViewModel.Factory(
                        backupArchiveManager = container.backupArchiveManager,
                        credentialStore = container.backupCredentialStore,
                        preferencesRepository = container.appearancePreferencesRepository,
                        onAfterRestore = {
                            WidgetUpdater.refreshAll(appContext)
                        }
                    )
                )
                val backupState by backupVm.uiState.collectAsStateWithLifecycle()
                BackupRestoreScreen(
                    uiState = backupState,
                    viewModel = backupVm,
                    onBack = { navController.popBackStack() }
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
                val allWearRecords by container.wearHistoryRepository
                    .observeAllRecords()
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val maintenanceEvents by container.maintenanceRepository
                    .observeForGarment(garmentId)
                    .collectAsStateWithLifecycle(initialValue = emptyList())
                val wearStats = androidx.compose.runtime.remember(garmentId, allWearRecords) {
                    WearHistoryRepository.computeGarmentStats(garmentId, allWearRecords)
                }
                val wearCounters = androidx.compose.runtime.remember(garmentId, allWearRecords, maintenanceEvents) {
                    com.attire.wardrobe.domain.compatibility.ReusabilityEvaluator.computeCounters(
                        garmentId = garmentId,
                        wearRecords = allWearRecords,
                        maintenanceEvents = maintenanceEvents
                    )
                }
                val associatedSet = detailItem?.garment?.setId?.let { sid ->
                    sets.firstOrNull { it.id == sid }
                }
                val compatibilitySummary = remember(detailItem, todayUiState.wardrobeById, sets, todayUiState.templates) {
                    detailItem?.garment?.let { garment ->
                        com.attire.wardrobe.domain.wardrobe.WardrobeCoverageEngine.analyzeGarmentCompatibility(
                            garment = garment,
                            allWardrobe = todayUiState.wardrobeById.values.map { it.garment },
                            garmentSets = sets,
                            templates = todayUiState.templates
                        )
                    }
                }

                GarmentDetailsScreen(
                    garmentWithPhotos = detailItem,
                    associatedSet = associatedSet,
                    wearStats = wearStats,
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
                    onOpenSets = { navController.navigate(AttireRoutes.GARMENT_SETS) },
                    wearCounters = wearCounters,
                    reusabilityConfig = preferences.toReusabilityConfig(),
                    onMarkIroned = {
                        startupScope.launch { container.maintenanceRepository.markAsIroned(garmentId) }
                    },
                    onMarkClean = {
                        startupScope.launch { container.maintenanceRepository.markAsClean(garmentId, alsoPresentable = true) }
                    },
                    onMarkReusable = {
                        startupScope.launch { container.maintenanceRepository.markInspectedReusable(garmentId) }
                    },
                    compatibilitySummary = compatibilitySummary,
                    onBuildOutfitWithGarment = { gId ->
                        todayViewModel.buildOutfitWithGarment(gId)
                        navController.navigate(PrimaryDestination.TODAY.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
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

            composable(AttireRoutes.LAUNDRY) {
                val laundryVm: LaundryViewModel = viewModel(
                    factory = LaundryViewModel.Factory(
                        wardrobeRepository = container.wardrobeRepository,
                        laundryRepository = container.laundryRepository
                    )
                )
                val laundryState by laundryVm.uiState.collectAsStateWithLifecycle()
                LaundryScreen(
                    uiState = laundryState,
                    onBack = { navController.popBackStack() },
                    onOpenGarment = { id -> navController.navigate(AttireRoutes.garmentDetails(id)) },
                    onToggleSelection = laundryVm::toggleSelection,
                    onClearSelection = laundryVm::clearSelection,
                    onSendGarments = laundryVm::sendGarments,
                    onReturnGarments = laundryVm::returnGarments,
                    onDeleteEvent = laundryVm::deleteEvent,
                    onClearStatus = laundryVm::clearStatusMessage,
                    onMarkCondition = laundryVm::markCondition,
                    onMarkIroned = { ids ->
                        startupScope.launch {
                            ids.forEach { id -> container.maintenanceRepository.markAsIroned(id) }
                        }
                    }
                )
            }

            composable(AttireRoutes.FAVOURITE_OUTFITS) {
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                FavouriteOutfitsScreen(
                    favourites = todayUiState.favouriteOutfits,
                    wardrobeById = todayUiState.wardrobeById,
                    sets = todayUiState.sets,
                    activeTemplate = todayUiState.activeTemplate,
                    onBack = { navController.popBackStack() },
                    onUseFavourite = { outfit -> todayViewModel.saveManualOutfit(outfit) },
                    onRenameFavourite = { id, newName ->
                        scope.launch { container.favouriteOutfitRepository.rename(id, newName) }
                    },
                    onDuplicateFavourite = { id ->
                        scope.launch { container.favouriteOutfitRepository.duplicate(id) }
                    },
                    onDeleteFavourite = { id ->
                        scope.launch { container.favouriteOutfitRepository.delete(id) }
                    }
                )
            }
        }
    }
}
