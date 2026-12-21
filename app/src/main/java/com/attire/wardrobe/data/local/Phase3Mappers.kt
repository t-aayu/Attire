package com.attire.wardrobe.data.local

import com.attire.wardrobe.core.database.AvailabilityEventEntity
import com.attire.wardrobe.core.database.FavouriteOutfitEntity
import com.attire.wardrobe.core.database.FavouriteOutfitItemEntity
import com.attire.wardrobe.core.database.FavouriteOutfitWithItems
import com.attire.wardrobe.core.database.OutfitFeedbackEntity
import com.attire.wardrobe.core.database.OutfitPlanEntity
import com.attire.wardrobe.core.database.OutfitPlanItemEntity
import com.attire.wardrobe.core.database.OutfitPlanWithItems
import com.attire.wardrobe.core.database.WearRecordEntity
import com.attire.wardrobe.core.database.WearRecordItemEntity
import com.attire.wardrobe.core.database.WearRecordWithItems
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FavouriteOutfitItem
import com.attire.wardrobe.core.model.FeedbackReason
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WearRecordSource
import com.attire.wardrobe.core.model.WorkingEnvironment

fun WearRecordWithItems.toDomain(): WearRecord = WearRecord(
    id = record.id,
    localDateIso = record.localDateIso,
    zoneId = record.zoneId,
    segment = TimeSegment.fromCode(record.segmentCode),
    wornAtEpochMs = record.wornAtEpochMs,
    outfitId = record.outfitId,
    templateId = record.templateId,
    items = items.map { item ->
        WearItemSnapshot(
            garmentId = item.garmentId,
            role = OutfitSlotRole.fromCode(item.roleCode),
            category = GarmentCategory.fromCode(item.categoryCode),
            displayNameSnapshot = item.displayNameSnapshot,
            primaryColor = GarmentColor.fromCode(item.primaryColorCode),
            secondaryColor = item.secondaryColorCode?.let(GarmentColor::fromCode),
            setIdSnapshot = item.setIdSnapshot
        )
    },
    overrideReason = record.overrideReason,
    templateNameSnapshot = record.templateNameSnapshot,
    styleProfile = StyleProfile.fromCode(record.styleProfileCode),
    occasion = record.occasion,
    notes = record.notes,
    weatherTempC = record.weatherTempC,
    weatherConditionText = record.weatherConditionText,
    weatherPlaceName = record.weatherPlaceName,
    workingEnvironment = record.workingEnvironmentCode?.let(WorkingEnvironment::fromCode),
    source = WearRecordSource.fromCode(record.sourceCode),
    createdAtEpochMs = record.createdAtEpochMs,
    updatedAtEpochMs = record.updatedAtEpochMs
)

fun WearRecord.toEntity(): WearRecordEntity = WearRecordEntity(
    id = id,
    localDateIso = localDateIso,
    zoneId = zoneId,
    segmentCode = segment.code,
    wornAtEpochMs = wornAtEpochMs,
    outfitId = outfitId,
    templateId = templateId,
    templateNameSnapshot = templateNameSnapshot,
    styleProfileCode = styleProfile.code,
    occasion = occasion,
    notes = notes,
    overrideReason = overrideReason,
    weatherTempC = weatherTempC,
    weatherConditionText = weatherConditionText,
    weatherPlaceName = weatherPlaceName,
    workingEnvironmentCode = workingEnvironment?.code,
    sourceCode = source.code,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun WearItemSnapshot.toEntity(wearRecordId: String): WearRecordItemEntity = WearRecordItemEntity(
    wearRecordId = wearRecordId,
    roleCode = role.code,
    garmentId = garmentId,
    categoryCode = category.code,
    displayNameSnapshot = displayNameSnapshot,
    primaryColorCode = primaryColor.code,
    secondaryColorCode = secondaryColor?.code,
    setIdSnapshot = setIdSnapshot
)

fun FavouriteOutfitWithItems.toDomain(): FavouriteOutfit = FavouriteOutfit(
    id = outfit.id,
    name = outfit.name,
    templateId = outfit.templateId,
    notes = outfit.notes,
    items = items.map { item ->
        FavouriteOutfitItem(
            garmentId = item.garmentId,
            role = OutfitSlotRole.fromCode(item.roleCode),
            category = GarmentCategory.fromCode(item.categoryCode),
            displayNameSnapshot = item.displayNameSnapshot,
            primaryColor = GarmentColor.fromCode(item.primaryColorCode)
        )
    },
    createdAtEpochMs = outfit.createdAtEpochMs,
    updatedAtEpochMs = outfit.updatedAtEpochMs
)

fun FavouriteOutfit.toEntity(): FavouriteOutfitEntity = FavouriteOutfitEntity(
    id = id,
    name = name,
    templateId = templateId,
    notes = notes,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun FavouriteOutfitItem.toEntity(favouriteOutfitId: String): FavouriteOutfitItemEntity =
    FavouriteOutfitItemEntity(
        favouriteOutfitId = favouriteOutfitId,
        roleCode = role.code,
        garmentId = garmentId,
        categoryCode = category.code,
        displayNameSnapshot = displayNameSnapshot,
        primaryColorCode = primaryColor.code
    )

fun OutfitFeedbackEntity.toDomain(): OutfitFeedback = OutfitFeedback(
    id = id,
    targetKey = targetKey,
    type = FeedbackType.fromCode(typeCode),
    reason = FeedbackReason.fromCode(reasonCode),
    contextTemplateId = contextTemplateId,
    createdAtEpochMs = createdAtEpochMs,
    styleProfile = styleProfileCode?.let(StyleProfile::fromCode),
    occasion = occasion,
    garmentIds = garmentIdsCsv.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) },
    notes = notes
)

fun OutfitFeedback.toEntity(): OutfitFeedbackEntity = OutfitFeedbackEntity(
    id = id,
    targetKey = targetKey,
    typeCode = type.code,
    reasonCode = reason?.code,
    contextTemplateId = contextTemplateId,
    styleProfileCode = styleProfile?.code,
    occasion = occasion,
    garmentIdsCsv = garmentIds.joinToString(","),
    notes = notes,
    createdAtEpochMs = createdAtEpochMs
)

fun AvailabilityEventEntity.toDomain(): AvailabilityEvent = AvailabilityEvent(
    id = id,
    garmentId = garmentId,
    previousAvailability = GarmentAvailability.fromCode(previousAvailabilityCode),
    newAvailability = GarmentAvailability.fromCode(newAvailabilityCode),
    eventTimestampEpochMs = eventTimestampEpochMs,
    expectedReturnDateIso = expectedReturnDateIso,
    actualReturnTimestampEpochMs = actualReturnTimestampEpochMs,
    notes = notes
)

fun AvailabilityEvent.toEntity(): AvailabilityEventEntity = AvailabilityEventEntity(
    id = id,
    garmentId = garmentId,
    previousAvailabilityCode = previousAvailability.code,
    newAvailabilityCode = newAvailability.code,
    eventTimestampEpochMs = eventTimestampEpochMs,
    expectedReturnDateIso = expectedReturnDateIso,
    actualReturnTimestampEpochMs = actualReturnTimestampEpochMs,
    notes = notes
)

fun OutfitPlanWithItems.toDomain(): OutfitPlan = OutfitPlan(
    id = plan.id,
    localDateIso = plan.localDateIso,
    zoneId = plan.zoneId,
    segment = TimeSegment.fromCode(plan.segmentCode),
    templateId = plan.templateId,
    templateNameSnapshot = plan.templateNameSnapshot,
    occasion = plan.occasion,
    notes = plan.notes,
    items = items.map { item ->
        OutfitPlanItem(
            garmentId = item.garmentId,
            role = OutfitSlotRole.fromCode(item.roleCode),
            category = GarmentCategory.fromCode(item.categoryCode),
            displayNameSnapshot = item.displayNameSnapshot,
            primaryColor = GarmentColor.fromCode(item.primaryColorCode)
        )
    },
    manualWeatherTempC = plan.manualWeatherTempC,
    manualWeatherIsRainy = plan.manualWeatherIsRainy,
    manualWeatherIsWindy = plan.manualWeatherIsWindy,
    confirmedWearRecordId = plan.confirmedWearRecordId,
    isLocked = plan.isLocked,
    tripId = plan.tripId,
    weatherAssumptionCode = plan.weatherAssumptionCode,
    needsWeatherReevaluation = plan.needsWeatherReevaluation,
    createdAtEpochMs = plan.createdAtEpochMs,
    updatedAtEpochMs = plan.updatedAtEpochMs
)

fun OutfitPlan.toEntity(): OutfitPlanEntity = OutfitPlanEntity(
    id = id,
    localDateIso = localDateIso,
    zoneId = zoneId,
    segmentCode = segment.code,
    templateId = templateId,
    templateNameSnapshot = templateNameSnapshot,
    occasion = occasion,
    notes = notes,
    manualWeatherTempC = manualWeatherTempC,
    manualWeatherIsRainy = manualWeatherIsRainy,
    manualWeatherIsWindy = manualWeatherIsWindy,
    confirmedWearRecordId = confirmedWearRecordId,
    isLocked = isLocked,
    tripId = tripId,
    weatherAssumptionCode = weatherAssumptionCode,
    needsWeatherReevaluation = needsWeatherReevaluation,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun OutfitPlanItem.toEntity(planId: String): OutfitPlanItemEntity = OutfitPlanItemEntity(
    planId = planId,
    roleCode = role.code,
    garmentId = garmentId,
    categoryCode = category.code,
    displayNameSnapshot = displayNameSnapshot,
    primaryColorCode = primaryColor.code
)
