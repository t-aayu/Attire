package com.attire.wardrobe.data.local

import com.attire.wardrobe.core.database.GarmentEntity
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth

fun GarmentEntity.toDomain(): Garment = Garment(
    id = id,
    category = GarmentCategory.fromCode(categoryCode),
    subtype = subtype,
    displayName = displayName,
    availability = GarmentAvailability.fromCode(availabilityCode),
    isFavourite = isFavourite,
    primaryColor = ColorSpec(
        color = GarmentColor.fromCode(primaryColorCode),
        source = ColorSource.fromCode(primaryColorSourceCode),
        isConfirmed = primaryColorConfirmed
    ),
    secondaryColor = secondaryColorCode?.let {
        ColorSpec(color = GarmentColor.fromCode(it))
    },
    pattern = GarmentPattern.fromCode(patternCode),
    warmth = GarmentWarmth.fromCode(warmthCode),
    notes = notes,
    setId = setId,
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
    isFavourite = isFavourite,
    primaryColorCode = primaryColor.color.code,
    primaryColorSourceCode = primaryColor.source.code,
    primaryColorConfirmed = primaryColor.isConfirmed,
    secondaryColorCode = secondaryColor?.color?.code,
    patternCode = pattern.code,
    warmthCode = warmth.code,
    notes = notes,
    setId = setId,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
    archivedAtEpochMs = archivedAtEpochMs
)
