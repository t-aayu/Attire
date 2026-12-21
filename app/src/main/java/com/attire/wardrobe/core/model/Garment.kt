package com.attire.wardrobe.core.model

import java.util.UUID

/**
 * Core garment domain model. Optional metadata may remain null or UNKNOWN
 * without making the garment unusable.
 */
data class Garment(
    val id: String = UUID.randomUUID().toString(),
    val category: GarmentCategory,
    val subtype: String? = null,
    val displayName: String,
    val availability: GarmentAvailability = GarmentAvailability.READY,
    val condition: GarmentCondition = GarmentCondition.READY,
    val isFavourite: Boolean = false,
    val primaryColor: ColorSpec = ColorSpec(),
    val secondaryColor: ColorSpec? = null,
    val pattern: GarmentPattern = GarmentPattern.UNKNOWN,
    val warmth: GarmentWarmth = GarmentWarmth.UNKNOWN,
    val formalityTags: Set<FormalityLevel> = emptySet(),
    val brand: String? = null,
    val fabricOrTexture: String? = null,
    val seasonTags: Set<String> = emptySet(),
    val fit: String? = null,
    val isWaterproof: Boolean? = null,
    val careNotes: String? = null,
    val notes: String? = null,
    val setId: String? = null,
    val shirtIroningType: ShirtIroningType? = null,
    val customMaxWearsSinceCleaning: Int? = null,
    val customMaxWearsSinceIroning: Int? = null,
    val availabilityUpdatedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    val archivedAtEpochMs: Long? = null
)

data class GarmentPhoto(
    val id: String = UUID.randomUUID().toString(),
    val garmentId: String,
    val relativePath: String,
    val thumbnailRelativePath: String? = null,
    val mimeType: String,
    val widthPx: Int,
    val heightPx: Int,
    val sha256: String,
    val isPrimary: Boolean,
    val createdAtEpochMs: Long
)

enum class SetType(val code: String) {
    MATCHING_SUIT("MATCHING_SUIT"),
    TRADITIONAL_ENSEMBLE("TRADITIONAL_ENSEMBLE"),
    COORDINATED_SET("COORDINATED_SET");

    companion object {
        fun fromCode(code: String?): SetType =
            entries.firstOrNull { it.code == code } ?: COORDINATED_SET
    }
}

enum class SetStandalonePolicy(val code: String) {
    LINKED_ONLY("LINKED_ONLY"),
    ALLOW_SEPARATE_USE("ALLOW_SEPARATE_USE");

    companion object {
        fun fromCode(code: String?): SetStandalonePolicy =
            entries.firstOrNull { it.code == code } ?: LINKED_ONLY
    }
}

data class GarmentSet(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val type: SetType,
    val standalonePolicy: SetStandalonePolicy = SetStandalonePolicy.LINKED_ONLY,
    val members: List<GarmentSetMember> = emptyList(),
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

data class GarmentSetMember(
    val setId: String,
    val garmentId: String,
    val role: OutfitSlotRole,
    val isRequired: Boolean = true
)
