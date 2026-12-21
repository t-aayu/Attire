package com.attire.wardrobe.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "dress_schedules")
data class DressScheduleEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val isArchived: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "dress_schedule_entries",
    foreignKeys = [
        ForeignKey(
            entity = DressScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["scheduleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["scheduleId"]),
        Index(value = ["scheduleId", "dayOfWeek"])
    ]
)
data class DressScheduleEntryEntity(
    @PrimaryKey val id: String,
    val scheduleId: String,
    val dayOfWeek: Int,
    val segmentCode: String,
    val templateId: String,
    val occasion: String?,
    val notes: String?
)

data class DressScheduleWithEntries(
    @Embedded val schedule: DressScheduleEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "scheduleId"
    )
    val entries: List<DressScheduleEntryEntity>
)

@Entity(
    tableName = "trips",
    indices = [Index(value = ["startDateIso"]), Index(value = ["statusCode"])]
)
data class TripEntity(
    @PrimaryKey val id: String,
    val name: String,
    val destination: String,
    val weatherLocationId: String?,
    val startDateIso: String,
    val endDateIso: String,
    val purpose: String?,
    val notes: String?,
    val expectedTempC: Double?,
    val expectedIsRainy: Boolean,
    val laundryAssumptionCode: String,
    val packingStyleCode: String,
    val includeBackupClothing: Boolean,
    val includeWarmLayers: Boolean,
    val preferReusableOuterwear: Boolean,
    val maxShoes: Int?,
    val excludedGarmentIdsCsv: String,
    val alwaysIncludeGarmentIdsCsv: String,
    val defaultTemplateId: String?,
    val statusCode: String,
    val isActiveTripMode: Boolean,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "trip_activities",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"]), Index(value = ["localDateIso"])]
)
data class TripActivityEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val localDateIso: String,
    val segmentCode: String,
    val title: String,
    val templateId: String,
    val notes: String?,
    val plannedOutfitId: String?
)

@Entity(
    tableName = "packing_items",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"]), Index(value = ["garmentId"])]
)
data class PackingItemEntity(
    @PrimaryKey val id: String,
    val tripId: String,
    val garmentId: String?,
    val manualLabel: String?,
    val categoryCode: String,
    val plannedUseCount: Int,
    val isPacked: Boolean,
    val isBackup: Boolean,
    val notes: String?,
    val addedAfterInitialPacking: Boolean
)

@Entity(tableName = "rule_preference_overrides")
data class RulePreferenceOverrideEntity(
    @PrimaryKey val ruleId: String,
    val isEnabled: Boolean,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "compatibility_matrix_overrides",
    primaryKeys = ["matrixTypeCode", "keyA", "keyB"]
)
data class CompatibilityMatrixOverrideEntity(
    val matrixTypeCode: String,
    val keyA: String,
    val keyB: String,
    val ratingCode: String,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "imported_rule_packs")
data class ImportedRulePackEntity(
    @PrimaryKey val packId: String,
    val name: String,
    val schemaVersion: Int,
    val version: String,
    val isActive: Boolean,
    val rawJson: String,
    val importedAtEpochMs: Long
)

@Entity(
    tableName = "import_source_records",
    indices = [Index(value = ["sourceHash"]), Index(value = ["sourceIdentifier"])]
)
data class ImportSourceRecordEntity(
    @PrimaryKey val id: String,
    val sourceTypeCode: String,
    val sourceIdentifier: String?,
    val sourceHash: String,
    val summary: String,
    val importedCount: Int,
    val importedAtEpochMs: Long
)
