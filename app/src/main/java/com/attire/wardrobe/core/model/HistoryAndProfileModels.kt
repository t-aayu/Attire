package com.attire.wardrobe.core.model

import java.util.UUID
import kotlin.math.abs

enum class WearRecordSource(val code: String, val displayName: String) {
    CONFIRMED_RECOMMENDATION("CONFIRMED_RECOMMENDATION", "Confirmed Recommendation"),
    MANUAL_OUTFIT("MANUAL_OUTFIT", "Manual Outfit"),
    PLANNED_CONFIRMATION("PLANNED_CONFIRMATION", "Planned Outfit"),
    HISTORICAL_ENTRY("HISTORICAL_ENTRY", "Historical Entry");

    companion object {
        fun fromCode(code: String?): WearRecordSource =
            entries.firstOrNull { it.code == code } ?: MANUAL_OUTFIT
    }
}

data class WearItemSnapshot(
    val garmentId: String,
    val role: OutfitSlotRole,
    val category: GarmentCategory,
    val displayNameSnapshot: String,
    val primaryColor: GarmentColor = GarmentColor.UNKNOWN,
    val secondaryColor: GarmentColor? = null,
    val setIdSnapshot: String? = null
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
    val overrideReason: String? = null,
    val templateNameSnapshot: String? = null,
    val styleProfile: StyleProfile = StyleProfile.DEFAULT,
    val occasion: String? = null,
    val notes: String? = null,
    val weatherTempC: Double? = null,
    val weatherConditionText: String? = null,
    val weatherPlaceName: String? = null,
    val workingEnvironment: WorkingEnvironment? = null,
    val source: WearRecordSource = WearRecordSource.CONFIRMED_RECOMMENDATION,
    val createdAtEpochMs: Long = wornAtEpochMs,
    val updatedAtEpochMs: Long = wornAtEpochMs
) {
    /**
     * Core-garment fingerprint for historical novelty evaluation (Rulebook R36).
     */
    fun coreFingerprint(): String {
        val coreRoles = setOf(
            OutfitSlotRole.SHIRT,
            OutfitSlotRole.TROUSERS,
            OutfitSlotRole.BLAZER,
            OutfitSlotRole.SUIT_JACKET,
            OutfitSlotRole.SUIT_TROUSERS,
            OutfitSlotRole.TIE,
            OutfitSlotRole.SWEATER,
            OutfitSlotRole.WAISTCOAT,
            OutfitSlotRole.OVERCOAT,
            OutfitSlotRole.TRADITIONAL_TOP,
            OutfitSlotRole.TRADITIONAL_BOTTOM,
            OutfitSlotRole.TRADITIONAL_JACKET
        )
        val coreItems = items.filter { it.role in coreRoles }
        val target = if (coreItems.isNotEmpty()) coreItems else items
        return target
            .sortedWith(compareBy({ it.role.code }, { it.garmentId }))
            .joinToString("|") { "${it.role.code}:${it.garmentId}" }
    }
}

enum class FeedbackType(val code: String) {
    LIKE("LIKE"),
    DISLIKE("DISLIKE"),
    PAIRING_BLOCK("PAIRING_BLOCK");

    companion object {
        fun fromCode(code: String?): FeedbackType =
            entries.firstOrNull { it.code == code } ?: LIKE
    }
}

enum class FeedbackReason(val code: String, val displayName: String) {
    COLOUR("COLOUR", "Colour combination"),
    PATTERN("PATTERN", "Pattern combination"),
    TOO_FORMAL("TOO_FORMAL", "Too formal"),
    NOT_FORMAL_ENOUGH("NOT_FORMAL_ENOUGH", "Not formal enough"),
    TOO_WARM("TOO_WARM", "Too warm"),
    TOO_COLD("TOO_COLD", "Too cold"),
    FIT("FIT", "Poor fit or comfort"),
    WARMTH("WARMTH", "Warmth"),
    DRESS_CODE("DRESS_CODE", "Dress Code"),
    PERSONAL_PREFERENCE("PERSONAL_PREFERENCE", "Personal preference"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromCode(code: String?): FeedbackReason? =
            entries.firstOrNull { it.code == code }
    }
}

data class OutfitFeedback(
    val id: String = UUID.randomUUID().toString(),
    val targetKey: String,
    val type: FeedbackType,
    val reason: FeedbackReason? = null,
    val contextTemplateId: String? = null,
    val createdAtEpochMs: Long,
    val styleProfile: StyleProfile? = null,
    val occasion: String? = null,
    val garmentIds: List<String> = emptyList(),
    val notes: String? = null
)

data class FavouriteOutfitItem(
    val garmentId: String,
    val role: OutfitSlotRole,
    val category: GarmentCategory,
    val displayNameSnapshot: String,
    val primaryColor: GarmentColor = GarmentColor.UNKNOWN
)

data class FavouriteOutfit(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val templateId: String? = null,
    val notes: String? = null,
    val items: List<FavouriteOutfitItem>,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long = createdAtEpochMs
)

data class AvailabilityEvent(
    val id: String = UUID.randomUUID().toString(),
    val garmentId: String,
    val previousAvailability: GarmentAvailability,
    val newAvailability: GarmentAvailability,
    val eventTimestampEpochMs: Long,
    val expectedReturnDateIso: String? = null,
    val actualReturnTimestampEpochMs: Long? = null,
    val notes: String? = null
)

data class OutfitPlanItem(
    val garmentId: String,
    val role: OutfitSlotRole,
    val category: GarmentCategory,
    val displayNameSnapshot: String,
    val primaryColor: GarmentColor = GarmentColor.UNKNOWN
)

data class OutfitPlan(
    val id: String = UUID.randomUUID().toString(),
    val localDateIso: String,
    val zoneId: String,
    val segment: TimeSegment,
    val templateId: String,
    val templateNameSnapshot: String? = null,
    val occasion: String? = null,
    val notes: String? = null,
    val items: List<OutfitPlanItem>,
    val manualWeatherTempC: Double? = null,
    val manualWeatherIsRainy: Boolean? = null,
    val manualWeatherIsWindy: Boolean? = null,
    val confirmedWearRecordId: String? = null,
    val isLocked: Boolean = false,
    val tripId: String? = null,
    val weatherAssumptionCode: String? = null,
    val needsWeatherReevaluation: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long = createdAtEpochMs
)

enum class RotationPreferenceMode(
    val code: String,
    val displayName: String,
    val multiplier: Double
) {
    NORMAL("NORMAL", "Normal rotation", 1.0),
    MORE_VARIETY("MORE_VARIETY", "Prefer more variety", 1.5),
    RELAXED("RELAXED", "Relaxed rotation", 0.65),
    IGNORE("IGNORE", "Ignore rotation", 0.0);

    companion object {
        fun fromCode(code: String?): RotationPreferenceMode =
            entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

data class RotationConfig(
    val mode: RotationPreferenceMode = RotationPreferenceMode.NORMAL,
    val customCategoryIntervalsDays: Map<GarmentCategory, Int> = emptyMap()
) {
    val isEnabled: Boolean
        get() = mode != RotationPreferenceMode.IGNORE

    fun desiredIntervalDays(category: GarmentCategory): Int? {
        val base = customCategoryIntervalsDays[category] ?: defaultIntervalDays(category) ?: return null
        if (base <= 0) return null
        return kotlin.math.max(1, kotlin.math.round(base * mode.multiplier).toInt())
    }

    companion object {
        fun defaultIntervalDays(category: GarmentCategory): Int? = category.desiredRotationDays
    }
}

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
