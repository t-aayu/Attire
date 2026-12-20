package com.attire.wardrobe.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "garment_photos",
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
        Index(value = ["garmentId", "isPrimary"])
    ]
)
data class GarmentPhotoEntity(
    @PrimaryKey
    val id: String,
    val garmentId: String,
    val relativePath: String,
    val thumbnailRelativePath: String?,
    val mimeType: String,
    val widthPx: Int,
    val heightPx: Int,
    val sha256: String,
    val isPrimary: Boolean,
    val createdAtEpochMs: Long
)
