package com.attire.wardrobe.data.local

import com.attire.wardrobe.core.database.CompatibilityMatrixOverrideEntity
import com.attire.wardrobe.core.database.DressScheduleEntity
import com.attire.wardrobe.core.database.DressScheduleEntryEntity
import com.attire.wardrobe.core.database.DressScheduleWithEntries
import com.attire.wardrobe.core.database.ImportSourceRecordEntity
import com.attire.wardrobe.core.database.ImportedRulePackEntity
import com.attire.wardrobe.core.database.PackingItemEntity
import com.attire.wardrobe.core.database.RulePreferenceOverrideEntity
import com.attire.wardrobe.core.database.TripActivityEntity
import com.attire.wardrobe.core.database.TripEntity
import com.attire.wardrobe.core.model.CompatibilityMatrixOverride
import com.attire.wardrobe.core.model.CompatibilityMatrixType
import com.attire.wardrobe.core.model.DressSchedule
import com.attire.wardrobe.core.model.DressScheduleEntry
import com.attire.wardrobe.core.model.ImportSourceRecord
import com.attire.wardrobe.core.model.ImportSourceType
import com.attire.wardrobe.core.model.ImportedRulePack
import com.attire.wardrobe.core.model.PackingItem
import com.attire.wardrobe.core.model.PackingStyle
import com.attire.wardrobe.core.model.RulePreferenceOverride
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.Trip
import com.attire.wardrobe.core.model.TripActivity
import com.attire.wardrobe.core.model.TripLaundryAssumption
import com.attire.wardrobe.core.model.TripStatus
import com.attire.wardrobe.domain.compatibility.MatrixRating

fun DressScheduleWithEntries.toDomain(): DressSchedule = DressSchedule(
    id = schedule.id,
    name = schedule.name,
    description = schedule.description,
    isArchived = schedule.isArchived,
    entries = entries.map { it.toDomain() },
    createdAtEpochMs = schedule.createdAtEpochMs,
    updatedAtEpochMs = schedule.updatedAtEpochMs
)

fun DressScheduleEntryEntity.toDomain(): DressScheduleEntry = DressScheduleEntry(
    id = id,
    scheduleId = scheduleId,
    dayOfWeek = dayOfWeek,
    segment = TimeSegment.fromCode(segmentCode),
    templateId = templateId,
    occasion = occasion,
    notes = notes
)

fun DressSchedule.toEntity(): DressScheduleEntity = DressScheduleEntity(
    id = id,
    name = name,
    description = description,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun DressScheduleEntry.toEntity(): DressScheduleEntryEntity = DressScheduleEntryEntity(
    id = id,
    scheduleId = scheduleId,
    dayOfWeek = dayOfWeek,
    segmentCode = segment.code,
    templateId = templateId,
    occasion = occasion,
    notes = notes
)

fun TripEntity.toDomain(): Trip = Trip(
    id = id,
    name = name,
    destination = destination,
    weatherLocationId = weatherLocationId,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    purpose = purpose,
    notes = notes,
    expectedTempC = expectedTempC,
    expectedIsRainy = expectedIsRainy,
    laundryAssumption = TripLaundryAssumption.fromCode(laundryAssumptionCode),
    packingStyle = PackingStyle.fromCode(packingStyleCode),
    includeBackupClothing = includeBackupClothing,
    includeWarmLayers = includeWarmLayers,
    preferReusableOuterwear = preferReusableOuterwear,
    maxShoes = maxShoes,
    excludedGarmentIds = excludedGarmentIdsCsv.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet(),
    alwaysIncludeGarmentIds = alwaysIncludeGarmentIdsCsv.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) }.toSet(),
    defaultTemplateId = defaultTemplateId,
    status = TripStatus.fromCode(statusCode),
    isActiveTripMode = isActiveTripMode,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun Trip.toEntity(): TripEntity = TripEntity(
    id = id,
    name = name,
    destination = destination,
    weatherLocationId = weatherLocationId,
    startDateIso = startDateIso,
    endDateIso = endDateIso,
    purpose = purpose,
    notes = notes,
    expectedTempC = expectedTempC,
    expectedIsRainy = expectedIsRainy,
    laundryAssumptionCode = laundryAssumption.code,
    packingStyleCode = packingStyle.code,
    includeBackupClothing = includeBackupClothing,
    includeWarmLayers = includeWarmLayers,
    preferReusableOuterwear = preferReusableOuterwear,
    maxShoes = maxShoes,
    excludedGarmentIdsCsv = excludedGarmentIds.joinToString(","),
    alwaysIncludeGarmentIdsCsv = alwaysIncludeGarmentIds.joinToString(","),
    defaultTemplateId = defaultTemplateId,
    statusCode = status.code,
    isActiveTripMode = isActiveTripMode,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

fun TripActivityEntity.toDomain(): TripActivity = TripActivity(
    id = id,
    tripId = tripId,
    localDateIso = localDateIso,
    segment = TimeSegment.fromCode(segmentCode),
    title = title,
    templateId = templateId,
    notes = notes,
    plannedOutfitId = plannedOutfitId
)

fun TripActivity.toEntity(): TripActivityEntity = TripActivityEntity(
    id = id,
    tripId = tripId,
    localDateIso = localDateIso,
    segmentCode = segment.code,
    title = title,
    templateId = templateId,
    notes = notes,
    plannedOutfitId = plannedOutfitId
)

fun PackingItemEntity.toDomain(): PackingItem = PackingItem(
    id = id,
    tripId = tripId,
    garmentId = garmentId,
    manualLabel = manualLabel,
    categoryCode = categoryCode,
    plannedUseCount = plannedUseCount,
    isPacked = isPacked,
    isBackup = isBackup,
    notes = notes,
    addedAfterInitialPacking = addedAfterInitialPacking
)

fun PackingItem.toEntity(): PackingItemEntity = PackingItemEntity(
    id = id,
    tripId = tripId,
    garmentId = garmentId,
    manualLabel = manualLabel,
    categoryCode = categoryCode,
    plannedUseCount = plannedUseCount,
    isPacked = isPacked,
    isBackup = isBackup,
    notes = notes,
    addedAfterInitialPacking = addedAfterInitialPacking
)

fun RulePreferenceOverrideEntity.toDomain(): RulePreferenceOverride = RulePreferenceOverride(
    ruleId = ruleId,
    isEnabled = isEnabled,
    updatedAtEpochMs = updatedAtEpochMs
)

fun RulePreferenceOverride.toEntity(): RulePreferenceOverrideEntity = RulePreferenceOverrideEntity(
    ruleId = ruleId,
    isEnabled = isEnabled,
    updatedAtEpochMs = updatedAtEpochMs
)

fun CompatibilityMatrixOverrideEntity.toDomain(): CompatibilityMatrixOverride = CompatibilityMatrixOverride(
    matrixType = CompatibilityMatrixType.fromCode(matrixTypeCode),
    keyA = keyA,
    keyB = keyB,
    rating = MatrixRating.entries.firstOrNull { it.name == ratingCode } ?: MatrixRating.NEUTRAL,
    updatedAtEpochMs = updatedAtEpochMs
)

fun CompatibilityMatrixOverride.toEntity(): CompatibilityMatrixOverrideEntity = CompatibilityMatrixOverrideEntity(
    matrixTypeCode = matrixType.code,
    keyA = keyA,
    keyB = keyB,
    ratingCode = rating.name,
    updatedAtEpochMs = updatedAtEpochMs
)

fun ImportedRulePackEntity.toDomain(): ImportedRulePack = ImportedRulePack(
    packId = packId,
    name = name,
    schemaVersion = schemaVersion,
    version = version,
    isActive = isActive,
    rawJson = rawJson,
    importedAtEpochMs = importedAtEpochMs
)

fun ImportedRulePack.toEntity(): ImportedRulePackEntity = ImportedRulePackEntity(
    packId = packId,
    name = name,
    schemaVersion = schemaVersion,
    version = version,
    isActive = isActive,
    rawJson = rawJson,
    importedAtEpochMs = importedAtEpochMs
)

fun ImportSourceRecordEntity.toDomain(): ImportSourceRecord = ImportSourceRecord(
    id = id,
    sourceType = ImportSourceType.fromCode(sourceTypeCode),
    sourceIdentifier = sourceIdentifier,
    sourceHash = sourceHash,
    summary = summary,
    importedCount = importedCount,
    importedAtEpochMs = importedAtEpochMs
)

fun ImportSourceRecord.toEntity(): ImportSourceRecordEntity = ImportSourceRecordEntity(
    id = id,
    sourceTypeCode = sourceType.code,
    sourceIdentifier = sourceIdentifier,
    sourceHash = sourceHash,
    summary = summary,
    importedCount = importedCount,
    importedAtEpochMs = importedAtEpochMs
)
