package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColorFamily
import com.attire.wardrobe.core.model.ColorLightness
import com.attire.wardrobe.core.model.DailyThermalPreference
import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.WeatherContext
import kotlin.math.abs

/**
 * Evaluates soft fashion rules R08-R38 and computes component scores (0-100)
 * plus grounded explanations and warnings.
 */
object StyleAndWeatherEvaluator {

    data class EvaluationOutput(
        val totalScore: Double,
        val componentScores: ComponentScores,
        val explanations: List<String>,
        val warnings: List<String>,
        val triggeredRuleIds: List<String>,
        val lowStyleConfidence: Boolean,
        val weatherUsed: Boolean
    )

    fun evaluate(
        assignments: Map<OutfitSlotRole, Garment>,
        context: OutfitContext,
        weights: ScoringWeights,
        historySnapshot: HistoryAndPreferenceEvaluator.HistorySnapshot? = null,
        ruleCustomization: RuleCustomizationState = RuleCustomizationState(),
        dressCodeKind: DressCodeKind = DressCodeKind.GENERAL
    ): EvaluationOutput {
        val explanations = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val triggered = mutableListOf<String>()

        val isMatchingSet = isLinkedMatchingSet(assignments)
        val profile = context.styleProfile

        val completeSuit = assignments[OutfitSlotRole.COMPLETE_SUIT]
        val shirt = assignments[OutfitSlotRole.SHIRT] ?: assignments[OutfitSlotRole.TRADITIONAL_TOP]
        val trousers = completeSuit
            ?: assignments[OutfitSlotRole.SUIT_TROUSERS]
            ?: assignments[OutfitSlotRole.TROUSERS]
            ?: assignments[OutfitSlotRole.TRADITIONAL_BOTTOM]
        val jacket = completeSuit
            ?: assignments[OutfitSlotRole.SUIT_JACKET]
            ?: assignments[OutfitSlotRole.BLAZER]
            ?: assignments[OutfitSlotRole.TRADITIONAL_JACKET]
            ?: assignments[OutfitSlotRole.NEHRU_JACKET]
            ?: assignments[OutfitSlotRole.WAISTCOAT]
        val tie = assignments[OutfitSlotRole.TIE]
        val shoes = assignments[OutfitSlotRole.SHOES]
        val belt = assignments[OutfitSlotRole.BELT]
        val sweater = assignments[OutfitSlotRole.SWEATER]
        val overcoat = assignments[OutfitSlotRole.OVERCOAT]

        // --- 1. Colour Score (R08-R18, R29-R30) ---
        var colourScore = 70.0
        var hasKnownColourRule = false

        // R08: Light shirt with dark jacket
        if (ruleCustomization.isRuleEnabled("R08") &&
            shirt != null && jacket != null &&
            shirt.primaryColor.color.lightness == ColorLightness.LIGHT &&
            jacket.primaryColor.color.lightness == ColorLightness.DARK &&
            profile != StyleProfile.RELAXED
        ) {
            colourScore += 5.0
            triggered += "R08"
            hasKnownColourRule = true
            explanations += "${shirt.primaryColor.color.displayName} shirt pairs cleanly with the ${jacket.primaryColor.color.displayName.lowercase()} jacket."
        }

        // R09 & R12: Jacket-trouser separates (bypass for matching suits)
        var r09Applied = 0
        if (!isMatchingSet && jacket != null && trousers != null) {
            val matrix = ruleCustomization.jacketAndTrousers(
                jacket.primaryColor.color,
                trousers.primaryColor.color
            )
            if (ruleCustomization.isRuleEnabled("R09") && matrix != MatrixRating.NEUTRAL) {
                r09Applied = matrix.points
                colourScore += matrix.points
                triggered += "R09"
                hasKnownColourRule = true
                if (matrix == MatrixRating.PREFERRED) {
                    explanations += "${trousers.primaryColor.color.displayName} trousers complement the ${jacket.primaryColor.color.displayName.lowercase()} jacket."
                }
            }
            // R12: Near-match separates with identical broad colour code (do not stack with negative R09)
            if (ruleCustomization.isRuleEnabled("R12") &&
                jacket.primaryColor.color.isKnownPaletteColor &&
                jacket.primaryColor.color == trousers.primaryColor.color
            ) {
                if (r09Applied < 0) {
                    // Use worse only: both are -10, so no extra subtraction
                    triggered += "R12"
                } else {
                    colourScore -= 10.0
                    triggered += "R12"
                }
                hasKnownColourRule = true
                warnings += "Jacket and trousers share a similar colour without being linked as a suit."
            }
        } else if (isMatchingSet && jacket != null && trousers != null) {
            explanations += "Matching jacket and trousers satisfy the coordinated suit requirement."
            hasKnownColourRule = true
        }

        // R10: Shirt-tie matrix
        if (ruleCustomization.isRuleEnabled("R10") && shirt != null && tie != null) {
            val matrix = ruleCustomization.shirtAndTie(shirt.primaryColor.color, tie.primaryColor.color)
            if (matrix != MatrixRating.NEUTRAL) {
                colourScore += matrix.points
                triggered += "R10"
                hasKnownColourRule = true
                if (matrix == MatrixRating.PREFERRED) {
                    explanations += "${tie.primaryColor.color.displayName} tie coordinates well with the ${shirt.primaryColor.color.displayName.lowercase()} shirt."
                }
            }
        }

        // R11: Trouser-shoe matrix
        if (ruleCustomization.isRuleEnabled("R11") && trousers != null && shoes != null) {
            val matrix = ruleCustomization.trousersAndShoes(trousers.primaryColor.color, shoes.primaryColor.color)
            if (matrix != MatrixRating.NEUTRAL) {
                colourScore += matrix.points
                triggered += "R11"
                hasKnownColourRule = true
            }
        }

        // R13 & R14: Belt and shoes family coordination
        if (belt != null && shoes != null &&
            belt.primaryColor.color.isKnownPaletteColor &&
            shoes.primaryColor.color.isKnownPaletteColor
        ) {
            hasKnownColourRule = true
            if (belt.primaryColor.color.family == shoes.primaryColor.color.family) {
                colourScore += 5.0
                triggered += "R13"
            } else {
                colourScore -= 5.0
                triggered += "R14"
            }
        }

        // R15 & R16: Neutral foundation & competing accents
        val upperGarments = listOfNotNull(shirt, jacket, tie, sweater, overcoat)
        val hasNeutralFoundation = listOfNotNull(shirt, trousers, jacket).any {
            it.primaryColor.color in setOf(
                GarmentColor.WHITE,
                GarmentColor.LIGHT_GREY,
                GarmentColor.DARK_GREY,
                GarmentColor.BLACK,
                GarmentColor.NAVY,
                GarmentColor.CREAM
            )
        }
        val accentColors = upperGarments
            .map { it.primaryColor.color }
            .filter { it.family == ColorFamily.ACCENT }
            .toSet()

        if (ruleCustomization.isRuleEnabled("R15") && hasNeutralFoundation && accentColors.size <= 1) {
            colourScore += 5.0
            triggered += "R15"
            hasKnownColourRule = true
        }
        var r16Penalty = 0
        if (ruleCustomization.isRuleEnabled("R16") && accentColors.size > 2) {
            r16Penalty = when (profile) {
                StyleProfile.CONSERVATIVE_FORMAL -> -10
                StyleProfile.CLASSIC_FORMAL -> -5
                StyleProfile.RELAXED -> 0
            }
            if (r16Penalty != 0) {
                colourScore += r16Penalty
                triggered += "R16"
                hasKnownColourRule = true
            }
        }

        // R17 & R18: Tie vs shirt contrast
        if (shirt != null && tie != null &&
            shirt.primaryColor.color.isKnownPaletteColor &&
            tie.primaryColor.color.isKnownPaletteColor
        ) {
            hasKnownColourRule = true
            if (shirt.primaryColor.color.lightness == ColorLightness.LIGHT &&
                tie.primaryColor.color.lightness == ColorLightness.DARK
            ) {
                colourScore += 5.0
                triggered += "R17"
            }
            if (shirt.primaryColor.color == tie.primaryColor.color &&
                shirt.primaryColor.color.family != ColorFamily.NEUTRAL &&
                shirt.pattern == GarmentPattern.SOLID &&
                tie.pattern == GarmentPattern.SOLID
            ) {
                colourScore -= 5.0
                triggered += "R18"
            }
        }

        // R29 & R30: Sweater / coat colour harmony
        if (sweater != null && sweater.primaryColor.color.isKnownPaletteColor) {
            hasKnownColourRule = true
            if (sweater.primaryColor.color in setOf(
                    GarmentColor.LIGHT_GREY,
                    GarmentColor.DARK_GREY,
                    GarmentColor.NAVY,
                    GarmentColor.CREAM,
                    GarmentColor.LIGHT_BROWN,
                    GarmentColor.DARK_BROWN,
                    GarmentColor.BLACK
                )
            ) {
                colourScore += 5.0
                triggered += "R29"
            } else if (sweater.primaryColor.color.family == ColorFamily.ACCENT && r16Penalty == 0 && accentColors.size >= 2) {
                colourScore -= 5.0
                triggered += "R30"
            }
        }

        val unknownColorsCount = assignments.values.count { !it.primaryColor.color.isKnownPaletteColor }
        if (unknownColorsCount > 0) {
            warnings += "Some garment colours are marked Unknown or Other."
        }
        val finalColourScore = if (!hasKnownColourRule) 50.0 else colourScore.coerceIn(0.0, 100.0)

        // Academy Formal soft preferences (Redesign §11.1)
        val socks = assignments[OutfitSlotRole.SOCKS]
        if (dressCodeKind == DressCodeKind.ACADEMY_FORMAL) {
            if (shirt != null && tie != null &&
                shirt.primaryColor.color.lightness == ColorLightness.LIGHT &&
                tie.primaryColor.color.lightness == ColorLightness.DARK
            ) {
                colourScore += 5.0
                hasKnownColourRule = true
            }
            if (socks != null && socks.primaryColor.color.lightness == ColorLightness.DARK) {
                colourScore += 3.0
                hasKnownColourRule = true
            }
        }

        // --- 2. Pattern & Stylistic Score (R19-R28) ---
        var patternScore = 70.0
        var hasKnownPatternRule = false

        if (shirt != null && tie != null &&
            shirt.pattern != GarmentPattern.UNKNOWN &&
            tie.pattern != GarmentPattern.UNKNOWN
        ) {
            hasKnownPatternRule = true
            if (shirt.pattern == GarmentPattern.SOLID && tie.pattern.isPatterned) {
                patternScore += 5.0
                triggered += "R19"
            } else if (tie.pattern == GarmentPattern.SOLID &&
                (shirt.pattern == GarmentPattern.STRIPED || shirt.pattern == GarmentPattern.CHECKED)
            ) {
                patternScore += 5.0
                triggered += "R20"
            } else if (ruleCustomization.isRuleEnabled("R21") &&
                ((shirt.pattern == GarmentPattern.STRIPED && tie.pattern == GarmentPattern.STRIPED) ||
                    (shirt.pattern == GarmentPattern.CHECKED && tie.pattern == GarmentPattern.CHECKED))
            ) {
                val delta = when (profile) {
                    StyleProfile.CONSERVATIVE_FORMAL -> -10.0
                    StyleProfile.CLASSIC_FORMAL -> -5.0
                    StyleProfile.RELAXED -> 0.0
                }
                if (delta != 0.0) {
                    patternScore += delta
                    triggered += "R21"
                }
            } else if (ruleCustomization.isRuleEnabled("R22") && shirt.pattern.isPatterned && tie.pattern.isPatterned) {
                val delta = if (profile == StyleProfile.RELAXED) 0.0 else -5.0
                if (delta != 0.0) {
                    patternScore += delta
                    triggered += "R22"
                }
            }
        }

        // R23: Patterned jacket with solid shirt and solid tie
        if (jacket != null && jacket.pattern.isPatterned &&
            shirt?.pattern == GarmentPattern.SOLID &&
            (tie == null || tie.pattern == GarmentPattern.SOLID)
        ) {
            patternScore += 5.0
            triggered += "R23"
            hasKnownPatternRule = true
        }

        // R24: Three or more prominent patterned upper garments
        val patternedUpperCount = upperGarments.count { it.pattern.isPatterned }
        if (patternedUpperCount >= 3) {
            val delta = when {
                patternedUpperCount >= 4 && profile == StyleProfile.RELAXED -> -5.0
                profile == StyleProfile.CONSERVATIVE_FORMAL -> -10.0
                profile == StyleProfile.CLASSIC_FORMAL -> -5.0
                else -> 0.0
            }
            if (delta != 0.0) {
                patternScore += delta
                triggered += "R24"
                hasKnownPatternRule = true
            }
        }

        // R25: Patterned trousers with prominent patterned jacket (except linked set)
        if (!isMatchingSet && jacket?.pattern?.isPatterned == true && trousers?.pattern?.isPatterned == true) {
            patternScore -= 5.0
            triggered += "R25"
            hasKnownPatternRule = true
        }

        // R26 & R27: Conservative Formal restraint
        if (profile == StyleProfile.CONSERVATIVE_FORMAL) {
            if (isMatchingSet &&
                jacket?.pattern == GarmentPattern.SOLID &&
                jacket.primaryColor.color in setOf(
                    GarmentColor.NAVY, GarmentColor.DARK_GREY, GarmentColor.LIGHT_GREY, GarmentColor.BLACK, GarmentColor.DARK_BROWN
                )
            ) {
                patternScore += 5.0
                triggered += "R26"
                hasKnownPatternRule = true
            }
            val brightAccentShirtOrTrouser = listOfNotNull(shirt, trousers).any {
                it.primaryColor.color in setOf(GarmentColor.RED, GarmentColor.YELLOW, GarmentColor.ORANGE, GarmentColor.PURPLE)
            }
            if (brightAccentShirtOrTrouser && r16Penalty == 0) {
                patternScore -= 5.0
                triggered += "R27"
                hasKnownPatternRule = true
            }
        }

        val finalPatternScore = if (!hasKnownPatternRule) 50.0 else patternScore.coerceIn(0.0, 100.0)

        // --- 3. Weather Score (R31-R33) ---
        val weatherEvaluation = evaluateWeather(assignments, context)
        weatherEvaluation.explanation?.let { explanations += it }
        weatherEvaluation.warning?.let { warnings += it }
        triggered += weatherEvaluation.triggeredRules

        // --- 4 & 5. Rotation, Novelty & Personal Preferences (R34-R38) ---
        val historyEval = if (historySnapshot != null) {
            HistoryAndPreferenceEvaluator.evaluate(assignments, historySnapshot)
        } else {
            val favCount = assignments.values.count { it.isFavourite }
            HistoryAndPreferenceEvaluator.HistoryEvaluationResult(
                rotationScore = 50.0,
                noveltyScore = 50.0,
                preferenceScore = (50.0 + (favCount * 10.0).coerceAtMost(25.0)).coerceIn(0.0, 100.0),
                explanations = emptyList(),
                triggeredRules = emptyList()
            )
        }
        val rotationScore = historyEval.rotationScore
        val noveltyScore = historyEval.noveltyScore
        val preferenceScore = historyEval.preferenceScore
        explanations += historyEval.explanations
        triggered += historyEval.triggeredRules

        val effectiveWeights = if (weatherEvaluation.score != null) {
            weights
        } else {
            weights.renormalizeWithoutWeather()
        }

        val totalScore = (
            finalColourScore * effectiveWeights.colour +
                finalPatternScore * effectiveWeights.patternAndStyle +
                (weatherEvaluation.score ?: 0.0) * effectiveWeights.weather +
                rotationScore * effectiveWeights.rotation +
                preferenceScore * effectiveWeights.preference +
                noveltyScore * effectiveWeights.novelty
            ).coerceIn(0.0, 100.0)

        val lowStyleConfidence = finalColourScore < 50.0 || finalPatternScore < 50.0
        if (lowStyleConfidence) {
            warnings += "Limited wardrobe options produced a lower-confidence style pairing."
        }

        return EvaluationOutput(
            totalScore = totalScore,
            componentScores = ComponentScores(
                colour = finalColourScore,
                patternAndStyle = finalPatternScore,
                weather = weatherEvaluation.score,
                rotation = rotationScore,
                preference = preferenceScore,
                novelty = noveltyScore
            ),
            explanations = explanations.distinct().take(4),
            warnings = warnings.distinct(),
            triggeredRuleIds = triggered.distinct(),
            lowStyleConfidence = lowStyleConfidence,
            weatherUsed = weatherEvaluation.score != null
        )
    }

    private data class WeatherEvaluation(
        val score: Double?,
        val explanation: String?,
        val warning: String?,
        val triggeredRules: List<String>
    )

    private fun evaluateWeather(
        assignments: Map<OutfitSlotRole, Garment>,
        context: OutfitContext
    ): WeatherEvaluation {
        val weather: WeatherContext? = context.weather
        if (weather == null || !weather.isKnown) {
            return WeatherEvaluation(
                score = null,
                explanation = null,
                warning = "Weather has not been considered.",
                triggeredRules = listOf("R33")
            )
        }

        val tempC = weather.effectiveTempC!!
        val baseRange = when {
            tempC > 24.0 -> 1..2
            tempC >= 18.0 -> 2..4
            tempC >= 12.0 -> 3..5
            tempC >= 8.0 -> 4..7
            tempC >= 4.0 -> 6..9
            else -> 7..11
        }

        var shift = context.coldTolerance.warmthOffset + when (context.dailyThermalPreference) {
            DailyThermalPreference.COLDER_THAN_USUAL -> 1
            DailyThermalPreference.NORMAL -> 0
            DailyThermalPreference.WARMER_THAN_USUAL -> -1
        }
        // Avoid double-counting wind if feels-like range is already provided by WeatherAPI
        val hasFeelsLikeRange = weather.feelsLikeMinC != null || weather.feelsLikeMaxC != null
        if (context.exposure == ExposureLevel.PROLONGED_OUTDOORS || (!hasFeelsLikeRange && weather.isWindy)) {
            shift += 1
        } else if (context.exposure == ExposureLevel.MOSTLY_INDOORS) {
            shift -= 1
        }
        val targetMin = (baseRange.first + shift).coerceAtLeast(1)
        val targetMax = (baseRange.last + shift).coerceAtLeast(targetMin)

        // Sum only upper-body & thermal insulation layers; never count ties, shoes, or belts
        val upperRoles = setOf(
            OutfitSlotRole.SHIRT,
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.SWEATER,
            OutfitSlotRole.NEHRU_JACKET,
            OutfitSlotRole.WAISTCOAT,
            OutfitSlotRole.BLAZER,
            OutfitSlotRole.COMPLETE_SUIT,
            OutfitSlotRole.SUIT_JACKET,
            OutfitSlotRole.OVERCOAT,
            OutfitSlotRole.TRADITIONAL_TOP,
            OutfitSlotRole.TRADITIONAL_JACKET
        )

        var usedFallbackWarmth = false
        val totalWarmth = assignments.entries
            .filter { (role, _) -> role in upperRoles }
            .sumOf { (role, garment) ->
                // Ordinary formal shirts use neutral baseline warmth so shirt warmth doesn't dominate ranking
                if (role == OutfitSlotRole.SHIRT && garment.warmth == GarmentWarmth.UNKNOWN) {
                    2
                } else {
                    val score = garment.warmth.warmthScore ?: run {
                        usedFallbackWarmth = true
                        garment.category.defaultWarmth.warmthScore ?: 2
                    }
                    score
                }
            }

        val distance = when {
            totalWarmth in targetMin..targetMax -> 0
            totalWarmth < targetMin -> targetMin - totalWarmth
            else -> totalWarmth - targetMax
        }
        var score = (100.0 - distance * 15.0).coerceIn(0.0, 100.0)

        val rules = mutableListOf("R31")
        if (weather.isRainy || weather.isWindy || context.exposure != ExposureLevel.MIXED) {
            rules += "R32"
        }

        val hasRemovableLayer = assignments.containsKey(OutfitSlotRole.SWEATER) ||
            assignments.containsKey(OutfitSlotRole.BLAZER) ||
            assignments.containsKey(OutfitSlotRole.OVERCOAT)
        val hasWideSwing = weather.minTempC != null && weather.maxTempC != null &&
            (weather.maxTempC - weather.minTempC) >= 8.0
        if (context.layeringPreference == LayeringPreference.REMOVABLE && hasWideSwing && hasRemovableLayer) {
            score = (score + 4.0).coerceIn(0.0, 100.0)
        } else if (context.layeringPreference == LayeringPreference.MINIMAL) {
            val extraOptionalLayers = listOf(OutfitSlotRole.SWEATER, OutfitSlotRole.OVERCOAT).count {
                assignments.containsKey(it)
            }
            if (extraOptionalLayers == 0) {
                score = (score + 4.0).coerceIn(0.0, 100.0)
            }
        }
        val tempSpan = if (weather.minTempC != null && weather.maxTempC != null) {
            weather.maxTempC - weather.minTempC
        } else {
            0.0
        }
        if (tempSpan >= 5.0 && hasRemovableLayer) {
            score = (score + 5.0).coerceAtMost(100.0)
        }

        if (weather.isRainy && assignments.values.any { it.isWaterproof == true }) {
            score = (score + 5.0).coerceAtMost(100.0)
        }

        val explanation = when {
            tempSpan >= 5.0 && hasRemovableLayer ->
                "Removable layer helps adapt from ${weather.minTempC!!.toInt()}°C to ${weather.maxTempC!!.toInt()}°C."
            distance == 0 -> "Layering warmth suits ${tempC.toInt()}°C conditions."
            else -> null
        }

        val warning = when {
            weather.isRainy && assignments.values.none { it.isWaterproof == true } ->
                "Rain is forecast during part of this period; carry an umbrella or rainwear."
            totalWarmth < targetMin -> "Available layers may feel cool for ${tempC.toInt()}°C."
            totalWarmth > targetMax -> "Layers may feel warm for ${tempC.toInt()}°C."
            usedFallbackWarmth -> "Some garment warmth levels are estimated from category defaults."
            else -> null
        }

        return WeatherEvaluation(
            score = score,
            explanation = explanation,
            warning = warning,
            triggeredRules = rules
        )
    }

    private fun isLinkedMatchingSet(assignments: Map<OutfitSlotRole, Garment>): Boolean {
        if (assignments.containsKey(OutfitSlotRole.COMPLETE_SUIT)) return true
        val jacket = assignments[OutfitSlotRole.SUIT_JACKET] ?: assignments[OutfitSlotRole.BLAZER]
        val trousers = assignments[OutfitSlotRole.SUIT_TROUSERS] ?: assignments[OutfitSlotRole.TROUSERS]
        return jacket != null && trousers != null && jacket.setId != null && jacket.setId == trousers.setId
    }
}
