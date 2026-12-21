package com.attire.wardrobe.core.model

import java.util.UUID

enum class OutfitSlotRole(val code: String, val displayName: String) {
    SHIRT("SHIRT", "Shirt"),
    TROUSERS("TROUSERS", "Trousers"),
    BLAZER("BLAZER", "Blazer"),
    SUIT_JACKET("SUIT_JACKET", "Suit Jacket"),
    SUIT_TROUSERS("SUIT_TROUSERS", "Suit Trousers"),
    TIE("TIE", "Tie"),
    SWEATER("SWEATER", "Sweater"),
    THERMAL_TOP("THERMAL_TOP", "Thermal Top"),
    THERMAL_BOTTOM("THERMAL_BOTTOM", "Thermal Bottom"),
    NEHRU_JACKET("NEHRU_JACKET", "Nehru Jacket"),
    WAISTCOAT("WAISTCOAT", "Waistcoat"),
    OVERCOAT("OVERCOAT", "Overcoat"),
    SHOES("SHOES", "Shoes"),
    BELT("BELT", "Belt"),
    SOCKS("SOCKS", "Socks"),
    ACCESSORY("ACCESSORY", "Accessory"),
    TRADITIONAL_TOP("TRADITIONAL_TOP", "Traditional Top"),
    TRADITIONAL_BOTTOM("TRADITIONAL_BOTTOM", "Traditional Bottom"),
    TRADITIONAL_JACKET("TRADITIONAL_JACKET", "Traditional Jacket"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromCode(code: String?): OutfitSlotRole =
            entries.firstOrNull { it.code == code } ?: OTHER
    }
}

enum class OutfitSource(val code: String) {
    ENGINE_RECOMMENDED("ENGINE_RECOMMENDED"),
    MANUAL("MANUAL"),
    FAVOURITE("FAVOURITE"),
    PLANNED("PLANNED");

    companion object {
        fun fromCode(code: String?): OutfitSource =
            entries.firstOrNull { it.code == code } ?: ENGINE_RECOMMENDED
    }
}

data class OutfitItem(
    val garmentId: String,
    val role: OutfitSlotRole,
    val displayNameSnapshot: String,
    val primaryColorSnapshot: GarmentColor
)

data class Outfit(
    val id: String = UUID.randomUUID().toString(),
    val name: String? = null,
    val templateId: String,
    val templateVersion: Int = 1,
    val source: OutfitSource,
    val items: List<OutfitItem>,
    val scoreSnapshot: Double? = null,
    val rulePackVersion: String? = null,
    val isCompliantWithTemplate: Boolean = true,
    val createdAtEpochMs: Long
) {
    /**
     * Canonical fingerprint of sorted role-garment pairs for novelty tracking (Rulebook §7).
     */
    fun fingerprint(): String = items
        .sortedWith(compareBy({ it.role.code }, { it.garmentId }))
        .joinToString("|") { "${it.role.code}:${it.garmentId}" }
}

enum class SlotRequirement(val code: String) {
    MANDATORY("MANDATORY"),
    OPTIONAL("OPTIONAL"),
    PROHIBITED("PROHIBITED");

    companion object {
        fun fromCode(code: String?): SlotRequirement =
            entries.firstOrNull { it.code == code } ?: OPTIONAL
    }
}

data class DressCodeSlot(
    val role: OutfitSlotRole,
    val allowedCategories: Set<GarmentCategory>,
    val requirement: SlotRequirement,
    val requiresMatchingSet: Boolean = false
)

data class DressCodeTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String? = null,
    val version: Int = 1,
    val slots: List<DressCodeSlot>,
    val prohibitedCategories: Set<GarmentCategory> = emptySet(),
    val requiresMatchingSet: Boolean = false,
    val isBuiltIn: Boolean = false,
    val isDefault: Boolean = false,
    val isArchived: Boolean = false
)

enum class ColdTolerance(val code: String, val displayName: String, val warmthOffset: Int) {
    FEEL_COLD_EASILY("FEEL_COLD_EASILY", "I feel cold easily", 1),
    NORMAL("NORMAL", "Normal", 0),
    TOLERATE_COLD_WELL("TOLERATE_COLD_WELL", "I tolerate cold well", -1);

    companion object {
        fun fromCode(code: String?): ColdTolerance =
            entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

enum class TimeSegment(val code: String, val displayName: String) {
    MORNING("MORNING", "Morning"),
    ACADEMIC("ACADEMIC", "Academic Session"),
    AFTERNOON("AFTERNOON", "Afternoon"),
    EVENING("EVENING", "Evening"),
    FORMAL_DINNER("FORMAL_DINNER", "Formal Dinner"),
    OFF_DUTY("OFF_DUTY", "Off Duty"),
    ALL_DAY("ALL_DAY", "All Day");

    companion object {
        fun fromCode(code: String?): TimeSegment =
            entries.firstOrNull { it.code == code } ?: ALL_DAY
    }
}

enum class ExposureLevel(val code: String, val displayName: String) {
    MOSTLY_INDOORS("MOSTLY_INDOORS", "Mostly Indoors"),
    MIXED("MIXED", "Mixed Indoor / Outdoor"),
    PROLONGED_OUTDOORS("PROLONGED_OUTDOORS", "Prolonged Outdoors");

    companion object {
        fun fromCode(code: String?): ExposureLevel =
            entries.firstOrNull { it.code == code } ?: MIXED
    }
}

enum class WeatherSource(val code: String) {
    MANUAL("MANUAL"),
    WEATHER_API("WEATHER_API"),
    FETCHED_CACHE("FETCHED_CACHE"),
    UNAVAILABLE("UNAVAILABLE");

    companion object {
        fun fromCode(code: String?): WeatherSource =
            entries.firstOrNull { it.code == code } ?: UNAVAILABLE
    }
}

data class WeatherContext(
    val effectiveTempC: Double? = null,
    val ambientTempC: Double? = null,
    val minTempC: Double? = null,
    val maxTempC: Double? = null,
    val feelsLikeMinC: Double? = null,
    val feelsLikeMaxC: Double? = null,
    val rainChancePct: Int? = null,
    val windSpeedKph: Double? = null,
    val conditionText: String? = null,
    val conditionCode: Int? = null,
    val isRainy: Boolean = false,
    val isWindy: Boolean = false,
    val source: WeatherSource = WeatherSource.UNAVAILABLE,
    val locationId: String? = null,
    val placeName: String? = null,
    val fetchedAtEpochMs: Long? = null,
    val isStale: Boolean = false,
    val associatedDateIso: String? = null,
    val coverageNote: String? = null
) {
    val isKnown: Boolean
        get() = source != WeatherSource.UNAVAILABLE && effectiveTempC != null
}

data class OutfitContext(
    val localDateIso: String,
    val zoneId: String,
    val segment: TimeSegment = TimeSegment.ALL_DAY,
    val templateId: String,
    val styleProfile: StyleProfile = StyleProfile.DEFAULT,
    val exposure: ExposureLevel = ExposureLevel.MIXED,
    val coldTolerance: ColdTolerance = ColdTolerance.NORMAL,
    val weather: WeatherContext? = null,
    val lockedGarmentIds: Set<String> = emptySet(),
    val excludedGarmentIds: Set<String> = emptySet(),
    val sessionExcludedOutfitFingerprints: Set<String> = emptySet(),
    val workingEnvironment: WorkingEnvironment = WorkingEnvironment.NORMAL_MIXED,
    val overcoatRemovedIndoors: Boolean = true,
    val allowReusabilityOverride: Boolean = false
)
