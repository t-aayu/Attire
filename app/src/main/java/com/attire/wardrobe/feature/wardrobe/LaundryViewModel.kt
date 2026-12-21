package com.attire.wardrobe.feature.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class LaundryItemUi(
    val garmentWithPhotos: GarmentWithPhotos,
    val openEvent: AvailabilityEvent?,
    val isOverdue: Boolean
)

data class LaundryUiState(
    val dirtyItems: List<GarmentWithPhotos> = emptyList(),
    val needsIroningItems: List<GarmentWithPhotos> = emptyList(),
    val laundryItems: List<LaundryItemUi> = emptyList(),
    val dryCleaningItems: List<LaundryItemUi> = emptyList(),
    val availableGarments: List<GarmentWithPhotos> = emptyList(),
    val recentEvents: List<AvailabilityEvent> = emptyList(),
    val selectedIds: Set<String> = emptySet(),
    val statusMessage: String? = null
)

class LaundryViewModel(
    private val wardrobeRepository: WardrobeRepository,
    private val laundryRepository: LaundryRepository
) : ViewModel() {

    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<LaundryUiState> = combine(
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        laundryRepository.observeAllEvents(),
        selectedIds,
        statusMessage
    ) { active, events, selected, msg ->
        val today = LocalDate.now()
        val openEventByGarment = events
            .filter { it.actualReturnTimestampEpochMs == null }
            .groupBy { it.garmentId }
            .mapValues { (_, list) -> list.maxByOrNull { it.eventTimestampEpochMs } }

        fun toLaundryUi(item: GarmentWithPhotos): LaundryItemUi {
            val open = openEventByGarment[item.garment.id]
            val overdue = open?.expectedReturnDateIso?.let { iso ->
                runCatching { LocalDate.parse(iso).isBefore(today) }.getOrDefault(false)
            } ?: false
            return LaundryItemUi(item, open, overdue)
        }

        LaundryUiState(
            dirtyItems = active.filter {
                it.garment.availability.isWearableCandidate &&
                    it.garment.condition == com.attire.wardrobe.core.model.GarmentCondition.DIRTY
            },
            needsIroningItems = active.filter {
                it.garment.availability.isWearableCandidate &&
                    it.garment.condition == com.attire.wardrobe.core.model.GarmentCondition.NEEDS_IRONING
            },
            laundryItems = active.filter { it.garment.availability == GarmentAvailability.LAUNDRY }.map(::toLaundryUi),
            dryCleaningItems = active.filter { it.garment.availability == GarmentAvailability.DRY_CLEANING }.map(::toLaundryUi),
            availableGarments = active.filter { it.garment.availability.isWearableCandidate },
            recentEvents = events.take(30),
            selectedIds = selected,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LaundryUiState()
    )

    fun toggleSelection(id: String) {
        val current = selectedIds.value
        selectedIds.value = if (id in current) current - id else current + id
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun markCondition(garmentIds: List<String>, condition: com.attire.wardrobe.core.model.GarmentCondition) {
        if (garmentIds.isEmpty()) return
        viewModelScope.launch {
            wardrobeRepository.updateCondition(garmentIds, condition)
            statusMessage.value = "Updated ${garmentIds.size} garment(s) to ${condition.displayName}."
        }
    }

    fun sendGarments(
        garmentIds: List<String>,
        targetStatus: GarmentAvailability,
        expectedReturnDateIso: String?,
        notes: String?
    ) {
        if (garmentIds.isEmpty()) return
        viewModelScope.launch {
            laundryRepository.updateGarmentAvailability(
                garmentIds = garmentIds,
                newAvailability = targetStatus,
                expectedReturnDateIso = expectedReturnDateIso?.trim()?.takeIf { it.isNotEmpty() },
                notes = notes
            )
            statusMessage.value = "Updated ${garmentIds.size} garment(s) to ${targetStatus.displayName}."
        }
    }

    fun returnGarments(
        garmentIds: List<String>,
        targetStatus: GarmentAvailability = GarmentAvailability.READY
    ) {
        if (garmentIds.isEmpty()) return
        viewModelScope.launch {
            laundryRepository.updateGarmentAvailability(
                garmentIds = garmentIds,
                newAvailability = targetStatus
            )
            selectedIds.value = selectedIds.value - garmentIds.toSet()
            statusMessage.value = "Returned ${garmentIds.size} garment(s) as ${targetStatus.displayName}."
        }
    }

    fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            laundryRepository.deleteEvent(eventId)
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    class Factory(
        private val wardrobeRepository: WardrobeRepository,
        private val laundryRepository: LaundryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(LaundryViewModel::class.java))
            return LaundryViewModel(wardrobeRepository, laundryRepository) as T
        }
    }
}
