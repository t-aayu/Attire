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

data class FashionRuleDefinition(
    val id: String,
    val category: RuleCategory,
    val effect: RuleEffect,
    val summary: String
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
    val triggeredRuleIds: List<String>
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
    val approvedTemplates: List<DressCodeTemplate> = emptyList()
)

data class RecommendationResult(
    val primaryOutfit: RankedOutfit?,
    val alternatives: List<RankedOutfit>,
    val diagnostics: List<RejectionDiagnostic>,
    val weatherUsed: Boolean,
    val lowStyleConfidence: Boolean,
    val timedOut: Boolean = false,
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
