package com.attire.wardrobe.core.model

import java.util.UUID
import kotlin.math.abs

data class WearItemSnapshot(
    val garmentId: String,
    val role: OutfitSlotRole,
    val category: GarmentCategory,
    val displayNameSnapshot: String
)

data class WearRecord(
    val id: String = UUID.randomUUID().toString(),
    val localDateIso: String,
    val zoneId: String,
    val segment: TimeSegment,
    val wornAtEpochMs: Long,
    val outfitId: String? = null,
    val templateId: String? = null,
    val items: List<WearItemSnapshot>,
    val overrideReason: String? = null
)

enum class FeedbackType(val code: String) {
    LIKE("LIKE"),
    DISLIKE("DISLIKE"),
    PAIRING_BLOCK("PAIRING_BLOCK")
}

enum class FeedbackReason(val code: String, val displayName: String) {
    COLOUR("COLOUR", "Colour"),
    FIT("FIT", "Fit"),
    WARMTH("WARMTH", "Warmth"),
    DRESS_CODE("DRESS_CODE", "Dress Code"),
    OTHER("OTHER", "Other")
}

data class OutfitFeedback(
    val id: String = UUID.randomUUID().toString(),
    val targetKey: String,
    val type: FeedbackType,
    val reason: FeedbackReason? = null,
    val contextTemplateId: String? = null,
    val createdAtEpochMs: Long
)

enum class StyleProfile(val code: String, val displayName: String, val description: String) {
    CONSERVATIVE_FORMAL(
        code = "CONSERVATIVE_FORMAL",
        displayName = "Conservative Formal",
        description = "Prioritises understated restraint and classic formal pairings."
    ),
    CLASSIC_FORMAL(
        code = "CLASSIC_FORMAL",
        displayName = "Classic Formal",
        description = "Balanced formal standard suitable for daily sessions and official duties."
    ),
    RELAXED(
        code = "RELAXED",
        displayName = "Relaxed",
        description = "Allows broader pattern and colour combinations where dress rules permit."
    );

    companion object {
        val DEFAULT: StyleProfile = CLASSIC_FORMAL

        fun fromCode(code: String?): StyleProfile =
            entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}

/**
 * Default scoring weights from Product Spec §8 & Rulebook §7:
 * Colour 30%, Pattern/Style 15%, Weather 20%, Rotation 20%, Preference 10%, Novelty 5%.
 */
data class ScoringWeights(
    val colour: Double = 0.30,
    val patternAndStyle: Double = 0.15,
    val weather: Double = 0.20,
    val rotation: Double = 0.20,
    val preference: Double = 0.10,
    val novelty: Double = 0.05
) {
    init {
        val components = listOf(colour, patternAndStyle, weather, rotation, preference, novelty)
        require(components.all { it >= 0.0 }) { "Scoring weights must be non-negative" }
        val total = components.sum()
        require(abs(total - 1.0) < 1e-6) { "Scoring weights must sum to 1.0, was $total" }
    }

    /**
     * Excludes weather weight and renormalises remaining weights when weather is unavailable.
     */
    fun renormalizeWithoutWeather(): ScoringWeights {
        val remaining = colour + patternAndStyle + rotation + preference + novelty
        require(remaining > 0.0) { "Remaining non-weather weights must be positive" }
        return ScoringWeights(
            colour = colour / remaining,
            patternAndStyle = patternAndStyle / remaining,
            weather = 0.0,
            rotation = rotation / remaining,
            preference = preference / remaining,
            novelty = novelty / remaining
        )
    }
}
