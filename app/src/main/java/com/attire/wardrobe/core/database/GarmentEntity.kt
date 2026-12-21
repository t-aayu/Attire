package com.attire.wardrobe.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room entity for garments (Schema v2).
 * Uses stable string codes rather than enum ordinals.
 */
@Entity(
    tableName = "garments",
    indices = [
        Index(value = ["availabilityCode"]),
        Index(value = ["categoryCode"]),
        Index(value = ["primaryColorCode"]),
        Index(value = ["archivedAtEpochMs"]),
        Index(value = ["setId"]),
        Index(value = ["conditionCode"])
    ]
)
data class GarmentEntity(
    @PrimaryKey
    val id: String,
    val categoryCode: String,
    val subtype: String?,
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
    val notes: String?,
    val setId: String?,
    val shirtIroningTypeCode: String? = null,
    val customMaxWearsSinceCleaning: Int? = null,
    val customMaxWearsSinceIroning: Int? = null,
    val availabilityUpdatedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val archivedAtEpochMs: Long?
)
