package com.attire.wardrobe.core.model

import java.util.UUID

enum class ShirtIroningType(val code: String, val displayName: String) {
    PERMAPRESS_NON_IRON("PERMAPRESS_NON_IRON", "Permapress / Non-Iron"),
    REGULAR_IRON("REGULAR_IRON", "Regular Iron"),
    UNKNOWN("UNKNOWN", "Unknown");

    companion object {
        fun fromCode(code: String?): ShirtIroningType =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

enum class WorkingEnvironment(val code: String, val displayName: String, val defaultTrouserLimit: Int) {
    CLEAN_INDOOR("CLEAN_INDOOR", "Clean / Mostly Indoor", 3),
    NORMAL_MIXED("NORMAL_MIXED", "Normal / Mixed", 2),
    DUSTY_FIELD("DUSTY_FIELD", "Dusty / Field Intensive", 1),
    CUSTOM("CUSTOM", "Custom", 2);

    companion object {
        fun fromCode(code: String?): WorkingEnvironment =
            entries.firstOrNull { it.code == code } ?: NORMAL_MIXED
    }
}

enum class MaintenanceEventType(val code: String, val displayName: String) {
    IRONED("IRONED", "Marked as Ironed"),
    CLEANED("CLEANED", "Marked as Clean"),
    INSPECTED_REUSABLE("INSPECTED_REUSABLE", "Marked Reusable After Inspection");

    companion object {
        fun fromCode(code: String?): MaintenanceEventType =
            entries.firstOrNull { it.code == code } ?: CLEANED
    }
}

data class GarmentMaintenanceEvent(
    val id: String = UUID.randomUUID().toString(),
    val garmentId: String,
    val eventType: MaintenanceEventType,
    val timestampEpochMs: Long,
    val alsoMarkedPresentable: Boolean = false,
    val notes: String? = null
)

data class ReusabilityConfig(
    val enabled: Boolean = true,
    val permapressCoveredLimit: Int = 3,
    val permapressExposedLimit: Int = 2,
    val regularCoveredLimit: Int = 2,
    val regularExposedLimit: Int = 1,
    val bareShirtLimit: Int = 1,
    val unknownCoveredLimit: Int = 2,
    val unknownExposedLimit: Int = 1,
    val trouserCleanIndoorLimit: Int = 3,
    val trouserNormalMixedLimit: Int = 2,
    val trouserDustyFieldLimit: Int = 1,
    val trouserCustomLimit: Int = 2,
    val defaultWorkingEnvironment: WorkingEnvironment = WorkingEnvironment.NORMAL_MIXED,
    val overcoatRemovedIndoors: Boolean = true
) {
    fun trouserLimitFor(environment: WorkingEnvironment): Int = when (environment) {
        WorkingEnvironment.CLEAN_INDOOR -> trouserCleanIndoorLimit
        WorkingEnvironment.NORMAL_MIXED -> trouserNormalMixedLimit
        WorkingEnvironment.DUSTY_FIELD -> trouserDustyFieldLimit
        WorkingEnvironment.CUSTOM -> trouserCustomLimit
    }.coerceAtLeast(1)
}

data class GarmentWearCounters(
    val lifetimeWears: Int = 0,
    val lastWornDateIso: String? = null,
    val wearsSinceCleaning: Int = 0,
    val wearsSinceIroning: Int = 0,
    val lastCleaningEpochMs: Long? = null,
    val lastIroningEpochMs: Long? = null,
    val hasDustyWearSinceCleaning: Boolean = false,
    val inspectedReusableAfterLastWear: Boolean = false
)

enum class ReusabilityStatus(val code: String, val displayName: String) {
    PHYSICALLY_UNAVAILABLE("PHYSICALLY_UNAVAILABLE", "Physically unavailable"),
    AVAILABLE_REUSABLE("AVAILABLE_REUSABLE", "Available and reusable"),
    NOT_RECOMMENDED_FOR_LAYER("NOT_RECOMMENDED_FOR_LAYER", "Not recommended for this layer"),
    REQUIRES_IRONING("REQUIRES_IRONING", "Needs ironing"),
    REQUIRES_CLEANING("REQUIRES_CLEANING", "Cleaning recommended"),
    INSUFFICIENT_INFO("INSUFFICIENT_INFO", "Unknown ironing type (conservative)")
}

data class ReusabilityEvaluation(
    val status: ReusabilityStatus,
    val currentWears: Int,
    val maxAllowedWears: Int,
    val remainingWears: Int,
    val message: String? = null
)
