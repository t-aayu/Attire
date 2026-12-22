package com.attire.wardrobe.data.local

import com.attire.wardrobe.core.database.DressTemplateEntity
import com.attire.wardrobe.core.database.DressTemplateSlotEntity
import com.attire.wardrobe.core.database.DressTemplateWithSlots
import com.attire.wardrobe.core.database.SelectedOutfitEntity
import com.attire.wardrobe.core.database.SelectedOutfitItemEntity
import com.attire.wardrobe.core.database.SelectedOutfitWithItems
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.DailyThermalPreference
import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource

fun DressTemplateWithSlots.toDomain(): DressCodeTemplate = DressCodeTemplate(
    id = template.id,
    name = template.name,
    description = template.description,
    version = template.version,
    slots = slots.map { slot ->
        DressCodeSlot(
            role = OutfitSlotRole.fromCode(slot.roleCode),
            allowedCategories = slot.allowedCategoriesCsv
                .split(',')
                .mapNotNull { t -> t.trim().takeIf { it.isNotEmpty() }?.let(GarmentCategory::fromCode) }
                .toSet(),
            requirement = SlotRequirement.fromCode(slot.requirementCode),
            requiresMatchingSet = slot.requiresMatchingSet
        )
    },
    prohibitedCategories = template.prohibitedCategoriesCsv
        .split(',')
        .mapNotNull { t -> t.trim().takeIf { it.isNotEmpty() }?.let(GarmentCategory::fromCode) }
        .toSet(),
    requiresMatchingSet = template.requiresMatchingSet,
    isBuiltIn = template.isBuiltIn,
    isDefault = template.isDefault,
    isArchived = template.isArchived,
    dressCodeKind = DressCodeKind.fromCode(template.dressCodeKindCode),
    associatedDressCodes = template.associatedDressCodesCsv
        .split(',')
        .mapNotNull { it.trim().takeIf(String::isNotEmpty) }
        .toSet(),
    suitableSeasons = template.suitableSeasonsCsv
        .split(',')
        .mapNotNull { SeasonalClassification.fromCode(it.trim()) }
        .toSet()
        .ifEmpty { SeasonalClassification.entries.toSet() },
    requiresFormalOuterLayer = template.requiresFormalOuterLayer,
    isEnabled = template.isEnabled,
    isBandhgalaCeremonial = template.isBandhgalaCeremonial,
    approvedWeatherLayers = template.approvedWeatherLayersCsv
        .split(',')
        .mapNotNull { t -> t.trim().takeIf(String::isNotEmpty)?.let(OutfitSlotRole::fromCode) }
        .toSet()
)

fun DressCodeTemplate.toEntity(now: Long): DressTemplateEntity = DressTemplateEntity(
    id = id,
    name = name,
    description = description,
    version = version,
    prohibitedCategoriesCsv = prohibitedCategories.joinToString(",") { it.code },
    requiresMatchingSet = requiresMatchingSet,
    isBuiltIn = isBuiltIn,
    isDefault = isDefault,
    isArchived = isArchived,
    dressCodeKindCode = dressCodeKind.code,
    associatedDressCodesCsv = associatedDressCodes.joinToString(","),
    suitableSeasonsCsv = suitableSeasons.joinToString(",") { it.code },
    requiresFormalOuterLayer = requiresFormalOuterLayer,
    isEnabled = isEnabled,
    isBandhgalaCeremonial = isBandhgalaCeremonial,
    approvedWeatherLayersCsv = approvedWeatherLayers.joinToString(",") { it.code },
    createdAtEpochMs = now,
    updatedAtEpochMs = now
)

fun DressCodeSlot.toEntity(templateId: String): DressTemplateSlotEntity = DressTemplateSlotEntity(
    templateId = templateId,
    roleCode = role.code,
    allowedCategoriesCsv = allowedCategories.joinToString(",") { it.code },
    requirementCode = requirement.code,
    requiresMatchingSet = requiresMatchingSet
)

data class PersistedOutfitSelection(
    val outfit: Outfit,
    val context: OutfitContext,
    val updatedAtEpochMs: Long
)

fun SelectedOutfitWithItems.toDomain(): PersistedOutfitSelection {
    val entity = outfit
    val weatherSource = WeatherSource.fromCode(entity.weatherSourceCode)
    val weather = if (weatherSource != WeatherSource.UNAVAILABLE && entity.weatherTempC != null) {
        WeatherContext(
            effectiveTempC = entity.weatherTempC,
            ambientTempC = entity.weatherTempC,
            isRainy = entity.weatherIsRainy,
            isWindy = entity.weatherIsWindy,
            source = weatherSource,
            associatedDateIso = entity.localDateIso
        )
    } else {
        null
    }

    val context = OutfitContext(
        localDateIso = entity.localDateIso,
        zoneId = entity.zoneId,
        segment = TimeSegment.fromCode(entity.segmentCode),
        templateId = entity.templateId,
        styleProfile = StyleProfile.fromCode(entity.styleProfileCode),
        exposure = ExposureLevel.fromCode(entity.exposureCode),
        coldTolerance = ColdTolerance.fromCode(entity.coldToleranceCode),
        weather = weather,
        lockedGarmentIds = entity.lockedGarmentIdsCsv
            .split(',')
            .mapNotNull { it.trim().takeIf(String::isNotEmpty) }
            .toSet(),
        excludedGarmentIds = entity.excludedGarmentIdsCsv
            .split(',')
            .mapNotNull { it.trim().takeIf(String::isNotEmpty) }
            .toSet(),
        manualSeasonOverride = SeasonalClassification.fromCode(entity.manualSeasonCode),
        dailyThermalPreference = DailyThermalPreference.fromCode(entity.dailyThermalPrefCode),
        layeringPreference = LayeringPreference.fromCode(entity.layeringPrefCode)
    )

    val domainOutfit = Outfit(
        id = entity.id,
        templateId = entity.templateId,
        templateVersion = entity.templateVersion,
        source = OutfitSource.fromCode(entity.sourceCode),
        items = items.map { item ->
            OutfitItem(
                garmentId = item.garmentId,
                role = OutfitSlotRole.fromCode(item.roleCode),
                displayNameSnapshot = item.displayNameSnapshot,
                primaryColorSnapshot = GarmentColor.fromCode(item.primaryColorCodeSnapshot)
            )
        },
        rulePackVersion = entity.rulePackVersion,
        isCompliantWithTemplate = entity.isCompliantWithTemplate,
        createdAtEpochMs = entity.updatedAtEpochMs
    )

    return PersistedOutfitSelection(
        outfit = domainOutfit,
        context = context,
        updatedAtEpochMs = entity.updatedAtEpochMs
    )
}

fun PersistedOutfitSelection.toEntity(garmentCategories: Map<String, GarmentCategory>): Pair<SelectedOutfitEntity, List<SelectedOutfitItemEntity>> {
    val entity = SelectedOutfitEntity(
        id = outfit.id,
        localDateIso = context.localDateIso,
        zoneId = context.zoneId,
        segmentCode = context.segment.code,
        templateId = context.templateId,
        templateVersion = outfit.templateVersion,
        styleProfileCode = context.styleProfile.code,
        exposureCode = context.exposure.code,
        coldToleranceCode = context.coldTolerance.code,
        weatherTempC = context.weather?.effectiveTempC,
        weatherIsRainy = context.weather?.isRainy ?: false,
        weatherIsWindy = context.weather?.isWindy ?: false,
        weatherSourceCode = context.weather?.source?.code ?: WeatherSource.UNAVAILABLE.code,
        sourceCode = outfit.source.code,
        rulePackVersion = outfit.rulePackVersion ?: "1.0",
        isCompliantWithTemplate = outfit.isCompliantWithTemplate,
        lockedGarmentIdsCsv = context.lockedGarmentIds.joinToString(","),
        excludedGarmentIdsCsv = context.excludedGarmentIds.joinToString(","),
        dailyThermalPrefCode = context.dailyThermalPreference.code,
        layeringPrefCode = context.layeringPreference.code,
        manualSeasonCode = context.manualSeasonOverride?.code,
        updatedAtEpochMs = updatedAtEpochMs
    )

    val itemEntities = outfit.items.map { item ->
        SelectedOutfitItemEntity(
            selectedOutfitId = outfit.id,
            roleCode = item.role.code,
            garmentId = item.garmentId,
            displayNameSnapshot = item.displayNameSnapshot,
            primaryColorCodeSnapshot = item.primaryColorSnapshot.code,
            categoryCodeSnapshot = (garmentCategories[item.garmentId] ?: GarmentCategory.OTHER).code
        )
    }

    return entity to itemEntities
}
