package com.attire.wardrobe.feature.wardrobe

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.FormalityLevel
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.core.preferences.WardrobeViewMode
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.domain.wardrobe.BrandHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class WardrobeSortOrder(val label: String) {
    RECENTLY_ADDED("Recently added"),
    RECENTLY_MODIFIED("Recently modified"),
    NAME("Name"),
    CATEGORY("Category"),
    COLOUR("Colour"),
    LEAST_RECENTLY_WORN("Least recently worn"),
    MOST_RECENTLY_WORN("Most recently worn"),
    MOST_FREQUENTLY_WORN("Most frequently worn"),
    LEAST_FREQUENTLY_WORN("Least frequently worn")
}

data class WardrobeFilterState(
    val searchQuery: String = "",
    val category: GarmentCategory? = null,
    val primaryColor: GarmentColor? = null,
    val secondaryColor: GarmentColor? = null,
    val pattern: GarmentPattern? = null,
    val warmth: GarmentWarmth? = null,
    val availability: GarmentAvailability? = null,
    val formality: FormalityLevel? = null,
    val brand: String? = null,
    val favouritesOnly: Boolean = false,
    val setId: String? = null,
    val showArchived: Boolean = false,
    val sortOrder: WardrobeSortOrder = WardrobeSortOrder.RECENTLY_ADDED
) {
    val activeFilterCount: Int
        get() = listOfNotNull(
            category,
            primaryColor,
            secondaryColor,
            pattern,
            warmth,
            availability,
            formality,
            brand,
            setId
        ).size + (if (favouritesOnly) 1 else 0) + (if (showArchived) 1 else 0)
}

data class WardrobeUiState(
    val items: List<GarmentWithPhotos> = emptyList(),
    val totalActiveCount: Int = 0,
    val sets: List<GarmentSet> = emptyList(),
    val availableBrands: List<String> = emptyList(),
    val filter: WardrobeFilterState = WardrobeFilterState(),
    val viewMode: WardrobeViewMode = WardrobeViewMode.GRID,
    val selectedIds: Set<String> = emptySet()
)

class WardrobeViewModel(
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    private val wearHistoryRepository: WearHistoryRepository,
    private val laundryRepository: LaundryRepository,
    private val preferencesRepository: AppearancePreferencesRepository,
    val photoStorageManager: PhotoStorageManager
) : ViewModel() {

    private val filterState = MutableStateFlow(WardrobeFilterState())
    private val selectedIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<WardrobeUiState> = combine(
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        wardrobeRepository.observeArchivedGarmentsWithPhotos(),
        garmentSetRepository.observeAllSets(),
        wearHistoryRepository.observeAllRecords(),
        preferencesRepository.preferencesFlow,
        filterState,
        selectedIds
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val active = values[0] as List<GarmentWithPhotos>
        @Suppress("UNCHECKED_CAST")
        val archived = values[1] as List<GarmentWithPhotos>
        @Suppress("UNCHECKED_CAST")
        val sets = values[2] as List<GarmentSet>
        @Suppress("UNCHECKED_CAST")
        val wearRecords = values[3] as List<com.attire.wardrobe.core.model.WearRecord>
        val prefs = values[4] as com.attire.wardrobe.core.preferences.AppearancePreferences
        val filter = values[5] as WardrobeFilterState
        @Suppress("UNCHECKED_CAST")
        val selected = values[6] as Set<String>

        val setNamesById = sets.associate { it.id to it.label }
        val baseList = if (filter.showArchived) archived else active
        val filtered = applyFilterAndSort(baseList, filter, setNamesById, wearRecords)
        val distinctBrands = BrandHelper.allDistinctBrands(baseList.map { it.garment })

        WardrobeUiState(
            items = filtered,
            totalActiveCount = active.size,
            sets = sets,
            availableBrands = distinctBrands,
            filter = filter,
            viewMode = prefs.wardrobeViewMode,
            selectedIds = selected
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WardrobeUiState()
    )

    fun setSearchQuery(query: String) {
        filterState.value = filterState.value.copy(searchQuery = query)
    }

    fun setCategoryFilter(category: GarmentCategory?) {
        filterState.value = filterState.value.copy(category = category)
    }

    fun updateFilter(transform: (WardrobeFilterState) -> WardrobeFilterState) {
        filterState.value = transform(filterState.value)
    }

    fun clearFilters() {
        val currentQuery = filterState.value.searchQuery
        filterState.value = WardrobeFilterState(searchQuery = currentQuery)
    }

    fun toggleViewMode() {
        val next = if (uiState.value.viewMode == WardrobeViewMode.GRID) {
            WardrobeViewMode.LIST
        } else {
            WardrobeViewMode.GRID
        }
        viewModelScope.launch {
            preferencesRepository.setWardrobeViewMode(next)
        }
    }

    fun toggleSelection(id: String) {
        val current = selectedIds.value
        selectedIds.value = if (id in current) current - id else current + id
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun toggleFavourite(id: String, currentFavourite: Boolean) {
        viewModelScope.launch {
            wardrobeRepository.toggleFavourite(id, !currentFavourite)
        }
    }

    fun updateAvailability(ids: List<String>, availability: GarmentAvailability) {
        viewModelScope.launch {
            laundryRepository.updateGarmentAvailability(ids, availability)
            clearSelection()
        }
    }

    fun duplicateGarment(id: String) {
        viewModelScope.launch {
            wardrobeRepository.duplicateGarment(id)
        }
    }

    fun archiveGarments(ids: List<String>) {
        viewModelScope.launch {
            wardrobeRepository.archiveGarments(ids)
            clearSelection()
        }
    }

    fun restoreGarment(id: String) {
        viewModelScope.launch {
            wardrobeRepository.restoreGarment(id)
        }
    }

    fun deleteGarmentsPermanently(ids: List<String>) {
        viewModelScope.launch {
            wardrobeRepository.deleteGarmentsPermanently(ids)
            clearSelection()
        }
    }

    private fun applyFilterAndSort(
        source: List<GarmentWithPhotos>,
        filter: WardrobeFilterState,
        setNamesById: Map<String, String>,
        wearRecords: List<com.attire.wardrobe.core.model.WearRecord>
    ): List<GarmentWithPhotos> {
        val query = filter.searchQuery.trim().lowercase()
        val filtered = source.filter { entry ->
            val g = entry.garment
            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                val setName = g.setId?.let { setNamesById[it] }.orEmpty()
                g.displayName.lowercase().contains(query) ||
                    g.category.displayName.lowercase().contains(query) ||
                    (g.subtype?.lowercase()?.contains(query) == true) ||
                    g.primaryColor.color.displayName.lowercase().contains(query) ||
                    (g.secondaryColor?.color?.displayName?.lowercase()?.contains(query) == true) ||
                    (g.brand?.lowercase()?.contains(query) == true) ||
                    (g.notes?.lowercase()?.contains(query) == true) ||
                    setName.lowercase().contains(query)
            }

            matchesQuery &&
                (filter.category == null || g.category == filter.category) &&
                (filter.primaryColor == null || g.primaryColor.color == filter.primaryColor) &&
                (filter.secondaryColor == null || g.secondaryColor?.color == filter.secondaryColor) &&
                (filter.pattern == null || g.pattern == filter.pattern) &&
                (filter.warmth == null || g.warmth == filter.warmth) &&
                (filter.availability == null || g.availability == filter.availability) &&
                (filter.formality == null || filter.formality in g.formalityTags) &&
                (filter.brand == null || (g.brand != null && BrandHelper.normalizeKey(g.brand) == BrandHelper.normalizeKey(filter.brand))) &&
                (!filter.favouritesOnly || g.isFavourite) &&
                (filter.setId == null || g.setId == filter.setId)
        }

        return when (filter.sortOrder) {
            WardrobeSortOrder.RECENTLY_ADDED ->
                filtered.sortedByDescending { it.garment.createdAtEpochMs }
            WardrobeSortOrder.RECENTLY_MODIFIED ->
                filtered.sortedByDescending { it.garment.updatedAtEpochMs }
            WardrobeSortOrder.NAME ->
                filtered.sortedBy { it.garment.displayName.lowercase() }
            WardrobeSortOrder.CATEGORY ->
                filtered.sortedWith(
                    compareBy({ it.garment.category.displayName }, { it.garment.displayName.lowercase() })
                )
            WardrobeSortOrder.COLOUR ->
                filtered.sortedWith(
                    compareBy({ it.garment.primaryColor.color.displayName }, { it.garment.displayName.lowercase() })
                )
            WardrobeSortOrder.LEAST_RECENTLY_WORN -> {
                val lastWornMap = buildLastWornDateMap(wearRecords)
                filtered.sortedWith(
                    compareBy<GarmentWithPhotos> { lastWornMap[it.garment.id] ?: "" }
                        .thenBy { it.garment.displayName.lowercase() }
                )
            }
            WardrobeSortOrder.MOST_RECENTLY_WORN -> {
                val lastWornMap = buildLastWornDateMap(wearRecords)
                filtered.sortedWith(
                    compareByDescending<GarmentWithPhotos> { lastWornMap[it.garment.id] ?: "" }
                        .thenBy { it.garment.displayName.lowercase() }
                )
            }
            WardrobeSortOrder.MOST_FREQUENTLY_WORN -> {
                val freqMap = buildWearCountMap(wearRecords)
                filtered.sortedWith(
                    compareByDescending<GarmentWithPhotos> { freqMap[it.garment.id] ?: 0 }
                        .thenBy { it.garment.displayName.lowercase() }
                )
            }
            WardrobeSortOrder.LEAST_FREQUENTLY_WORN -> {
                val freqMap = buildWearCountMap(wearRecords)
                filtered.sortedWith(
                    compareBy<GarmentWithPhotos> { freqMap[it.garment.id] ?: 0 }
                        .thenBy { it.garment.displayName.lowercase() }
                )
            }
        }
    }

    private fun buildLastWornDateMap(records: List<com.attire.wardrobe.core.model.WearRecord>): Map<String, String> {
        val map = HashMap<String, String>()
        for (rec in records) {
            for (item in rec.items) {
                val existing = map[item.garmentId]
                if (existing == null || rec.localDateIso > existing) {
                    map[item.garmentId] = rec.localDateIso
                }
            }
        }
        return map
    }

    private fun buildWearCountMap(records: List<com.attire.wardrobe.core.model.WearRecord>): Map<String, Int> {
        val map = HashMap<String, MutableSet<String>>()
        for (rec in records) {
            for (item in rec.items) {
                map.getOrPut(item.garmentId) { mutableSetOf() }.add(rec.localDateIso)
            }
        }
        return map.mapValues { it.value.size }
    }

    class Factory(
        private val wardrobeRepository: WardrobeRepository,
        private val garmentSetRepository: GarmentSetRepository,
        private val wearHistoryRepository: WearHistoryRepository,
        private val laundryRepository: LaundryRepository,
        private val preferencesRepository: AppearancePreferencesRepository,
        private val photoStorageManager: PhotoStorageManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(WardrobeViewModel::class.java))
            return WardrobeViewModel(
                wardrobeRepository = wardrobeRepository,
                garmentSetRepository = garmentSetRepository,
                wearHistoryRepository = wearHistoryRepository,
                laundryRepository = laundryRepository,
                preferencesRepository = preferencesRepository,
                photoStorageManager = photoStorageManager
            ) as T
        }
    }
}
