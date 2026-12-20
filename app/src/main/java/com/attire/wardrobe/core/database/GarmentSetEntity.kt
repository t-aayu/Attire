package com.attire.wardrobe.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "garment_sets",
    indices = [Index(value = ["updatedAtEpochMs"])]
)
data class GarmentSetEntity(
    @PrimaryKey
    val id: String,
    val label: String,
    val typeCode: String,
    val standalonePolicyCode: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "garment_set_members",
    primaryKeys = ["setId", "garmentId"],
    foreignKeys = [
        ForeignKey(
            entity = GarmentSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["setId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = GarmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["garmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["setId"]),
        Index(value = ["garmentId"])
    ]
)
data class GarmentSetMemberEntity(
    val setId: String,
    val garmentId: String,
    val roleCode: String,
    val isRequired: Boolean
)

data class GarmentSetWithMembers(
    @Embedded val set: GarmentSetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "setId"
    )
    val members: List<GarmentSetMemberEntity>
)
