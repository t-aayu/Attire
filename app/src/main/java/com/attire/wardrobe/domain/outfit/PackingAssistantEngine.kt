package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.PackingItem
import com.attire.wardrobe.core.model.PackingStyle
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.Trip
import com.attire.wardrobe.core.model.TripActivity
import com.attire.wardrobe.core.model.TripLaundryAssumption
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import java.time.LocalDate
import java.util.UUID

data class PackingGenerationResult(
    val plannedActivities: List<TripActivity>,
    val generatedPlans: List<OutfitPlan>,
    val packingItems: List<PackingItem>,
    val diagnostics: List<String>
)

/**
 * Pure Kotlin packing assistant (Phase 5 Part B).
 * Reuses [MultiDayPlannerEngine] and deduplicates physical garments into an editable checklist.
 */
class PackingAssistantEngine(
    private val multiDayPlannerEngine: MultiDayPlannerEngine
) {
    fun generateTripPlanAndPackingList(
        trip: Trip,
        activities: List<TripActivity>,
        templatesById: Map<String, DressCodeTemplate>,
        fallbackTemplate: DressCodeTemplate,
        wardrobe: List<Garment>,
        garmentSets: List<GarmentSet>,
        openAvailabilityEvents: Map<String, AvailabilityEvent> = emptyMap(),
        forecastByDateSegment: Map<Pair<String, TimeSegment>, WeatherContext> = emptyMap(),
        ruleCustomization: RuleCustomizationState = RuleCustomizationState(),
        zoneId: String = "UTC"
    ): PackingGenerationResult {
        val effectiveActivities = if (activities.isNotEmpty()) {
            activities.sortedWith(compareBy({ it.localDateIso }, { it.segment.ordinal }))
        } else {
            buildDefaultTripActivities(trip, fallbackTemplate.id)
        }

        val tripWeather = trip.expectedTempC?.let { tempC ->
            WeatherContext(
                effectiveTempC = tempC,
                isRainy = trip.expectedIsRainy,
                source = WeatherSource.MANUAL
            )
        }

        val slots = effectiveActivities.map { activity ->
            val template = templatesById[activity.templateId] ?: fallbackTemplate
            DayPlanSlotConfig(
                localDateIso = activity.localDateIso,
                segment = activity.segment,
                template = template,
                occasion = activity.title,
                notes = activity.notes,
                manualWeather = tripWeather
            )
        }

        // Incremental pass: reuse garments already selected in earlier trip days according to PackingStyle
        val reuseBonusMap = mutableMapOf<String, Double>()
        val shoeLimit = trip.maxShoes
        val accumulatedPlans = mutableListOf<OutfitPlan>()
        val diagnostics = mutableListOf<String>()
        val updatedActivities = mutableListOf<TripActivity>()

        val multiDayResult = multiDayPlannerEngine.generatePlan(
            request = MultiDayPlanRequest(
                slots = slots,
                wardrobe = wardrobe.filter { it.id !in trip.excludedGarmentIds },
                garmentSets = garmentSets,
                openAvailabilityEvents = openAvailabilityEvents,
                forecastByDateSegment = forecastByDateSegment,
                excludedGarmentIds = trip.excludedGarmentIds,
                lockedGarmentIds = trip.alwaysIncludeGarmentIds,
                allowConditionalLaundryReturns = trip.laundryAssumption == TripLaundryAssumption.LAUNDRY_AVAILABLE,
                zoneId = zoneId,
                maxDaysLimit = 14
            ),
            ruleCustomization = ruleCustomization,
            packingReuseBonusByGarmentId = reuseBonusMap
        )

        multiDayResult.candidates.forEachIndexed { index, candidate ->
            val activity = effectiveActivities[index]
            val plan = candidate.plan
            if (plan != null) {
                val taggedPlan = plan.copy(tripId = trip.id)
                accumulatedPlans += taggedPlan
                updatedActivities += activity.copy(plannedOutfitId = taggedPlan.id)
                taggedPlan.items.forEach { item ->
                    val bonus = when {
                        item.category in setOf(
                            GarmentCategory.BLAZER,
                            GarmentCategory.SUIT,
                            GarmentCategory.OVERCOAT
                        ) && trip.preferReusableOuterwear -> trip.packingStyle.reuseBonus + 8.0
                        item.category == GarmentCategory.SHIRT &&
                            trip.laundryAssumption == TripLaundryAssumption.NO_LAUNDRY -> 0.0
                        else -> trip.packingStyle.reuseBonus
                    }
                    reuseBonusMap[item.garmentId] = bonus
                }
            } else {
                updatedActivities += activity
                diagnostics += candidate.diagnostics
            }
        }

        // Consolidate unique physical garments
        val useCounts = mutableMapOf<String, Int>()
        val garmentsById = wardrobe.associateBy { it.id }
        for (plan in accumulatedPlans) {
            for (item in plan.items) {
                useCounts[item.garmentId] = (useCounts[item.garmentId] ?: 0) + 1
            }
        }

        // Always-include garments
        for (alwaysId in trip.alwaysIncludeGarmentIds) {
            if (alwaysId in garmentsById && alwaysId !in useCounts) {
                useCounts[alwaysId] = 1
            }
        }

        // Respect maxShoes if configured
        val filteredGarmentIds = if (shoeLimit != null && shoeLimit > 0) {
            val shoeIds = useCounts.keys
                .filter { garmentsById[it]?.category == GarmentCategory.SHOES }
                .sortedByDescending { useCounts[it] ?: 0 }
                .take(shoeLimit)
                .toSet()
            useCounts.keys.filter { id ->
                garmentsById[id]?.category != GarmentCategory.SHOES || id in shoeIds
            }
        } else {
            useCounts.keys.toList()
        }

        val packingItems = mutableListOf<PackingItem>()
        for (garmentId in filteredGarmentIds) {
            val garment = garmentsById[garmentId] ?: continue
            packingItems += PackingItem(
                id = UUID.randomUUID().toString(),
                tripId = trip.id,
                garmentId = garment.id,
                categoryCode = garment.category.code,
                plannedUseCount = useCounts[garmentId] ?: 1,
                isPacked = false,
                isBackup = false
            )
        }

        // Optional warm layer if requested and none packed yet
        if (trip.includeWarmLayers) {
            val hasLayer = packingItems.any { item ->
                val cat = GarmentCategory.fromCode(item.categoryCode)
                cat == GarmentCategory.SWEATER || cat == GarmentCategory.OVERCOAT
            }
            if (!hasLayer) {
                val warmLayer = wardrobe.firstOrNull {
                    it.archivedAtEpochMs == null &&
                        it.availability.isWearableCandidate &&
                        it.id !in trip.excludedGarmentIds &&
                        (it.category == GarmentCategory.SWEATER || it.category == GarmentCategory.OVERCOAT)
                }
                if (warmLayer != null) {
                    packingItems += PackingItem(
                        id = UUID.randomUUID().toString(),
                        tripId = trip.id,
                        garmentId = warmLayer.id,
                        categoryCode = warmLayer.category.code,
                        plannedUseCount = 0,
                        isPacked = false,
                        isBackup = true,
                        notes = "Optional warm layer"
                    )
                }
            }
        }

        // Optional backup shirt if requested
        if (trip.includeBackupClothing) {
            val packedIds = packingItems.mapNotNull { it.garmentId }.toSet()
            val backupShirt = wardrobe.firstOrNull {
                it.archivedAtEpochMs == null &&
                    it.availability.isWearableCandidate &&
                    it.id !in packedIds &&
                    it.id !in trip.excludedGarmentIds &&
                    it.category == GarmentCategory.SHIRT
            }
            if (backupShirt != null) {
                packingItems += PackingItem(
                    id = UUID.randomUUID().toString(),
                    tripId = trip.id,
                    garmentId = backupShirt.id,
                    categoryCode = backupShirt.category.code,
                    plannedUseCount = 0,
                    isPacked = false,
                    isBackup = true,
                    notes = "Backup shirt"
                )
            }
        }

        return PackingGenerationResult(
            plannedActivities = updatedActivities,
            generatedPlans = accumulatedPlans,
            packingItems = packingItems.sortedWith(compareBy({ it.categoryCode }, { it.isBackup })),
            diagnostics = diagnostics.distinct()
        )
    }

    private fun buildDefaultTripActivities(trip: Trip, templateId: String): List<TripActivity> {
        val start = runCatching { LocalDate.parse(trip.startDateIso) }.getOrNull() ?: return emptyList()
        val end = runCatching { LocalDate.parse(trip.endDateIso) }.getOrNull() ?: start
        val list = mutableListOf<TripActivity>()
        var cursor = start
        var dayNum = 1
        while (!cursor.isAfter(end) && dayNum <= 14) {
            list += TripActivity(
                tripId = trip.id,
                localDateIso = cursor.toString(),
                segment = TimeSegment.ALL_DAY,
                title = "Day $dayNum — ${trip.purpose ?: trip.name}",
                templateId = trip.defaultTemplateId ?: templateId
            )
            cursor = cursor.plusDays(1)
            dayNum++
        }
        return list
    }

    companion object {
        fun exportChecklistText(
            trip: Trip,
            items: List<PackingItem>,
            garmentsById: Map<String, Garment>,
            markdown: Boolean = false
        ): String {
            val sb = StringBuilder()
            if (markdown) {
                sb.appendLine("# ${trip.name} — Packing Checklist")
                sb.appendLine("**Destination:** ${trip.destination}  ")
                sb.appendLine("**Dates:** ${trip.startDateIso} to ${trip.endDateIso}")
                sb.appendLine()
            } else {
                sb.appendLine("${trip.name} — Packing Checklist")
                sb.appendLine("Destination: ${trip.destination}")
                sb.appendLine("Dates: ${trip.startDateIso} to ${trip.endDateIso}")
                sb.appendLine()
            }

            val grouped = items.groupBy { GarmentCategory.fromCode(it.categoryCode) }
            for ((category, group) in grouped) {
                if (markdown) {
                    sb.appendLine("## ${category.displayName}")
                } else {
                    sb.appendLine("${category.displayName}:")
                }
                for (item in group) {
                    val label = item.garmentId?.let { garmentsById[it]?.displayName }
                        ?: item.manualLabel
                        ?: "Item"
                    val check = if (item.isPacked) "[x]" else "[ ]"
                    val uses = if (item.plannedUseCount > 0) " (used in ${item.plannedUseCount} outfit${if (item.plannedUseCount == 1) "" else "s"})" else if (item.isBackup) " (backup)" else ""
                    val prefix = if (markdown) "- $check" else "  $check"
                    sb.appendLine("$prefix $label$uses")
                }
                sb.appendLine()
            }
            return sb.toString().trimEnd()
        }
    }
}
