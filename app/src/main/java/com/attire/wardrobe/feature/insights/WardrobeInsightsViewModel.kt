package com.attire.wardrobe.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.InsightsPeriod
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.WardrobeCoverageReport
import com.attire.wardrobe.core.model.WardrobeInsightsReport
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.FeedbackRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.domain.wardrobe.WardrobeCoverageEngine
import com.attire.wardrobe.domain.wardrobe.WardrobeInsightsEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

data class WardrobeInsightsUiState(
    val period: InsightsPeriod = InsightsPeriod.LAST_30_DAYS,
    val report: WardrobeInsightsReport? = null,
    val coverage: WardrobeCoverageReport? = null
)

class WardrobeInsightsViewModel(
    wardrobeRepository: WardrobeRepository,
    garmentSetRepository: GarmentSetRepository,
    dressTemplateRepository: DressTemplateRepository,
    wearHistoryRepository: WearHistoryRepository,
    laundryRepository: LaundryRepository,
    feedbackRepository: FeedbackRepository,
    favouriteOutfitRepository: FavouriteOutfitRepository,
    preferencesRepository: AppearancePreferencesRepository
) : ViewModel() {

    private val selectedPeriod = MutableStateFlow(InsightsPeriod.LAST_30_DAYS)

    val uiState: StateFlow<WardrobeInsightsUiState> = combine(
        selectedPeriod,
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        garmentSetRepository.observeAllSets(),
        dressTemplateRepository.observeActiveTemplates(),
        wearHistoryRepository.observeAllRecords(),
        laundryRepository.observeAllEvents(),
        feedbackRepository.observeAll(),
        favouriteOutfitRepository.observeAll(),
        preferencesRepository.preferencesFlow
    ) { arr ->
        val period = arr[0] as InsightsPeriod
        @Suppress("UNCHECKED_CAST")
        val garments = (arr[1] as List<GarmentWithPhotos>).map { it.garment }
        @Suppress("UNCHECKED_CAST")
        val sets = arr[2] as List<GarmentSet>
        @Suppress("UNCHECKED_CAST")
        val templates = arr[3] as List<DressCodeTemplate>
        @Suppress("UNCHECKED_CAST")
        val wearRecords = arr[4] as List<WearRecord>
        @Suppress("UNCHECKED_CAST")
        val events = arr[5] as List<AvailabilityEvent>
        @Suppress("UNCHECKED_CAST")
        val feedback = arr[6] as List<OutfitFeedback>
        @Suppress("UNCHECKED_CAST")
        val favourites = arr[7] as List<FavouriteOutfit>
        val prefs = arr[8] as com.attire.wardrobe.core.preferences.AppearancePreferences

        val report = WardrobeInsightsEngine.computeReport(
            wardrobe = garments,
            wearRecords = wearRecords,
            availabilityEvents = events,
            feedback = feedback,
            favouriteOutfits = favourites,
            rotationConfig = RotationConfig(prefs.rotationMode, prefs.customRotationIntervals()),
            period = period
        )
        val coverage = WardrobeCoverageEngine.analyze(
            wardrobe = garments,
            garmentSets = sets,
            templates = templates
        )

        WardrobeInsightsUiState(
            period = period,
            report = report,
            coverage = coverage
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WardrobeInsightsUiState()
    )

    fun selectPeriod(period: InsightsPeriod) {
        selectedPeriod.value = period
    }

    class Factory(
        private val wardrobeRepository: WardrobeRepository,
        private val garmentSetRepository: GarmentSetRepository,
        private val dressTemplateRepository: DressTemplateRepository,
        private val wearHistoryRepository: WearHistoryRepository,
        private val laundryRepository: LaundryRepository,
        private val feedbackRepository: FeedbackRepository,
        private val favouriteOutfitRepository: FavouriteOutfitRepository,
        private val preferencesRepository: AppearancePreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WardrobeInsightsViewModel(
                wardrobeRepository, garmentSetRepository, dressTemplateRepository,
                wearHistoryRepository, laundryRepository, feedbackRepository,
                favouriteOutfitRepository, preferencesRepository
            ) as T
        }
    }
}
