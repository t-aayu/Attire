package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.CoverageGapItem
import com.attire.wardrobe.core.model.CoverageStatus
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCompatibilitySummary
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.TemplateCoverageSummary
import com.attire.wardrobe.core.model.WardrobeCoverageReport
import com.attire.wardrobe.core.model.WeatherLayerPreferences
import com.attire.wardrobe.domain.compatibility.CompatibilityMatrices
import com.attire.wardrobe.domain.compatibility.HardConstraintEvaluator
import com.attire.wardrobe.domain.compatibility.MatrixRating
import com.attire.wardrobe.domain.compatibility.WeatherLayerEvaluator

/**
 * Pure Kotlin Wardrobe Coverage & Gap Analysis (Redesigned §7 & §8).
 * Uses [GarmentRoleResolver] as the single source of truth, evaluates enabled
 * approved combinations only, recognizes complete suits, and deduplicates gaps
 * by canonical semantic requirement key.
 */
object WardrobeCoverageEngine {

    private data class GapAccumulator(
        val canonicalKey: String,
        val title: String,
        val baseDetail: String,
        val status: CoverageStatus,
        val category: GarmentCategory?,
        val templateIds: MutableList<String> = mutableListOf(),
        val templateNames: MutableList<String> = mutableListOf()
    )

    fun analyze(
        wardrobe: List<Garment>,
        garmentSets: List<GarmentSet>,
        templates: List<DressCodeTemplate>,
        seasonFilter: SeasonalClassification? = null
    ): WardrobeCoverageReport {
        val active = wardrobe.filter {
            it.archivedAtEpochMs == null && it.availability != GarmentAvailability.ARCHIVED
        }
        val available = active.filter {
            it.availability.isWearableCandidate && it.condition.isRecommendationEligible
        }
        val setById = garmentSets.associateBy { it.id }

        val enabledTemplates = templates.filter {
            !it.isArchived && it.isEnabled && (seasonFilter == null || seasonFilter in it.suitableSeasons)
        }

        val gapsByKey = LinkedHashMap<String, GapAccumulator>()
        val templateSummaries = mutableListOf<TemplateCoverageSummary>()

        fun recordGap(
            key: String,
            title: String,
            detail: String,
            status: CoverageStatus,
            category: GarmentCategory?,
            template: DressCodeTemplate? = null
        ) {
            val acc = gapsByKey.getOrPut(key) {
                GapAccumulator(
                    canonicalKey = key,
                    title = title,
                    baseDetail = detail,
                    status = status,
                    category = category
                )
            }
            if (template != null && template.id !in acc.templateIds) {
                acc.templateIds += template.id
                acc.templateNames += template.name
            }
        }

        // Complete suit and linked matching-set evaluation
        val ownedCompleteSuits = active.filter { GarmentRoleResolver.isCompleteSuit(it, setById) }
        val availableCompleteSuits = available.filter { GarmentRoleResolver.isCompleteSuit(it, setById) }

        val completeOwnedSets = garmentSets.filter { set ->
            val hasJ = set.members.any { m -> m.role == OutfitSlotRole.SUIT_JACKET && active.any { it.id == m.garmentId } }
            val hasT = set.members.any { m -> m.role == OutfitSlotRole.SUIT_TROUSERS && active.any { it.id == m.garmentId } }
            hasJ && hasT
        }
        val completeAvailableSets = completeOwnedSets.filter { set ->
            val hasJ = set.members.any { m -> m.role == OutfitSlotRole.SUIT_JACKET && available.any { it.id == m.garmentId } }
            val hasT = set.members.any { m -> m.role == OutfitSlotRole.SUIT_TROUSERS && available.any { it.id == m.garmentId } }
            hasJ && hasT
        }
        val incompleteSets = garmentSets.filter { set ->
            val hasJ = set.members.any { m -> m.role == OutfitSlotRole.SUIT_JACKET && active.any { it.id == m.garmentId } }
            val hasT = set.members.any { m -> m.role == OutfitSlotRole.SUIT_TROUSERS && active.any { it.id == m.garmentId } }
            hasJ xor hasT
        }

        for (template in enabledTemplates) {
            val isSuitTemplate = GarmentRoleResolver.isMatchingSuitTemplate(template)
            val mandatorySlots = template.slots.filter { it.requirement == SlotRequirement.MANDATORY }
            val missingRoles = mutableListOf<OutfitSlotRole>()
            val unavailableRoles = mutableListOf<OutfitSlotRole>()

            for (slot in mandatorySlots) {
                if (isSuitTemplate && (slot.role == OutfitSlotRole.SUIT_JACKET || slot.role == OutfitSlotRole.SUIT_TROUSERS)) {
                    continue
                }
                val ownedMatching = active.filter { GarmentRoleResolver.canFulfilSlot(it, slot, template, setById) }
                val availableMatching = available.filter { GarmentRoleResolver.canFulfilSlot(it, slot, template, setById) }

                when {
                    ownedMatching.isEmpty() -> {
                        missingRoles += slot.role
                        val roleLabel = slot.role.displayName.lowercase()
                        val restrictionTag = if (template.dressCodeKind == com.attire.wardrobe.core.model.DressCodeKind.ACADEMY_FORMAL &&
                            (slot.role == OutfitSlotRole.SHIRT || slot.role == OutfitSlotRole.SOCKS)
                        ) {
                            ":${template.dressCodeKind.code}"
                        } else {
                            ""
                        }
                        recordGap(
                            key = "MISSING_ROLE:${slot.role.code}$restrictionTag",
                            title = "Missing ${slot.role.displayName}",
                            detail = "No $roleLabel is recorded for approved combinations.",
                            status = CoverageStatus.MISSING_FROM_WARDROBE,
                            category = slot.allowedCategories.firstOrNull(),
                            template = template
                        )
                    }
                    availableMatching.isEmpty() -> {
                        unavailableRoles += slot.role
                        val roleLabel = slot.role.displayName.lowercase()
                        recordGap(
                            key = "UNAVAILABLE_ROLE:${slot.role.code}",
                            title = "${slot.role.displayName} temporarily unavailable",
                            detail = "${ownedMatching.size} owned $roleLabel item(s) exist, but all are dirty, in laundry, or unavailable.",
                            status = CoverageStatus.TEMPORARILY_UNAVAILABLE,
                            category = slot.allowedCategories.firstOrNull(),
                            template = template
                        )
                    }
                }
            }

            if (isSuitTemplate) {
                val hasOwnedSuit = ownedCompleteSuits.isNotEmpty() || completeOwnedSets.isNotEmpty()
                val hasAvailableSuit = availableCompleteSuits.isNotEmpty() || completeAvailableSets.isNotEmpty()

                when {
                    hasAvailableSuit -> Unit
                    hasOwnedSuit -> {
                        unavailableRoles += OutfitSlotRole.COMPLETE_SUIT
                        recordGap(
                            key = "UNAVAILABLE_MATCHING_SUIT",
                            title = "Matching suit temporarily unavailable",
                            detail = "A complete suit exists in your wardrobe, but it is currently dirty, in laundry, or unavailable.",
                            status = CoverageStatus.TEMPORARILY_UNAVAILABLE,
                            category = GarmentCategory.SUIT,
                            template = template
                        )
                    }
                    incompleteSets.isNotEmpty() -> {
                        missingRoles += OutfitSlotRole.COMPLETE_SUIT
                        recordGap(
                            key = "INCOMPLETE_MATCHING_SET",
                            title = "Incomplete matching suit set",
                            detail = "Only one component of a linked matching suit is present; link both jacket and trousers or register a complete suit.",
                            status = CoverageStatus.INCOMPLETE_MATCHING_SET,
                            category = GarmentCategory.SUIT,
                            template = template
                        )
                    }
                    else -> {
                        missingRoles += OutfitSlotRole.COMPLETE_SUIT
                        recordGap(
                            key = "MISSING_MATCHING_SUIT",
                            title = "Missing matching suit",
                            detail = "No complete suit or linked matching suit (jacket + trousers) is recorded.",
                            status = CoverageStatus.MISSING_FROM_WARDROBE,
                            category = GarmentCategory.SUIT,
                            template = template
                        )
                    }
                }
            }

            templateSummaries += TemplateCoverageSummary(
                templateId = template.id,
                templateName = template.name,
                seasons = template.suitableSeasons,
                isStructurallyComplete = missingRoles.isEmpty(),
                isCurrentlyWearable = missingRoles.isEmpty() && unavailableRoles.isEmpty(),
                missingRoles = missingRoles.distinct(),
                unavailableRoles = unavailableRoles.distinct()
            )
        }

        // Unknown colour metadata check
        val unknownColourCount = active.count { it.primaryColor.color == GarmentColor.UNKNOWN }
        if (unknownColourCount > 0) {
            recordGap(
                key = "UNKNOWN_COLOUR_METADATA",
                title = "$unknownColourCount garment(s) have Unknown colour",
                detail = "Confirming broad colours helps the compatibility engine rank pairings more accurately.",
                status = CoverageStatus.INCOMPLETE_METADATA,
                category = null
            )
        }

        // Limited compatible pairings for blazers vs available trousers (separates only)
        val availableTrousers = available.filter { it.category == GarmentCategory.TROUSERS }
        val limitedPairings = mutableListOf<Pair<Garment, String>>()
        if (availableTrousers.isNotEmpty()) {
            for (blazer in available.filter { it.category == GarmentCategory.BLAZER }) {
                val compatibleCount = availableTrousers.count { trouser ->
                    CompatibilityMatrices.jacketAndTrousers(
                        blazer.primaryColor.color,
                        trouser.primaryColor.color
                    ) != MatrixRating.LESS_PREFERRED
                }
                if (compatibleCount == 0) {
                    limitedPairings += blazer to "This blazer currently has few preferred trouser pairings (still usable as a fallback)."
                }
            }
        }

        val consolidatedGaps = gapsByKey.values.map { acc ->
            val affectedCount = acc.templateNames.size
            val detail = if (affectedCount > 1) {
                "${acc.baseDetail} Required by $affectedCount approved combinations: ${acc.templateNames.joinToString(", ")}."
            } else if (affectedCount == 1) {
                "${acc.baseDetail} (${acc.templateNames.first()})."
            } else {
                acc.baseDetail
            }
            CoverageGapItem(
                title = acc.title,
                detail = detail,
                status = acc.status,
                templateId = acc.templateIds.firstOrNull(),
                category = acc.category,
                canonicalKey = acc.canonicalKey,
                affectedTemplateIds = acc.templateIds.toList(),
                affectedTemplateNames = acc.templateNames.toList()
            )
        }

        return WardrobeCoverageReport(
            items = consolidatedGaps,
            limitedPairingGarments = limitedPairings,
            templateSummaries = templateSummaries
        )
    }

    /**
     * Garment-level compatibility coverage and lightweight recommendation diagnostics (§8 & §15).
     */
    fun analyzeGarmentCompatibility(
        garment: Garment,
        allWardrobe: List<Garment>,
        garmentSets: List<GarmentSet>,
        templates: List<DressCodeTemplate>,
        activeContext: OutfitContext? = null,
        weatherLayerPreferences: WeatherLayerPreferences = WeatherLayerPreferences(),
        tripWardrobeIds: Set<String>? = null
    ): GarmentCompatibilitySummary {
        val setById = garmentSets.associateBy { it.id }
        val roles = GarmentRoleResolver.resolveRoles(garment, setById)
        val enabledTemplates = templates.filter { !it.isArchived && it.isEnabled }
        val isCompleteSuit = GarmentRoleResolver.isCompleteSuit(garment, setById)

        val compatibleTemplates = enabledTemplates.filter { template ->
            val activeSlots = template.slots.filter { it.requirement != SlotRequirement.PROHIBITED }
            val fitsRegularSlot = activeSlots.any { GarmentRoleResolver.canFulfilSlot(garment, it, template, setById) }
            val fitsCompleteSuit = isCompleteSuit && GarmentRoleResolver.isMatchingSuitTemplate(template)
            (fitsRegularSlot || fitsCompleteSuit) && garment.category !in template.prohibitedCategories
        }

        val restriction = when {
            garment.archivedAtEpochMs != null || garment.availability == GarmentAvailability.ARCHIVED ->
                "Archived."
            garment.condition == GarmentCondition.DIRTY ->
                "Marked dirty — excluded from recommendations until cleaned."
            garment.availability == GarmentAvailability.LAUNDRY ->
                "Currently in laundry."
            garment.availability == GarmentAvailability.DRY_CLEANING ->
                "Currently in dry cleaning."
            !garment.availability.isWearableCandidate ->
                "Not currently available (${garment.availability.displayName})."
            tripWardrobeIds != null && garment.id !in tripWardrobeIds ->
                "Not included in the active trip wardrobe."
            compatibleTemplates.isEmpty() ->
                "No enabled combination supports this garment."
            garment.setId != null -> {
                val set = setById[garment.setId]
                val missingPartner = set?.members?.any { member ->
                    member.isRequired && member.garmentId != garment.id &&
                        allWardrobe.none {
                            it.id == member.garmentId &&
                                it.archivedAtEpochMs == null &&
                                it.availability.isWearableCandidate &&
                                it.condition.isRecommendationEligible
                        }
                } == true
                if (missingPartner) "Matching suit component is unavailable." else null
            }
            activeContext != null -> {
                val activeTpl = enabledTemplates.firstOrNull { it.id == activeContext.templateId }
                if (activeTpl != null && activeTpl !in compatibleTemplates) {
                    "Today's dress code (${activeTpl.name}) does not permit this garment."
                } else {
                    val weatherEval = WeatherLayerEvaluator.evaluate(activeContext, weatherLayerPreferences)
                    val season = weatherEval.resolvedSeason
                    if (season != null && compatibleTemplates.none { season in it.suitableSeasons }) {
                        "Today's weather (${season.displayName}) does not suit its available combinations."
                    } else {
                        null
                    }
                }
            }
            else -> null
        }

        // Check if at least one compatible template can actually form a valid outfit right now
        val hasAnyRunnableTemplate = restriction == null && compatibleTemplates.any { template ->
            val ctx = (activeContext ?: OutfitContext(
                localDateIso = "2026-12-23",
                zoneId = "UTC",
                templateId = template.id
            )).copy(
                templateId = template.id,
                lockedGarmentIds = setOf(garment.id)
            )
            val prep = HardConstraintEvaluator.prepareEligiblePools(
                wardrobe = allWardrobe,
                sets = garmentSets,
                template = template,
                context = ctx,
                feedback = emptyList()
            )
            val hasCompleteSuits = GarmentRoleResolver.isMatchingSuitTemplate(template) &&
                prep.eligibleByRole[OutfitSlotRole.COMPLETE_SUIT].orEmpty().isNotEmpty()
            template.slots.filter { it.requirement == SlotRequirement.MANDATORY }.all { slot ->
                val coveredBySuit = hasCompleteSuits &&
                    (slot.role == OutfitSlotRole.SUIT_JACKET || slot.role == OutfitSlotRole.SUIT_TROUSERS)
                coveredBySuit || prep.eligibleByRole[slot.role].orEmpty().isNotEmpty()
            }
        }

        val finalRestriction = restriction ?: if (!hasAnyRunnableTemplate) {
            "No valid pairing is currently available (required companion garments are missing or unavailable)."
        } else {
            null
        }

        val statusSummary = if (finalRestriction == null) {
            "Available for recommendations."
        } else {
            finalRestriction
        }

        return GarmentCompatibilitySummary(
            garmentId = garment.id,
            fulfilledRoles = roles,
            compatibleTemplates = compatibleTemplates,
            isCurrentlyEligible = finalRestriction == null,
            statusSummary = statusSummary,
            restrictionReason = finalRestriction,
            supportingDescription = GarmentRoleResolver.supportingDescription(garment, setById)
        )
    }
}
