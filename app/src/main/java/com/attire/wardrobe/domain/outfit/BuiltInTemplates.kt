package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SeasonalClassification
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
        customAttire(),
        academyFormal(),
        academyCeremonial(),
        academyInformal()
    ) + startingPersonalTemplates()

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
        dressCodeKind = DressCodeKind.GENERAL,
        associatedDressCodes = setOf("FORMAL", "GENERAL"),
        suitableSeasons = setOf(SeasonalClassification.LIGHT_WINTER, SeasonalClassification.WINTER),
        requiresFormalOuterLayer = true,
        approvedWeatherLayers = setOf(
            OutfitSlotRole.SWEATER,
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.OVERCOAT
        ),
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
        dressCodeKind = DressCodeKind.GENERAL,
        associatedDressCodes = setOf("FORMAL", "GENERAL"),
        suitableSeasons = setOf(SeasonalClassification.SUMMER, SeasonalClassification.LIGHT_SUMMER),
        requiresFormalOuterLayer = false,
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
        dressCodeKind = DressCodeKind.GENERAL,
        associatedDressCodes = setOf("FORMAL", "LOUNGE_SUIT"),
        suitableSeasons = SeasonalClassification.entries.toSet(),
        requiresFormalOuterLayer = true,
        approvedWeatherLayers = setOf(
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.OVERCOAT
        ),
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
        dressCodeKind = DressCodeKind.PHYSICAL_TRAINING,
        associatedDressCodes = setOf("PHYSICAL_TRAINING"),
        suitableSeasons = SeasonalClassification.entries.toSet(),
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
        dressCodeKind = DressCodeKind.CUSTOM,
        associatedDressCodes = setOf("CUSTOM"),
        suitableSeasons = SeasonalClassification.entries.toSet(),
        approvedWeatherLayers = setOf(
            OutfitSlotRole.SWEATER,
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.OVERCOAT
        ),
        isBuiltIn = true
    )

    fun academyFormal(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-academy-formal",
        name = "Academy Formal (LBSNAA)",
        description = "Light-coloured full-sleeved collared formal shirt, formal trousers, tie, blazer/suit/Bandi, and formal shoes.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER, GarmentCategory.SUIT, GarmentCategory.NEHRU_JACKET), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.CASUAL),
        dressCodeKind = DressCodeKind.ACADEMY_FORMAL,
        associatedDressCodes = setOf("ACADEMY_FORMAL"),
        suitableSeasons = SeasonalClassification.entries.toSet(),
        requiresFormalOuterLayer = true,
        approvedWeatherLayers = setOf(
            OutfitSlotRole.SWEATER,
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.OVERCOAT
        ),
        isBuiltIn = true
    )

    fun academyCeremonial(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-academy-ceremonial",
        name = "Academy Ceremonial (Bandhgala)",
        description = "Black or white matching Bandhgala suit with formal shoes (and Academy muffler when advised).",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SUIT_JACKET, setOf(GarmentCategory.SUIT, GarmentCategory.TRADITIONAL_WEAR), SlotRequirement.MANDATORY, requiresMatchingSet = true),
            DressCodeSlot(OutfitSlotRole.SUIT_TROUSERS, setOf(GarmentCategory.TROUSERS, GarmentCategory.TRADITIONAL_WEAR), SlotRequirement.MANDATORY, requiresMatchingSet = true),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.ACCESSORY, setOf(GarmentCategory.OTHER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.CASUAL),
        requiresMatchingSet = true,
        dressCodeKind = DressCodeKind.ACADEMY_CEREMONIAL,
        associatedDressCodes = setOf("ACADEMY_CEREMONIAL"),
        suitableSeasons = SeasonalClassification.entries.toSet(),
        requiresFormalOuterLayer = true,
        isBandhgalaCeremonial = true,
        approvedWeatherLayers = setOf(
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.OVERCOAT
        ),
        isBuiltIn = true
    )

    fun academyInformal(): DressCodeTemplate = DressCodeTemplate(
        id = "builtin-academy-informal",
        name = "Academy Informal (Mess / Library)",
        description = "Collared shirt and trousers with optional blazer, suit jacket, or woollens. No tracksuits.",
        slots = listOf(
            DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
            DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER, GarmentCategory.SUIT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
            DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
        ),
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.CASUAL),
        dressCodeKind = DressCodeKind.ACADEMY_INFORMAL,
        associatedDressCodes = setOf("ACADEMY_INFORMAL"),
        suitableSeasons = SeasonalClassification.entries.toSet(),
        requiresFormalOuterLayer = false,
        approvedWeatherLayers = setOf(
            OutfitSlotRole.SWEATER,
            OutfitSlotRole.THERMAL_TOP,
            OutfitSlotRole.THERMAL_BOTTOM,
            OutfitSlotRole.OVERCOAT
        ),
        isBuiltIn = true
    )

    fun startingPersonalTemplates(): List<DressCodeTemplate> = listOf(
        personalTemplate(
            id = "tpl-shirt-trousers-nehru",
            name = "Shirt + Trousers + Nehru Jacket",
            seasons = setOf(SeasonalClassification.SUMMER, SeasonalClassification.LIGHT_SUMMER, SeasonalClassification.LIGHT_WINTER),
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.NEHRU_JACKET, setOf(GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-shirt-trousers-blazer-tie",
            name = "Shirt + Trousers + Blazer + Tie",
            seasons = setOf(SeasonalClassification.SUMMER, SeasonalClassification.LIGHT_SUMMER, SeasonalClassification.LIGHT_WINTER),
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-suit-tie",
            name = "Shirt + Matching Suit + Tie",
            seasons = setOf(SeasonalClassification.SUMMER, SeasonalClassification.LIGHT_SUMMER, SeasonalClassification.LIGHT_WINTER),
            requiresMatchingSet = true,
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SUIT_JACKET, setOf(GarmentCategory.SUIT, GarmentCategory.BLAZER), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.SUIT_TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-shirt-sweater-trousers-blazer-tie",
            name = "Shirt + Sweater + Trousers + Blazer + Tie",
            seasons = setOf(SeasonalClassification.LIGHT_WINTER, SeasonalClassification.WINTER),
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-sweater-suit-tie",
            name = "Shirt + Sweater + Matching Suit + Tie",
            seasons = setOf(SeasonalClassification.LIGHT_WINTER, SeasonalClassification.WINTER),
            requiresMatchingSet = true,
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SUIT_JACKET, setOf(GarmentCategory.SUIT, GarmentCategory.BLAZER), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.SUIT_TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-shirt-trousers-nehru-overcoat",
            name = "Shirt + Trousers + Nehru Jacket + Overcoat",
            seasons = setOf(SeasonalClassification.WINTER),
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.NEHRU_JACKET, setOf(GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-shirt-trousers-blazer-overcoat-tie",
            name = "Shirt + Trousers + Blazer + Overcoat + Tie",
            seasons = setOf(SeasonalClassification.WINTER),
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-suit-overcoat-tie",
            name = "Shirt + Matching Suit + Overcoat + Tie",
            seasons = setOf(SeasonalClassification.WINTER),
            requiresMatchingSet = true,
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SUIT_JACKET, setOf(GarmentCategory.SUIT, GarmentCategory.BLAZER), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.SUIT_TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-shirt-sweater-trousers-blazer-overcoat-tie",
            name = "Shirt + Sweater + Trousers + Blazer + Overcoat + Tie",
            seasons = setOf(SeasonalClassification.WINTER),
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.BLAZER, setOf(GarmentCategory.BLAZER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        ),
        personalTemplate(
            id = "tpl-sweater-suit-overcoat-tie",
            name = "Shirt + Sweater + Matching Suit + Overcoat + Tie",
            seasons = setOf(SeasonalClassification.WINTER),
            requiresMatchingSet = true,
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SWEATER, setOf(GarmentCategory.SWEATER), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SUIT_JACKET, setOf(GarmentCategory.SUIT, GarmentCategory.BLAZER), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.SUIT_TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY, requiresMatchingSet = true),
                DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TIE, setOf(GarmentCategory.TIE), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.THERMAL_TOP, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.THERMAL_BOTTOM, setOf(GarmentCategory.THERMAL_INNERWEAR), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.BELT, setOf(GarmentCategory.BELT), SlotRequirement.OPTIONAL),
                DressCodeSlot(OutfitSlotRole.SOCKS, setOf(GarmentCategory.SOCKS), SlotRequirement.OPTIONAL)
            )
        )
    )

    private fun personalTemplate(
        id: String,
        name: String,
        seasons: Set<SeasonalClassification>,
        slots: List<DressCodeSlot>,
        requiresMatchingSet: Boolean = false
    ): DressCodeTemplate = DressCodeTemplate(
        id = id,
        name = name,
        description = "Approved personal formal structure ($name).",
        slots = slots,
        prohibitedCategories = setOf(GarmentCategory.PT_WEAR, GarmentCategory.CASUAL),
        requiresMatchingSet = requiresMatchingSet,
        dressCodeKind = DressCodeKind.GENERAL,
        associatedDressCodes = setOf("FORMAL", "GENERAL"),
        suitableSeasons = seasons,
        requiresFormalOuterLayer = true,
        approvedWeatherLayers = slots.map { it.role }.filter {
            it == OutfitSlotRole.SWEATER ||
                it == OutfitSlotRole.OVERCOAT ||
                it == OutfitSlotRole.THERMAL_TOP ||
                it == OutfitSlotRole.THERMAL_BOTTOM
        }.toSet(),
        isBuiltIn = true
    )
}
