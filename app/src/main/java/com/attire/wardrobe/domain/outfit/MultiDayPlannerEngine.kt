package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.MultiDayPlanCandidate
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.MultiDayPlanResult
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.PlanConflictItem
import com.attire.wardrobe.core.model.PlanConflictSeverity
import com.attire.wardrobe.core.model.PlannedWeatherAssumption
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WearRecordSource
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/**
 * Pure Kotlin sequential multi-day outfit planner (Phase 5 Part A).
 * Reuses [OutfitRecommendationEngine] and keeps simulated planned wear strictly
 * separate from actual [WearRecord] history.
 */
class MultiDayPlannerEngine(
    private val recommendationEngine: OutfitRecommendationEngine
) {
    fun generatePlan(
        request: MultiDayPlanRequest,
        ruleCustomization: RuleCustomizationState = RuleCustomizationState(),
        tripWardrobeScopeIds: Set<String>? = null,
        packingReuseBonusByGarmentId: Map<String, Double> = emptyMap(),
        isCancelled: () -> Boolean = { false }
    ): MultiDayPlanResult {
        val startNs = System.nanoTime()

        val sortedSlots = request.slots.sortedWith(
            compareBy<DayPlanSlotConfig> { it.localDateIso }
                .thenBy { it.segment.ordinal }
        )
        val distinctDates = sortedSlots.map { it.localDateIso }.distinct()
        val wasTruncated = distinctDates.size > request.maxDaysLimit
        val allowedDates = distinctDates.take(request.maxDaysLimit).toSet()
        val boundedSlots = sortedSlots.filter { it.localDateIso in allowedDates }

        val existingBySlot = request.existingPlans.associateBy { it.localDateIso to it.segment }
        val simulatedWearRecords = request.actualWearHistory.toMutableList()
        val candidates = mutableListOf<MultiDayPlanCandidate>()

        val baseWardrobe = if (tripWardrobeScopeIds != null) {
            request.wardrobe.filter { it.id in tripWardrobeScopeIds }
        } else {
            request.wardrobe
        }

        val wardrobeById = request.wardrobe.associateBy { it.id }
        val slotCandidatesCache = mutableMapOf<Pair<String, TimeSegment>, List<OutfitPlan>>()

        for (slot in boundedSlots) {
            if (isCancelled()) break

            val existing = existingBySlot[slot.localDateIso to slot.segment]
            val shouldPreserve = existing != null && (
                (existing.isLocked && request.preserveLockedPlans) ||
                    (existing.confirmedWearRecordId != null) ||
                    (request.preserveExistingPlans && !slot.isDateOverride)
                )

            val (weather, assumption) = resolveSlotWeather(slot, request.forecastByDateSegment)

            if (shouldPreserve && existing != null) {
                candidates += MultiDayPlanCandidate(
                    slot = slot,
                    plan = existing,
                    weatherAssumption = PlannedWeatherAssumption.fromCode(existing.weatherAssumptionCode)
                        .takeIf { existing.weatherAssumptionCode != null } ?: assumption,
                    preservedExisting = true
                )
                simulatedWearRecords += planToSimulatedWearRecord(existing, request.zoneId)
                continue
            }

            val (effectiveWardrobe, conditionalIds) = prepareWardrobeForDate(
                wardrobe = baseWardrobe,
                slotDateIso = slot.localDateIso,
                openAvailabilityEvents = request.openAvailabilityEvents,
                allowConditionalLaundryReturns = request.allowConditionalLaundryReturns
            )

            val context = OutfitContext(
                localDateIso = slot.localDateIso,
                zoneId = request.zoneId,
                segment = slot.segment,
                templateId = slot.template.id,
                styleProfile = request.styleProfile,
                exposure = slot.exposure ?: request.defaultExposure,
                weather = weather,
                excludedGarmentIds = request.excludedGarmentIds,
                lockedGarmentIds = request.lockedGarmentIds,
                workingEnvironment = request.workingEnvironment,
                overcoatRemovedIndoors = request.reusabilityConfig.overcoatRemovedIndoors,
                dailyThermalPreference = slot.dailyThermalPreference,
                layeringPreference = slot.layeringPreference ?: request.defaultLayeringPreference
            )

            val recResult = recommendationEngine.recommend(
                RecommendationRequest(
                    wardrobe = effectiveWardrobe,
                    garmentSets = request.garmentSets,
                    template = slot.template,
                    context = context,
                    wearHistory = simulatedWearRecords,
                    maintenanceEvents = request.maintenanceEvents,
                    feedback = request.feedback,
                    favouriteOutfits = request.favouriteOutfits,
                    rotationConfig = request.rotationConfig,
                    reusabilityConfig = request.reusabilityConfig,
                    preferenceLearningEnabled = request.preferenceLearningEnabled,
                    ruleCustomization = ruleCustomization,
                    weatherLayerPreferences = request.weatherLayerPreferences,
                    approvedTemplates = request.approvedTemplates,
                    maxAlternatives = 4,
                    timeBudgetMs = 1500L
                )
            )

            val rankedOptions = listOfNotNull(recResult.primaryOutfit) + recResult.alternatives
            val chosen = if (packingReuseBonusByGarmentId.isEmpty() || rankedOptions.size <= 1) {
                rankedOptions.firstOrNull()
            } else {
                rankedOptions.maxByOrNull { ranked ->
                    val reuseBonus = ranked.outfit.items.sumOf { item ->
                        packingReuseBonusByGarmentId[item.garmentId] ?: 0.0
                    }
                    ranked.totalScore + reuseBonus
                }
            }

            if (chosen == null) {
                candidates += MultiDayPlanCandidate(
                    slot = slot,
                    plan = null,
                    weatherAssumption = assumption,
                    preservedExisting = false,
                    conditionalLaundryGarmentIds = conditionalIds,
                    diagnostics = recResult.diagnostics.map { it.reason }
                )
                continue
            }

            val now = System.currentTimeMillis()
            val chosenPlan = OutfitPlan(
                id = existing?.id ?: UUID.randomUUID().toString(),
                localDateIso = slot.localDateIso,
                zoneId = request.zoneId,
                segment = slot.segment,
                templateId = slot.template.id,
                templateNameSnapshot = slot.template.name,
                occasion = slot.occasion,
                notes = slot.notes,
                items = chosen.outfit.items.map { item ->
                    OutfitPlanItem(
                        garmentId = item.garmentId,
                        role = item.role,
                        category = wardrobeById[item.garmentId]?.category ?: GarmentCategory.OTHER,
                        displayNameSnapshot = item.displayNameSnapshot,
                        primaryColor = item.primaryColorSnapshot
                    )
                },
                manualWeatherTempC = weather?.effectiveTempC,
                manualWeatherIsRainy = weather?.isRainy,
                manualWeatherIsWindy = weather?.isWindy,
                isLocked = existing?.isLocked ?: false,
                weatherAssumptionCode = assumption.code,
                needsWeatherReevaluation = assumption == PlannedWeatherAssumption.UNKNOWN,
                createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                updatedAtEpochMs = now
            )

            slotCandidatesCache[slot.localDateIso to slot.segment] = rankedOptions.map { ranked ->
                chosenPlan.copy(
                    items = ranked.outfit.items.map { item ->
                        OutfitPlanItem(
                            garmentId = item.garmentId,
                            role = item.role,
                            category = wardrobeById[item.garmentId]?.category ?: GarmentCategory.OTHER,
                            displayNameSnapshot = item.displayNameSnapshot,
                            primaryColor = item.primaryColorSnapshot
                        )
                    }
                )
            }

            val usedConditional = chosenPlan.items
                .map { it.garmentId }
                .filter { it in conditionalIds }

            candidates += MultiDayPlanCandidate(
                slot = slot,
                plan = chosenPlan,
                weatherAssumption = assumption,
                preservedExisting = false,
                conditionalLaundryGarmentIds = usedConditional,
                warnings = chosen.warnings,
                score = chosen.totalScore
            )
            simulatedWearRecords += planToSimulatedWearRecord(chosenPlan, request.zoneId)
        }

        val allPlans = candidates.mapNotNull { it.plan }
        val conflicts = detectMultiDayConflicts(
            plans = allPlans,
            garmentsById = request.wardrobe.associateBy { it.id },
            openAvailabilityEvents = request.openAvailabilityEvents,
            garmentSets = request.garmentSets
        )
        val durationMs = (System.nanoTime() - startNs) / 1_000_000L

        return MultiDayPlanResult(
            candidates = candidates,
            conflicts = conflicts,
            generationDurationMs = durationMs,
            wasTruncatedToLimit = wasTruncated
        )
    }

    private fun resolveSlotWeather(
        slot: DayPlanSlotConfig,
        forecastByDateSegment: Map<Pair<String, TimeSegment>, WeatherContext>
    ): Pair<WeatherContext?, PlannedWeatherAssumption> {
        val manual = slot.manualWeather
        if (manual != null && manual.isKnown) {
            return manual to PlannedWeatherAssumption.MANUAL
        }
        val forecast = forecastByDateSegment[slot.localDateIso to slot.segment]
            ?: forecastByDateSegment[slot.localDateIso to TimeSegment.ALL_DAY]
        if (forecast != null && forecast.isKnown) {
            return forecast to PlannedWeatherAssumption.FORECAST
        }
        return null to PlannedWeatherAssumption.UNKNOWN
    }

    private fun prepareWardrobeForDate(
        wardrobe: List<Garment>,
        slotDateIso: String,
        openAvailabilityEvents: Map<String, AvailabilityEvent>,
        allowConditionalLaundryReturns: Boolean
    ): Pair<List<Garment>, List<String>> {
        if (!allowConditionalLaundryReturns) return wardrobe to emptyList()
        val slotDate = runCatching { LocalDate.parse(slotDateIso) }.getOrNull()
            ?: return wardrobe to emptyList()

        val conditionalIds = mutableListOf<String>()
        val mapped = wardrobe.map { garment ->
            if ((garment.availability == GarmentAvailability.LAUNDRY ||
                    garment.availability == GarmentAvailability.DRY_CLEANING) &&
                garment.archivedAtEpochMs == null
            ) {
                val expectedIso = openAvailabilityEvents[garment.id]?.expectedReturnDateIso
                val expectedDate = expectedIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                if (expectedDate != null && !expectedDate.isAfter(slotDate)) {
                    conditionalIds += garment.id
                    garment.copy(availability = GarmentAvailability.READY)
                } else {
                    garment
                }
            } else {
                garment
            }
        }
        return mapped to conditionalIds
    }

    private fun planToSimulatedWearRecord(plan: OutfitPlan, zoneId: String): WearRecord {
        val epochMs = runCatching {
            LocalDate.parse(plan.localDateIso)
                .atTime(9, 0)
                .atZone(ZoneId.of(zoneId))
                .toInstant()
                .toEpochMilli()
        }.getOrElse { plan.createdAtEpochMs }

        return WearRecord(
            id = "sim-${plan.id}",
            localDateIso = plan.localDateIso,
            zoneId = zoneId,
            segment = plan.segment,
            wornAtEpochMs = epochMs,
            templateId = plan.templateId,
            items = plan.items.map { item ->
                WearItemSnapshot(
                    garmentId = item.garmentId,
                    role = item.role,
                    category = item.category,
                    displayNameSnapshot = item.displayNameSnapshot,
                    primaryColor = item.primaryColor
                )
            },
            source = WearRecordSource.PLANNED_CONFIRMATION
        )
    }

    companion object {
        fun detectMultiDayConflicts(
            plans: List<OutfitPlan>,
            garmentsById: Map<String, Garment>,
            openAvailabilityEvents: Map<String, AvailabilityEvent>,
            garmentSets: List<GarmentSet> = emptyList()
        ): List<PlanConflictItem> {
            val conflicts = mutableListOf<PlanConflictItem>()
            val setById = garmentSets.associateBy { it.id }

            // 1. Overlapping same-date same-segment garment usage
            val byDateSegment = plans.groupBy { it.localDateIso to it.segment }
            for ((dateSeg, group) in byDateSegment) {
                if (group.size > 1) {
                    val seenGarments = mutableMapOf<String, String>()
                    for (plan in group) {
                        for (item in plan.items) {
                            val previousPlanId = seenGarments[item.garmentId]
                            if (previousPlanId != null && previousPlanId != plan.id) {
                                conflicts += PlanConflictItem(
                                    planId = plan.id,
                                    severity = PlanConflictSeverity.CONFIRMED_CONFLICT,
                                    message = "${item.displayNameSnapshot} is assigned to multiple overlapping plans on ${dateSeg.first} (${dateSeg.second.displayName}).",
                                    garmentId = item.garmentId
                                )
                            } else {
                                seenGarments[item.garmentId] = plan.id
                            }
                        }
                    }
                }
            }

            // 2. Per-plan availability, archive, and suit-set integrity
            for (plan in plans) {
                val planDate = runCatching { LocalDate.parse(plan.localDateIso) }.getOrNull()
                val jacketItem = plan.items.firstOrNull { it.role == OutfitSlotRole.SUIT_JACKET }
                val trouserItem = plan.items.firstOrNull { it.role == OutfitSlotRole.SUIT_TROUSERS }
                if (jacketItem != null && trouserItem != null) {
                    val jSet = garmentsById[jacketItem.garmentId]?.setId
                    val tSet = garmentsById[trouserItem.garmentId]?.setId
                    if (jSet == null || jSet != tSet || setById[jSet] == null) {
                        conflicts += PlanConflictItem(
                            planId = plan.id,
                            severity = PlanConflictSeverity.CONFIRMED_CONFLICT,
                            message = "Suit jacket and trousers on ${plan.localDateIso} no longer share a valid matching suit set."
                        )
                    }
                }

                for (item in plan.items) {
                    val garment = garmentsById[item.garmentId]
                    if (garment == null || garment.archivedAtEpochMs != null || garment.availability == GarmentAvailability.ARCHIVED) {
                        conflicts += PlanConflictItem(
                            planId = plan.id,
                            severity = PlanConflictSeverity.CONFIRMED_CONFLICT,
                            message = "${item.displayNameSnapshot} is archived or removed from wardrobe.",
                            garmentId = item.garmentId
                        )
                    } else if (garment.availability == GarmentAvailability.LAUNDRY ||
                        garment.availability == GarmentAvailability.DRY_CLEANING
                    ) {
                        val expectedIso = openAvailabilityEvents[garment.id]?.expectedReturnDateIso
                        val expectedDate = expectedIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                        val severity = if (expectedDate != null && planDate != null && !expectedDate.isAfter(planDate)) {
                            PlanConflictSeverity.POTENTIAL_AVAILABILITY
                        } else {
                            PlanConflictSeverity.CONFIRMED_CONFLICT
                        }
                        val detail = if (expectedIso != null) {
                            "${garment.displayName} is in ${garment.availability.displayName.lowercase()} (expected $expectedIso)."
                        } else {
                            "${garment.displayName} is in ${garment.availability.displayName.lowercase()} with no return date."
                        }
                        conflicts += PlanConflictItem(
                            planId = plan.id,
                            severity = severity,
                            message = detail,
                            garmentId = garment.id
                        )
                    } else if (!garment.availability.isWearableCandidate) {
                        conflicts += PlanConflictItem(
                            planId = plan.id,
                            severity = PlanConflictSeverity.CONFIRMED_CONFLICT,
                            message = "${garment.displayName} is marked ${garment.availability.displayName}.",
                            garmentId = garment.id
                        )
                    }
                }
            }
            return conflicts.distinctBy { "${it.planId}:${it.severity}:${it.garmentId}:${it.message}" }
        }
    }
}
