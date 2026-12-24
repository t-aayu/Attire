package com.attire.wardrobe.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.DailyThermalPreference
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FavouriteOutfitItem
import com.attire.wardrobe.core.model.FeedbackReason
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.HourlyWeather
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitAdjustmentProposal
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WearRecordSource
import com.attire.wardrobe.core.model.WeatherCacheFreshness
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherForecast
import com.attire.wardrobe.core.model.WeatherLayerPreferences
import com.attire.wardrobe.core.model.WeatherLocation
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.PersistedOutfitSelection
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.FeedbackRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.MaintenanceRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.RuleCustomizationRepository
import com.attire.wardrobe.data.repository.SelectedOutfitRepository
import com.attire.wardrobe.data.repository.TripRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.data.repository.WeatherFetchResult
import com.attire.wardrobe.data.repository.WeatherRepository
import com.attire.wardrobe.domain.compatibility.HardConstraintEvaluator
import com.attire.wardrobe.domain.compatibility.HistoryAndPreferenceEvaluator
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RankedOutfit
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RecommendationResult
import com.attire.wardrobe.domain.compatibility.RejectionDiagnostic
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import com.attire.wardrobe.domain.compatibility.StyleAndWeatherEvaluator
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.outfit.OutfitAdjustmentEngine
import com.attire.wardrobe.domain.outfit.OutfitInteractionEngine
import com.attire.wardrobe.domain.outfit.SwapOption
import com.attire.wardrobe.domain.weather.HourlyWeatherAggregator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

data class TodayUiState(
    val isLoading: Boolean = true,
    val isGenerating: Boolean = false,
    val selectedDateIso: String = LocalDate.now().toString(),
    val isTomorrow: Boolean = false,
    val segment: TimeSegment = TimeSegment.ALL_DAY,
    val templates: List<DressCodeTemplate> = emptyList(),
    val activeTemplate: DressCodeTemplate = BuiltInTemplates.formalWinter(),
    val styleProfile: StyleProfile = StyleProfile.DEFAULT,
    val exposure: ExposureLevel = ExposureLevel.MIXED,
    val coldTolerance: ColdTolerance = ColdTolerance.NORMAL,
    val weather: WeatherContext? = null,
    val savedLocations: List<WeatherLocation> = emptyList(),
    val activeLocation: WeatherLocation? = null,
    val cachedForecast: WeatherForecast? = null,
    val coveredHours: List<HourlyWeather> = emptyList(),
    val weatherFreshness: WeatherCacheFreshness = WeatherCacheFreshness.EXPIRED_OR_UNAVAILABLE,
    val hasApiKey: Boolean = false,
    val autoWeatherEnabled: Boolean = true,
    val isRefreshingWeather: Boolean = false,
    val weatherErrorMessage: String? = null,
    val isManualOverride: Boolean = false,
    val isWeatherIgnored: Boolean = false,
    val periodAlreadyEnded: Boolean = false,
    val weatherChangedSinceSelection: Boolean = false,
    val lockedGarmentIds: Set<String> = emptySet(),
    val excludedGarmentIds: Set<String> = emptySet(),
    val wardrobeById: Map<String, GarmentWithPhotos> = emptyMap(),
    val sets: List<GarmentSet> = emptyList(),
    val activeGarmentCount: Int = 0,
    val displayedOutfit: RankedOutfit? = null,
    val alternatives: List<RankedOutfit> = emptyList(),
    val isSavedSelection: Boolean = false,
    val savedInvalidationReasons: List<String> = emptyList(),
    val diagnostics: List<RejectionDiagnostic> = emptyList(),
    val lowStyleConfidence: Boolean = false,
    val timedOut: Boolean = false,
    val swapSheetRole: OutfitSlotRole? = null,
    val swapOptions: List<SwapOption> = emptyList(),
    val wearHistory: List<WearRecord> = emptyList(),
    val feedbackList: List<OutfitFeedback> = emptyList(),
    val favouriteOutfits: List<FavouriteOutfit> = emptyList(),
    val rotationConfig: RotationConfig = RotationConfig(),
    val preferenceLearningEnabled: Boolean = true,
    val postWearPromptEnabled: Boolean = true,
    val confirmedWearRecordsForDate: List<WearRecord> = emptyList(),
    val upcomingPlansForDate: List<OutfitPlan> = emptyList(),
    val lastConfirmedWearRecordId: String? = null,
    val showPostWearForRecord: WearRecord? = null,
    val statusMessage: String? = null,
    // Simplified Template-Based Redesign & Quick Outfit Check
    val dailyThermalPreference: DailyThermalPreference = DailyThermalPreference.NORMAL,
    val layeringPreference: LayeringPreference = LayeringPreference.REMOVABLE,
    val manualSeasonOverride: SeasonalClassification? = null,
    val resolvedSeason: SeasonalClassification? = null,
    val recommendedLayers: Set<OutfitSlotRole> = emptySet(),
    val requiredLayers: Set<OutfitSlotRole> = emptySet(),
    val appearanceReminders: List<String> = emptyList(),
    val askDailyOutfitQuestions: Boolean = false,
    val showQuickOutfitCheckSheet: Boolean = false,
    val pendingAdjustmentProposal: OutfitAdjustmentProposal? = null,
    val weatherLayerPreferences: WeatherLayerPreferences = WeatherLayerPreferences(),
    val confirmUncertainAcademyAttributes: Boolean = false,
    val automaticTemplateExploration: Boolean = false,
    val hasOnlyLowConfidenceOutfits: Boolean = false,
    val allowLowConfidenceFallback: Boolean = false
)

class TodayViewModel(
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    private val dressTemplateRepository: DressTemplateRepository,
    private val selectedOutfitRepository: SelectedOutfitRepository,
    private val preferencesRepository: AppearancePreferencesRepository,
    private val weatherRepository: WeatherRepository,
    private val wearHistoryRepository: WearHistoryRepository,
    private val favouriteOutfitRepository: FavouriteOutfitRepository,
    private val feedbackRepository: FeedbackRepository,
    private val laundryRepository: LaundryRepository,
    private val outfitPlanRepository: OutfitPlanRepository,
    private val recommendationEngine: OutfitRecommendationEngine,
    private val interactionEngine: OutfitInteractionEngine,
    val photoStorageManager: PhotoStorageManager,
    private val tripRepository: TripRepository? = null,
    private val ruleCustomizationRepository: RuleCustomizationRepository? = null,
    private val maintenanceRepository: MaintenanceRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TodayUiState())
    val uiState: StateFlow<TodayUiState> = _uiState.asStateFlow()

    private var generationJob: Job? = null
    private var weatherJob: Job? = null
    private val sessionExcludedFingerprints = mutableSetOf<String>()
    private val sessionAvoidRepeatGarmentIds = mutableSetOf<String>()

    private data class OverrideKey(val dateIso: String, val segment: TimeSegment, val locationId: String?)
    private val manualOverrides = mutableMapOf<OverrideKey, WeatherContext>()
    private val ignoredScopes = mutableSetOf<OverrideKey>()

    init {
        viewModelScope.launch {
            dressTemplateRepository.ensureBuiltInTemplatesSeeded()
            combine(
                wardrobeRepository.observeActiveGarmentsWithPhotos(),
                garmentSetRepository.observeAllSets(),
                dressTemplateRepository.observeActiveTemplates(),
                preferencesRepository.preferencesFlow,
                weatherRepository.observeSavedLocations()
            ) { garments, sets, templates, prefs, locations ->
                Quintuple(garments, sets, templates, prefs, locations)
            }.collect { (garments, sets, templates, prefs, locations) ->
                val activeTemplate = templates.firstOrNull { it.id == _uiState.value.activeTemplate.id }
                    ?: templates.firstOrNull { it.id == prefs.lastTemplateId }
                    ?: templates.firstOrNull { it.isDefault }
                    ?: templates.firstOrNull()
                    ?: BuiltInTemplates.formalWinter()

                val prev = _uiState.value
                val activeLocation = locations.firstOrNull { it.id == prev.activeLocation?.id }
                    ?: locations.firstOrNull { it.isDefault }
                    ?: locations.firstOrNull()

                val garmentMap = garments.associateBy { it.garment.id }
                _uiState.value = prev.copy(
                    isLoading = false,
                    templates = templates,
                    activeTemplate = activeTemplate,
                    styleProfile = prefs.defaultStyleProfile,
                    coldTolerance = prefs.coldTolerance,
                    exposure = if (prev.isLoading) prefs.lastExposure else prev.exposure,
                    segment = if (prev.isLoading) prefs.lastSegment else prev.segment,
                    savedLocations = locations,
                    activeLocation = activeLocation,
                    hasApiKey = weatherRepository.hasApiKey(),
                    autoWeatherEnabled = prefs.autoWeatherEnabled,
                    rotationConfig = RotationConfig(
                        mode = prefs.rotationMode,
                        customCategoryIntervalsDays = prefs.customRotationIntervals()
                    ),
                    preferenceLearningEnabled = prefs.preferenceLearningEnabled,
                    postWearPromptEnabled = prefs.postWearPromptEnabled,
                    wardrobeById = garmentMap,
                    sets = sets,
                    activeGarmentCount = garments.size,
                    askDailyOutfitQuestions = prefs.askDailyOutfitQuestions,
                    layeringPreference = if (prev.isLoading) prefs.defaultLayeringPreference else prev.layeringPreference,
                    weatherLayerPreferences = prefs.toWeatherLayerPreferences()
                )

                syncWeatherForCurrentScope(forceRefresh = false)
                restoreOrRevalidateSavedSelection()
            }
        }
        viewModelScope.launch {
            combine(
                wearHistoryRepository.observeRecentRecords(180),
                feedbackRepository.observeAll(),
                favouriteOutfitRepository.observeAll(),
                outfitPlanRepository.observeUpcoming()
            ) { wear, fb, favs, plans ->
                Quadruple(wear, fb, favs, plans)
            }.collect { (wear, fb, favs, plans) ->
                val state = _uiState.value
                _uiState.value = state.copy(
                    wearHistory = wear,
                    feedbackList = fb,
                    favouriteOutfits = favs,
                    confirmedWearRecordsForDate = wear.filter { it.localDateIso == state.selectedDateIso },
                    upcomingPlansForDate = plans.filter { it.localDateIso == state.selectedDateIso && it.confirmedWearRecordId == null }
                )
            }
        }
    }

    private fun syncWeatherForCurrentScope(forceRefresh: Boolean) {
        val state = _uiState.value
        val location = state.activeLocation
        val key = OverrideKey(state.selectedDateIso, state.segment, location?.id)

        if (key in ignoredScopes) {
            _uiState.value = _uiState.value.copy(
                weather = null,
                isManualOverride = false,
                isWeatherIgnored = true,
                coveredHours = emptyList()
            )
            return
        }

        val manual = manualOverrides[key]
        if (manual != null && !forceRefresh) {
            _uiState.value = _uiState.value.copy(
                weather = manual,
                isManualOverride = true,
                isWeatherIgnored = false
            )
            return
        }

        if (location == null) {
            _uiState.value = _uiState.value.copy(
                cachedForecast = null,
                coveredHours = emptyList(),
                weather = manual,
                weatherFreshness = WeatherCacheFreshness.EXPIRED_OR_UNAVAILABLE
            )
            return
        }

        weatherJob?.cancel()
        weatherJob = viewModelScope.launch {
            val cachedFirst = weatherRepository.getCachedForecast(location.id)
            if (cachedFirst != null && manual == null) {
                applyForecastToState(cachedFirst, WeatherCacheFreshness.STALE_APPLICABLE)
            }

            if (!forceRefresh && !state.autoWeatherEnabled) {
                if (cachedFirst != null) {
                    applyForecastToState(cachedFirst, WeatherCacheFreshness.STALE_APPLICABLE)
                }
                return@launch
            }

            _uiState.value = _uiState.value.copy(isRefreshingWeather = true, weatherErrorMessage = null)
            when (val res = weatherRepository.refreshForecastIfNeeded(location, state.selectedDateIso, forceRefresh)) {
                is WeatherFetchResult.Success -> {
                    _uiState.value = _uiState.value.copy(isRefreshingWeather = false, weatherErrorMessage = null)
                    applyForecastToState(res.forecast, WeatherCacheFreshness.FRESH)
                }
                is WeatherFetchResult.Failure -> {
                    _uiState.value = _uiState.value.copy(
                        isRefreshingWeather = false,
                        weatherErrorMessage = res.message
                    )
                    if (res.retainedCache != null) {
                        applyForecastToState(res.retainedCache, WeatherCacheFreshness.STALE_APPLICABLE)
                    } else if (manual == null) {
                        _uiState.value = _uiState.value.copy(
                            cachedForecast = null,
                            coveredHours = emptyList(),
                            weather = null,
                            weatherFreshness = WeatherCacheFreshness.EXPIRED_OR_UNAVAILABLE
                        )
                    }
                }
            }
        }
    }

    private fun applyForecastToState(forecast: WeatherForecast, freshness: WeatherCacheFreshness) {
        val state = _uiState.value
        val key = OverrideKey(state.selectedDateIso, state.segment, state.activeLocation?.id)
        if (key in ignoredScopes || key in manualOverrides) {
            _uiState.value = _uiState.value.copy(cachedForecast = forecast, weatherFreshness = freshness)
            return
        }

        val aggregated = HourlyWeatherAggregator.aggregate(
            forecast = forecast,
            targetDateIso = state.selectedDateIso,
            segment = state.segment,
            isStale = freshness == WeatherCacheFreshness.STALE_APPLICABLE
        )

        val newWeather = aggregated?.weatherContext
        val oldSavedTemp = if (state.isSavedSelection) state.displayedOutfit?.let { state.weather?.effectiveTempC } else null
        val changedSignificantly = oldSavedTemp != null && newWeather?.effectiveTempC != null &&
            abs(oldSavedTemp - newWeather.effectiveTempC) >= 4.0

        _uiState.value = _uiState.value.copy(
            cachedForecast = forecast,
            coveredHours = aggregated?.coveredHours.orEmpty(),
            weather = newWeather,
            weatherFreshness = if (newWeather != null) freshness else WeatherCacheFreshness.EXPIRED_OR_UNAVAILABLE,
            isManualOverride = false,
            isWeatherIgnored = false,
            periodAlreadyEnded = aggregated?.periodAlreadyEnded ?: false,
            weatherChangedSinceSelection = changedSignificantly
        )
    }

    private suspend fun restoreOrRevalidateSavedSelection() {
        val state = _uiState.value
        val saved = selectedOutfitRepository.getForDateAndSegment(state.selectedDateIso, state.segment) ?: return

        val garments = state.wardrobeById.values.map { it.garment }
        val template = state.templates.firstOrNull { it.id == saved.outfit.templateId } ?: state.activeTemplate
        val assignments = saved.outfit.items.mapNotNull { item ->
            state.wardrobeById[item.garmentId]?.garment?.let { item.role to it }
        }.toMap()

        val missingIds = saved.outfit.items.map { it.garmentId }.filter { it !in state.wardrobeById }
        val prep = HardConstraintEvaluator.prepareEligiblePools(
            wardrobe = garments,
            sets = state.sets,
            template = template,
            context = saved.context,
            feedback = emptyList()
        )
        val violations = if (missingIds.isNotEmpty()) {
            listOf(RejectionDiagnostic("R01", "One or more selected garments were archived or deleted."))
        } else {
            HardConstraintEvaluator.validateAssignment(
                assignments = assignments,
                template = template,
                context = saved.context,
                setById = prep.setById,
                blockedPairs = prep.blockedPairs
            )
        }

        val eval = StyleAndWeatherEvaluator.evaluate(assignments, saved.context, ScoringWeights())
        val ranked = RankedOutfit(
            outfit = saved.outfit,
            totalScore = eval.totalScore,
            componentScores = eval.componentScores,
            explanations = eval.explanations,
            warnings = eval.warnings,
            triggeredRuleIds = eval.triggeredRuleIds
        )

        _uiState.value = _uiState.value.copy(
            activeTemplate = template,
            weather = saved.context.weather ?: _uiState.value.weather,
            lockedGarmentIds = saved.context.lockedGarmentIds,
            excludedGarmentIds = saved.context.excludedGarmentIds,
            displayedOutfit = ranked,
            isSavedSelection = true,
            savedInvalidationReasons = if (saved.outfit.isCompliantWithTemplate) {
                violations.map { it.reason }
            } else {
                emptyList()
            }
        )
    }

    fun selectDate(tomorrow: Boolean) {
        val dateIso = if (tomorrow) LocalDate.now().plusDays(1).toString() else LocalDate.now().toString()
        sessionExcludedFingerprints.clear()
        sessionAvoidRepeatGarmentIds.clear()
        _uiState.value = _uiState.value.copy(
            selectedDateIso = dateIso,
            isTomorrow = tomorrow,
            displayedOutfit = null,
            alternatives = emptyList(),
            isSavedSelection = false,
            savedInvalidationReasons = emptyList(),
            diagnostics = emptyList(),
            weatherChangedSinceSelection = false,
            dailyThermalPreference = DailyThermalPreference.NORMAL,
            manualSeasonOverride = null,
            pendingAdjustmentProposal = null
        )
        syncWeatherForCurrentScope(forceRefresh = false)
        viewModelScope.launch { restoreOrRevalidateSavedSelection() }
    }

    fun selectSegment(segment: TimeSegment) {
        sessionExcludedFingerprints.clear()
        _uiState.value = _uiState.value.copy(
            segment = segment,
            displayedOutfit = null,
            alternatives = emptyList(),
            isSavedSelection = false,
            weatherChangedSinceSelection = false
        )
        persistLastContext()
        syncWeatherForCurrentScope(forceRefresh = false)
        viewModelScope.launch { restoreOrRevalidateSavedSelection() }
    }

    fun selectLocation(location: WeatherLocation) {
        _uiState.value = _uiState.value.copy(activeLocation = location)
        syncWeatherForCurrentScope(forceRefresh = false)
    }

    fun refreshWeatherNow() {
        syncWeatherForCurrentScope(forceRefresh = true)
    }

    fun selectTemplate(template: DressCodeTemplate) {
        sessionExcludedFingerprints.clear()
        _uiState.value = _uiState.value.copy(
            activeTemplate = template,
            isSavedSelection = false,
            savedInvalidationReasons = emptyList()
        )
        persistLastContext()
        generateOutfit()
    }

    fun selectStyleProfile(profile: StyleProfile) {
        viewModelScope.launch {
            preferencesRepository.setDefaultStyleProfile(profile)
        }
        _uiState.value = _uiState.value.copy(styleProfile = profile)
        generateOutfit()
    }

    fun setManualWeather(
        tempC: Double?,
        isRainy: Boolean,
        isWindy: Boolean,
        exposure: ExposureLevel
    ) {
        val state = _uiState.value
        val key = OverrideKey(state.selectedDateIso, state.segment, state.activeLocation?.id)
        ignoredScopes.remove(key)
        val weather = if (tempC != null) {
            WeatherContext(
                effectiveTempC = tempC,
                ambientTempC = tempC,
                isRainy = isRainy,
                isWindy = isWindy,
                source = WeatherSource.MANUAL,
                placeName = state.activeLocation?.name,
                associatedDateIso = state.selectedDateIso
            )
        } else {
            null
        }
        if (weather != null) {
            manualOverrides[key] = weather
        } else {
            manualOverrides.remove(key)
        }
        _uiState.value = state.copy(
            weather = weather,
            exposure = exposure,
            isManualOverride = weather != null,
            isWeatherIgnored = false
        )
        persistLastContext()
        if (weather == null) {
            syncWeatherForCurrentScope(forceRefresh = false)
        }
        generateOutfit()
    }

    fun useAutomaticWeather() {
        val state = _uiState.value
        val key = OverrideKey(state.selectedDateIso, state.segment, state.activeLocation?.id)
        manualOverrides.remove(key)
        ignoredScopes.remove(key)
        _uiState.value = state.copy(isManualOverride = false, isWeatherIgnored = false)
        syncWeatherForCurrentScope(forceRefresh = false)
    }

    fun ignoreWeather() {
        val state = _uiState.value
        val key = OverrideKey(state.selectedDateIso, state.segment, state.activeLocation?.id)
        manualOverrides.remove(key)
        ignoredScopes += key
        _uiState.value = state.copy(
            weather = null,
            isManualOverride = false,
            isWeatherIgnored = true
        )
        generateOutfit()
    }

    fun showLessPreferredCombinations() {
        generateOutfit(isRegenerate = false, allowLowConfidenceFallback = true)
    }

    fun generateOutfit(
        isRegenerate: Boolean = false,
        allowLowConfidenceFallback: Boolean = false
    ) {
        val state = _uiState.value
        if (state.activeGarmentCount == 0) return

        if (isRegenerate) {
            state.displayedOutfit?.outfit?.let { prev ->
                sessionExcludedFingerprints += prev.fingerprint()
                val coreRotateRoles = setOf(
                    OutfitSlotRole.SHIRT,
                    OutfitSlotRole.TROUSERS,
                    OutfitSlotRole.SUIT_TROUSERS,
                    OutfitSlotRole.BLAZER,
                    OutfitSlotRole.SUIT_JACKET,
                    OutfitSlotRole.NEHRU_JACKET,
                    OutfitSlotRole.TIE
                )
                prev.items
                    .filter { it.role in coreRotateRoles && it.garmentId !in state.lockedGarmentIds }
                    .forEach { sessionAvoidRepeatGarmentIds += it.garmentId }
            }
        } else if (!allowLowConfidenceFallback) {
            sessionAvoidRepeatGarmentIds.clear()
        }

        generationJob?.cancel()
        generationJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isGenerating = true,
                allowLowConfidenceFallback = allowLowConfidenceFallback,
                hasOnlyLowConfidenceOutfits = false,
                savedInvalidationReasons = emptyList(),
                weatherChangedSinceSelection = false,
                statusMessage = null
            )

            val snapshotState = _uiState.value
            val context = buildContext(snapshotState)
            val activeTripPackedIds = tripRepository?.getActiveTripPackedGarmentIds()
            val scopedWardrobe = if (activeTripPackedIds != null) {
                snapshotState.wardrobeById.values.map { it.garment }.filter { it.id in activeTripPackedIds }
            } else {
                snapshotState.wardrobeById.values.map { it.garment }
            }
            val ruleCustomization = ruleCustomizationRepository?.getCustomizationState() ?: RuleCustomizationState()
            val prefs = preferencesRepository.preferencesFlow.first()
            val maintenanceEvents = maintenanceRepository?.getAll().orEmpty()
            val request = RecommendationRequest(
                wardrobe = scopedWardrobe,
                garmentSets = snapshotState.sets,
                template = snapshotState.activeTemplate,
                context = context.copy(
                    workingEnvironment = prefs.defaultWorkingEnvironment,
                    overcoatRemovedIndoors = prefs.overcoatRemovedIndoors
                ),
                wearHistory = snapshotState.wearHistory,
                maintenanceEvents = maintenanceEvents,
                feedback = snapshotState.feedbackList,
                favouriteOutfits = snapshotState.favouriteOutfits,
                rotationConfig = snapshotState.rotationConfig,
                reusabilityConfig = prefs.toReusabilityConfig(),
                preferenceLearningEnabled = snapshotState.preferenceLearningEnabled,
                ruleCustomization = ruleCustomization,
                weatherLayerPreferences = snapshotState.weatherLayerPreferences,
                approvedTemplates = snapshotState.templates.filter { it.isEnabled && !it.isArchived },
                automaticTemplateExploration = snapshotState.automaticTemplateExploration,
                recommendationStyle = prefs.recommendationStyle,
                allowLowConfidenceFallback = snapshotState.allowLowConfidenceFallback,
                diversitySeed = "${snapshotState.selectedDateIso}_${snapshotState.segment.name}_${if (isRegenerate) sessionExcludedFingerprints.size else 0}".hashCode()
            )

            val result: RecommendationResult = withContext(Dispatchers.Default) {
                recommendationEngine.recommend(request)
            }

            val noNewAlternative = isRegenerate &&
                result.primaryOutfit != null &&
                result.primaryOutfit.outfit.fingerprint() in sessionExcludedFingerprints

            val matchedTemplate = result.selectedTemplateId?.let { id ->
                _uiState.value.templates.firstOrNull { it.id == id }
            } ?: _uiState.value.activeTemplate

            _uiState.value = _uiState.value.copy(
                isGenerating = false,
                activeTemplate = matchedTemplate,
                displayedOutfit = result.primaryOutfit,
                alternatives = result.alternatives,
                isSavedSelection = false,
                diagnostics = result.diagnostics,
                lowStyleConfidence = result.lowStyleConfidence,
                hasOnlyLowConfidenceOutfits = result.hasOnlyLowConfidenceOutfits,
                timedOut = result.timedOut,
                resolvedSeason = result.resolvedSeason,
                recommendedLayers = result.recommendedLayers,
                requiredLayers = result.requiredLayers,
                appearanceReminders = result.appearanceReminders,
                statusMessage = when {
                    result.exhaustedAllAlternatives && isRegenerate ->
                        "All valid alternatives have been shown. Cycling from best matches."
                    result.timedOut && noNewAlternative ->
                        "No new alternative was found within the current search budget."
                    noNewAlternative ->
                        "No other distinct valid outfit exists under current constraints."
                    else -> null
                }
            )
        }
    }

    fun selectAlternative(alternative: RankedOutfit) {
        val current = _uiState.value.displayedOutfit
        val updatedAlts = _uiState.value.alternatives
            .filterNot { it.outfit.fingerprint() == alternative.outfit.fingerprint() }
            .let { list -> if (current != null) listOf(current) + list else list }
        _uiState.value = _uiState.value.copy(
            displayedOutfit = alternative,
            alternatives = updatedAlts,
            isSavedSelection = false
        )
    }

    fun toggleLock(garmentId: String) {
        val current = _uiState.value.lockedGarmentIds
        val next = if (garmentId in current) current - garmentId else current + garmentId
        _uiState.value = _uiState.value.copy(lockedGarmentIds = next)
    }

    fun clearLocksAndExclusions() {
        _uiState.value = _uiState.value.copy(
            lockedGarmentIds = emptySet(),
            excludedGarmentIds = emptySet()
        )
        generateOutfit()
    }

    fun openSwapSheet(role: OutfitSlotRole) {
        val state = _uiState.value
        val outfit = state.displayedOutfit?.outfit ?: return
        val assignments = outfit.items.mapNotNull { item ->
            state.wardrobeById[item.garmentId]?.garment?.let { item.role to it }
        }.toMap()

        viewModelScope.launch {
            val options = withContext(Dispatchers.Default) {
                interactionEngine.findSwapOptions(
                    currentAssignments = assignments,
                    slotToReplace = role,
                    wardrobe = state.wardrobeById.values.map { it.garment },
                    sets = state.sets,
                    template = state.activeTemplate,
                    context = buildContext(state)
                )
            }
            _uiState.value = _uiState.value.copy(
                swapSheetRole = role,
                swapOptions = options
            )
        }
    }

    fun closeSwapSheet() {
        _uiState.value = _uiState.value.copy(swapSheetRole = null, swapOptions = emptyList())
    }

    fun applySwap(role: OutfitSlotRole, replacement: Garment) {
        val state = _uiState.value
        val outfit = state.displayedOutfit?.outfit ?: return
        val assignments = outfit.items.mapNotNull { item ->
            state.wardrobeById[item.garmentId]?.garment?.let { item.role to it }
        }.toMap().toMutableMap()

        assignments[role] = replacement
        val context = buildContext(state)
        val historySnapshot = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = state.wardrobeById.values.map { it.garment },
            wearHistory = state.wearHistory,
            feedback = state.feedbackList,
            favouriteOutfits = state.favouriteOutfits,
            context = context,
            rotationConfig = state.rotationConfig,
            preferenceLearningEnabled = state.preferenceLearningEnabled
        )
        val eval = StyleAndWeatherEvaluator.evaluate(
            assignments = assignments,
            context = context,
            weights = ScoringWeights(),
            historySnapshot = historySnapshot
        )
        val updatedOutfit = interactionEngine.buildOutfitFromAssignments(
            assignments = assignments,
            template = state.activeTemplate,
            source = OutfitSource.ENGINE_RECOMMENDED,
            isCompliant = true,
            scoreSnapshot = eval.totalScore
        )
        _uiState.value = state.copy(
            displayedOutfit = RankedOutfit(
                outfit = updatedOutfit,
                totalScore = eval.totalScore,
                componentScores = eval.componentScores,
                explanations = eval.explanations,
                warnings = eval.warnings,
                triggeredRuleIds = eval.triggeredRuleIds
            ),
            isSavedSelection = false,
            swapSheetRole = null,
            swapOptions = emptyList()
        )
    }

    fun useThisOutfit() {
        val state = _uiState.value
        val outfit = state.displayedOutfit?.outfit ?: return
        val categories = state.wardrobeById.mapValues { it.value.garment.category }
        viewModelScope.launch {
            selectedOutfitRepository.saveSelection(
                selection = PersistedOutfitSelection(
                    outfit = outfit,
                    context = buildContext(state),
                    updatedAtEpochMs = System.currentTimeMillis()
                ),
                garmentCategories = categories
            )
            _uiState.value = _uiState.value.copy(
                isSavedSelection = true,
                savedInvalidationReasons = emptyList(),
                weatherChangedSinceSelection = false,
                statusMessage = "Saved as outfit for ${if (state.isTomorrow) "tomorrow" else "today"}."
            )
        }
    }

    fun saveManualOutfit(outfit: Outfit) {
        val state = _uiState.value
        val categories = state.wardrobeById.mapValues { it.value.garment.category }
        viewModelScope.launch {
            selectedOutfitRepository.saveSelection(
                selection = PersistedOutfitSelection(
                    outfit = outfit,
                    context = buildContext(state),
                    updatedAtEpochMs = System.currentTimeMillis()
                ),
                garmentCategories = categories
            )
            restoreOrRevalidateSavedSelection()
        }
    }

    fun confirmOutfitAsWorn(
        outfit: Outfit,
        dateIso: String = _uiState.value.selectedDateIso,
        segment: TimeSegment = _uiState.value.segment,
        occasion: String? = null,
        notes: String? = null
    ) {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val items = outfit.items.map { item ->
            val garment = state.wardrobeById[item.garmentId]?.garment
            WearItemSnapshot(
                garmentId = item.garmentId,
                role = item.role,
                category = garment?.category ?: item.role.let { com.attire.wardrobe.core.model.GarmentCategory.OTHER },
                displayNameSnapshot = garment?.displayName ?: item.displayNameSnapshot,
                primaryColor = garment?.primaryColor?.color ?: item.primaryColorSnapshot,
                secondaryColor = garment?.secondaryColor?.color,
                setIdSnapshot = garment?.setId
            )
        }
        val record = WearRecord(
            localDateIso = dateIso,
            zoneId = state.activeLocation?.zoneId ?: ZoneId.systemDefault().id,
            segment = segment,
            wornAtEpochMs = now,
            outfitId = outfit.id,
            templateId = state.activeTemplate.id,
            templateNameSnapshot = state.activeTemplate.name,
            styleProfile = state.styleProfile,
            occasion = occasion?.trim()?.takeIf { it.isNotEmpty() },
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            weatherTempC = state.weather?.effectiveTempC,
            weatherConditionText = state.weather?.conditionText,
            weatherPlaceName = state.weather?.placeName,
            source = if (outfit.source == OutfitSource.MANUAL) {
                WearRecordSource.MANUAL_OUTFIT
            } else {
                WearRecordSource.CONFIRMED_RECOMMENDATION
            },
            items = items,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            val saved = wearHistoryRepository.saveWearRecord(record, deduplicateIdentical = true)
            _uiState.value = _uiState.value.copy(
                lastConfirmedWearRecordId = saved.id,
                showPostWearForRecord = if (state.postWearPromptEnabled) saved else null,
                statusMessage = "Marked as worn for $dateIso (${segment.displayName})."
            )
        }
    }

    fun undoLastWearConfirmation() {
        val id = _uiState.value.lastConfirmedWearRecordId ?: return
        viewModelScope.launch {
            wearHistoryRepository.deleteWearRecord(id)
            _uiState.value = _uiState.value.copy(
                lastConfirmedWearRecordId = null,
                showPostWearForRecord = null,
                statusMessage = "Wear confirmation undone."
            )
        }
    }

    fun dismissPostWearSheet() {
        _uiState.value = _uiState.value.copy(showPostWearForRecord = null)
    }

    fun applyPostWearAvailability(
        garmentIds: List<String>,
        newAvailability: GarmentAvailability
    ) {
        if (garmentIds.isEmpty()) {
            dismissPostWearSheet()
            return
        }
        viewModelScope.launch {
            laundryRepository.updateGarmentAvailability(garmentIds, newAvailability)
            _uiState.value = _uiState.value.copy(
                showPostWearForRecord = null,
                statusMessage = "Updated ${garmentIds.size} garment(s) to ${newAvailability.displayName}."
            )
        }
    }

    fun saveDisplayedAsFavouriteOutfit(name: String, notes: String? = null) {
        val state = _uiState.value
        val outfit = state.displayedOutfit?.outfit ?: return
        val now = System.currentTimeMillis()
        val fav = FavouriteOutfit(
            name = name.trim().ifEmpty { "${state.activeTemplate.name} Favourite" },
            templateId = state.activeTemplate.id,
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            items = outfit.items.map { item ->
                val garment = state.wardrobeById[item.garmentId]?.garment
                FavouriteOutfitItem(
                    garmentId = item.garmentId,
                    role = item.role,
                    category = garment?.category ?: com.attire.wardrobe.core.model.GarmentCategory.OTHER,
                    displayNameSnapshot = garment?.displayName ?: item.displayNameSnapshot,
                    primaryColor = garment?.primaryColor?.color ?: item.primaryColorSnapshot
                )
            },
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            favouriteOutfitRepository.save(fav)
            _uiState.value = _uiState.value.copy(statusMessage = "Saved '${fav.name}' to Favourite Outfits.")
        }
    }

    fun recordOutfitFeedback(
        type: FeedbackType,
        reason: FeedbackReason? = null,
        notes: String? = null
    ) {
        val state = _uiState.value
        val outfit = state.displayedOutfit?.outfit ?: return
        val coreFp = HistoryAndPreferenceEvaluator.coreFingerprintFromItems(
            outfit.items.map { it.role to it.garmentId }
        )
        viewModelScope.launch {
            feedbackRepository.recordFeedback(
                OutfitFeedback(
                    targetKey = coreFp,
                    type = type,
                    reason = reason,
                    contextTemplateId = state.activeTemplate.id,
                    styleProfile = state.styleProfile,
                    garmentIds = outfit.items.map { it.garmentId }.distinct(),
                    notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                    createdAtEpochMs = System.currentTimeMillis()
                )
            )
            _uiState.value = _uiState.value.copy(
                statusMessage = if (type == FeedbackType.LIKE) "Saved positive feedback." else "Feedback recorded."
            )
        }
    }

    fun blockGarmentPair(garmentAId: String, garmentBId: String) {
        viewModelScope.launch {
            feedbackRepository.blockPairing(garmentAId, garmentBId)
            _uiState.value = _uiState.value.copy(statusMessage = "Blocked pairing. Regenerate to update outfit.")
        }
    }

    fun clearStatusMessage() {
        _uiState.value = _uiState.value.copy(statusMessage = null)
    }

    private fun buildContext(state: TodayUiState): OutfitContext = OutfitContext(
        localDateIso = state.selectedDateIso,
        zoneId = state.activeLocation?.zoneId ?: ZoneId.systemDefault().id,
        segment = state.segment,
        templateId = state.activeTemplate.id,
        styleProfile = state.styleProfile,
        exposure = state.exposure,
        coldTolerance = state.coldTolerance,
        weather = state.weather,
        lockedGarmentIds = state.lockedGarmentIds,
        excludedGarmentIds = state.excludedGarmentIds,
        sessionExcludedOutfitFingerprints = sessionExcludedFingerprints.toSet(),
        sessionAvoidRepeatGarmentIds = sessionAvoidRepeatGarmentIds.toSet(),
        manualSeasonOverride = state.manualSeasonOverride,
        dailyThermalPreference = state.dailyThermalPreference,
        layeringPreference = state.layeringPreference,
        confirmUncertainAcademyAttributes = state.confirmUncertainAcademyAttributes
    )

    fun openQuickOutfitCheck() {
        _uiState.value = _uiState.value.copy(showQuickOutfitCheckSheet = true)
    }

    fun dismissQuickOutfitCheck() {
        _uiState.value = _uiState.value.copy(showQuickOutfitCheckSheet = false)
    }

    fun onGenerateActionTapped() {
        val state = _uiState.value
        if (state.askDailyOutfitQuestions && state.displayedOutfit == null) {
            openQuickOutfitCheck()
        } else {
            generateOutfit(isRegenerate = false)
        }
    }

    fun applyQuickOutfitCheck(
        dailyThermalPreference: DailyThermalPreference,
        exposure: ExposureLevel,
        segment: TimeSegment,
        layeringPreference: LayeringPreference,
        manualSeasonOverride: SeasonalClassification?,
        forceRegenerate: Boolean = false
    ) {
        val prev = _uiState.value
        val updatedState = prev.copy(
            dailyThermalPreference = dailyThermalPreference,
            exposure = exposure,
            segment = segment,
            layeringPreference = layeringPreference,
            manualSeasonOverride = manualSeasonOverride,
            showQuickOutfitCheckSheet = false
        )
        _uiState.value = updatedState
        persistLastContext()
        if (segment != prev.segment) {
            syncWeatherForCurrentScope(forceRefresh = false)
        }

        val currentDisplayed = prev.displayedOutfit?.outfit
        if (currentDisplayed != null && !forceRegenerate) {
            viewModelScope.launch {
                val proposal = withContext(Dispatchers.Default) {
                    OutfitAdjustmentEngine.proposeAdjustments(
                        currentOutfit = currentDisplayed,
                        template = updatedState.activeTemplate,
                        updatedContext = buildContext(updatedState),
                        wardrobe = updatedState.wardrobeById.values.map { it.garment },
                        garmentSets = updatedState.sets,
                        weatherLayerPreferences = updatedState.weatherLayerPreferences,
                        recommendationEngine = recommendationEngine
                    )
                }
                _uiState.value = _uiState.value.copy(pendingAdjustmentProposal = proposal)
            }
        } else {
            generateOutfit(isRegenerate = false)
        }
    }

    fun applyProposedAdjustment() {
        val state = _uiState.value
        val proposal = state.pendingAdjustmentProposal ?: return
        val suggested = proposal.suggestedOutfit ?: run {
            _uiState.value = state.copy(pendingAdjustmentProposal = null)
            return
        }
        val prevRanked = state.displayedOutfit
        val updatedRanked = if (prevRanked != null) {
            prevRanked.copy(
                outfit = suggested,
                explanations = (proposal.reasons + prevRanked.explanations).distinct().take(4)
            )
        } else {
            RankedOutfit(
                outfit = suggested,
                totalScore = suggested.scoreSnapshot ?: 75.0,
                componentScores = com.attire.wardrobe.domain.compatibility.ComponentScores(
                    70.0, 70.0, 75.0, 70.0, 60.0, 70.0
                ),
                explanations = proposal.reasons,
                warnings = emptyList(),
                triggeredRuleIds = emptyList()
            )
        }
        _uiState.value = state.copy(
            displayedOutfit = updatedRanked,
            pendingAdjustmentProposal = null,
            isSavedSelection = false,
            statusMessage = "Updated outfit for today's preferences."
        )
    }

    fun keepOriginalOutfitFromProposal() {
        _uiState.value = _uiState.value.copy(pendingAdjustmentProposal = null)
    }

    fun regenerateFromProposal() {
        _uiState.value = _uiState.value.copy(pendingAdjustmentProposal = null)
        generateOutfit(isRegenerate = true)
    }

    fun toggleConfirmUncertainAcademyAttributes() {
        _uiState.value = _uiState.value.copy(
            confirmUncertainAcademyAttributes = !_uiState.value.confirmUncertainAcademyAttributes
        )
        generateOutfit(isRegenerate = false)
    }

    fun toggleAutomaticTemplateExploration() {
        _uiState.value = _uiState.value.copy(
            automaticTemplateExploration = !_uiState.value.automaticTemplateExploration
        )
        generateOutfit(isRegenerate = false)
    }

    fun buildOutfitWithGarment(garmentId: String) {
        sessionExcludedFingerprints.clear()
        sessionAvoidRepeatGarmentIds.clear()
        _uiState.value = _uiState.value.copy(
            lockedGarmentIds = setOf(garmentId),
            automaticTemplateExploration = true
        )
        generateOutfit(isRegenerate = false)
    }

    private fun persistLastContext() {
        val state = _uiState.value
        viewModelScope.launch {
            preferencesRepository.setLastContext(
                templateId = state.activeTemplate.id,
                exposure = state.exposure,
                segment = state.segment
            )
        }
    }

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    private data class Quintuple<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    class Factory(
        private val wardrobeRepository: WardrobeRepository,
        private val garmentSetRepository: GarmentSetRepository,
        private val dressTemplateRepository: DressTemplateRepository,
        private val selectedOutfitRepository: SelectedOutfitRepository,
        private val preferencesRepository: AppearancePreferencesRepository,
        private val weatherRepository: WeatherRepository,
        private val wearHistoryRepository: WearHistoryRepository,
        private val favouriteOutfitRepository: FavouriteOutfitRepository,
        private val feedbackRepository: FeedbackRepository,
        private val laundryRepository: LaundryRepository,
        private val outfitPlanRepository: OutfitPlanRepository,
        private val recommendationEngine: OutfitRecommendationEngine,
        private val interactionEngine: OutfitInteractionEngine,
        private val photoStorageManager: PhotoStorageManager,
        private val tripRepository: TripRepository? = null,
        private val ruleCustomizationRepository: RuleCustomizationRepository? = null,
        private val maintenanceRepository: MaintenanceRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(TodayViewModel::class.java))
            return TodayViewModel(
                wardrobeRepository = wardrobeRepository,
                garmentSetRepository = garmentSetRepository,
                dressTemplateRepository = dressTemplateRepository,
                selectedOutfitRepository = selectedOutfitRepository,
                preferencesRepository = preferencesRepository,
                weatherRepository = weatherRepository,
                wearHistoryRepository = wearHistoryRepository,
                favouriteOutfitRepository = favouriteOutfitRepository,
                feedbackRepository = feedbackRepository,
                laundryRepository = laundryRepository,
                outfitPlanRepository = outfitPlanRepository,
                recommendationEngine = recommendationEngine,
                interactionEngine = interactionEngine,
                photoStorageManager = photoStorageManager,
                tripRepository = tripRepository,
                ruleCustomizationRepository = ruleCustomizationRepository,
                maintenanceRepository = maintenanceRepository
            ) as T
        }
    }
}
