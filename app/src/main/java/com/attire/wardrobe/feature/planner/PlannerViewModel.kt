package com.attire.wardrobe.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WearRecordSource
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

data class PlannedOutfitUi(
    val plan: OutfitPlan,
    val conflicts: List<String>
)

data class PlannerUiState(
    val upcomingPlans: List<PlannedOutfitUi> = emptyList(),
    val templates: List<DressCodeTemplate> = emptyList(),
    val activeGarments: List<GarmentWithPhotos> = emptyList(),
    val statusMessage: String? = null
)

class PlannerViewModel(
    private val outfitPlanRepository: OutfitPlanRepository,
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    private val dressTemplateRepository: DressTemplateRepository,
    private val laundryRepository: LaundryRepository,
    private val wearHistoryRepository: WearHistoryRepository,
    private val recommendationEngine: OutfitRecommendationEngine
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PlannerUiState> = combine(
        outfitPlanRepository.observeAll(),
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        wardrobeRepository.observeArchivedGarmentsWithPhotos(),
        dressTemplateRepository.observeActiveTemplates(),
        laundryRepository.observeAllEvents(),
        statusMessage
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val plans = values[0] as List<OutfitPlan>
        @Suppress("UNCHECKED_CAST")
        val active = values[1] as List<GarmentWithPhotos>
        @Suppress("UNCHECKED_CAST")
        val archived = values[2] as List<GarmentWithPhotos>
        @Suppress("UNCHECKED_CAST")
        val templates = values[3] as List<DressCodeTemplate>
        @Suppress("UNCHECKED_CAST")
        val events = values[4] as List<AvailabilityEvent>
        val msg = values[5] as String?

        val allGarmentsById = (active + archived).associate { it.garment.id to it.garment }
        val openEventsByGarment = events
            .filter { it.actualReturnTimestampEpochMs == null }
            .groupBy { it.garmentId }
            .mapValues { (_, list) -> list.maxBy { it.eventTimestampEpochMs } }

        val uiPlans = plans.map { plan ->
            PlannedOutfitUi(
                plan = plan,
                conflicts = OutfitPlanRepository.detectConflicts(plan, allGarmentsById, openEventsByGarment)
            )
        }

        PlannerUiState(
            upcomingPlans = uiPlans,
            templates = templates,
            activeGarments = active,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState()
    )

    fun createOrUpdatePlan(
        existingId: String? = null,
        localDateIso: String,
        segment: TimeSegment,
        template: DressCodeTemplate,
        occasion: String?,
        notes: String?,
        manualTempC: Double?,
        manualIsRainy: Boolean,
        manualGarmentIds: List<String>? = null
    ) {
        viewModelScope.launch {
            val state = uiState.value
            val now = System.currentTimeMillis()
            val garmentsById = state.activeGarments.associate { it.garment.id to it.garment }

            val items: List<OutfitPlanItem> = if (!manualGarmentIds.isNullOrEmpty()) {
                manualGarmentIds.distinct().mapNotNull { id ->
                    val g = garmentsById[id] ?: return@mapNotNull null
                    OutfitPlanItem(
                        garmentId = g.id,
                        role = defaultRoleForCategory(g.category),
                        category = g.category,
                        displayNameSnapshot = g.displayName,
                        primaryColor = g.primaryColor.color
                    )
                }
            } else {
                val sets = garmentSetRepository.observeAllSets().stateIn(viewModelScope).value
                val weatherCtx = if (manualTempC != null) {
                    WeatherContext(
                        effectiveTempC = manualTempC,
                        isRainy = manualIsRainy,
                        source = WeatherSource.MANUAL,
                        associatedDateIso = localDateIso
                    )
                } else {
                    null
                }
                val result = withContext(Dispatchers.Default) {
                    recommendationEngine.recommend(
                        RecommendationRequest(
                            wardrobe = garmentsById.values.toList(),
                            garmentSets = sets,
                            template = template,
                            context = OutfitContext(
                                localDateIso = localDateIso,
                                zoneId = ZoneId.systemDefault().id,
                                segment = segment,
                                templateId = template.id,
                                weather = weatherCtx
                            )
                        )
                    )
                }
                val generated = result.primaryOutfit?.outfit
                if (generated == null) {
                    statusMessage.value = result.diagnostics.firstOrNull()?.reason
                        ?: "Could not auto-generate an outfit for ${template.name}; select garments manually."
                    return@launch
                }
                generated.items.map { item ->
                    val g = garmentsById[item.garmentId]
                    OutfitPlanItem(
                        garmentId = item.garmentId,
                        role = item.role,
                        category = g?.category ?: GarmentCategory.OTHER,
                        displayNameSnapshot = item.displayNameSnapshot,
                        primaryColor = item.primaryColorSnapshot
                    )
                }
            }

            val plan = OutfitPlan(
                id = existingId ?: UUID.randomUUID().toString(),
                localDateIso = localDateIso,
                zoneId = ZoneId.systemDefault().id,
                segment = segment,
                templateId = template.id,
                templateNameSnapshot = template.name,
                occasion = occasion?.trim()?.takeIf { it.isNotEmpty() },
                notes = notes?.trim()?.takeIf { it.isNotEmpty() },
                items = items,
                manualWeatherTempC = manualTempC,
                manualWeatherIsRainy = if (manualTempC != null) manualIsRainy else null,
                createdAtEpochMs = now,
                updatedAtEpochMs = now
            )
            outfitPlanRepository.savePlan(plan)
            statusMessage.value = "Saved plan for $localDateIso (${segment.displayName})."
        }
    }

    fun confirmPlanAsWorn(plan: OutfitPlan) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val record = WearRecord(
                localDateIso = plan.localDateIso,
                zoneId = plan.zoneId,
                segment = plan.segment,
                wornAtEpochMs = now,
                templateId = plan.templateId,
                templateNameSnapshot = plan.templateNameSnapshot,
                occasion = plan.occasion,
                notes = plan.notes,
                weatherTempC = plan.manualWeatherTempC,
                source = WearRecordSource.PLANNED_CONFIRMATION,
                items = plan.items.map { item ->
                    WearItemSnapshot(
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
            val saved = wearHistoryRepository.saveWearRecord(record, deduplicateIdentical = true)
            outfitPlanRepository.markConfirmedAsWorn(plan.id, saved.id)
            statusMessage.value = "Confirmed planned outfit as worn on ${plan.localDateIso}."
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            outfitPlanRepository.deletePlan(planId)
            statusMessage.value = "Plan deleted."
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
        private val outfitPlanRepository: OutfitPlanRepository,
        private val wardrobeRepository: WardrobeRepository,
        private val garmentSetRepository: GarmentSetRepository,
        private val dressTemplateRepository: DressTemplateRepository,
        private val laundryRepository: LaundryRepository,
        private val wearHistoryRepository: WearHistoryRepository,
        private val recommendationEngine: OutfitRecommendationEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(PlannerViewModel::class.java))
            return PlannerViewModel(
                outfitPlanRepository,
                wardrobeRepository,
                garmentSetRepository,
                dressTemplateRepository,
                laundryRepository,
                wearHistoryRepository,
                recommendationEngine
            ) as T
        }
    }
}
