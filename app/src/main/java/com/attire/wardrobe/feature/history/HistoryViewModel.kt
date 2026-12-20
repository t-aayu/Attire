package com.attire.wardrobe.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FavouriteOutfitItem
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WearRecordSource
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.UUID

data class HistoryFilterState(
    val query: String = "",
    val category: GarmentCategory? = null,
    val templateId: String? = null,
    val fromDateIso: String? = null,
    val toDateIso: String? = null
)

data class HistoryUiState(
    val records: List<WearRecord> = emptyList(),
    val groupedByDate: Map<String, List<WearRecord>> = emptyMap(),
    val allDatesWithRecords: Set<String> = emptySet(),
    val allGarmentsById: Map<String, GarmentWithPhotos> = emptyMap(),
    val allGarmentsList: List<GarmentWithPhotos> = emptyList(),
    val templates: List<DressCodeTemplate> = emptyList(),
    val filter: HistoryFilterState = HistoryFilterState(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: String = LocalDate.now().toString(),
    val statusMessage: String? = null
)

class HistoryViewModel(
    private val wearHistoryRepository: WearHistoryRepository,
    private val wardrobeRepository: WardrobeRepository,
    private val dressTemplateRepository: DressTemplateRepository,
    private val favouriteOutfitRepository: FavouriteOutfitRepository
) : ViewModel() {

    private val filterState = MutableStateFlow(HistoryFilterState())
    private val selectedMonth = MutableStateFlow(YearMonth.now())
    private val selectedDate = MutableStateFlow(LocalDate.now().toString())
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HistoryUiState> = combine(
        wearHistoryRepository.observeAllRecords(),
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        wardrobeRepository.observeArchivedGarmentsWithPhotos(),
        dressTemplateRepository.observeActiveTemplates(),
        filterState,
        selectedMonth,
        selectedDate,
        statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allRecords = values[0] as List<WearRecord>
        @Suppress("UNCHECKED_CAST")
        val active = values[1] as List<GarmentWithPhotos>
        @Suppress("UNCHECKED_CAST")
        val archived = values[2] as List<GarmentWithPhotos>
        @Suppress("UNCHECKED_CAST")
        val templates = values[3] as List<DressCodeTemplate>
        val filter = values[4] as HistoryFilterState
        val month = values[5] as YearMonth
        val dateIso = values[6] as String
        val msg = values[7] as String?

        val combinedGarments = active + archived
        val garmentMap = combinedGarments.associateBy { it.garment.id }

        val q = filter.query.trim().lowercase()
        val filtered = allRecords.filter { rec ->
            val matchesQuery = q.isEmpty() ||
                (rec.occasion?.lowercase()?.contains(q) == true) ||
                (rec.templateNameSnapshot?.lowercase()?.contains(q) == true) ||
                (rec.notes?.lowercase()?.contains(q) == true) ||
                rec.items.any { it.displayNameSnapshot.lowercase().contains(q) }
            val matchesCategory = filter.category == null || rec.items.any { it.category == filter.category }
            val matchesTemplate = filter.templateId == null || rec.templateId == filter.templateId
            val matchesFrom = filter.fromDateIso.isNullOrBlank() || rec.localDateIso >= filter.fromDateIso
            val matchesTo = filter.toDateIso.isNullOrBlank() || rec.localDateIso <= filter.toDateIso
            matchesQuery && matchesCategory && matchesTemplate && matchesFrom && matchesTo
        }

        HistoryUiState(
            records = filtered,
            groupedByDate = filtered.groupBy { it.localDateIso },
            allDatesWithRecords = allRecords.map { it.localDateIso }.toSet(),
            allGarmentsById = garmentMap,
            allGarmentsList = combinedGarments,
            templates = templates,
            filter = filter,
            selectedMonth = month,
            selectedCalendarDate = dateIso,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState()
    )

    fun updateFilter(transform: (HistoryFilterState) -> HistoryFilterState) {
        filterState.value = transform(filterState.value)
    }

    fun clearFilters() {
        filterState.value = HistoryFilterState()
    }

    fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    fun selectCalendarDate(dateIso: String) {
        selectedDate.value = dateIso
    }

    fun logWearRecord(
        existingId: String? = null,
        localDateIso: String,
        segment: TimeSegment,
        garmentIds: List<String>,
        templateId: String?,
        templateName: String?,
        occasion: String?,
        notes: String?
    ) {
        if (garmentIds.isEmpty()) return
        val parsedDate = runCatching { LocalDate.parse(localDateIso) }.getOrNull() ?: return
        if (parsedDate.isAfter(LocalDate.now())) {
            statusMessage.value = "Future dates must be saved in Planner, not Wear History."
            return
        }
        val state = uiState.value
        val now = System.currentTimeMillis()
        val items = garmentIds.distinct().mapNotNull { id ->
            val g = state.allGarmentsById[id]?.garment ?: return@mapNotNull null
            WearItemSnapshot(
                garmentId = g.id,
                role = defaultRoleForCategory(g.category),
                category = g.category,
                displayNameSnapshot = g.displayName,
                primaryColor = g.primaryColor.color,
                secondaryColor = g.secondaryColor?.color,
                setIdSnapshot = g.setId
            )
        }
        if (items.isEmpty()) return

        val record = WearRecord(
            id = existingId ?: UUID.randomUUID().toString(),
            localDateIso = localDateIso,
            zoneId = ZoneId.systemDefault().id,
            segment = segment,
            wornAtEpochMs = now,
            templateId = templateId,
            templateNameSnapshot = templateName,
            occasion = occasion?.trim()?.takeIf { it.isNotEmpty() },
            notes = notes?.trim()?.takeIf { it.isNotEmpty() },
            source = WearRecordSource.HISTORICAL_ENTRY,
            items = items,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            wearHistoryRepository.saveWearRecord(record, deduplicateIdentical = existingId == null)
            statusMessage.value = if (existingId == null) "Wear record saved for $localDateIso." else "Wear record updated."
        }
    }

    fun copyRecordToDate(record: WearRecord, targetDateIso: String) {
        val now = System.currentTimeMillis()
        val copy = record.copy(
            id = UUID.randomUUID().toString(),
            localDateIso = targetDateIso,
            wornAtEpochMs = now,
            source = WearRecordSource.HISTORICAL_ENTRY,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            wearHistoryRepository.saveWearRecord(copy, deduplicateIdentical = false)
            statusMessage.value = "Copied outfit to $targetDateIso."
        }
    }

    fun deleteRecord(id: String) {
        viewModelScope.launch {
            wearHistoryRepository.deleteWearRecord(id)
            statusMessage.value = "Wear record deleted."
        }
    }

    fun saveRecordAsFavourite(record: WearRecord, name: String) {
        val now = System.currentTimeMillis()
        val fav = FavouriteOutfit(
            name = name.trim().ifEmpty { record.occasion ?: record.templateNameSnapshot ?: "Saved Outfit" },
            templateId = record.templateId,
            notes = record.notes,
            items = record.items.map { item ->
                FavouriteOutfitItem(
                    garmentId = item.garmentId,
                    role = item.role,
                    category = item.category,
                    displayNameSnapshot = item.displayNameSnapshot,
                    primaryColor = item.primaryColor
                )
            },
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        viewModelScope.launch {
            favouriteOutfitRepository.save(fav)
            statusMessage.value = "Saved '${fav.name}' to Favourite Outfits."
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    private fun defaultRoleForCategory(category: GarmentCategory): OutfitSlotRole = when (category) {
        GarmentCategory.SHIRT -> OutfitSlotRole.SHIRT
        GarmentCategory.TROUSERS -> OutfitSlotRole.TROUSERS
        GarmentCategory.BLAZER -> OutfitSlotRole.BLAZER
        GarmentCategory.SUIT -> OutfitSlotRole.SUIT_JACKET
        GarmentCategory.TIE -> OutfitSlotRole.TIE
        GarmentCategory.SWEATER -> OutfitSlotRole.SWEATER
        GarmentCategory.WAISTCOAT -> OutfitSlotRole.WAISTCOAT
        GarmentCategory.OVERCOAT -> OutfitSlotRole.OVERCOAT
        GarmentCategory.TRADITIONAL_WEAR -> OutfitSlotRole.TRADITIONAL_TOP
        GarmentCategory.SHOES -> OutfitSlotRole.SHOES
        GarmentCategory.BELT -> OutfitSlotRole.BELT
        GarmentCategory.SOCKS -> OutfitSlotRole.SOCKS
        else -> OutfitSlotRole.OTHER
    }

    class Factory(
        private val wearHistoryRepository: WearHistoryRepository,
        private val wardrobeRepository: WardrobeRepository,
        private val dressTemplateRepository: DressTemplateRepository,
        private val favouriteOutfitRepository: FavouriteOutfitRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(HistoryViewModel::class.java))
            return HistoryViewModel(
                wearHistoryRepository,
                wardrobeRepository,
                dressTemplateRepository,
                favouriteOutfitRepository
            ) as T
        }
    }
}
