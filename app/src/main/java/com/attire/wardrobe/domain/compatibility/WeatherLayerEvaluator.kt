package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.DailyThermalPreference
import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.LayerRuleMode
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.WeatherLayerPreferences

/**
 * Pure Kotlin evaluator for simplified weather-to-structure selection (Redesign §6, §9, §10 & Addendum §5-6).
 * Determines seasonal classification and recommended/required layering roles without
 * favouring ordinary shirts/trousers by warmth rating or double-counting wind.
 */
object WeatherLayerEvaluator {

    data class Evaluation(
        val weatherUsed: Boolean,
        val effectiveComfortTempC: Double?,
        val resolvedSeason: SeasonalClassification?,
        val requiredLayers: Set<OutfitSlotRole>,
        val recommendedLayers: Set<OutfitSlotRole>,
        val explanations: List<String>,
        val hasWideDailySwing: Boolean
    )

    fun evaluate(
        context: OutfitContext,
        prefs: WeatherLayerPreferences
    ): Evaluation {
        val weather = context.weather
        val rawTemp = weather?.takeIf { it.isKnown }?.let {
            it.feelsLikeMinC ?: it.effectiveTempC ?: it.ambientTempC
        }

        val coldOffset = when (context.coldTolerance) {
            ColdTolerance.FEEL_COLD_EASILY -> -2.0
            ColdTolerance.NORMAL -> 0.0
            ColdTolerance.TOLERATE_COLD_WELL -> 2.0
        }
        val dailyOffset = context.dailyThermalPreference.tempOffsetC
        val exposureOffset = when (context.exposure) {
            ExposureLevel.MOSTLY_INDOORS -> 1.5
            ExposureLevel.MIXED -> 0.0
            ExposureLevel.PROLONGED_OUTDOORS -> -1.5
        }

        val comfortTemp = rawTemp?.let { it + coldOffset + dailyOffset + exposureOffset }
        val resolvedSeason = context.manualSeasonOverride ?: comfortTemp?.let { prefs.classify(it) }

        val tempSwing = if (weather?.minTempC != null && weather.maxTempC != null) {
            (weather.maxTempC - weather.minTempC) >= 8.0
        } else {
            false
        }

        val required = linkedSetOf<OutfitSlotRole>()
        val recommended = linkedSetOf<OutfitSlotRole>()
        val explanations = mutableListOf<String>()

        if (context.dailyThermalPreference == DailyThermalPreference.COLDER_THAN_USUAL) {
            explanations += "You indicated that you are feeling colder than usual."
        } else if (context.dailyThermalPreference == DailyThermalPreference.WARMER_THAN_USUAL) {
            explanations += "You indicated that you are feeling warmer than usual."
        }

        if (comfortTemp != null) {
            // Sweater or thermal below threshold
            if (comfortTemp < prefs.sweaterOrThermalBelowC) {
                when (prefs.sweaterRule) {
                    LayerRuleMode.REQUIRED -> required += OutfitSlotRole.SWEATER
                    LayerRuleMode.RECOMMENDED -> recommended += OutfitSlotRole.SWEATER
                    LayerRuleMode.OPTIONAL -> Unit
                }
            }

            // Upper thermal below threshold
            if (comfortTemp < prefs.upperThermalBelowC) {
                when (prefs.upperThermalRule) {
                    LayerRuleMode.REQUIRED -> required += OutfitSlotRole.THERMAL_TOP
                    LayerRuleMode.RECOMMENDED -> recommended += OutfitSlotRole.THERMAL_TOP
                    LayerRuleMode.OPTIONAL -> Unit
                }
            }

            // Lower thermal below threshold
            if (comfortTemp < prefs.lowerThermalBelowC) {
                when (prefs.lowerThermalRule) {
                    LayerRuleMode.REQUIRED -> required += OutfitSlotRole.THERMAL_BOTTOM
                    LayerRuleMode.RECOMMENDED -> recommended += OutfitSlotRole.THERMAL_BOTTOM
                    LayerRuleMode.OPTIONAL -> Unit
                }
            }

            // Overcoat below threshold (+ optional outdoor requirement)
            val outdoorMet = !prefs.overcoatRequiresOutdoor || context.exposure != ExposureLevel.MOSTLY_INDOORS
            if (comfortTemp < prefs.overcoatBelowC && outdoorMet) {
                when (prefs.overcoatRule) {
                    LayerRuleMode.REQUIRED -> required += OutfitSlotRole.OVERCOAT
                    LayerRuleMode.RECOMMENDED -> recommended += OutfitSlotRole.OVERCOAT
                    LayerRuleMode.OPTIONAL -> Unit
                }
            }
        }

        // Layering preference adjustments (bounded, never overrides REQUIRED dress or weather rules)
        when (context.layeringPreference) {
            LayeringPreference.MINIMAL -> {
                recommended.clear()
                if (context.exposure == ExposureLevel.MOSTLY_INDOORS) {
                    explanations += "Keeping layers minimal for mostly indoor wear."
                }
            }
            LayeringPreference.REMOVABLE -> {
                if (tempSwing) {
                    explanations += "Removable layers are useful because temperatures vary across the day."
                }
            }
            LayeringPreference.WARMTH_PRIORITY -> {
                if (resolvedSeason == SeasonalClassification.LIGHT_WINTER || resolvedSeason == SeasonalClassification.WINTER) {
                    recommended += OutfitSlotRole.SWEATER
                    if (context.exposure == ExposureLevel.PROLONGED_OUTDOORS) {
                        recommended += OutfitSlotRole.OVERCOAT
                    }
                }
            }
        }

        if (OutfitSlotRole.OVERCOAT in required || OutfitSlotRole.OVERCOAT in recommended) {
            if (context.exposure == ExposureLevel.PROLONGED_OUTDOORS) {
                explanations += "An overcoat is recommended for your open-air / outdoor exposure."
            }
        }
        if (OutfitSlotRole.THERMAL_TOP in required || OutfitSlotRole.THERMAL_TOP in recommended) {
            explanations += "Cold conditions: thermal innerwear recommended."
        }
        if (context.exposure == ExposureLevel.MOSTLY_INDOORS &&
            OutfitSlotRole.SWEATER !in required &&
            (resolvedSeason == SeasonalClassification.LIGHT_WINTER)
        ) {
            explanations += "A sweater is optional because you will be mostly indoors."
        }

        return Evaluation(
            weatherUsed = rawTemp != null,
            effectiveComfortTempC = comfortTemp,
            resolvedSeason = resolvedSeason,
            requiredLayers = required,
            recommendedLayers = recommended,
            explanations = explanations.distinct(),
            hasWideDailySwing = tempSwing
        )
    }

    /**
     * Checks whether [template] can accommodate every required weather layer
     * (either as a MANDATORY or OPTIONAL slot, or via approvedWeatherLayers).
     */
    fun supportsRequiredLayers(
        template: DressCodeTemplate,
        requiredLayers: Set<OutfitSlotRole>
    ): Boolean {
        if (requiredLayers.isEmpty()) return true
        val activeRoles = template.slots
            .filter { it.requirement != SlotRequirement.PROHIBITED }
            .map { it.role }
            .toSet() + template.approvedWeatherLayers
        return requiredLayers.all { it in activeRoles }
    }

    /**
     * Filters and orders approved templates by weather/season/layering suitability.
     * Always puts the explicitly requested template first if it is feasible, or
     * selects the best matching approved template when multiple are provided.
     */
    fun rankTemplatesForContext(
        requestedTemplate: DressCodeTemplate,
        approvedTemplates: List<DressCodeTemplate>,
        context: OutfitContext,
        weatherEval: Evaluation
    ): List<DressCodeTemplate> {
        val pool = if (approvedTemplates.isNotEmpty()) {
            approvedTemplates.filter { it.isEnabled && !it.isArchived }
        } else {
            listOf(requestedTemplate).filter { it.isEnabled && !it.isArchived }
        }
        if (pool.isEmpty()) return emptyList()

        // Scope to same dressCodeKind when an Academy or special profile is requested
        val sameKind = pool.filter { template ->
            if (requestedTemplate.dressCodeKind.isAcademyProfile ||
                requestedTemplate.dressCodeKind == DressCodeKind.PHYSICAL_TRAINING
            ) {
                template.dressCodeKind == requestedTemplate.dressCodeKind
            } else {
                template.id == requestedTemplate.id ||
                    template.dressCodeKind == requestedTemplate.dressCodeKind ||
                    requestedTemplate.associatedDressCodes.any { it in template.associatedDressCodes }
            }
        }.ifEmpty { listOf(requestedTemplate) }

        val season = weatherEval.resolvedSeason
        return sameKind.sortedWith(
            compareByDescending<DressCodeTemplate> { it.id == requestedTemplate.id }
                .thenByDescending { supportsRequiredLayers(it, weatherEval.requiredLayers) }
                .thenByDescending { season == null || season in it.suitableSeasons }
                .thenByDescending { template ->
                    val roles = template.slots.filter { s -> s.requirement != SlotRequirement.PROHIBITED }.map { s -> s.role }.toSet()
                    weatherEval.recommendedLayers.count { it in roles }
                }
                .thenBy { template ->
                    if (context.layeringPreference == LayeringPreference.MINIMAL) {
                        template.slots.count { it.requirement == SlotRequirement.MANDATORY }
                    } else {
                        0
                    }
                }
        )
    }
}
