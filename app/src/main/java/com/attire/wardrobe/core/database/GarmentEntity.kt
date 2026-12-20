package com.attire.wardrobe.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Foundational Room entity for garments (Phase 0 schema v1).
 * Uses stable string codes rather than enum ordinals.
 */
@Entity(
    tableName = "garments",
    indices = [
        Index(value = ["availabilityCode"]),
        Index(value = ["categoryCode"])
    ]
)
data class GarmentEntity(
    @PrimaryKey
    val id: String,
    val categoryCode: String,
    val subtype: String?,
    val displayName: String,
    val availabilityCode: String,
    val isFavourite: Boolean,
    val primaryColorCode: String,
    val primaryColorSourceCode: String,
    val primaryColorConfirmed: Boolean,
    val secondaryColorCode: String?,
    val patternCode: String,
    val warmthCode: String,
    val notes: String?,
    val setId: String?,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val archivedAtEpochMs: Long?
)
