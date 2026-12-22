package com.attire.wardrobe.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class BackupManifest(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val appVersion: String,
    val dbSchemaVersion: Int,
    val rulePackVersion: String,
    val createdAtEpochMs: Long,
    val isEncrypted: Boolean,
    val counts: BackupRecordCounts,
    val fileSha256: Map<String, String>
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 5
    }
}

@Serializable
data class BackupRecordCounts(
    val garments: Int = 0,
    val photos: Int = 0,
    val garmentSets: Int = 0,
    val dressTemplates: Int = 0,
    val selectedOutfits: Int = 0,
    val wearRecords: Int = 0,
    val outfitPlans: Int = 0,
    val favouriteOutfits: Int = 0,
    val feedback: Int = 0,
    val availabilityEvents: Int = 0,
    val weatherLocations: Int = 0,
    val dressSchedules: Int = 0,
    val trips: Int = 0,
    val packingItems: Int = 0,
    val ruleOverrides: Int = 0
)

@Serializable
data class BackupGarment(
    val id: String,
    val categoryCode: String,
    val subtype: String? = null,
    val displayName: String,
    val availabilityCode: String,
    val conditionCode: String = "READY",
    val isFavourite: Boolean,
    val primaryColorCode: String,
    val primaryColorSourceCode: String,
    val primaryColorConfirmed: Boolean,
    val primaryColorSampledRgb: Int? = null,
    val primaryColorDetectionVersion: String? = null,
    val secondaryColorCode: String? = null,
    val secondaryColorSourceCode: String? = null,
    val secondaryColorConfirmed: Boolean = false,
    val secondaryColorSampledRgb: Int? = null,
    val patternCode: String,
    val warmthCode: String,
    val formalityTagsCsv: String = "",
    val brand: String? = null,
    val fabricOrTexture: String? = null,
    val seasonTagsCsv: String = "",
    val fit: String? = null,
    val isWaterproof: Boolean? = null,
    val careNotes: String? = null,
    val notes: String? = null,
    val setId: String? = null,
    val shirtIroningTypeCode: String? = null,
    val customMaxWearsSinceCleaning: Int? = null,
    val customMaxWearsSinceIroning: Int? = null,
    val availabilityUpdatedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val archivedAtEpochMs: Long? = null
)

@Serializable
data class BackupGarmentPhoto(
    val id: String,
    val garmentId: String,
    val archiveEntryPath: String,
    val relativePath: String,
    val mimeType: String,
    val widthPx: Int,
    val heightPx: Int,
    val sha256: String,
    val isPrimary: Boolean,
    val createdAtEpochMs: Long
)

@Serializable
data class BackupGarmentsPayload(
    val garments: List<BackupGarment> = emptyList(),
    val photos: List<BackupGarmentPhoto> = emptyList()
)

@Serializable
data class BackupGarmentSetMember(
    val setId: String,
    val garmentId: String,
    val roleCode: String,
    val isRequired: Boolean
)

@Serializable
data class BackupGarmentSet(
    val id: String,
    val label: String,
    val typeCode: String,
    val standalonePolicyCode: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val members: List<BackupGarmentSetMember> = emptyList()
)

@Serializable
data class BackupDressTemplateSlot(
    val templateId: String,
    val roleCode: String,
    val allowedCategoriesCsv: String,
    val requirementCode: String,
    val requiresMatchingSet: Boolean
)

@Serializable
data class BackupDressTemplate(
    val id: String,
    val name: String,
    val description: String? = null,
    val version: Int,
    val prohibitedCategoriesCsv: String,
    val requiresMatchingSet: Boolean,
    val isBuiltIn: Boolean,
    val isDefault: Boolean,
    val isArchived: Boolean,
    val dressCodeKindCode: String = "GENERAL",
    val associatedDressCodesCsv: String = "",
    val suitableSeasonsCsv: String = "SUMMER,LIGHT_SUMMER,LIGHT_WINTER,WINTER",
    val requiresFormalOuterLayer: Boolean = false,
    val isEnabled: Boolean = true,
    val isBandhgalaCeremonial: Boolean = false,
    val approvedWeatherLayersCsv: String = "",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val slots: List<BackupDressTemplateSlot> = emptyList()
)

@Serializable
data class BackupSelectedOutfitItem(
    val selectedOutfitId: String,
    val roleCode: String,
    val garmentId: String,
    val displayNameSnapshot: String,
    val primaryColorCodeSnapshot: String,
    val categoryCodeSnapshot: String
)

@Serializable
data class BackupSelectedOutfit(
    val id: String,
    val localDateIso: String,
    val zoneId: String,
    val segmentCode: String,
    val templateId: String,
    val templateVersion: Int,
    val styleProfileCode: String,
    val exposureCode: String,
    val coldToleranceCode: String,
    val weatherTempC: Double? = null,
    val weatherIsRainy: Boolean,
    val weatherIsWindy: Boolean,
    val weatherSourceCode: String,
    val sourceCode: String,
    val rulePackVersion: String,
    val isCompliantWithTemplate: Boolean,
    val lockedGarmentIdsCsv: String,
    val excludedGarmentIdsCsv: String,
    val dailyThermalPrefCode: String = "NORMAL",
    val layeringPrefCode: String = "REMOVABLE",
    val manualSeasonCode: String? = null,
    val updatedAtEpochMs: Long,
    val items: List<BackupSelectedOutfitItem> = emptyList()
)

@Serializable
data class BackupWearRecordItem(
    val wearRecordId: String,
    val roleCode: String,
    val garmentId: String,
    val categoryCode: String,
    val displayNameSnapshot: String,
    val primaryColorCode: String,
    val secondaryColorCode: String? = null,
    val setIdSnapshot: String? = null
)

@Serializable
data class BackupWearRecord(
    val id: String,
    val localDateIso: String,
    val zoneId: String,
    val segmentCode: String,
    val wornAtEpochMs: Long,
    val outfitId: String? = null,
    val templateId: String? = null,
    val templateNameSnapshot: String? = null,
    val styleProfileCode: String,
    val occasion: String? = null,
    val notes: String? = null,
    val overrideReason: String? = null,
    val weatherTempC: Double? = null,
    val weatherConditionText: String? = null,
    val weatherPlaceName: String? = null,
    val workingEnvironmentCode: String? = null,
    val sourceCode: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val items: List<BackupWearRecordItem> = emptyList()
)

@Serializable
data class BackupOutfitPlanItem(
    val planId: String,
    val roleCode: String,
    val garmentId: String,
    val categoryCode: String,
    val displayNameSnapshot: String,
    val primaryColorCode: String
)

@Serializable
data class BackupOutfitPlan(
    val id: String,
    val localDateIso: String,
    val zoneId: String,
    val segmentCode: String,
    val templateId: String,
    val templateNameSnapshot: String? = null,
    val occasion: String? = null,
    val notes: String? = null,
    val manualWeatherTempC: Double? = null,
    val manualWeatherIsRainy: Boolean? = null,
    val manualWeatherIsWindy: Boolean? = null,
    val confirmedWearRecordId: String? = null,
    val isLocked: Boolean = false,
    val tripId: String? = null,
    val weatherAssumptionCode: String? = null,
    val needsWeatherReevaluation: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val items: List<BackupOutfitPlanItem> = emptyList()
)

@Serializable
data class BackupFavouriteOutfitItem(
    val favouriteOutfitId: String,
    val roleCode: String,
    val garmentId: String,
    val categoryCode: String,
    val displayNameSnapshot: String,
    val primaryColorCode: String
)

@Serializable
data class BackupFavouriteOutfit(
    val id: String,
    val name: String,
    val templateId: String? = null,
    val notes: String? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val items: List<BackupFavouriteOutfitItem> = emptyList()
)

@Serializable
data class BackupOutfitFeedback(
    val id: String,
    val targetKey: String,
    val typeCode: String,
    val reasonCode: String? = null,
    val contextTemplateId: String? = null,
    val styleProfileCode: String? = null,
    val occasion: String? = null,
    val garmentIdsCsv: String,
    val notes: String? = null,
    val createdAtEpochMs: Long
)

@Serializable
data class BackupAvailabilityEvent(
    val id: String,
    val garmentId: String,
    val previousAvailabilityCode: String,
    val newAvailabilityCode: String,
    val eventTimestampEpochMs: Long,
    val expectedReturnDateIso: String? = null,
    val actualReturnTimestampEpochMs: Long? = null,
    val notes: String? = null
)

@Serializable
data class BackupWeatherLocation(
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
    val isDefault: Boolean,
    val createdAtEpochMs: Long
)

@Serializable
data class BackupSettingsPayload(
    val themeModeCode: String,
    val useDynamicColor: Boolean,
    val defaultStyleProfileCode: String,
    val wardrobeViewModeCode: String,
    val coldToleranceCode: String,
    val lastTemplateId: String? = null,
    val lastExposureCode: String,
    val lastSegmentCode: String,
    val autoWeatherEnabled: Boolean,
    val weatherRefreshIntervalCode: String,
    val rotationModeCode: String,
    val customRotationIntervalsCsv: String,
    val preferenceLearningEnabled: Boolean,
    val defaultWearSegmentCode: String,
    val postWearPromptEnabled: Boolean,
    val autoPrepEnabled: Boolean,
    val autoPrepHour: Int,
    val autoPrepMinute: Int,
    val morningReminderEnabled: Boolean,
    val morningReminderHour: Int,
    val morningReminderMinute: Int,
    val morningNotifyEvenIfNoOutfit: Boolean,
    val eveningPlanningReminderEnabled: Boolean,
    val eveningPlanningHour: Int,
    val eveningPlanningMinute: Int,
    val wearConfirmReminderEnabled: Boolean,
    val wearConfirmHour: Int,
    val wearConfirmMinute: Int,
    val laundryReminderEnabled: Boolean,
    val backupFailureNotificationEnabled: Boolean,
    val notificationPrivacyModeCode: String,
    val reminderWeekdaysCsv: String,
    val backgroundWeatherIntervalCode: String,
    val widgetPrivacyModeCode: String,
    val reusabilityEnabled: Boolean = true,
    val permapressCoveredLimit: Int = 3,
    val permapressExposedLimit: Int = 2,
    val regularCoveredLimit: Int = 2,
    val regularExposedLimit: Int = 1,
    val trouserCleanIndoorLimit: Int = 3,
    val trouserNormalMixedLimit: Int = 2,
    val trouserDustyFieldLimit: Int = 1,
    val trouserCustomLimit: Int = 2,
    val defaultWorkingEnvironmentCode: String = "NORMAL_MIXED",
    val overcoatRemovedIndoors: Boolean = true
)

@Serializable
data class RestoreJournal(
    val operationId: String,
    val phase: String, // "STAGING", "DB_APPLIED", "FILES_COMMITTED"
    val stagingDirPath: String,
    val safetyBackupPath: String? = null,
    val startedAtEpochMs: Long
)

@Serializable
data class BackupDressScheduleEntry(
    val id: String,
    val scheduleId: String,
    val dayOfWeek: Int,
    val segmentCode: String,
    val templateId: String,
    val occasion: String? = null,
    val notes: String? = null
)

@Serializable
data class BackupDressSchedule(
    val id: String,
    val name: String,
    val description: String? = null,
    val isArchived: Boolean,
    val dressCodeKindCode: String = "GENERAL",
    val associatedDressCodesCsv: String = "",
    val suitableSeasonsCsv: String = "SUMMER,LIGHT_SUMMER,LIGHT_WINTER,WINTER",
    val requiresFormalOuterLayer: Boolean = false,
    val isEnabled: Boolean = true,
    val isBandhgalaCeremonial: Boolean = false,
    val approvedWeatherLayersCsv: String = "",
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val entries: List<BackupDressScheduleEntry> = emptyList()
)

@Serializable
data class BackupTripActivity(
    val id: String,
    val tripId: String,
    val localDateIso: String,
    val segmentCode: String,
    val title: String,
    val templateId: String,
    val notes: String? = null,
    val plannedOutfitId: String? = null
)

@Serializable
data class BackupPackingItem(
    val id: String,
    val tripId: String,
    val garmentId: String? = null,
    val manualLabel: String? = null,
    val categoryCode: String,
    val plannedUseCount: Int,
    val isPacked: Boolean,
    val isBackup: Boolean,
    val notes: String? = null,
    val addedAfterInitialPacking: Boolean
)

@Serializable
data class BackupTrip(
    val id: String,
    val name: String,
    val destination: String,
    val weatherLocationId: String? = null,
    val startDateIso: String,
    val endDateIso: String,
    val purpose: String? = null,
    val notes: String? = null,
    val expectedTempC: Double? = null,
    val expectedIsRainy: Boolean = false,
    val laundryAssumptionCode: String,
    val packingStyleCode: String,
    val includeBackupClothing: Boolean = false,
    val includeWarmLayers: Boolean = false,
    val preferReusableOuterwear: Boolean = true,
    val maxShoes: Int? = null,
    val excludedGarmentIdsCsv: String = "",
    val alwaysIncludeGarmentIdsCsv: String = "",
    val defaultTemplateId: String? = null,
    val statusCode: String,
    val isActiveTripMode: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupRulePreferenceOverride(
    val ruleId: String,
    val isEnabled: Boolean,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupCompatibilityMatrixOverride(
    val matrixTypeCode: String,
    val keyA: String,
    val keyB: String,
    val ratingCode: String,
    val updatedAtEpochMs: Long
)

@Serializable
data class BackupImportedRulePack(
    val packId: String,
    val name: String,
    val schemaVersion: Int,
    val version: String,
    val isActive: Boolean,
    val rawJson: String,
    val importedAtEpochMs: Long
)

@Serializable
data class BackupImportSourceRecord(
    val id: String,
    val sourceTypeCode: String,
    val sourceIdentifier: String? = null,
    val sourceHash: String,
    val summary: String,
    val importedCount: Int,
    val importedAtEpochMs: Long
)

@Serializable
data class BackupMaintenanceEvent(
    val id: String,
    val garmentId: String,
    val eventTypeCode: String,
    val timestampEpochMs: Long,
    val alsoMarkedPresentable: Boolean,
    val notes: String? = null
)

@Serializable
data class BackupPhase5Payload(
    val dressSchedules: List<BackupDressSchedule> = emptyList(),
    val trips: List<BackupTrip> = emptyList(),
    val tripActivities: List<BackupTripActivity> = emptyList(),
    val packingItems: List<BackupPackingItem> = emptyList(),
    val ruleOverrides: List<BackupRulePreferenceOverride> = emptyList(),
    val matrixOverrides: List<BackupCompatibilityMatrixOverride> = emptyList(),
    val importedRulePacks: List<BackupImportedRulePack> = emptyList(),
    val importSourceRecords: List<BackupImportSourceRecord> = emptyList(),
    val maintenanceEvents: List<BackupMaintenanceEvent> = emptyList()
)
