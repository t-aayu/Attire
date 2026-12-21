package com.attire.wardrobe.core.model

enum class GarmentPattern(val code: String, val displayName: String) {
    SOLID("SOLID", "Solid"),
    STRIPED("STRIPED", "Striped"),
    CHECKED("CHECKED", "Checked"),
    OTHER("OTHER", "Other"),
    UNKNOWN("UNKNOWN", "Unknown");

    val isPatterned: Boolean
        get() = this == STRIPED || this == CHECKED || this == OTHER

    companion object {
        fun fromCode(code: String?): GarmentPattern =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

/**
 * Warmth classification per Rulebook §1 & §7 (1..4 scale for known levels).
 */
enum class GarmentWarmth(
    val code: String,
    val displayName: String,
    val warmthScore: Int?
) {
    LIGHT("LIGHT", "Light", 1),
    NORMAL("NORMAL", "Normal", 2),
    WARM("WARM", "Warm", 3),
    HEAVY("HEAVY", "Heavy", 4),
    UNKNOWN("UNKNOWN", "Unknown", null);

    companion object {
        fun fromCode(code: String?): GarmentWarmth =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

enum class GarmentCondition(val code: String, val displayName: String) {
    READY("READY", "Ready to wear"),
    WORN_REUSABLE("WORN_REUSABLE", "Worn but reusable"),
    NEEDS_IRONING("NEEDS_IRONING", "Needs ironing"),
    DIRTY("DIRTY", "Dirty / Needs washing");

    val isRecommendationEligible: Boolean
        get() = this != DIRTY

    companion object {
        fun fromCode(code: String?): GarmentCondition =
            entries.firstOrNull { it.code == code } ?: READY
    }
}

enum class GarmentAvailability(val code: String, val displayName: String) {
    READY("READY", "Ready"),
    WORN_REWEARABLE("WORN_REWEARABLE", "Worn (Rewearable)"),
    LAUNDRY("LAUNDRY", "In Laundry"),
    DRY_CLEANING("DRY_CLEANING", "Dry Cleaning"),
    PACKED_UNAVAILABLE("PACKED_UNAVAILABLE", "Packed / Unavailable"),
    ARCHIVED("ARCHIVED", "Archived");

    val isWearableCandidate: Boolean
        get() = this == READY || this == WORN_REWEARABLE

    companion object {
        fun fromCode(code: String?): GarmentAvailability =
            entries.firstOrNull { it.code == code } ?: READY
    }
}

enum class FormalityLevel(val code: String, val displayName: String) {
    FORMAL("FORMAL", "Formal"),
    BUSINESS_CASUAL("BUSINESS_CASUAL", "Business Casual"),
    CASUAL("CASUAL", "Casual"),
    TRADITIONAL("TRADITIONAL", "Traditional"),
    PT_ACTIVE("PT_ACTIVE", "PT / Active"),
    UNKNOWN("UNKNOWN", "Unknown");

    companion object {
        fun fromCode(code: String?): FormalityLevel =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
