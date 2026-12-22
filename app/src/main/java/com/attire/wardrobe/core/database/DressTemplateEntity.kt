package com.attire.wardrobe.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "dress_templates",
    indices = [Index(value = ["isArchived", "isDefault"])]
)
data class DressTemplateEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String?,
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
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "dress_template_slots",
    primaryKeys = ["templateId", "roleCode"],
    foreignKeys = [
        ForeignKey(
            entity = DressTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["templateId"])]
)
data class DressTemplateSlotEntity(
    val templateId: String,
    val roleCode: String,
    val allowedCategoriesCsv: String,
    val requirementCode: String,
    val requiresMatchingSet: Boolean
)

data class DressTemplateWithSlots(
    @Embedded val template: DressTemplateEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "templateId"
    )
    val slots: List<DressTemplateSlotEntity>
)
