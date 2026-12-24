package com.attire.wardrobe.core.model

import com.attire.wardrobe.domain.compatibility.MatrixRating
import kotlinx.serialization.Serializable
import java.util.UUID

// ---------------------------------------------------------------------------
// Reusable Weekly Dress Schedules (Part A §7)
// ---------------------------------------------------------------------------

data class DressScheduleEntry(
    val id: String = UUID.randomUUID().toString(),
    val scheduleId: String,
    /** ISO day of week: 1 = Monday .. 7 = Sunday */
    val dayOfWeek: Int,
    val segment: TimeSegment = TimeSegment.ALL_DAY,
    val templateId: String,
    val occasion: String? = null,
    val notes: String? = null
)

data class DressSchedule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String? = null,
    val isArchived: Boolean = false,
    val entries: List<DressScheduleEntry> = emptyList(),
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long = createdAtEpochMs
)

// ---------------------------------------------------------------------------
// Multi-Day Planning (Part A §§5–12)
// ---------------------------------------------------------------------------

enum class PlannedWeatherAssumption(val code: String, val displayName: String) {
    FORECAST("FORECAST", "Forecast available"),
    MANUAL("MANUAL", "Manual weather assumption"),
    UNKNOWN("UNKNOWN", "Weather not considered");

    companion object {
        fun fromCode(code: String?): PlannedWeatherAssumption =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

enum class PlanConflictSeverity(val code: String, val displayName: String) {
    CONFIRMED_CONFLICT("CONFIRMED_CONFLICT", "Confirmed conflict"),
    POTENTIAL_AVAILABILITY("POTENTIAL_AVAILABILITY", "Potential availability issue"),
    PERMITTED_REUSE("PERMITTED_REUSE", "Permitted garment reuse")
}

data class PlanConflictItem(
    val planId: String,
    val severity: PlanConflictSeverity,
    val message: String,
    val garmentId: String? = null
)

data class DayPlanSlotConfig(
    val localDateIso: String,
    val segment: TimeSegment,
    val template: DressCodeTemplate,
    val occasion: String? = null,
    val notes: String? = null,
    val manualWeather: WeatherContext? = null,
    val isDateOverride: Boolean = false,
    val exposure: ExposureLevel? = null,
    val dailyThermalPreference: DailyThermalPreference = DailyThermalPreference.NORMAL,
    val layeringPreference: LayeringPreference? = null
)

data class MultiDayPlanRequest(
    val slots: List<DayPlanSlotConfig>,
    val wardrobe: List<Garment>,
    val garmentSets: List<GarmentSet>,
    val existingPlans: List<OutfitPlan> = emptyList(),
    val actualWearHistory: List<WearRecord> = emptyList(),
    val feedback: List<OutfitFeedback> = emptyList(),
    val favouriteOutfits: List<FavouriteOutfit> = emptyList(),
    val openAvailabilityEvents: Map<String, AvailabilityEvent> = emptyMap(),
    val forecastByDateSegment: Map<Pair<String, TimeSegment>, WeatherContext> = emptyMap(),
    val styleProfile: StyleProfile = StyleProfile.DEFAULT,
    val rotationConfig: RotationConfig = RotationConfig(),
    val preferenceLearningEnabled: Boolean = true,
    val excludedGarmentIds: Set<String> = emptySet(),
    val lockedGarmentIds: Set<String> = emptySet(),
    val preserveLockedPlans: Boolean = true,
    val preserveExistingPlans: Boolean = true,
    val allowConditionalLaundryReturns: Boolean = true,
    val maintenanceEvents: List<GarmentMaintenanceEvent> = emptyList(),
    val reusabilityConfig: ReusabilityConfig = ReusabilityConfig(),
    val workingEnvironment: WorkingEnvironment = WorkingEnvironment.NORMAL_MIXED,
    val weatherLayerPreferences: WeatherLayerPreferences = WeatherLayerPreferences(),
    val approvedTemplates: List<DressCodeTemplate> = emptyList(),
    val defaultExposure: ExposureLevel = ExposureLevel.MIXED,
    val defaultLayeringPreference: LayeringPreference = LayeringPreference.REMOVABLE,
    val zoneId: String = "UTC",
    val maxDaysLimit: Int = 14
)

data class MultiDayPlanCandidate(
    val slot: DayPlanSlotConfig,
    val plan: OutfitPlan?,
    val weatherAssumption: PlannedWeatherAssumption,
    val preservedExisting: Boolean,
    val conditionalLaundryGarmentIds: List<String> = emptyList(),
    val diagnostics: List<String> = emptyList(),
    val warnings: List<String> = emptyList(),
    val score: Double = 0.0
)

data class MultiDayPlanResult(
    val candidates: List<MultiDayPlanCandidate>,
    val conflicts: List<PlanConflictItem>,
    val generationDurationMs: Long,
    val wasTruncatedToLimit: Boolean = false
)

// ---------------------------------------------------------------------------
// Travel & Packing Assistant (Part B §§13–21)
// ---------------------------------------------------------------------------

enum class TripStatus(val code: String, val displayName: String) {
    DRAFT("DRAFT", "Draft"),
    UPCOMING("UPCOMING", "Upcoming"),
    ONGOING("ONGOING", "Ongoing"),
    COMPLETED("COMPLETED", "Completed"),
    ARCHIVED("ARCHIVED", "Archived");

    companion object {
        fun fromCode(code: String?): TripStatus =
            entries.firstOrNull { it.code == code } ?: UPCOMING
    }
}

enum class PackingStyle(val code: String, val displayName: String, val reuseBonus: Double) {
    PACK_LIGHT("PACK_LIGHT", "Pack light", 22.0),
    BALANCED("BALANCED", "Balanced", 12.0),
    EXTRA_VARIETY("EXTRA_VARIETY", "Prefer additional variety", 0.0);

    companion object {
        fun fromCode(code: String?): PackingStyle =
            entries.firstOrNull { it.code == code } ?: BALANCED
    }
}

enum class TripLaundryAssumption(val code: String, val displayName: String) {
    NO_LAUNDRY("NO_LAUNDRY", "No laundry available"),
    LAUNDRY_AVAILABLE("LAUNDRY_AVAILABLE", "Laundry available during trip"),
    UNKNOWN("UNKNOWN", "Unknown");

    companion object {
        fun fromCode(code: String?): TripLaundryAssumption =
            entries.firstOrNull { it.code == code } ?: NO_LAUNDRY
    }
}

data class Trip(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val destination: String,
    val weatherLocationId: String? = null,
    val startDateIso: String,
    val endDateIso: String,
    val purpose: String? = null,
    val notes: String? = null,
    val expectedTempC: Double? = null,
    val expectedIsRainy: Boolean = false,
    val laundryAssumption: TripLaundryAssumption = TripLaundryAssumption.NO_LAUNDRY,
    val packingStyle: PackingStyle = PackingStyle.BALANCED,
    val includeBackupClothing: Boolean = false,
    val includeWarmLayers: Boolean = false,
    val preferReusableOuterwear: Boolean = true,
    val maxShoes: Int? = null,
    val excludedGarmentIds: Set<String> = emptySet(),
    val alwaysIncludeGarmentIds: Set<String> = emptySet(),
    val defaultTemplateId: String? = null,
    val status: TripStatus = TripStatus.UPCOMING,
    val isActiveTripMode: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long = createdAtEpochMs
)

data class TripActivity(
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val localDateIso: String,
    val segment: TimeSegment = TimeSegment.ALL_DAY,
    val title: String,
    val templateId: String,
    val notes: String? = null,
    val plannedOutfitId: String? = null
)

data class PackingItem(
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val garmentId: String? = null,
    val manualLabel: String? = null,
    val categoryCode: String,
    val plannedUseCount: Int = 1,
    val isPacked: Boolean = false,
    val isBackup: Boolean = false,
    val notes: String? = null,
    val addedAfterInitialPacking: Boolean = false
)

// ---------------------------------------------------------------------------
// Wardrobe Insights & Coverage (Part C §§22–29 & Part D §30)
// ---------------------------------------------------------------------------

enum class InsightsPeriod(val code: String, val displayName: String, val days: Int?) {
    LAST_7_DAYS("LAST_7_DAYS", "Last 7 days", 7),
    LAST_30_DAYS("LAST_30_DAYS", "Last 30 days", 30),
    LAST_90_DAYS("LAST_90_DAYS", "Last 90 days", 90),
    LAST_365_DAYS("LAST_365_DAYS", "Last 365 days", 365),
    ALL_TIME("ALL_TIME", "All time", null),
    CUSTOM("CUSTOM", "Custom range", null);

    companion object {
        fun fromCode(code: String?): InsightsPeriod =
            entries.firstOrNull { it.code == code } ?: LAST_30_DAYS
    }
}

data class GarmentUsageStat(
    val garment: Garment,
    val distinctWearDays: Int,
    val wearSessionCount: Int,
    val lastWornDateIso: String?,
    val daysSinceLastWear: Int?
)

data class ColourUsageStat(
    val color: GarmentColor,
    val wardrobeCount: Int,
    val wearSessionCount: Int
)

data class PairingInsight(
    val garmentIds: List<String>,
    val label: String,
    val wearCount: Int,
    val isExplicitlyLiked: Boolean,
    val isFavourite: Boolean,
    val isDisliked: Boolean
)

data class LaundryInsightsSummary(
    val currentlyInLaundry: Int,
    val currentlyInDryCleaning: Int,
    val upcomingReturns: Int,
    val overdueReturns: Int,
    val completedEvents: Int,
    val averageTurnaroundDays: Double?
)

data class WardrobeInsightsReport(
    val period: InsightsPeriod,
    val fromDateIso: String?,
    val toDateIso: String?,
    val totalActiveGarments: Int,
    val availableGarments: Int,
    val inLaundryOrCleaning: Int,
    val recordedOutfitsWorn: Int,
    val distinctActiveGarmentsWorn: Int,
    val activeGarmentsWithoutWearInPeriod: Int,
    /** Distinct active garments worn in period / current active garments. */
    val utilisationRatio: Double,
    val mostWornByCategory: Map<GarmentCategory, List<GarmentUsageStat>>,
    val underusedGarments: List<GarmentUsageStat>,
    val wardrobeColourDistribution: List<ColourUsageStat>,
    val wornColourByCategory: Map<GarmentCategory, List<ColourUsageStat>>,
    val frequentPairings: List<PairingInsight>,
    val recentlyWornGarments: List<GarmentUsageStat>,
    val approachingRotationGarments: List<GarmentUsageStat>,
    val longUnwornGarments: List<GarmentUsageStat>,
    val laundrySummary: LaundryInsightsSummary
)

enum class CoverageStatus(val code: String, val displayName: String) {
    SUFFICIENT("SUFFICIENT", "Sufficient"),
    TEMPORARILY_UNAVAILABLE("TEMPORARILY_UNAVAILABLE", "Temporarily unavailable"),
    MISSING_FROM_WARDROBE("MISSING_FROM_WARDROBE", "Missing from wardrobe"),
    INCOMPLETE_MATCHING_SET("INCOMPLETE_MATCHING_SET", "Incomplete matching set"),
    INCOMPLETE_METADATA("INCOMPLETE_METADATA", "Incomplete garment information"),
    NO_COMPATIBLE_COMBINATION("NO_COMPATIBLE_COMBINATION", "No structurally compatible combination"),
    LIMITED_OPTIONS("LIMITED_OPTIONS", "Limited styling options")
}

data class CoverageGapItem(
    val title: String,
    val detail: String,
    val status: CoverageStatus,
    val templateId: String? = null,
    val category: GarmentCategory? = null,
    val canonicalKey: String = "",
    val affectedTemplateIds: List<String> = emptyList(),
    val affectedTemplateNames: List<String> = emptyList()
)

data class TemplateCoverageSummary(
    val templateId: String,
    val templateName: String,
    val seasons: Set<SeasonalClassification>,
    val isStructurallyComplete: Boolean,
    val isCurrentlyWearable: Boolean,
    val missingRoles: List<OutfitSlotRole> = emptyList(),
    val unavailableRoles: List<OutfitSlotRole> = emptyList()
)

data class GarmentCompatibilitySummary(
    val garmentId: String,
    val fulfilledRoles: Set<OutfitSlotRole>,
    val compatibleTemplates: List<DressCodeTemplate>,
    val isCurrentlyEligible: Boolean,
    val statusSummary: String,
    val restrictionReason: String? = null,
    val supportingDescription: String? = null
)

data class WardrobeCoverageReport(
    val items: List<CoverageGapItem>,
    val limitedPairingGarments: List<Pair<Garment, String>>,
    val templateSummaries: List<TemplateCoverageSummary> = emptyList()
)

// ---------------------------------------------------------------------------
// Advanced Fashion Rule Management (Part D §31)
// ---------------------------------------------------------------------------

data class RulePreferenceOverride(
    val ruleId: String,
    val isEnabled: Boolean,
    val updatedAtEpochMs: Long
)

enum class CompatibilityMatrixType(val code: String, val displayName: String) {
    JACKET_TROUSERS("JACKET_TROUSERS", "Jacket & Trousers"),
    SHIRT_TIE("SHIRT_TIE", "Shirt & Tie"),
    TROUSERS_SHOES("TROUSERS_SHOES", "Trousers & Shoes");

    companion object {
        fun fromCode(code: String?): CompatibilityMatrixType =
            entries.firstOrNull { it.code == code } ?: JACKET_TROUSERS
    }
}

data class CompatibilityMatrixOverride(
    val matrixType: CompatibilityMatrixType,
    val keyA: String,
    val keyB: String,
    val rating: MatrixRating,
    val updatedAtEpochMs: Long
)

@Serializable
data class ImportedRulePackPayload(
    val packId: String,
    val name: String,
    val schemaVersion: Int,
    val version: String,
    val softRuleOverrides: Map<String, Boolean> = emptyMap(),
    val matrixOverrides: List<ImportedMatrixOverrideItem> = emptyList()
)

@Serializable
data class ImportedMatrixOverrideItem(
    val matrixTypeCode: String,
    val keyA: String,
    val keyB: String,
    val ratingCode: String
)

data class ImportedRulePack(
    val packId: String,
    val name: String,
    val schemaVersion: Int,
    val version: String,
    val isActive: Boolean,
    val rawJson: String,
    val importedAtEpochMs: Long
)

// ---------------------------------------------------------------------------
// Optional Dress Schedule Import (Part E §32)
// ---------------------------------------------------------------------------

enum class ImportSourceType(val code: String, val displayName: String) {
    SHARESHEET("SHARESHEET", "Android Sharesheet"),
    JSON("JSON", "Structured JSON"),
    CSV("CSV", "Structured CSV");

    companion object {
        fun fromCode(code: String?): ImportSourceType =
            entries.firstOrNull { it.code == code } ?: SHARESHEET
    }
}

enum class ImportConflictResolution(val code: String, val displayName: String) {
    KEEP_EXISTING("KEEP_EXISTING", "Keep existing plan"),
    REPLACE_WITH_IMPORTED("REPLACE_WITH_IMPORTED", "Replace with imported"),
    SKIP("SKIP", "Skip")
}

data class ImportedScheduleCandidate(
    val sourceId: String? = null,
    val localDateIso: String,
    val segment: TimeSegment = TimeSegment.ALL_DAY,
    val rawDressDescription: String,
    val mappedTemplateId: String? = null,
    val occasion: String? = null,
    val location: String? = null,
    val isAmbiguous: Boolean = false,
    val hasConflict: Boolean = false,
    val isDuplicateSource: Boolean = false,
    val existingPlanSummary: String? = null,
    val resolution: ImportConflictResolution = ImportConflictResolution.KEEP_EXISTING
)

data class ImportSourceRecord(
    val id: String = UUID.randomUUID().toString(),
    val sourceType: ImportSourceType,
    val sourceIdentifier: String?,
    val sourceHash: String,
    val summary: String,
    val importedCount: Int,
    val importedAtEpochMs: Long
)
