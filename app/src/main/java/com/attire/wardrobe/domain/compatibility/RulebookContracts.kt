package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentMaintenanceEvent
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.ReusabilityConfig
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WeatherLayerPreferences

enum class RuleCategory(val code: String) {
    HARD_CONSTRAINT("HARD_CONSTRAINT"),
    COLOUR("COLOUR"),
    PATTERN_AND_STYLE("PATTERN_AND_STYLE"),
    WEATHER("WEATHER"),
    ROTATION("ROTATION"),
    PREFERENCE_AND_NOVELTY("PREFERENCE_AND_NOVELTY"),
    DIVERSITY_AND_FALLBACK("DIVERSITY_AND_FALLBACK")
}

sealed interface RuleEffect {
    data object HardReject : RuleEffect
    data class ScoreAdjustment(val delta: Int) : RuleEffect
    data object MatrixLookup : RuleEffect
    data object Heuristic : RuleEffect
}

enum class RuleType(val code: String, val displayName: String) {
    REQUIRED("REQUIRED", "Required"),
    RECOMMENDED("RECOMMENDED", "Recommended"),
    PERSONAL_PREFERENCE("PERSONAL_PREFERENCE", "Personal preference")
}

enum class RulebookSection(val code: String, val displayName: String) {
    GARMENT_ELIGIBILITY("GARMENT_ELIGIBILITY", "Garment eligibility"),
    OUTFIT_CONSTRUCTION("OUTFIT_CONSTRUCTION", "Outfit construction"),
    COLOUR_AND_PATTERN("COLOUR_AND_PATTERN", "Colour and pattern"),
    WEATHER_AND_COMFORT("WEATHER_AND_COMFORT", "Weather and comfort"),
    ROTATION_AND_PREFERENCES("ROTATION_AND_PREFERENCES", "Rotation and preferences"),
    DRESS_CODES("DRESS_CODES", "Specific dress-code requirements")
}

enum class RecommendationStyle(val code: String, val displayName: String, val description: String) {
    CONSISTENT("CONSISTENT", "Consistent", "Stronger preference for highest-rated outfits with less variation."),
    BALANCED("BALANCED", "Balanced", "Balances style quality, wardrobe rotation, and daily variety."),
    VARIED("VARIED", "Varied", "Explores more underused garments and approved combinations.");

    companion object {
        fun fromCode(code: String?): RecommendationStyle =
            entries.firstOrNull { it.code == code } ?: BALANCED
    }
}

enum class OutfitQualityBand(val code: String, val displayLabel: String) {
    PREFERRED("PREFERRED", "Recommended"),
    ACCEPTABLE("ACCEPTABLE", "Good alternative"),
    LOW_CONFIDENCE("LOW_CONFIDENCE", "Less preferred")
}

/**
 * Centralised, documented quality-band thresholds (§2 Step 3).
 * High total score cannot conceal a poor colour or pattern component.
 */
object QualityThresholds {
    const val PREFERRED_MIN_TOTAL = 75.0
    const val PREFERRED_MIN_COMPONENT = 55.0
    const val ACCEPTABLE_MIN_TOTAL = 60.0
    const val ACCEPTABLE_MIN_COMPONENT = 50.0

    fun classify(totalScore: Double, components: ComponentScores): OutfitQualityBand = when {
        totalScore >= PREFERRED_MIN_TOTAL &&
            components.colour >= PREFERRED_MIN_COMPONENT &&
            components.patternAndStyle >= PREFERRED_MIN_COMPONENT -> OutfitQualityBand.PREFERRED
        totalScore >= ACCEPTABLE_MIN_TOTAL &&
            components.colour >= ACCEPTABLE_MIN_COMPONENT &&
            components.patternAndStyle >= ACCEPTABLE_MIN_COMPONENT -> OutfitQualityBand.ACCEPTABLE
        else -> OutfitQualityBand.LOW_CONFIDENCE
    }
}

data class FashionRuleDefinition(
    val id: String,
    val category: RuleCategory,
    val effect: RuleEffect,
    val summary: String,
    val title: String = id,
    val explanation: String = summary,
    val reason: String = "",
    val example: String = "",
    val isConfigurable: Boolean = false,
    val ruleType: RuleType = if (effect == RuleEffect.HardReject) RuleType.REQUIRED else RuleType.RECOMMENDED,
    val applicableContext: String = "All applicable templates",
    val section: RulebookSection = when (category) {
        RuleCategory.HARD_CONSTRAINT -> RulebookSection.OUTFIT_CONSTRUCTION
        RuleCategory.COLOUR, RuleCategory.PATTERN_AND_STYLE -> RulebookSection.COLOUR_AND_PATTERN
        RuleCategory.WEATHER -> RulebookSection.WEATHER_AND_COMFORT
        RuleCategory.ROTATION, RuleCategory.PREFERENCE_AND_NOVELTY, RuleCategory.DIVERSITY_AND_FALLBACK ->
            RulebookSection.ROTATION_AND_PREFERENCES
    }
)

data class RulePackMetadata(
    val packId: String = "attire-core-menswear-formal",
    val schemaVersion: Int = 1,
    val version: String = "1.0",
    val ruleCount: Int = 40,
    val referenceFixtureCount: Int = 50
)

enum class MatrixRating(val points: Int) {
    PREFERRED(10),
    NEUTRAL(0),
    LESS_PREFERRED(-10)
}

data class ComponentScores(
    val colour: Double,
    val patternAndStyle: Double,
    val weather: Double?,
    val rotation: Double,
    val preference: Double,
    val novelty: Double
)

data class RankedOutfit(
    val outfit: Outfit,
    val totalScore: Double,
    val componentScores: ComponentScores,
    val explanations: List<String>,
    val warnings: List<String>,
    val triggeredRuleIds: List<String>,
    val qualityBand: OutfitQualityBand = QualityThresholds.classify(totalScore, componentScores)
)

data class RejectionDiagnostic(
    val ruleId: String,
    val reason: String
)

data class RecommendationRequest(
    val wardrobe: List<Garment>,
    val garmentSets: List<GarmentSet>,
    val template: DressCodeTemplate,
    val context: OutfitContext,
    val wearHistory: List<WearRecord> = emptyList(),
    val maintenanceEvents: List<GarmentMaintenanceEvent> = emptyList(),
    val feedback: List<OutfitFeedback> = emptyList(),
    val favouriteOutfits: List<FavouriteOutfit> = emptyList(),
    val rotationConfig: RotationConfig = RotationConfig(),
    val reusabilityConfig: ReusabilityConfig = ReusabilityConfig(enabled = false),
    val preferenceLearningEnabled: Boolean = true,
    val ruleCustomization: RuleCustomizationState = RuleCustomizationState(),
    val weights: ScoringWeights = ScoringWeights(),
    val maxAlternatives: Int = 5,
    val timeBudgetMs: Long = 1000L,
    val weatherLayerPreferences: WeatherLayerPreferences = WeatherLayerPreferences(),
    val approvedTemplates: List<DressCodeTemplate> = emptyList(),
    val automaticTemplateExploration: Boolean = false,
    val recommendationStyle: RecommendationStyle = RecommendationStyle.BALANCED,
    val allowLowConfidenceFallback: Boolean = false,
    val diversitySeed: Int = 0
)

data class RecommendationResult(
    val primaryOutfit: RankedOutfit?,
    val alternatives: List<RankedOutfit>,
    val diagnostics: List<RejectionDiagnostic>,
    val weatherUsed: Boolean,
    val lowStyleConfidence: Boolean,
    val hasOnlyLowConfidenceOutfits: Boolean = false,
    val timedOut: Boolean = false,
    val exhaustedAllAlternatives: Boolean = false,
    val resolvedSeason: SeasonalClassification? = null,
    val selectedTemplateId: String? = null,
    val selectedTemplateName: String? = null,
    val recommendedLayers: Set<com.attire.wardrobe.core.model.OutfitSlotRole> = emptySet(),
    val requiredLayers: Set<com.attire.wardrobe.core.model.OutfitSlotRole> = emptySet(),
    val appearanceReminders: List<String> = emptyList()
)

/**
 * Pure Kotlin recommendation engine contract to be implemented in Phase 2.
 * Independent of Android UI, Room, network, and external AI models.
 */
interface OutfitRecommendationEngine {
    val rulePackMetadata: RulePackMetadata
    fun recommend(request: RecommendationRequest): RecommendationResult
}
