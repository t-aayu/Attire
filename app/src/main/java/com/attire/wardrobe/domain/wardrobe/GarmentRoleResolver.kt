package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SlotRequirement

/**
 * Single source of truth for resolving which outfit roles a [Garment] can fulfil (§4).
 * Distinguishes:
 * - Complete SUIT garments (atomic jacket + trousers together)
 * - Explicitly registered Suit Jacket / Suit Trousers components (via subtype or GarmentSet)
 * - Standalone BLAZER (upper-body only)
 * - NEHRU_JACKET (sleeveless formal layer)
 */
object GarmentRoleResolver {

    enum class SuitComposition {
        COMPLETE_SUIT,
        SUIT_JACKET_COMPONENT,
        SUIT_TROUSERS_COMPONENT,
        NOT_A_SUIT
    }

    fun suitComposition(
        garment: Garment,
        setById: Map<String, GarmentSet> = emptyMap()
    ): SuitComposition {
        val set = garment.setId?.let { setById[it] }
        val memberRole = set?.members?.firstOrNull { it.garmentId == garment.id }?.role

        if (memberRole == OutfitSlotRole.SUIT_TROUSERS) {
            return SuitComposition.SUIT_TROUSERS_COMPONENT
        }
        if (memberRole == OutfitSlotRole.SUIT_JACKET) {
            return SuitComposition.SUIT_JACKET_COMPONENT
        }

        if (garment.category == GarmentCategory.SUIT) {
            val sub = garment.subtype?.trim()?.lowercase().orEmpty()
            return when {
                sub.contains("trouser") || sub.contains("pant") || sub.contains("bottom") ->
                    SuitComposition.SUIT_TROUSERS_COMPONENT
                sub.contains("jacket") || sub.contains("coat") || sub.contains("blazer") ->
                    SuitComposition.SUIT_JACKET_COMPONENT
                else -> SuitComposition.COMPLETE_SUIT
            }
        }

        return SuitComposition.NOT_A_SUIT
    }

    fun isCompleteSuit(
        garment: Garment,
        setById: Map<String, GarmentSet> = emptyMap()
    ): Boolean = suitComposition(garment, setById) == SuitComposition.COMPLETE_SUIT

    fun isMatchingSuitTemplate(template: DressCodeTemplate): Boolean =
        template.requiresMatchingSet ||
            template.slots.any {
                it.requirement == SlotRequirement.MANDATORY &&
                    (it.requiresMatchingSet ||
                        it.role == OutfitSlotRole.COMPLETE_SUIT ||
                        it.role == OutfitSlotRole.SUIT_JACKET)
            }

    fun resolveRoles(
        garment: Garment,
        setById: Map<String, GarmentSet> = emptyMap()
    ): Set<OutfitSlotRole> {
        val set = garment.setId?.let { setById[it] }
        val isLinkedOnly = set?.standalonePolicy == SetStandalonePolicy.LINKED_ONLY

        return when (garment.category) {
            GarmentCategory.SHIRT -> setOf(OutfitSlotRole.SHIRT)
            GarmentCategory.TROUSERS -> when (suitComposition(garment, setById)) {
                SuitComposition.SUIT_TROUSERS_COMPONENT ->
                    if (isLinkedOnly) setOf(OutfitSlotRole.SUIT_TROUSERS)
                    else setOf(OutfitSlotRole.SUIT_TROUSERS, OutfitSlotRole.TROUSERS, OutfitSlotRole.TRADITIONAL_BOTTOM)
                else -> setOf(OutfitSlotRole.TROUSERS, OutfitSlotRole.TRADITIONAL_BOTTOM)
            }
            GarmentCategory.BLAZER -> when (suitComposition(garment, setById)) {
                SuitComposition.SUIT_JACKET_COMPONENT ->
                    if (isLinkedOnly) setOf(OutfitSlotRole.SUIT_JACKET)
                    else setOf(OutfitSlotRole.SUIT_JACKET, OutfitSlotRole.BLAZER, OutfitSlotRole.TRADITIONAL_JACKET)
                else -> setOf(OutfitSlotRole.BLAZER, OutfitSlotRole.TRADITIONAL_JACKET)
            }
            GarmentCategory.SUIT -> when (suitComposition(garment, setById)) {
                SuitComposition.COMPLETE_SUIT -> setOf(OutfitSlotRole.COMPLETE_SUIT)
                SuitComposition.SUIT_JACKET_COMPONENT -> setOf(OutfitSlotRole.SUIT_JACKET)
                SuitComposition.SUIT_TROUSERS_COMPONENT -> setOf(OutfitSlotRole.SUIT_TROUSERS)
                SuitComposition.NOT_A_SUIT -> emptySet()
            }
            GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT ->
                setOf(OutfitSlotRole.NEHRU_JACKET, OutfitSlotRole.BLAZER, OutfitSlotRole.TRADITIONAL_JACKET)
            GarmentCategory.TIE -> setOf(OutfitSlotRole.TIE)
            GarmentCategory.SWEATER -> setOf(OutfitSlotRole.SWEATER)
            GarmentCategory.THERMAL_INNERWEAR ->
                setOf(OutfitSlotRole.THERMAL_TOP, OutfitSlotRole.THERMAL_BOTTOM)
            GarmentCategory.OVERCOAT -> setOf(OutfitSlotRole.OVERCOAT)
            GarmentCategory.SHOES -> setOf(OutfitSlotRole.SHOES)
            GarmentCategory.BELT -> setOf(OutfitSlotRole.BELT)
            GarmentCategory.SOCKS -> setOf(OutfitSlotRole.SOCKS)
            GarmentCategory.TRADITIONAL_WEAR ->
                setOf(
                    OutfitSlotRole.TRADITIONAL_TOP,
                    OutfitSlotRole.TRADITIONAL_BOTTOM,
                    OutfitSlotRole.TRADITIONAL_JACKET
                )
            GarmentCategory.CASUAL -> setOf(OutfitSlotRole.SHIRT, OutfitSlotRole.TROUSERS)
            GarmentCategory.PT_WEAR -> setOf(OutfitSlotRole.SHIRT)
            GarmentCategory.ACCESSORY -> setOf(OutfitSlotRole.ACCESSORY)
            GarmentCategory.OTHER -> setOf(OutfitSlotRole.ACCESSORY, OutfitSlotRole.OTHER)
        }
    }

    fun canFulfilSlot(
        garment: Garment,
        slot: DressCodeSlot,
        template: DressCodeTemplate,
        setById: Map<String, GarmentSet> = emptyMap()
    ): Boolean {
        val roles = resolveRoles(garment, setById)
        if (slot.role == OutfitSlotRole.COMPLETE_SUIT) {
            return OutfitSlotRole.COMPLETE_SUIT in roles && garment.category !in template.prohibitedCategories
        }
        if (slot.role !in roles) return false

        // A complete SUIT must not be placed into a standalone BLAZER or TROUSERS slot
        if (garment.category == GarmentCategory.SUIT && isCompleteSuit(garment, setById)) {
            return false
        }

        return garment.category in slot.allowedCategories &&
            garment.category !in template.prohibitedCategories
    }

    fun supportingDescription(
        garment: Garment,
        setById: Map<String, GarmentSet> = emptyMap()
    ): String? = when (suitComposition(garment, setById)) {
        SuitComposition.COMPLETE_SUIT -> "Includes matching jacket and trousers"
        SuitComposition.SUIT_JACKET_COMPONENT -> "Suit jacket component"
        SuitComposition.SUIT_TROUSERS_COMPONENT -> "Suit trousers component"
        SuitComposition.NOT_A_SUIT -> null
    }
}
