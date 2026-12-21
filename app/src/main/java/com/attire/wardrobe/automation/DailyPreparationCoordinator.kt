package com.attire.wardrobe.automation

import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.PersistedOutfitSelection
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.FeedbackRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.RuleCustomizationRepository
import com.attire.wardrobe.data.repository.SelectedOutfitRepository
import com.attire.wardrobe.data.repository.TripRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.data.repository.WeatherFetchResult
import com.attire.wardrobe.data.repository.WeatherRepository
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.weather.HourlyWeatherAggregator
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId

data class PreparationOutcome(
    val dateIso: String,
    val preservedExistingSelection: Boolean,
    val outfitSummary: String?,
    val weatherNote: String?,
    val diagnostic: String?
)

/**
 * Shared coordinator for background DailyPrepWorker and foreground catch-up.
 * Never overwrites manually selected, planned, or already-worn outfits.
 */
class DailyPreparationCoordinator(
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    private val dressTemplateRepository: DressTemplateRepository,
    private val selectedOutfitRepository: SelectedOutfitRepository,
    private val wearHistoryRepository: WearHistoryRepository,
    private val outfitPlanRepository: OutfitPlanRepository,
    private val favouriteOutfitRepository: FavouriteOutfitRepository,
    private val feedbackRepository: FeedbackRepository,
    private val weatherRepository: WeatherRepository,
    private val preferencesRepository: AppearancePreferencesRepository,
    private val recommendationEngine: OutfitRecommendationEngine,
    private val tripRepository: TripRepository? = null,
    private val ruleCustomizationRepository: RuleCustomizationRepository? = null
) {
    suspend fun prepareForDate(
        localDateIso: String = LocalDate.now().toString(),
        forceRegenerateIfEngineRecommended: Boolean = false
    ): PreparationOutcome {
        dressTemplateRepository.ensureBuiltInTemplatesSeeded()
        val prefs = preferencesRepository.preferencesFlow.first()
        val segment = prefs.lastSegment

        val existingSelection = selectedOutfitRepository.getForDateAndSegment(localDateIso, segment)
        if (existingSelection != null &&
            (!forceRegenerateIfEngineRecommended || existingSelection.outfit.source != OutfitSource.ENGINE_RECOMMENDED)
        ) {
            // Preserve owner choice (manual, favourite, planned, or already-prepared unless forced)
            val summary = existingSelection.outfit.items.joinToString(" · ") { it.displayNameSnapshot }
            preferencesRepository.setLastAutoPrepResult(localDateIso, "Preserved existing selection")
            return PreparationOutcome(localDateIso, true, summary, null, null)
        }

        val wornToday = wearHistoryRepository.observeRecordsForDate(localDateIso).first()
        if (wornToday.isNotEmpty() && !forceRegenerateIfEngineRecommended) {
            val summary = wornToday.first().items.joinToString(" · ") { it.displayNameSnapshot }
            preferencesRepository.setLastAutoPrepResult(localDateIso, "Already worn today")
            return PreparationOutcome(localDateIso, true, summary, null, null)
        }

        val plansToday = outfitPlanRepository.observeUpcoming(localDateIso).first()
            .filter { it.localDateIso == localDateIso && it.confirmedWearRecordId == null }
        if (plansToday.isNotEmpty() && !forceRegenerateIfEngineRecommended) {
            val summary = plansToday.first().items.joinToString(" · ") { it.displayNameSnapshot }
            preferencesRepository.setLastAutoPrepResult(localDateIso, "Preserved planned outfit")
            return PreparationOutcome(localDateIso, true, summary, null, null)
        }

        val allActiveWardrobe = wardrobeRepository.observeActiveGarmentsWithPhotos().first().map { it.garment }
        val activeTripPackedIds = tripRepository?.getActiveTripPackedGarmentIds()
        val wardrobe = if (activeTripPackedIds != null) {
            allActiveWardrobe.filter { it.id in activeTripPackedIds }
        } else {
            allActiveWardrobe
        }
        val sets = garmentSetRepository.observeAllSets().first()
        val templates = dressTemplateRepository.observeActiveTemplates().first()
        val template = templates.firstOrNull { it.id == prefs.lastTemplateId }
            ?: templates.firstOrNull { it.isDefault }
            ?: templates.firstOrNull()
            ?: BuiltInTemplates.formalWinter()

        // Weather: use fresh/stale cache or refresh default location if auto-weather is enabled
        val locations = weatherRepository.observeSavedLocations().first()
        val defaultLocation = locations.firstOrNull { it.isDefault } ?: locations.firstOrNull()
        val weatherContext = if (defaultLocation != null) {
            val cached = weatherRepository.getCachedForecast(defaultLocation.id)
            val forecast = if (cached == null && prefs.autoWeatherEnabled && weatherRepository.hasApiKey()) {
                when (val res = weatherRepository.refreshForecastIfNeeded(defaultLocation, localDateIso, forceRefresh = false)) {
                    is WeatherFetchResult.Success -> res.forecast
                    is WeatherFetchResult.Failure -> res.retainedCache
                }
            } else {
                cached
            }
            forecast?.let { fc ->
                HourlyWeatherAggregator.aggregate(
                    forecast = fc,
                    targetDateIso = localDateIso,
                    segment = segment,
                    isStale = false
                )?.weatherContext
            }
        } else {
            null
        }

        val wearHistory = wearHistoryRepository.observeRecentRecords(180).first()
        val feedback = feedbackRepository.observeAll().first()
        val favourites = favouriteOutfitRepository.observeAll().first()

        val context = OutfitContext(
            localDateIso = localDateIso,
            zoneId = defaultLocation?.zoneId ?: ZoneId.systemDefault().id,
            segment = segment,
            templateId = template.id,
            styleProfile = prefs.defaultStyleProfile,
            exposure = prefs.lastExposure,
            coldTolerance = prefs.coldTolerance,
            weather = weatherContext
        )

        val result = recommendationEngine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = sets,
                template = template,
                context = context,
                wearHistory = wearHistory,
                feedback = feedback,
                favouriteOutfits = favourites,
                rotationConfig = RotationConfig(
                    mode = prefs.rotationMode,
                    customCategoryIntervalsDays = prefs.customRotationIntervals()
                ),
                preferenceLearningEnabled = prefs.preferenceLearningEnabled,
                ruleCustomization = ruleCustomizationRepository?.getCustomizationState() ?: RuleCustomizationState()
            )
        )

        val primary = result.primaryOutfit
        return if (primary != null) {
            selectedOutfitRepository.saveSelection(
                selection = PersistedOutfitSelection(
                    outfit = primary.outfit,
                    context = context,
                    updatedAtEpochMs = System.currentTimeMillis()
                ),
                garmentCategories = wardrobe.associate { it.id to it.category }
            )
            val summary = primary.outfit.items.joinToString(" · ") { it.displayNameSnapshot }
            val weatherNote = primary.warnings.firstOrNull { it.contains("umbrella", true) || it.contains("warm", true) || it.contains("cool", true) }
                ?: primary.explanations.firstOrNull { it.contains("°C") }
            preferencesRepository.setLastAutoPrepResult(localDateIso, "Prepared ${template.name}")
            PreparationOutcome(localDateIso, false, summary, weatherNote, null)
        } else {
            val diag = result.diagnostics.firstOrNull()?.reason ?: "No valid outfit could be prepared."
            preferencesRepository.setLastAutoPrepResult(localDateIso, "No valid outfit: $diag")
            PreparationOutcome(localDateIso, false, null, null, diag)
        }
    }
}
