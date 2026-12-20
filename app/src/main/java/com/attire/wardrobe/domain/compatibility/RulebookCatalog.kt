package com.attire.wardrobe.domain.compatibility

/**
 * Strongly typed representation of Fashion Intelligence and Compatibility Rulebook v1.0 (R01-R40).
 */
object RulebookCatalog {

    val metadata = RulePackMetadata(
        packId = "attire-core-menswear-formal",
        schemaVersion = 1,
        version = "1.0",
        ruleCount = 40,
        referenceFixtureCount = 50
    )

    val rules: List<FashionRuleDefinition> = listOf(
        FashionRuleDefinition("R01", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "Exclude unavailable, archived, laundry, and dry-clean garments."),
        FashionRuleDefinition("R02", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "Required slots and allowed garment categories must satisfy the selected dress template."),
        FashionRuleDefinition("R03", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "Exclude prohibited garments and explicit owner exclusions."),
        FashionRuleDefinition("R04", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "A required matching suit or traditional set must use linked members."),
        FashionRuleDefinition("R05", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "Never assign one physical garment to multiple simultaneous roles."),
        FashionRuleDefinition("R06", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "Retain locked items; never violate explicit pairing blocks."),
        FashionRuleDefinition("R07", RuleCategory.HARD_CONSTRAINT, RuleEffect.HardReject, "Only choose compatible layers/slots permitted by the template."),
        FashionRuleDefinition("R08", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(5), "Light shirt with dark jacket preferred for conservative and classic formal."),
        FashionRuleDefinition("R09", RuleCategory.COLOUR, RuleEffect.MatrixLookup, "Jacket-trouser colour matrix (separates only; skip for matching sets)."),
        FashionRuleDefinition("R10", RuleCategory.COLOUR, RuleEffect.MatrixLookup, "Shirt-tie colour matrix."),
        FashionRuleDefinition("R11", RuleCategory.COLOUR, RuleEffect.MatrixLookup, "Trouser-shoe colour matrix."),
        FashionRuleDefinition("R12", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(-10), "Separate jacket and trousers with identical broad colour code (do not stack with negative R09)."),
        FashionRuleDefinition("R13", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(5), "Belt and leather shoes in matching broad colour family."),
        FashionRuleDefinition("R14", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(-5), "Belt and leather shoes clearly different colour families."),
        FashionRuleDefinition("R15", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(5), "Neutral foundation with a restrained accent."),
        FashionRuleDefinition("R16", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(-10), "More than two prominent accent colour families among visible upper garments."),
        FashionRuleDefinition("R17", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(5), "Tie visibly darker than a light shirt."),
        FashionRuleDefinition("R18", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(-5), "Shirt and tie have the same broad non-neutral colour and no distinguishing pattern."),
        FashionRuleDefinition("R19", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(5), "Patterned tie with solid shirt."),
        FashionRuleDefinition("R20", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(5), "Solid tie with striped or checked shirt."),
        FashionRuleDefinition("R21", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(-10), "Striped shirt + striped tie or checked shirt + checked tie."),
        FashionRuleDefinition("R22", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(-5), "Different patterned shirt and tie (do not stack with R21)."),
        FashionRuleDefinition("R23", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(5), "Patterned jacket with solid shirt and solid tie."),
        FashionRuleDefinition("R24", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(-10), "Three or more prominent patterned upper garments."),
        FashionRuleDefinition("R25", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(-5), "Patterned trousers with a prominent patterned jacket (except linked set)."),
        FashionRuleDefinition("R26", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(5), "Plain and muted matching suit for Conservative Formal."),
        FashionRuleDefinition("R27", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(-5), "Bright accent shirt or trousers in Conservative Formal (do not stack with R16)."),
        FashionRuleDefinition("R28", RuleCategory.PATTERN_AND_STYLE, RuleEffect.ScoreAdjustment(-5), "Known coarse casual texture paired with shiny formal accessory."),
        FashionRuleDefinition("R29", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(5), "Sweater in a neutral or compatible base colour with shirt and jacket."),
        FashionRuleDefinition("R30", RuleCategory.COLOUR, RuleEffect.ScoreAdjustment(-5), "Sweater or coat creates a third competing accent family (do not stack with R16)."),
        FashionRuleDefinition("R31", RuleCategory.WEATHER, RuleEffect.Heuristic, "Evaluate upper-body warmth against effective temperature."),
        FashionRuleDefinition("R32", RuleCategory.WEATHER, RuleEffect.Heuristic, "Adjust warmth target for exposure, wind, and rain."),
        FashionRuleDefinition("R33", RuleCategory.WEATHER, RuleEffect.Heuristic, "Skip weather component and renormalise weights when weather is unknown."),
        FashionRuleDefinition("R34", RuleCategory.ROTATION, RuleEffect.Heuristic, "Category rotation intervals (Phase 3 wear history; neutral in Phase 2)."),
        FashionRuleDefinition("R35", RuleCategory.ROTATION, RuleEffect.Heuristic, "Shoes/belts have no required interval (Phase 3 wear history)."),
        FashionRuleDefinition("R36", RuleCategory.PREFERENCE_AND_NOVELTY, RuleEffect.Heuristic, "Penalise exact recently worn outfit fingerprint (Phase 3; neutral in Phase 2)."),
        FashionRuleDefinition("R37", RuleCategory.PREFERENCE_AND_NOVELTY, RuleEffect.Heuristic, "Favourites/accepted wears improve bounded preference score."),
        FashionRuleDefinition("R38", RuleCategory.PREFERENCE_AND_NOVELTY, RuleEffect.Heuristic, "No penalty for pressing Regenerate."),
        FashionRuleDefinition("R39", RuleCategory.DIVERSITY_AND_FALLBACK, RuleEffect.Heuristic, "Rank alternatives by score then reduce overlap of core items."),
        FashionRuleDefinition("R40", RuleCategory.DIVERSITY_AND_FALLBACK, RuleEffect.Heuristic, "No feasible outfit: explain missing/blocked slot; label low-ranked candidates.")
    )

    val rulesById: Map<String, FashionRuleDefinition> = rules.associateBy { it.id }
}
