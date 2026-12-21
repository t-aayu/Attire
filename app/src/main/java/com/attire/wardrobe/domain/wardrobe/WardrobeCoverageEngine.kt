package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.CoverageGapItem
import com.attire.wardrobe.core.model.CoverageStatus
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.WardrobeCoverageReport
import com.attire.wardrobe.domain.compatibility.CompatibilityMatrices
import com.attire.wardrobe.domain.compatibility.MatrixRating

/**
 * Pure Kotlin Wardrobe Coverage & Gap Analysis (Phase 5 Part D §30).
 * Distinguishes absent categories from temporarily unavailable garments and incomplete metadata.
 */
object WardrobeCoverageEngine {

    fun analyze(
        wardrobe: List<Garment>,
        garmentSets: List<GarmentSet>,
        templates: List<DressCodeTemplate>
    ): WardrobeCoverageReport {
        val active = wardrobe.filter {
            it.archivedAtEpochMs == null && it.availability != GarmentAvailability.ARCHIVED
        }
        val available = active.filter { it.availability.isWearableCandidate }
        val gaps = mutableListOf<CoverageGapItem>()

        // 1. Check mandatory slots across active non-archived templates
        for (template in templates.filter { !it.isArchived }) {
            val mandatorySlots = template.slots.filter { it.requirement == SlotRequirement.MANDATORY }
            for (slot in mandatorySlots) {
                val allowedCats = slot.allowedCategories
                val ownedMatching = active.filter { it.category in allowedCats }
                val availableMatching = available.filter { it.category in allowedCats }

                when {
                    ownedMatching.isEmpty() -> {
                        gaps += CoverageGapItem(
                            title = "${template.name}: Missing ${slot.role.displayName}",
                            detail = "No ${allowedCats.joinToString(" or ") { it.displayName.lowercase() }} recorded in your wardrobe.",
                            status = CoverageStatus.MISSING_FROM_WARDROBE,
                            templateId = template.id,
                            category = allowedCats.firstOrNull()
                        )
                    }
                    availableMatching.isEmpty() -> {
                        gaps += CoverageGapItem(
                            title = "${template.name}: ${slot.role.displayName} temporarily unavailable",
                            detail = "${ownedMatching.size} owned item(s) exist, but all are currently in laundry, dry cleaning, or unavailable.",
                            status = CoverageStatus.TEMPORARILY_UNAVAILABLE,
                            templateId = template.id,
                            category = allowedCats.firstOrNull()
                        )
                    }
                }
            }

            // Matching suit check
            if (template.requiresMatchingSet) {
                val completeAvailableSets = garmentSets.count { set ->
                    val hasJacket = set.members.any { m ->
                        m.role == OutfitSlotRole.SUIT_JACKET && available.any { it.id == m.garmentId }
                    }
                    val hasTrousers = set.members.any { m ->
                        m.role == OutfitSlotRole.SUIT_TROUSERS && available.any { it.id == m.garmentId }
                    }
                    hasJacket && hasTrousers
                }
                if (completeAvailableSets == 0) {
                    val anyOwnedSet = garmentSets.any { set ->
                        set.members.any { m -> active.any { it.id == m.garmentId } }
                    }
                    gaps += CoverageGapItem(
                        title = "${template.name}: No available matching suit",
                        detail = if (anyOwnedSet) {
                            "A matching suit exists in your wardrobe, but at least one required piece is currently unavailable."
                        } else {
                            "No linked matching suit (jacket + trousers) is configured in your wardrobe."
                        },
                        status = if (anyOwnedSet) CoverageStatus.TEMPORARILY_UNAVAILABLE else CoverageStatus.MISSING_FROM_WARDROBE,
                        templateId = template.id,
                        category = GarmentCategory.SUIT
                    )
                }
            }
        }

        // 2. Cold-weather layering check
        val warmLayers = available.count {
            it.category in setOf(GarmentCategory.SWEATER, GarmentCategory.OVERCOAT, GarmentCategory.BLAZER) &&
                it.warmth in setOf(GarmentWarmth.WARM, GarmentWarmth.HEAVY)
        }
        if (warmLayers == 0) {
            gaps += CoverageGapItem(
                title = "Limited cold-weather layering",
                detail = "A suitable warm layer (sweater, warm blazer, or overcoat) could improve cold-weather options.",
                status = CoverageStatus.LIMITED_OPTIONS,
                category = GarmentCategory.SWEATER
            )
        }

        // 3. Incomplete metadata check (Unknown colour)
        val unknownColourCount = active.count { it.primaryColor.color == GarmentColor.UNKNOWN }
        if (unknownColourCount > 0) {
            gaps += CoverageGapItem(
                title = "$unknownColourCount garment(s) have Unknown colour",
                detail = "Confirming broad colours helps the compatibility engine rank pairings more accurately.",
                status = CoverageStatus.INCOMPLETE_METADATA
            )
        }

        // 4. Limited compatible pairings for blazers vs available trousers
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
                if (compatibleCount <= 1) {
                    limitedPairings += blazer to "This blazer currently has few compatible available trousers ($compatibleCount)."
                }
            }
        }

        return WardrobeCoverageReport(
            items = gaps.distinctBy { "${it.status}:${it.title}" },
            limitedPairingGarments = limitedPairings
        )
    }
}
