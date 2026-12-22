package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColorLightness
import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SlotRequirement

/**
 * Enforces Rulebook hard constraints R01-R07 before scoring.
 */
object HardConstraintEvaluator {

    data class EligibilityResult(
        val eligibleByRole: Map<OutfitSlotRole, List<Garment>>,
        val diagnostics: List<RejectionDiagnostic>,
        val setById: Map<String, GarmentSet>,
        val blockedPairs: Set<Pair<String, String>>
    )

    fun prepareEligiblePools(
        wardrobe: List<Garment>,
        sets: List<GarmentSet>,
        template: DressCodeTemplate,
        context: OutfitContext,
        feedback: List<OutfitFeedback>,
        requiredWeatherLayers: Set<OutfitSlotRole> = emptySet()
    ): EligibilityResult {
        val diagnostics = mutableListOf<RejectionDiagnostic>()
        val setById = sets.associateBy { it.id }
        val garmentsById = wardrobe.associateBy { it.id }

        val blockedPairs = feedback
            .filter { it.type == FeedbackType.PAIRING_BLOCK }
            .mapNotNull { fb ->
                val parts = fb.targetKey.split("|")
                if (parts.size == 2) (parts[0] to parts[1]) else null
            }
            .flatMap { (a, b) -> listOf(a to b, b to a) }
            .toSet()

        // R01 & R03 & R02 (prohibited categories) & Dirty condition exclusion
        val globallyEligible = wardrobe.filter { g ->
            g.archivedAtEpochMs == null &&
                g.availability.isWearableCandidate &&
                g.condition.isRecommendationEligible &&
                g.id !in context.excludedGarmentIds &&
                g.category !in template.prohibitedCategories
        }

        // Validate locked garments (R06)
        val activeSlots = template.slots.filter { it.requirement != SlotRequirement.PROHIBITED }
        for (lockedId in context.lockedGarmentIds) {
            val g = garmentsById[lockedId]
            if (g == null || g.archivedAtEpochMs != null || !g.availability.isWearableCandidate || !g.condition.isRecommendationEligible) {
                diagnostics += RejectionDiagnostic("R01", "Locked garment is dirty, unavailable, or archived.")
            } else if (g.id in context.excludedGarmentIds) {
                diagnostics += RejectionDiagnostic("R03", "Locked garment '${g.displayName}' is also excluded.")
            } else if (g.category in template.prohibitedCategories) {
                diagnostics += RejectionDiagnostic("R02", "Locked garment '${g.displayName}' is prohibited by ${template.name}.")
            } else if (activeSlots.none { g.category in it.allowedCategories }) {
                diagnostics += RejectionDiagnostic("R07", "Locked garment '${g.displayName}' does not fit any slot in ${template.name}.")
            }
        }

        val pools = LinkedHashMap<OutfitSlotRole, List<Garment>>()
        for (slot in activeSlots) {
            val candidates = globallyEligible.filter { g ->
                isEligibleForSlot(g, slot, template, setById) &&
                    isEligibleForDressProfile(g, slot, template, context)
            }
            val isRequiredSlot = slot.requirement == SlotRequirement.MANDATORY ||
                slot.role in requiredWeatherLayers
            if (isRequiredSlot && candidates.isEmpty()) {
                val reason = if (slot.role in requiredWeatherLayers && slot.requirement != SlotRequirement.MANDATORY) {
                    RejectionDiagnostic(
                        "W_LAYER",
                        "Required weather layer (${slot.role.displayName}) is unavailable or missing in wardrobe."
                    )
                } else {
                    buildMissingSlotDiagnostic(slot, wardrobe, template, context, setById)
                }
                diagnostics += reason
            }
            pools[slot.role] = candidates
        }

        return EligibilityResult(
            eligibleByRole = pools,
            diagnostics = diagnostics,
            setById = setById,
            blockedPairs = blockedPairs
        )
    }

    fun isEligibleForSlot(
        garment: Garment,
        slot: DressCodeSlot,
        template: DressCodeTemplate,
        setById: Map<String, GarmentSet>
    ): Boolean {
        if (garment.category !in slot.allowedCategories) return false

        val set = garment.setId?.let { setById[it] }
        val slotRequiresSet = slot.requiresMatchingSet || template.requiresMatchingSet

        if (slotRequiresSet && (slot.role == OutfitSlotRole.SUIT_JACKET || slot.role == OutfitSlotRole.SUIT_TROUSERS)) {
            if (set == null) return false
        }

        // R04: A garment with LINKED_ONLY policy cannot be used as an independent separate
        // unless the outfit includes its required linked set members.
        if (set != null && set.standalonePolicy == SetStandalonePolicy.LINKED_ONLY && !slotRequiresSet) {
            // Only allow if another slot in the template can complete the set; checked at outfit level too.
            val memberCount = set.members.count { it.isRequired }
            if (memberCount > 1 && template.slots.none { it.role == OutfitSlotRole.SUIT_TROUSERS || it.role == OutfitSlotRole.SUIT_JACKET }) {
                return false
            }
        }

        return true
    }

    private fun isEligibleForDressProfile(
        garment: Garment,
        slot: DressCodeSlot,
        template: DressCodeTemplate,
        context: OutfitContext
    ): Boolean {
        when (template.dressCodeKind) {
            DressCodeKind.ACADEMY_FORMAL -> {
                if (slot.role == OutfitSlotRole.SHIRT) {
                    val c = garment.primaryColor.color
                    if (c.isKnownPaletteColor && c.lightness != ColorLightness.LIGHT) {
                        return false
                    }
                    if (!c.isKnownPaletteColor && !context.confirmUncertainAcademyAttributes) {
                        return false
                    }
                }
                if (slot.role == OutfitSlotRole.SOCKS && garment.primaryColor.color == GarmentColor.WHITE) {
                    return false
                }
            }
            DressCodeKind.ACADEMY_CEREMONIAL -> {
                if (slot.role == OutfitSlotRole.SUIT_JACKET || slot.role == OutfitSlotRole.SUIT_TROUSERS) {
                    val c = garment.primaryColor.color
                    if (c != GarmentColor.BLACK && c != GarmentColor.WHITE) {
                        return false
                    }
                }
            }
            else -> Unit
        }
        return true
    }

    fun validateAssignment(
        assignments: Map<OutfitSlotRole, Garment>,
        template: DressCodeTemplate,
        context: OutfitContext,
        setById: Map<String, GarmentSet>,
        blockedPairs: Set<Pair<String, String>>,
        requiredWeatherLayers: Set<OutfitSlotRole> = emptySet()
    ): List<RejectionDiagnostic> {
        val failures = mutableListOf<RejectionDiagnostic>()

        // R05: No duplicate physical garment across simultaneous roles
        val garmentIds = assignments.values.map { it.id }
        if (garmentIds.size != garmentIds.toSet().size) {
            failures += RejectionDiagnostic("R05", "Same garment cannot occupy multiple simultaneous roles.")
        }

        // R02: Mandatory slots filled & no prohibited categories
        for (slot in template.slots) {
            val assigned = assignments[slot.role]
            when (slot.requirement) {
                SlotRequirement.MANDATORY -> {
                    if (assigned == null) {
                        failures += RejectionDiagnostic("R02", "Missing required ${slot.role.displayName.lowercase()}.")
                    } else if (assigned.category !in slot.allowedCategories) {
                        failures += RejectionDiagnostic("R02", "${assigned.displayName} is not valid for ${slot.role.displayName}.")
                    }
                }
                SlotRequirement.PROHIBITED -> {
                    if (assigned != null) {
                        failures += RejectionDiagnostic("R07", "${slot.role.displayName} is prohibited by ${template.name}.")
                    }
                }
                SlotRequirement.OPTIONAL -> {
                    if (assigned != null && assigned.category !in slot.allowedCategories) {
                        failures += RejectionDiagnostic("R02", "${assigned.displayName} is not valid for ${slot.role.displayName}.")
                    }
                }
            }
        }

        // R01 & R03 & prohibited categories & dirty condition
        for (g in assignments.values) {
            if (g.archivedAtEpochMs != null || !g.availability.isWearableCandidate || !g.condition.isRecommendationEligible) {
                failures += RejectionDiagnostic("R01", "${g.displayName} is dirty or not available (${g.availability.displayName}).")
            }
            if (g.id in context.excludedGarmentIds) {
                failures += RejectionDiagnostic("R03", "${g.displayName} is excluded.")
            }
            if (g.category in template.prohibitedCategories) {
                failures += RejectionDiagnostic("R02", "${g.displayName} is prohibited by ${template.name}.")
            }
        }

        // R06: Locked garments retained & no blocked pairs
        val assignedIds = garmentIds.toSet()
        for (lockedId in context.lockedGarmentIds) {
            if (lockedId !in assignedIds) {
                failures += RejectionDiagnostic("R06", "Locked garment was not retained.")
            }
        }
        for (i in garmentIds.indices) {
            for (j in i + 1 until garmentIds.size) {
                if ((garmentIds[i] to garmentIds[j]) in blockedPairs) {
                    failures += RejectionDiagnostic("R06", "Selected garments have an explicit pairing block.")
                }
            }
        }

        // R04: Matching suit & LINKED_ONLY set integrity
        val suitJacket = assignments[OutfitSlotRole.SUIT_JACKET] ?: assignments[OutfitSlotRole.BLAZER]
        val suitTrousers = assignments[OutfitSlotRole.SUIT_TROUSERS] ?: assignments[OutfitSlotRole.TROUSERS]
        val needsMatchingSet = template.requiresMatchingSet ||
            template.slots.any { it.requirement == SlotRequirement.MANDATORY && it.requiresMatchingSet }

        if (needsMatchingSet) {
            if (suitJacket == null || suitTrousers == null ||
                suitJacket.setId == null || suitJacket.setId != suitTrousers.setId
            ) {
                failures += RejectionDiagnostic("R04", "Matching suit requires linked jacket and trousers from the same set.")
            }
        }

        // Any garment belonging to a LINKED_ONLY set must have all its required set members present
        for (g in assignments.values) {
            val setId = g.setId ?: continue
            val set = setById[setId] ?: continue
            if (set.standalonePolicy == SetStandalonePolicy.LINKED_ONLY) {
                val requiredMemberIds = set.members.filter { it.isRequired }.map { it.garmentId }.toSet()
                if (!assignedIds.containsAll(requiredMemberIds)) {
                    failures += RejectionDiagnostic("R04", "${g.displayName} belongs to '${set.label}' and must be worn as a complete set.")
                }
            }
        }

        // Required weather layers (Redesign §10)
        for (layerRole in requiredWeatherLayers) {
            val hasSlot = template.slots.any { it.role == layerRole && it.requirement != SlotRequirement.PROHIBITED }
            if (hasSlot && assignments[layerRole] == null) {
                failures += RejectionDiagnostic("W_LAYER", "${layerRole.displayName} is required by your weather preferences.")
            }
        }

        // Formal Upper-Layer Requirement (Redesign §7):
        // A formal outfit must not have a shirt (or sweater alone) as its outermost upper-body garment.
        val needsFormalUpper = template.requiresFormalOuterLayer ||
            template.dressCodeKind == DressCodeKind.ACADEMY_FORMAL ||
            template.dressCodeKind == DressCodeKind.ACADEMY_CEREMONIAL
        if (needsFormalUpper) {
            val hasUnderlyingFormalJacket = assignments[OutfitSlotRole.BLAZER] != null ||
                assignments[OutfitSlotRole.SUIT_JACKET] != null ||
                assignments[OutfitSlotRole.NEHRU_JACKET] != null ||
                assignments[OutfitSlotRole.TRADITIONAL_JACKET] != null ||
                assignments[OutfitSlotRole.WAISTCOAT] != null
            val hasOvercoat = assignments[OutfitSlotRole.OVERCOAT] != null
            val validOuter = if (context.overcoatRemovedIndoors || template.dressCodeKind == DressCodeKind.ACADEMY_FORMAL) {
                hasUnderlyingFormalJacket
            } else {
                hasUnderlyingFormalJacket || hasOvercoat
            }
            if (!validOuter) {
                failures += RejectionDiagnostic(
                    "R_FORMAL_LAYER",
                    "Formal outfits require a blazer, suit jacket, Nehru jacket, or approved formal outer layer."
                )
            }
        }

        // Academy-specific hard checks (Redesign §11 & §13)
        if (template.dressCodeKind == DressCodeKind.ACADEMY_FORMAL) {
            val visibleGarments = assignments.filterKeys {
                it != OutfitSlotRole.THERMAL_TOP && it != OutfitSlotRole.THERMAL_BOTTOM
            }.values
            val hasChecked = visibleGarments.any { it.pattern == GarmentPattern.CHECKED }
            val hasStriped = visibleGarments.any { it.pattern == GarmentPattern.STRIPED }
            if (hasChecked && hasStriped) {
                failures += RejectionDiagnostic("ACADEMY_PATTERN", "Academy Formal prohibits pairing checks with stripes.")
            }

            val belt = assignments[OutfitSlotRole.BELT]
            val shoes = assignments[OutfitSlotRole.SHOES]
            if (belt != null && shoes != null) {
                val bColor = belt.primaryColor.color
                val sColor = shoes.primaryColor.color
                val isBrown = { c: GarmentColor -> c == GarmentColor.LIGHT_BROWN || c == GarmentColor.DARK_BROWN }
                if ((bColor == GarmentColor.BLACK && isBrown(sColor)) ||
                    (isBrown(bColor) && sColor == GarmentColor.BLACK)
                ) {
                    failures += RejectionDiagnostic("ACADEMY_BELT_SHOE", "Coordinate black belt with black shoes and brown belt with brown shoes.")
                }
            }
        }

        return failures
    }

    private fun buildMissingSlotDiagnostic(
        slot: DressCodeSlot,
        wardrobe: List<Garment>,
        template: DressCodeTemplate,
        context: OutfitContext,
        setById: Map<String, GarmentSet>
    ): RejectionDiagnostic {
        val matchingCategory = wardrobe.filter { it.category in slot.allowedCategories && it.archivedAtEpochMs == null }
        return when {
            matchingCategory.isEmpty() -> RejectionDiagnostic(
                "R02",
                "No ${slot.role.displayName.lowercase()} in wardrobe for ${template.name}."
            )
            matchingCategory.none { it.availability.isWearableCandidate && it.condition.isRecommendationEligible } -> {
                val dirtyCount = matchingCategory.count { !it.condition.isRecommendationEligible }
                if (dirtyCount > 0) {
                    RejectionDiagnostic(
                        "R01",
                        "All ${slot.role.displayName.lowercase()} items are marked dirty, in laundry, or unavailable."
                    )
                } else {
                    RejectionDiagnostic(
                        "R01",
                        "All ${slot.role.displayName.lowercase()} items are currently in laundry or unavailable."
                    )
                }
            }
            matchingCategory.all { it.id in context.excludedGarmentIds } -> RejectionDiagnostic(
                "R03",
                "All eligible ${slot.role.displayName.lowercase()} items are excluded."
            )
            slot.requiresMatchingSet || template.requiresMatchingSet -> RejectionDiagnostic(
                "R04",
                "No complete matching suit set is available for ${template.name}."
            )
            else -> RejectionDiagnostic(
                "R02",
                "No eligible ${slot.role.displayName.lowercase()} satisfies ${template.name}."
            )
        }
    }
}
