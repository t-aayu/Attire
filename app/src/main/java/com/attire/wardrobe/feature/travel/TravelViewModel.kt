package com.attire.wardrobe.feature.travel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.PackingItem
import com.attire.wardrobe.core.model.PackingStyle
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.Trip
import com.attire.wardrobe.core.model.TripActivity
import com.attire.wardrobe.core.model.TripLaundryAssumption
import com.attire.wardrobe.core.model.TripStatus
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.RuleCustomizationRepository
import com.attire.wardrobe.data.repository.TripRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.domain.outfit.PackingAssistantEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class TravelUiState(
    val trips: List<Trip> = emptyList(),
    val selectedTripId: String? = null,
    val selectedTrip: Trip? = null,
    val activities: List<TripActivity> = emptyList(),
    val packingItems: List<PackingItem> = emptyList(),
    val templates: List<DressCodeTemplate> = emptyList(),
    val garmentsById: Map<String, Garment> = emptyMap(),
    val isGenerating: Boolean = false,
    val diagnostics: List<String> = emptyList(),
    val statusMessage: String? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TravelViewModel(
    private val tripRepository: TripRepository,
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    private val dressTemplateRepository: DressTemplateRepository,
    private val laundryRepository: LaundryRepository,
    private val outfitPlanRepository: OutfitPlanRepository,
    private val ruleCustomizationRepository: RuleCustomizationRepository,
    private val packingAssistantEngine: PackingAssistantEngine,
    private val onTripModeChanged: () -> Unit = {}
) : ViewModel() {

    private val selectedTripId = MutableStateFlow<String?>(null)
    private val isGenerating = MutableStateFlow(false)
    private val diagnostics = MutableStateFlow<List<String>>(emptyList())
    private val statusMessage = MutableStateFlow<String?>(null)

    private val selectedActivities = selectedTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else tripRepository.observeActivitiesForTrip(id)
    }

    private val selectedPackingItems = selectedTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else tripRepository.observePackingItemsForTrip(id)
    }

    val uiState: StateFlow<TravelUiState> = combine(
        tripRepository.observeAllTrips(),
        selectedTripId,
        selectedActivities,
        selectedPackingItems,
        dressTemplateRepository.observeActiveTemplates(),
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        isGenerating,
        diagnostics,
        statusMessage
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        val trips = arr[0] as List<Trip>
        val selId = arr[1] as String?
        @Suppress("UNCHECKED_CAST")
        val acts = arr[2] as List<TripActivity>
        @Suppress("UNCHECKED_CAST")
        val packing = arr[3] as List<PackingItem>
        @Suppress("UNCHECKED_CAST")
        val templates = arr[4] as List<DressCodeTemplate>
        @Suppress("UNCHECKED_CAST")
        val garments = arr[5] as List<com.attire.wardrobe.data.repository.GarmentWithPhotos>
        val generating = arr[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val diags = arr[7] as List<String>
        val msg = arr[8] as String?

        val effectiveId = selId ?: trips.firstOrNull()?.id
        if (selId == null && effectiveId != null) {
            selectedTripId.value = effectiveId
        }
        val selectedTrip = trips.firstOrNull { it.id == effectiveId }

        TravelUiState(
            trips = trips,
            selectedTripId = effectiveId,
            selectedTrip = selectedTrip,
            activities = acts,
            packingItems = packing,
            templates = templates,
            garmentsById = garments.associate { it.garment.id to it.garment },
            isGenerating = generating,
            diagnostics = diags,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TravelUiState()
    )

    fun selectTrip(tripId: String) {
        selectedTripId.value = tripId
    }

    fun createTrip(
        name: String,
        destination: String,
        startDateIso: String,
        endDateIso: String,
        purpose: String?,
        expectedTempC: Double?,
        expectedIsRainy: Boolean,
        packingStyle: PackingStyle,
        laundryAssumption: TripLaundryAssumption,
        defaultTemplateId: String?,
        includeBackupClothing: Boolean,
        includeWarmLayers: Boolean
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val trip = Trip(
                name = name.trim().ifBlank { "Official Trip" },
                destination = destination.trim().ifBlank { "Unspecified" },
                startDateIso = startDateIso,
                endDateIso = endDateIso,
                purpose = purpose?.trim()?.takeIf { it.isNotEmpty() },
                expectedTempC = expectedTempC,
                expectedIsRainy = expectedIsRainy,
                packingStyle = packingStyle,
                laundryAssumption = laundryAssumption,
                defaultTemplateId = defaultTemplateId,
                includeBackupClothing = includeBackupClothing,
                includeWarmLayers = includeWarmLayers,
                status = TripStatus.UPCOMING,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            tripRepository.saveTrip(trip)
            selectedTripId.value = trip.id
            statusMessage.value = "Created trip '${trip.name}'."
        }
    }

    fun addTripActivity(
        tripId: String,
        localDateIso: String,
        segment: TimeSegment,
        title: String,
        templateId: String
    ) {
        viewModelScope.launch {
            val existing = tripRepository.getActivitiesForTrip(tripId)
            val packing = tripRepository.getPackingItemsForTrip(tripId)
            val added = TripActivity(
                tripId = tripId,
                localDateIso = localDateIso,
                segment = segment,
                title = title.trim().ifBlank { "Activity" },
                templateId = templateId
            )
            tripRepository.replaceActivitiesAndPacking(tripId, existing + added, packing)
            statusMessage.value = "Added activity '${added.title}'."
        }
    }

    fun generatePackingList(tripId: String) {
        viewModelScope.launch {
            isGenerating.value = true
            diagnostics.value = emptyList()
            val result = withContext(Dispatchers.Default) {
                val trip = tripRepository.getTripById(tripId) ?: return@withContext null
                val activities = tripRepository.getActivitiesForTrip(tripId)
                val templates = dressTemplateRepository.observeActiveTemplates().first()
                val templatesById = templates.associateBy { it.id }
                val fallback = templates.firstOrNull { it.isDefault } ?: templates.first()
                val wardrobe = wardrobeRepository.observeActiveGarmentsWithPhotos().first().map { it.garment }
                val sets = garmentSetRepository.observeAllSets().first()
                val events = laundryRepository.observeAllEvents().first()
                    .filter { it.actualReturnTimestampEpochMs == null }
                    .groupBy { it.garmentId }
                    .mapValues { (_, l) -> l.maxBy { it.eventTimestampEpochMs } }
                val ruleState = ruleCustomizationRepository.getCustomizationState()

                val gen = packingAssistantEngine.generateTripPlanAndPackingList(
                    trip = trip,
                    activities = activities,
                    templatesById = templatesById,
                    fallbackTemplate = fallback,
                    wardrobe = wardrobe,
                    garmentSets = sets,
                    openAvailabilityEvents = events,
                    ruleCustomization = ruleState,
                    zoneId = ZoneId.systemDefault().id
                )
                gen
            }

            if (result != null) {
                result.generatedPlans.forEach { outfitPlanRepository.savePlan(it) }
                tripRepository.replaceActivitiesAndPacking(
                    tripId = tripId,
                    activities = result.plannedActivities,
                    packingItems = result.packingItems
                )
                diagnostics.value = result.diagnostics
                statusMessage.value = "Generated ${result.generatedPlans.size} trip outfit(s) and ${result.packingItems.size} packing item(s)."
            }
            isGenerating.value = false
        }
    }

    fun togglePacked(item: PackingItem) {
        viewModelScope.launch {
            tripRepository.upsertPackingItem(item.copy(isPacked = !item.isPacked))
        }
    }

    fun addManualPackingItem(tripId: String, label: String, category: GarmentCategory) {
        if (label.isBlank()) return
        viewModelScope.launch {
            tripRepository.upsertPackingItem(
                PackingItem(
                    id = UUID.randomUUID().toString(),
                    tripId = tripId,
                    garmentId = null,
                    manualLabel = label.trim(),
                    categoryCode = category.code,
                    plannedUseCount = 0,
                    isPacked = false,
                    addedAfterInitialPacking = true
                )
            )
        }
    }

    fun deletePackingItem(itemId: String) {
        viewModelScope.launch {
            tripRepository.deletePackingItem(itemId)
        }
    }

    fun resetPackingStatus(tripId: String) {
        viewModelScope.launch {
            val items = tripRepository.getPackingItemsForTrip(tripId)
            tripRepository.upsertPackingItems(items.map { it.copy(isPacked = false) })
            statusMessage.value = "Reset packing checkboxes."
        }
    }

    fun startTripMode(tripId: String) {
        viewModelScope.launch {
            tripRepository.startTripMode(tripId)
            onTripModeChanged()
            statusMessage.value = "Active Trip Mode enabled — recommendations scoped to packed garments."
        }
    }

    fun endTripMode(tripId: String) {
        viewModelScope.launch {
            tripRepository.endTripMode(tripId)
            onTripModeChanged()
            statusMessage.value = "Trip ended — ordinary wardrobe scope restored."
        }
    }

    fun deleteTrip(tripId: String) {
        viewModelScope.launch {
            tripRepository.deleteTrip(tripId)
            if (selectedTripId.value == tripId) selectedTripId.value = null
            onTripModeChanged()
            statusMessage.value = "Trip deleted."
        }
    }

    fun buildShareText(markdown: Boolean = false): String? {
        val state = uiState.value
        val trip = state.selectedTrip ?: return null
        return PackingAssistantEngine.exportChecklistText(
            trip = trip,
            items = state.packingItems,
            garmentsById = state.garmentsById,
            markdown = markdown
        )
    }

    fun clearStatus() {
        statusMessage.value = null
    }

    class Factory(
        private val tripRepository: TripRepository,
        private val wardrobeRepository: WardrobeRepository,
        private val garmentSetRepository: GarmentSetRepository,
        private val dressTemplateRepository: DressTemplateRepository,
        private val laundryRepository: LaundryRepository,
        private val outfitPlanRepository: OutfitPlanRepository,
        private val ruleCustomizationRepository: RuleCustomizationRepository,
        private val packingAssistantEngine: PackingAssistantEngine,
        private val onTripModeChanged: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TravelViewModel(
                tripRepository, wardrobeRepository, garmentSetRepository,
                dressTemplateRepository, laundryRepository, outfitPlanRepository,
                ruleCustomizationRepository, packingAssistantEngine, onTripModeChanged
            ) as T
        }
    }
}
