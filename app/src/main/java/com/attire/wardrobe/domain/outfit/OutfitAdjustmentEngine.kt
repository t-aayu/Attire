package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitAdjustmentProposal
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.WeatherLayerPreferences
import com.attire.wardrobe.domain.compatibility.HardConstraintEvaluator
import com.attire.wardrobe.domain.compatibility.OutfitRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.WeatherLayerEvaluator
import java.util.UUID

/**
 * Pure Kotlin helper for Addendum §7-8: Suggest minimal changes to an existing
 * outfit when the owner updates Quick Outfit Check preferences.
 */
object OutfitAdjustmentEngine {

    private val layerRoles = setOf(
        OutfitSlotRole.THERMAL_TOP,
        OutfitSlotRole.THERMAL_BOTTOM,
        OutfitSlotRole.SWEATER,
        OutfitSlotRole.OVERCOAT
    )

    fun proposeAdjustments(
        currentOutfit: Outfit,
        template: DressCodeTemplate,
        updatedContext: OutfitContext,
        wardrobe: List<Garment>,
        garmentSets: List<GarmentSet>,
        weatherLayerPreferences: WeatherLayerPreferences = WeatherLayerPreferences(),
        recommendationEngine: OutfitRecommendationEngine? = null
    ): OutfitAdjustmentProposal {
        val weatherEval = WeatherLayerEvaluator.evaluate(updatedContext, weatherLayerPreferences)
        val wardrobeById = wardrobe.associateBy { it.id }
        val setById = garmentSets.associateBy { it.id }
        val currentMap = currentOutfit.items.mapNotNull { item ->
            wardrobeById[item.garmentId]?.let { g -> item.role to g }
        }.toMap(LinkedHashMap())

        val slotByRole = template.slots.associateBy { it.role }
        val adjustedMap = LinkedHashMap(currentMap)
        val reasons = mutableListOf<String>()

        val eligibleForRole = { role: OutfitSlotRole ->
            val slot = slotByRole[role]
            if (slot == null || slot.requirement == SlotRequirement.PROHIBITED) {
                emptyList()
            } else {
                wardrobe.filter { g ->
                    g.archivedAtEpochMs == null &&
                        g.availability.isWearableCandidate &&
                        g.condition.isRecommendationEligible &&
                        g.id !in updatedContext.excludedGarmentIds &&
                        g.id !in adjustedMap.values.map { it.id }.toSet() &&
                        HardConstraintEvaluator.isEligibleForSlot(g, slot, template, setById)
                }.sortedByDescending { it.isFavourite }
            }
        }

        // 1. Add missing required or recommended layers permitted by the template
        val desiredLayers = (weatherEval.requiredLayers +
            if (updatedContext.layeringPreference != LayeringPreference.MINIMAL) weatherEval.recommendedLayers else emptySet())
        for (layerRole in layerRoles) {
            if (layerRole in desiredLayers && !adjustedMap.containsKey(layerRole)) {
                val candidate = eligibleForRole(layerRole).firstOrNull()
                if (candidate != null) {
                    adjustedMap[layerRole] = candidate
                    reasons += when (layerRole) {
                        OutfitSlotRole.OVERCOAT -> "Add an overcoat for cold / outdoor exposure."
                        OutfitSlotRole.SWEATER -> "Add a sweater for additional warmth."
                        OutfitSlotRole.THERMAL_TOP -> "Add upper-body thermal innerwear for cold conditions."
                        OutfitSlotRole.THERMAL_BOTTOM -> "Add lower-body thermal innerwear for cold conditions."
                        else -> "Add ${layerRole.displayName.lowercase()}."
                    }
                }
            }
        }

        // 2. Remove unnecessary optional layers when user prefers minimal or warmer/indoor
        val shouldTrimOptionalLayers = updatedContext.layeringPreference == LayeringPreference.MINIMAL ||
            (updatedContext.exposure == ExposureLevel.MOSTLY_INDOORS &&
                updatedContext.dailyThermalPreference != com.attire.wardrobe.core.model.DailyThermalPreference.COLDER_THAN_USUAL) ||
            updatedContext.dailyThermalPreference == com.attire.wardrobe.core.model.DailyThermalPreference.WARMER_THAN_USUAL

        if (shouldTrimOptionalLayers) {
            for (layerRole in layerRoles) {
                val existing = adjustedMap[layerRole] ?: continue
                val slot = slotByRole[layerRole]
                val isOptionalInTemplate = slot?.requirement == SlotRequirement.OPTIONAL
                val isRequiredByWeather = layerRole in weatherEval.requiredLayers
                val isLocked = existing.id in updatedContext.lockedGarmentIds
                val stillRecommended = layerRole in weatherEval.recommendedLayers &&
                    updatedContext.layeringPreference != LayeringPreference.MINIMAL &&
                    updatedContext.dailyThermalPreference != com.attire.wardrobe.core.model.DailyThermalPreference.WARMER_THAN_USUAL

                if (isOptionalInTemplate && !isRequiredByWeather && !isLocked && !stillRecommended) {
                    adjustedMap.remove(layerRole)
                    reasons += "Remove optional ${layerRole.displayName.lowercase()} based on your updated comfort/indoor preference."
                }
            }
        }

        val failures = HardConstraintEvaluator.validateAssignment(
            assignments = adjustedMap,
            template = template,
            context = updatedContext,
            setById = setById,
            blockedPairs = emptySet(),
            requiredWeatherLayers = weatherEval.requiredLayers
        )

        if (failures.isEmpty()) {
            val newItems = adjustedMap.entries.map { (role, g) ->
                OutfitItem(
                    garmentId = g.id,
                    role = role,
                    displayNameSnapshot = g.displayName,
                    primaryColorSnapshot = g.primaryColor.color
                )
            }
            val oldByRole = currentOutfit.items.associateBy { it.role }
            val newByRole = newItems.associateBy { it.role }

            val retained = newItems.filter { oldByRole[it.role]?.garmentId == it.garmentId }
            val added = newItems.filter { it.role !in oldByRole }
            val removed = currentOutfit.items.filter { it.role !in newByRole }
            val replaced = newItems.mapNotNull { newItem ->
                val oldItem = oldByRole[newItem.role]
                if (oldItem != null && oldItem.garmentId != newItem.garmentId) {
                    oldItem to newItem
                } else {
                    null
                }
            }

            val suggestedOutfit = currentOutfit.copy(
                id = UUID.randomUUID().toString(),
                items = newItems,
                source = OutfitSource.ENGINE_RECOMMENDED
            )
            return OutfitAdjustmentProposal(
                retainedItems = retained,
                addedItems = added,
                removedItems = removed,
                replacedItems = replaced,
                reasons = reasons.ifEmpty { listOf("Your current outfit already fits the updated preferences.") },
                requiresFullRegeneration = false,
                suggestedOutfit = suggestedOutfit
            )
        }

        // Fallback: propose full regeneration if minimal adjustment cannot satisfy constraints
        val regenResult = recommendationEngine?.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = garmentSets,
                template = template,
                context = updatedContext,
                weatherLayerPreferences = weatherLayerPreferences
            )
        )
        val regenOutfit = regenResult?.primaryOutfit?.outfit
        val oldIds = currentOutfit.items.map { it.garmentId }.toSet()
        val newItems = regenOutfit?.items.orEmpty()
        val newIds = newItems.map { it.garmentId }.toSet()

        return OutfitAdjustmentProposal(
            retainedItems = newItems.filter { it.garmentId in oldIds },
            addedItems = newItems.filter { it.garmentId !in oldIds },
            removedItems = currentOutfit.items.filter { it.garmentId !in newIds },
            replacedItems = emptyList(),
            reasons = listOfNotNull(
                failures.firstOrNull()?.reason,
                "A full outfit update is recommended to satisfy your updated preferences."
            ),
            requiresFullRegeneration = true,
            suggestedOutfit = regenOutfit
        )
    }
}
