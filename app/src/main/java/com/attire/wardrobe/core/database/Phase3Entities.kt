package com.attire.wardrobe.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "wear_records",
    indices = [
        Index(value = ["localDateIso"]),
        Index(value = ["localDateIso", "segmentCode"])
    ]
)
data class WearRecordEntity(
    @PrimaryKey
    val id: String,
    val localDateIso: String,
    val zoneId: String,
    val segmentCode: String,
    val wornAtEpochMs: Long,
    val outfitId: String?,
    val templateId: String?,
    val templateNameSnapshot: String?,
    val styleProfileCode: String,
    val occasion: String?,
    val notes: String?,
    val overrideReason: String?,
    val weatherTempC: Double?,
    val weatherConditionText: String?,
    val weatherPlaceName: String?,
    val workingEnvironmentCode: String? = null,
    val sourceCode: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "wear_record_items",
    primaryKeys = ["wearRecordId", "roleCode", "garmentId"],
    foreignKeys = [
        ForeignKey(
            entity = WearRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wearRecordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["wearRecordId"]),
        Index(value = ["garmentId"])
    ]
)
data class WearRecordItemEntity(
    val wearRecordId: String,
    val roleCode: String,
    val garmentId: String,
    val categoryCode: String,
    val displayNameSnapshot: String,
    val primaryColorCode: String,
    val secondaryColorCode: String?,
    val setIdSnapshot: String?
)

data class WearRecordWithItems(
    @Embedded val record: WearRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "wearRecordId"
    )
    val items: List<WearRecordItemEntity>
)

@Entity(
    tableName = "favourite_outfits",
    indices = [Index(value = ["updatedAtEpochMs"])]
)
data class FavouriteOutfitEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val templateId: String?,
    val notes: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "favourite_outfit_items",
    primaryKeys = ["favouriteOutfitId", "roleCode", "garmentId"],
    foreignKeys = [
        ForeignKey(
            entity = FavouriteOutfitEntity::class,
            parentColumns = ["id"],
            childColumns = ["favouriteOutfitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["favouriteOutfitId"]),
        Index(value = ["garmentId"])
    ]
)
data class FavouriteOutfitItemEntity(
    val favouriteOutfitId: String,
    val roleCode: String,
    val garmentId: String,
    val categoryCode: String,
    val displayNameSnapshot: String,
    val primaryColorCode: String
)

data class FavouriteOutfitWithItems(
    @Embedded val outfit: FavouriteOutfitEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "favouriteOutfitId"
    )
    val items: List<FavouriteOutfitItemEntity>
)

@Entity(
    tableName = "outfit_feedback",
    indices = [
        Index(value = ["typeCode"]),
        Index(value = ["targetKey"])
    ]
)
data class OutfitFeedbackEntity(
    @PrimaryKey
    val id: String,
    val targetKey: String,
    val typeCode: String,
    val reasonCode: String?,
    val contextTemplateId: String?,
    val styleProfileCode: String?,
    val occasion: String?,
    val garmentIdsCsv: String,
    val notes: String?,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "availability_events",
    foreignKeys = [
        ForeignKey(
            entity = GarmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["garmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["garmentId"]),
        Index(value = ["eventTimestampEpochMs"])
    ]
)
data class AvailabilityEventEntity(
    @PrimaryKey
    val id: String,
    val garmentId: String,
    val previousAvailabilityCode: String,
    val newAvailabilityCode: String,
    val eventTimestampEpochMs: Long,
    val expectedReturnDateIso: String?,
    val actualReturnTimestampEpochMs: Long?,
    val notes: String?
)

@Entity(
    tableName = "outfit_plans",
    indices = [Index(value = ["localDateIso"])]
)
data class OutfitPlanEntity(
    @PrimaryKey
    val id: String,
    val localDateIso: String,
    val zoneId: String,
    val segmentCode: String,
    val templateId: String,
    val templateNameSnapshot: String?,
    val occasion: String?,
    val notes: String?,
    val manualWeatherTempC: Double?,
    val manualWeatherIsRainy: Boolean?,
    val manualWeatherIsWindy: Boolean?,
    val confirmedWearRecordId: String?,
    val isLocked: Boolean = false,
    val tripId: String? = null,
    val weatherAssumptionCode: String? = null,
    val needsWeatherReevaluation: Boolean = false,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "outfit_plan_items",
    primaryKeys = ["planId", "roleCode", "garmentId"],
    foreignKeys = [
        ForeignKey(
            entity = OutfitPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["planId"]),
        Index(value = ["garmentId"])
    ]
)
data class OutfitPlanItemEntity(
    val planId: String,
    val roleCode: String,
    val garmentId: String,
    val categoryCode: String,
    val displayNameSnapshot: String,
    val primaryColorCode: String
)

data class OutfitPlanWithItems(
    @Embedded val plan: OutfitPlanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "planId"
    )
    val items: List<OutfitPlanItemEntity>
)
