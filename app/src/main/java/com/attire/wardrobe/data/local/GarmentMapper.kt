package com.attire.wardrobe.data.local

import com.attire.wardrobe.core.database.GarmentEntity
import com.attire.wardrobe.core.database.GarmentPhotoEntity
import com.attire.wardrobe.core.database.GarmentSetEntity
import com.attire.wardrobe.core.database.GarmentSetMemberEntity
import com.attire.wardrobe.core.database.GarmentSetWithMembers
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.FormalityLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentPhoto
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentSetMember
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.RgbColor
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SetType
import com.attire.wardrobe.core.model.ShirtIroningType

private fun Int?.toRgbColorOrNull(): RgbColor? {
    if (this == null) return null
    return RgbColor(
        red = (this shr 16) and 0xFF,
        green = (this shr 8) and 0xFF,
        blue = this and 0xFF
    )
}

fun GarmentEntity.toDomain(): Garment = Garment(
    id = id,
    category = GarmentCategory.fromCode(categoryCode),
    subtype = subtype,
    displayName = displayName,
    availability = GarmentAvailability.fromCode(availabilityCode),
    condition = GarmentCondition.fromCode(conditionCode),
    isFavourite = isFavourite,
    primaryColor = ColorSpec(
        color = GarmentColor.fromCode(primaryColorCode),
        sampledRgb = primaryColorSampledRgb.toRgbColorOrNull(),
        source = ColorSource.fromCode(primaryColorSourceCode),
        isConfirmed = primaryColorConfirmed,
        detectionVersion = primaryColorDetectionVersion
    ),
    secondaryColor = secondaryColorCode?.let { code ->
        ColorSpec(
            color = GarmentColor.fromCode(code),
            sampledRgb = secondaryColorSampledRgb.toRgbColorOrNull(),
            source = ColorSource.fromCode(secondaryColorSourceCode),
            isConfirmed = secondaryColorConfirmed
        )
    },
    pattern = GarmentPattern.fromCode(patternCode),
    warmth = GarmentWarmth.fromCode(warmthCode),
    formalityTags = formalityTagsCsv
        .split(',')
        .mapNotNull { token -> token.trim().takeIf { it.isNotEmpty() }?.let(FormalityLevel::fromCode) }
        .toSet(),
    brand = brand,
    fabricOrTexture = fabricOrTexture,
    seasonTags = seasonTagsCsv
        .split(',')
        .mapNotNull { it.trim().takeIf { s -> s.isNotEmpty() } }
        .toSet(),
    fit = fit,
    isWaterproof = isWaterproof,
    careNotes = careNotes,
    notes = notes,
    setId = setId,
    shirtIroningType = shirtIroningTypeCode?.let(ShirtIroningType::fromCode),
    customMaxWearsSinceCleaning = customMaxWearsSinceCleaning,
    customMaxWearsSinceIroning = customMaxWearsSinceIroning,
    availabilityUpdatedAtEpochMs = availabilityUpdatedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs
)

fun Garment.toEntity(): GarmentEntity = GarmentEntity(
    id = id,
    categoryCode = category.code,
    subtype = subtype,
    displayName = displayName,
    availabilityCode = availability.code,
    conditionCode = condition.code,
    isFavourite = isFavourite,
    primaryColorCode = primaryColor.color.code,
    primaryColorSourceCode = primaryColor.source.code,
    primaryColorConfirmed = primaryColor.isConfirmed,
    primaryColorSampledRgb = primaryColor.sampledRgb?.toArgbInt(),
    primaryColorDetectionVersion = primaryColor.detectionVersion,
    secondaryColorCode = secondaryColor?.color?.code,
    secondaryColorSourceCode = secondaryColor?.source?.code,
    secondaryColorConfirmed = secondaryColor?.isConfirmed ?: false,
    secondaryColorSampledRgb = secondaryColor?.sampledRgb?.toArgbInt(),
    patternCode = pattern.code,
    warmthCode = warmth.code,
    formalityTagsCsv = formalityTags.joinToString(",") { it.code },
    brand = brand,
    fabricOrTexture = fabricOrTexture,
    seasonTagsCsv = seasonTags.joinToString(","),
    fit = fit,
    isWaterproof = isWaterproof,
    careNotes = careNotes,
    notes = notes,
    setId = setId,
    shirtIroningTypeCode = shirtIroningType?.code,
    customMaxWearsSinceCleaning = customMaxWearsSinceCleaning,
    customMaxWearsSinceIroning = customMaxWearsSinceIroning,
    availabilityUpdatedAtEpochMs = availabilityUpdatedAtEpochMs,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs
)

fun GarmentPhotoEntity.toDomain(): GarmentPhoto = GarmentPhoto(
    id = id,
    garmentId = garmentId,
    relativePath = relativePath,
    thumbnailRelativePath = thumbnailRelativePath,
    mimeType = mimeType,
    widthPx = widthPx,
    heightPx = heightPx,
    sha256 = sha256,
    isPrimary = isPrimary,
    createdAtEpochMs = createdAtEpochMs
)

fun GarmentPhoto.toEntity(): GarmentPhotoEntity = GarmentPhotoEntity(
    id = id,
    garmentId = garmentId,
    relativePath = relativePath,
    thumbnailRelativePath = thumbnailRelativePath,
    mimeType = mimeType,
    widthPx = widthPx,
    heightPx = heightPx,
    sha256 = sha256,
    isPrimary = isPrimary,
    createdAtEpochMs = createdAtEpochMs
)

fun GarmentSetMemberEntity.toDomain(): GarmentSetMember = GarmentSetMember(
    setId = setId,
    garmentId = garmentId,
    role = OutfitSlotRole.fromCode(roleCode),
    isRequired = isRequired
)

fun GarmentSetMember.toEntity(): GarmentSetMemberEntity = GarmentSetMemberEntity(
    setId = setId,
    garmentId = garmentId,
    roleCode = role.code,
    isRequired = isRequired
)

fun GarmentSetWithMembers.toDomain(): GarmentSet = GarmentSet(
    id = set.id,
    label = set.label,
    type = SetType.fromCode(set.typeCode),
    standalonePolicy = SetStandalonePolicy.fromCode(set.standalonePolicyCode),
    members = members.map { it.toDomain() },
    createdAtEpochMs = set.createdAtEpochMs,
    updatedAtEpochMs = set.updatedAtEpochMs
)

fun GarmentSet.toEntity(): GarmentSetEntity = GarmentSetEntity(
    id = id,
    label = label,
    typeCode = type.code,
    standalonePolicyCode = standalonePolicy.code,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)
