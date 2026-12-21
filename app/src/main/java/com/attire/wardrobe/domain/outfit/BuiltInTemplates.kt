package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SlotRequirement

/**
 * Nine configurable built-in dress code templates per Phase 2 §6.1.
 * Owners may edit, clone, archive, or restore these defaults at any time.
 */
object BuiltInTemplates {

    fun all(): List<DressCodeTemplate> = listOf(
        formalWinter(),
        formalSummer(),
        loungeSuit(),
        businessCasual(),
        traditionalFormal(),
        smartCasual(),
        casual(),
        physicalTraining(),
        customAttire()
    )

    fun formalWinter(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-formal-winter",
        name = "Formal Winter Attire",
        description = "Formal shirt, trousers, blazer or suit jacket, tie, and formal shoes with optional winter layers.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER, GarmentCategory.SUIT, GarmentCategory.NEHRU_JACKET), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.NEHRU_JACKET, setOf(GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.CASUAL),
        isBuiltIn = true,
        isDefault = true
    )

    fun formalSummer(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-formal-summer",
        name = "Formal Summer Attire",
        description = "Formal shirt, trousers, and shoes with optional tie or light blazer.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.NEHRU_JACKET, setOf(GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.OVERCOAT),
        isBuiltIn = true
    )

    fun loungeSuit(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-lounge-suit",
        name = "Lounge Suit / Matching Suit",
        description = "Requires linked matching suit jacket and trousers, dress shirt, tie, and formal shoes.",
        slots = listOf(
            DressCodeSlot(
                OutfitSlotRole.SUIT_JACKET,
                setOf(GarmentCategory.SUIT, GarmentCategory.BLAZER),
                SlotRequirement.MANDATORY,
                requiresMatchingSet = true
            ),
            DressCodeSlot(
                OutfitSlotRole.SUIT_TROUSERS,
                setOf(GarmentCategory.TROUSERS),
                SlotRequirement.MANDATORY,
                requiresMatchingSet = true
            ),
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.NEHRU_JACKET, setOf(GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.CASUAL),
        requiresMatchingSet = true,
        isBuiltIn = true
    )

    fun businessCasual(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-business-casual",
        name = "Business Casual",
        description = "Shirt, tailored trousers or chinos, and shoes with optional blazer or knitwear.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR),
        isBuiltIn = true
    )

    fun traditionalFormal(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-traditional-formal",
        name = "Traditional Formal Attire",
        description = "Traditional formal ensemble (kurta/bandhgala, trousers/churidar, and approved footwear).",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.TRADITIONAL_TOP, setOf(GarmentCategory.TRADITIONAL_WEAR), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TRADITIONAL_BOTTOM, setOf(GarmentCategory.TROUSERS, GarmentCategory.TRADITIONAL_WEAR), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TRADITIONAL_JACKET, setOf(GarmentCategory.TRADITIONAL_WEAR, GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT, GarmentCategory.BLAZER), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR),
        isBuiltIn = true
    )

    fun smartCasual(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-smart-casual",
        name = "Smart Casual",
        description = "Shirt or smart casual top with trousers and shoes; optional blazer or sweater.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT, GarmentCategory.CASUAL), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR),
        isBuiltIn = true
    )

    fun casual(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-casual",
        name = "Casual",
        description = "Relaxed everyday shirt or casual top, trousers, and shoes.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.CASUAL, GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS, GarmentCategory.CASUAL), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL)
        ),
        isBuiltIn = true
    )

    fun physicalTraining(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-pt",
        name = "Physical Training",
        description = "PT / active wear with athletic footwear.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.PT_WEAR), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.SUIT, GarmentCategory.TIE, GarmentCategory.BLAZER),
        isBuiltIn = true
    )

    fun customAttire(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-custom",
        name = "Custom Attire",
        description = "Flexible template you can tailor to specific event instructions.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT, GarmentCategory.CASUAL, GarmentCategory.TRADITIONAL_WEAR), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS, GarmentCategory.TRADITIONAL_WEAR), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER, GarmentCategory.SUIT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL)
        ),
        isBuiltIn = true
    )
}
