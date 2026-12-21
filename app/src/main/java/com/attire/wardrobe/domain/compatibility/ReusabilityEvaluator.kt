package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentMaintenanceEvent
import com.attire.wardrobe.core.model.GarmentWearCounters
import com.attire.wardrobe.core.model.MaintenanceEventType
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.ReusabilityConfig
import com.attire.wardrobe.core.model.ReusabilityEvaluation
import com.attire.wardrobe.core.model.ReusabilityStatus
import com.attire.wardrobe.core.model.ShirtIroningType
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WorkingEnvironment

/**
 * Pure Kotlin garment reusability, sleeve coverage, and maintenance counter evaluator.
 * Derives actual wear counters from confirmed [WearRecord]s and [GarmentMaintenanceEvent]s.
 */
object ReusabilityEvaluator {

    fun computeAllCounters(
        garmentIds: Collection<String>,
        wearRecords: List<WearRecord>,
        maintenanceEvents: List<GarmentMaintenanceEvent>
    ): Map<String, GarmentWearCounters> {
        val eventsByGarment = maintenanceEvents.groupBy { it.garmentId }
        val wearsByGarment = HashMap<String, MutableList<WearRecord>>(garmentIds.size)
        for (record in wearRecords) {
            for (item in record.items) {
                wearsByGarment.getOrPut(item.garmentId) { mutableListOf() }.add(record)
            }
        }
        return garmentIds.associateWith { gid ->
            computeCountersFromLists(
                relevantWears = wearsByGarment[gid].orEmpty(),
                garmentEvents = eventsByGarment[gid].orEmpty()
            )
        }
    }

    fun computeCounters(
        garmentId: String,
        wearRecords: List<WearRecord>,
        maintenanceEvents: List<GarmentMaintenanceEvent>
    ): GarmentWearCounters {
        val garmentEvents = maintenanceEvents.filter { it.garmentId == garmentId }
        val relevantWears = wearRecords.filter { record -> record.items.any { it.garmentId == garmentId } }
        return computeCountersFromLists(relevantWears, garmentEvents)
    }

    private fun computeCountersFromLists(
        relevantWears: List<WearRecord>,
        garmentEvents: List<GarmentMaintenanceEvent>
    ): GarmentWearCounters {
        val lastCleaningMs = garmentEvents
            .filter { it.eventType == MaintenanceEventType.CLEANED }
            .maxOfOrNull { it.timestampEpochMs }
        val lastIroningMs = garmentEvents
            .filter {
                it.eventType == MaintenanceEventType.IRONED ||
                    (it.eventType == MaintenanceEventType.CLEANED && it.alsoMarkedPresentable)
            }
            .maxOfOrNull { it.timestampEpochMs }
        val lastInspectedMs = garmentEvents
            .filter { it.eventType == MaintenanceEventType.INSPECTED_REUSABLE }
            .maxOfOrNull { it.timestampEpochMs }

        val sortedWears = relevantWears.sortedBy { it.wornAtEpochMs }

        val lastWearMs = sortedWears.maxOfOrNull { it.wornAtEpochMs }
        val lastWornDate = sortedWears.maxByOrNull { it.localDateIso }?.localDateIso

        // Count distinct wear dates to avoid double-counting continuous same-day sessions
        val lifetimeDistinctDates = sortedWears.map { it.localDateIso }.distinct().size

        val wearsAfterClean = sortedWears.filter { lastCleaningMs == null || it.wornAtEpochMs > lastCleaningMs }
        val wearsSinceCleaning = wearsAfterClean.map { it.localDateIso }.distinct().size
        val hasDustySinceClean = wearsAfterClean.any { it.workingEnvironment == WorkingEnvironment.DUSTY_FIELD }

        val wearsAfterIron = sortedWears.filter { lastIroningMs == null || it.wornAtEpochMs > lastIroningMs }
        val wearsSinceIroning = wearsAfterIron.map { it.localDateIso }.distinct().size

        val inspectedAfterLastWear = lastInspectedMs != null && (lastWearMs == null || lastInspectedMs >= lastWearMs)

        return GarmentWearCounters(
            lifetimeWears = lifetimeDistinctDates,
            lastWornDateIso = lastWornDate,
            wearsSinceCleaning = wearsSinceCleaning,
            wearsSinceIroning = wearsSinceIroning,
            lastCleaningEpochMs = lastCleaningMs,
            lastIroningEpochMs = lastIroningMs,
            hasDustyWearSinceCleaning = hasDustySinceClean,
            inspectedReusableAfterLastWear = inspectedAfterLastWear
        )
    }

    fun hasEffectiveSleeveCoverage(
        assignments: Map<OutfitSlotRole, Garment>,
        overcoatRemovedIndoors: Boolean
    ): Boolean {
        val blazerGarment = assignments[OutfitSlotRole.BLAZER]
        val hasSleeveCoveringBlazer = blazerGarment != null &&
            blazerGarment.category != GarmentCategory.NEHRU_JACKET &&
            blazerGarment.category != GarmentCategory.WAISTCOAT
        val hasSuitJacket = assignments.containsKey(OutfitSlotRole.SUIT_JACKET)
        val hasOvercoat = assignments.containsKey(OutfitSlotRole.OVERCOAT)
        return hasSleeveCoveringBlazer || hasSuitJacket || (hasOvercoat && !overcoatRemovedIndoors)
    }

    fun hasNehruLayer(assignments: Map<OutfitSlotRole, Garment>): Boolean =
        assignments.containsKey(OutfitSlotRole.NEHRU_JACKET) ||
            assignments.containsKey(OutfitSlotRole.WAISTCOAT) ||
            assignments[OutfitSlotRole.BLAZER]?.category == GarmentCategory.NEHRU_JACKET ||
            assignments[OutfitSlotRole.TRADITIONAL_JACKET]?.category == GarmentCategory.NEHRU_JACKET

    fun evaluateShirtForCombination(
        shirt: Garment,
        counters: GarmentWearCounters,
        sleevesCovered: Boolean,
        hasNehruLayer: Boolean,
        config: ReusabilityConfig
    ): ReusabilityEvaluation {
        if (!shirt.availability.isWearableCandidate || shirt.condition == GarmentCondition.DIRTY) {
            return ReusabilityEvaluation(
                status = ReusabilityStatus.PHYSICALLY_UNAVAILABLE,
                currentWears = counters.wearsSinceIroning,
                maxAllowedWears = 0,
                remainingWears = 0,
                message = if (shirt.condition == GarmentCondition.DIRTY) {
                    "${shirt.displayName} is marked dirty."
                } else {
                    "${shirt.displayName} is ${shirt.availability.displayName.lowercase()}."
                }
            )
        }

        val maxIronWears = shirt.customMaxWearsSinceIroning ?: when {
            !sleevesCovered && !hasNehruLayer -> config.bareShirtLimit
            else -> when (shirt.shirtIroningType ?: ShirtIroningType.UNKNOWN) {
                ShirtIroningType.PERMAPRESS_NON_IRON ->
                    if (sleevesCovered) config.permapressCoveredLimit else config.permapressExposedLimit
                ShirtIroningType.REGULAR_IRON ->
                    if (sleevesCovered) config.regularCoveredLimit else config.regularExposedLimit
                ShirtIroningType.UNKNOWN ->
                    if (sleevesCovered) config.unknownCoveredLimit else config.unknownExposedLimit
            }
        }

        val current = counters.wearsSinceIroning
        val remaining = (maxIronWears - current).coerceAtLeast(0)

        if (counters.inspectedReusableAfterLastWear) {
            return ReusabilityEvaluation(
                status = ReusabilityStatus.AVAILABLE_REUSABLE,
                currentWears = current,
                maxAllowedWears = maxIronWears,
                remainingWears = remaining.coerceAtLeast(1),
                message = "Marked reusable after inspection."
            )
        }

        if (shirt.customMaxWearsSinceCleaning != null && counters.wearsSinceCleaning >= shirt.customMaxWearsSinceCleaning) {
            return ReusabilityEvaluation(
                status = ReusabilityStatus.REQUIRES_CLEANING,
                currentWears = counters.wearsSinceCleaning,
                maxAllowedWears = shirt.customMaxWearsSinceCleaning,
                remainingWears = 0,
                message = "${shirt.displayName} has reached its cleaning limit (${counters.wearsSinceCleaning}/${shirt.customMaxWearsSinceCleaning})."
            )
        }

        if (current >= maxIronWears || shirt.condition == GarmentCondition.NEEDS_IRONING) {
            val status = if (!sleevesCovered && hasNehruLayer) {
                ReusabilityStatus.NOT_RECOMMENDED_FOR_LAYER
            } else {
                ReusabilityStatus.REQUIRES_IRONING
            }
            val reason = if (!sleevesCovered && hasNehruLayer) {
                "${shirt.displayName} needs ironing for exposed-sleeve Nehru Jacket wear ($current/$maxIronWears)."
            } else {
                "${shirt.displayName} may need ironing ($current/$maxIronWears wears)."
            }
            return ReusabilityEvaluation(
                status = status,
                currentWears = current,
                maxAllowedWears = maxIronWears,
                remainingWears = 0,
                message = reason
            )
        }

        val status = if ((shirt.shirtIroningType ?: ShirtIroningType.UNKNOWN) == ShirtIroningType.UNKNOWN) {
            ReusabilityStatus.INSUFFICIENT_INFO
        } else {
            ReusabilityStatus.AVAILABLE_REUSABLE
        }
        return ReusabilityEvaluation(
            status = status,
            currentWears = current,
            maxAllowedWears = maxIronWears,
            remainingWears = remaining
        )
    }

    /**
     * Trousers remain eligible unless manually marked DIRTY or physically unavailable.
     * Automatic environment-based trouser exhaustion is withdrawn per owner decision.
     */
    fun evaluateTrousers(
        trousers: Garment,
        counters: GarmentWearCounters,
        environment: WorkingEnvironment = WorkingEnvironment.NORMAL_MIXED,
        config: ReusabilityConfig = ReusabilityConfig()
    ): ReusabilityEvaluation {
        if (!trousers.availability.isWearableCandidate || trousers.condition == GarmentCondition.DIRTY) {
            return ReusabilityEvaluation(
                status = ReusabilityStatus.PHYSICALLY_UNAVAILABLE,
                currentWears = counters.wearsSinceCleaning,
                maxAllowedWears = 0,
                remainingWears = 0,
                message = if (trousers.condition == GarmentCondition.DIRTY) {
                    "${trousers.displayName} is marked dirty."
                } else {
                    "${trousers.displayName} is ${trousers.availability.displayName.lowercase()}."
                }
            )
        }

        return ReusabilityEvaluation(
            status = ReusabilityStatus.AVAILABLE_REUSABLE,
            currentWears = counters.wearsSinceCleaning,
            maxAllowedWears = Int.MAX_VALUE,
            remainingWears = Int.MAX_VALUE
        )
    }

    data class SoftReuseResult(
        val softPenalty: Double,
        val warnings: List<String>
    )

    fun evaluateCombinationSoft(
        assignments: Map<OutfitSlotRole, Garment>,
        countersByGarmentId: Map<String, GarmentWearCounters>,
        overcoatRemovedIndoors: Boolean,
        config: ReusabilityConfig
    ): SoftReuseResult {
        if (!config.enabled) return SoftReuseResult(0.0, emptyList())
        val warnings = mutableListOf<String>()
        var penalty = 0.0
        val sleevesCovered = hasEffectiveSleeveCoverage(assignments, overcoatRemovedIndoors)
        val nehruLayer = hasNehruLayer(assignments)

        val shirt = assignments[OutfitSlotRole.SHIRT]
        if (shirt != null) {
            val counters = countersByGarmentId[shirt.id] ?: GarmentWearCounters()
            val eval = evaluateShirtForCombination(shirt, counters, sleevesCovered, nehruLayer, config)
            if (eval.status == ReusabilityStatus.REQUIRES_IRONING ||
                eval.status == ReusabilityStatus.NOT_RECOMMENDED_FOR_LAYER ||
                eval.status == ReusabilityStatus.REQUIRES_CLEANING
            ) {
                penalty += 12.0
                eval.message?.let { warnings += it }
            }
        }
        return SoftReuseResult(penalty, warnings)
    }

    fun isCombinationReusable(
        assignments: Map<OutfitSlotRole, Garment>,
        countersByGarmentId: Map<String, GarmentWearCounters>,
        environment: WorkingEnvironment,
        overcoatRemovedIndoors: Boolean,
        config: ReusabilityConfig
    ): Pair<Boolean, List<String>> {
        if (!config.enabled) return true to emptyList()
        val warnings = mutableListOf<String>()
        val sleevesCovered = hasEffectiveSleeveCoverage(assignments, overcoatRemovedIndoors)
        val nehruLayer = hasNehruLayer(assignments)

        val shirt = assignments[OutfitSlotRole.SHIRT]
        if (shirt != null) {
            val counters = countersByGarmentId[shirt.id] ?: GarmentWearCounters()
            val eval = evaluateShirtForCombination(shirt, counters, sleevesCovered, nehruLayer, config)
            if (eval.status == ReusabilityStatus.REQUIRES_IRONING ||
                eval.status == ReusabilityStatus.NOT_RECOMMENDED_FOR_LAYER ||
                eval.status == ReusabilityStatus.REQUIRES_CLEANING
            ) {
                eval.message?.let { warnings += it }
                return false to warnings
            }
        }

        val trousers = assignments[OutfitSlotRole.TROUSERS] ?: assignments[OutfitSlotRole.SUIT_TROUSERS]
        if (trousers != null) {
            val counters = countersByGarmentId[trousers.id] ?: GarmentWearCounters()
            val eval = evaluateTrousers(trousers, counters, environment, config)
            if (eval.status == ReusabilityStatus.REQUIRES_CLEANING) {
                eval.message?.let { warnings += it }
                return false to warnings
            }
        }

        return true to warnings
    }
}
