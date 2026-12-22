package com.attire.wardrobe.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "selected_outfits",
    indices = [Index(value = ["localDateIso", "segmentCode"], unique = true)]
)
data class SelectedOutfitEntity(
    @PrimaryKey
    val id: String,
    val localDateIso: String,
    val zoneId: String,
    val segmentCode: String,
    val templateId: String,
    val templateVersion: Int,
    val styleProfileCode: String,
    val exposureCode: String,
    val coldToleranceCode: String,
    val weatherTempC: Double?,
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
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "selected_outfit_items",
    primaryKeys = ["selectedOutfitId", "roleCode"],
    foreignKeys = [
        ForeignKey(
            entity = SelectedOutfitEntity::class,
            parentColumns = ["id"],
            childColumns = ["selectedOutfitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["selectedOutfitId"]),
        Index(value = ["garmentId"])
    ]
)
data class SelectedOutfitItemEntity(
    val selectedOutfitId: String,
    val roleCode: String,
    val garmentId: String,
    val displayNameSnapshot: String,
    val primaryColorCodeSnapshot: String,
    val categoryCodeSnapshot: String
)

data class SelectedOutfitWithItems(
    @Embedded val outfit: SelectedOutfitEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "selectedOutfitId"
    )
    val items: List<SelectedOutfitItemEntity>
)
