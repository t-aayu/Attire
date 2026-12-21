package com.attire.wardrobe.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.DressSchedule
import com.attire.wardrobe.core.model.DressScheduleEntry
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.MultiDayPlanResult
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
import com.attire.wardrobe.data.repository.DressScheduleRepository
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.RuleCustomizationRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import com.attire.wardrobe.domain.outfit.MultiDayPlannerEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
    val dressSchedules: List<DressSchedule> = emptyList(),
    val weekStartDateIso: String = LocalDate.now().toString(),
    val pendingWeeklyPreview: MultiDayPlanResult? = null,
    val isGeneratingWeek: Boolean = false,
    val statusMessage: String? = null
)

class PlannerViewModel(
    private val outfitPlanRepository: OutfitPlanRepository,
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    private val dressTemplateRepository: DressTemplateRepository,
    private val laundryRepository: LaundryRepository,
    private val wearHistoryRepository: WearHistoryRepository,
    private val recommendationEngine: OutfitRecommendationEngine,
    private val dressScheduleRepository: DressScheduleRepository? = null,
    private val ruleCustomizationRepository: RuleCustomizationRepository? = null
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)
    private val weekStartDate = MutableStateFlow(LocalDate.now())
    private val pendingWeeklyPreview = MutableStateFlow<MultiDayPlanResult?>(null)
    private val isGeneratingWeek = MutableStateFlow(false)
    private val multiDayPlannerEngine = MultiDayPlannerEngine(recommendationEngine)

    val uiState: StateFlow<PlannerUiState> = combine(
        outfitPlanRepository.observeAll(),
        wardrobeRepository.observeActiveGarmentsWithPhotos(),
        wardrobeRepository.observeArchivedGarmentsWithPhotos(),
        dressTemplateRepository.observeActiveTemplates(),
        laundryRepository.observeAllEvents(),
        dressScheduleRepository?.observeAll() ?: MutableStateFlow<List<DressSchedule>>(emptyList()),
        weekStartDate,
        pendingWeeklyPreview,
        isGeneratingWeek,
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
        @Suppress("UNCHECKED_CAST")
        val schedules = values[5] as List<DressSchedule>
        val weekStart = values[6] as LocalDate
        val preview = values[7] as MultiDayPlanResult?
        val genWeek = values[8] as Boolean
        val msg = values[9] as String?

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
            dressSchedules = schedules,
            weekStartDateIso = weekStart.toString(),
            pendingWeeklyPreview = preview,
            isGeneratingWeek = genWeek,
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

    fun shiftWeek(deltaDays: Long) {
        weekStartDate.value = weekStartDate.value.plusDays(deltaDays)
    }

    fun toggleLockPlan(plan: OutfitPlan) {
        viewModelScope.launch {
            outfitPlanRepository.savePlan(
                plan.copy(isLocked = !plan.isLocked, updatedAtEpochMs = System.currentTimeMillis())
            )
            statusMessage.value = if (!plan.isLocked) "Locked plan for ${plan.localDateIso}." else "Unlocked plan for ${plan.localDateIso}."
        }
    }

    fun generateWeeklyPlanPreview(
        days: Int = 7,
        scheduleId: String? = null,
        regenerateUnlockedOnly: Boolean = false
    ) {
        viewModelScope.launch {
            isGeneratingWeek.value = true
            val start = weekStartDate.value
            val result = withContext(Dispatchers.Default) {
                val templates = dressTemplateRepository.observeActiveTemplates().first()
                val templatesById = templates.associateBy { it.id }
                val defaultTemplate = templates.firstOrNull { it.isDefault } ?: templates.firstOrNull()
                if (defaultTemplate == null) return@withContext null

                val schedule = scheduleId?.let { id -> dressScheduleRepository?.getById(id) }
                val slots = (0 until days.coerceIn(1, 14)).map { offset ->
                    val date = start.plusDays(offset.toLong())
                    val entry = schedule?.entries?.firstOrNull { it.dayOfWeek == date.dayOfWeek.value }
                    val tpl = entry?.templateId?.let { templatesById[it] } ?: defaultTemplate
                    DayPlanSlotConfig(
                        localDateIso = date.toString(),
                        segment = entry?.segment ?: TimeSegment.ALL_DAY,
                        template = tpl,
                        occasion = entry?.occasion
                    )
                }

                val wardrobe = wardrobeRepository.observeActiveGarmentsWithPhotos().first().map { it.garment }
                val sets = garmentSetRepository.observeAllSets().first()
                val existingPlans = outfitPlanRepository.observeAll().first()
                val wearHistory = wearHistoryRepository.observeRecentRecords(90).first()
                val events = laundryRepository.observeAllEvents().first()
                    .filter { it.actualReturnTimestampEpochMs == null }
                    .groupBy { it.garmentId }
                    .mapValues { (_, l) -> l.maxBy { it.eventTimestampEpochMs } }
                val ruleState = ruleCustomizationRepository?.getCustomizationState() ?: RuleCustomizationState()

                multiDayPlannerEngine.generatePlan(
                    request = MultiDayPlanRequest(
                        slots = slots,
                        wardrobe = wardrobe,
                        garmentSets = sets,
                        existingPlans = existingPlans,
                        actualWearHistory = wearHistory,
                        openAvailabilityEvents = events,
                        preserveLockedPlans = true,
                        preserveExistingPlans = !regenerateUnlockedOnly,
                        zoneId = ZoneId.systemDefault().id
                    ),
                    ruleCustomization = ruleState
                )
            }
            pendingWeeklyPreview.value = result
            isGeneratingWeek.value = false
            if (result == null) {
                statusMessage.value = "No active dress template available."
            }
        }
    }

    fun acceptWeeklyPreview() {
        val preview = pendingWeeklyPreview.value ?: return
        viewModelScope.launch {
            var saved = 0
            preview.candidates.forEach { c ->
                val p = c.plan
                if (p != null && !c.preservedExisting) {
                    outfitPlanRepository.savePlan(p)
                    saved++
                }
            }
            pendingWeeklyPreview.value = null
            statusMessage.value = "Saved $saved planned outfit(s) in ${preview.generationDurationMs} ms."
        }
    }

    fun discardWeeklyPreview() {
        pendingWeeklyPreview.value = null
    }

    fun saveQuickDressSchedule(name: String, weekdayTemplateIds: Map<Int, String>) {
        val repo = dressScheduleRepository ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val scheduleId = UUID.randomUUID().toString()
            val entries = weekdayTemplateIds.map { (dow, tplId) ->
                DressScheduleEntry(
                    scheduleId = scheduleId,
                    dayOfWeek = dow,
                    segment = TimeSegment.ALL_DAY,
                    templateId = tplId
                )
            }
            repo.save(
                DressSchedule(
                    id = scheduleId,
                    name = name.trim().ifBlank { "Weekly Schedule" },
                    entries = entries,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now
                )
            )
            statusMessage.value = "Saved dress schedule '${name.trim().ifBlank { "Weekly Schedule" }}'."
        }
    }

    fun deleteDressSchedule(id: String) {
        val repo = dressScheduleRepository ?: return
        viewModelScope.launch {
            repo.delete(id)
            statusMessage.value = "Dress schedule deleted."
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
        private val recommendationEngine: OutfitRecommendationEngine,
        private val dressScheduleRepository: DressScheduleRepository? = null,
        private val ruleCustomizationRepository: RuleCustomizationRepository? = null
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
                recommendationEngine,
                dressScheduleRepository,
                ruleCustomizationRepository
            ) as T
        }
    }
}
