package com.attire.wardrobe.domain.compatibility

/**
 * Strongly typed representation of Attire's Fashion Intelligence and Compatibility Rulebook.
 * Provides human-readable titles, plain-language explanations, reasons, examples,
 * and Required / Recommended / Personal Preference labels for both the engine and UI.
 */
object RulebookCatalog {

    val metadata = RulePackMetadata(
        packId = "attire-core-menswear-formal",
        schemaVersion = 2,
        version = "1.1",
        ruleCount = 44,
        referenceFixtureCount = 50
    )

    data class HumanReadableDiagnostic(
        val title: String,
        val message: String,
        val ruleId: String,
        val hasRuleEntry: Boolean
    )

    val rules: List<FashionRuleDefinition> = listOf(
        FashionRuleDefinition(
            id = "R01",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Exclude dirty, unavailable, archived, laundry, and dry-clean garments.",
            title = "Garment Availability and Cleanliness",
            explanation = "Garments that are marked dirty, in laundry, at dry cleaning, or archived are excluded from recommendations.",
            reason = "Ensures you are only recommended clothes that are clean and ready to wear.",
            example = "A white shirt currently in laundry or marked dirty will not be suggested.",
            ruleType = RuleType.REQUIRED,
            section = RulebookSection.GARMENT_ELIGIBILITY
        ),
        FashionRuleDefinition(
            id = "R02",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Required slots and allowed garment categories must satisfy the selected dress template.",
            title = "Approved Combination Structure",
            explanation = "Every generated outfit must match an enabled owner-approved template and fill all required garment categories.",
            reason = "Keeps recommendations predictable and faithful to combinations you actually wear.",
            example = "A blazer-and-tie combination requires a shirt, trousers, blazer, tie, and shoes.",
            ruleType = RuleType.REQUIRED,
            section = RulebookSection.OUTFIT_CONSTRUCTION
        ),
        FashionRuleDefinition(
            id = "R03",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Exclude prohibited garments and explicit owner exclusions.",
            title = "Dress Code & Personal Exclusions",
            explanation = "Garments prohibited by the dress code or manually excluded by you are skipped.",
            reason = "Respects your personal choices and venue dress restrictions.",
            example = "PT wear is excluded from formal academic combinations.",
            ruleType = RuleType.REQUIRED,
            section = RulebookSection.GARMENT_ELIGIBILITY
        ),
        FashionRuleDefinition(
            id = "R04",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "A required matching suit or traditional set must use a complete suit or linked members.",
            title = "Matching Suit and Garment Set Integrity",
            explanation = "A matching suit must be worn as a complete suit garment or as correctly linked matching jacket and trouser pieces.",
            reason = "Prevents mismatched jackets and trousers from being presented as a matching suit.",
            example = "A navy suit jacket should not be paired with unrelated grey trousers in a suit template.",
            ruleType = RuleType.REQUIRED,
            section = RulebookSection.OUTFIT_CONSTRUCTION
        ),
        FashionRuleDefinition(
            id = "R05",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Never assign one physical garment to multiple simultaneous roles.",
            title = "Single Role Per Garment",
            explanation = "The same physical garment cannot occupy two separate outfit slots at the same time.",
            reason = "Reflects physical wardrobe reality.",
            example = "One pair of trousers cannot fill two different bottom slots in the same outfit.",
            ruleType = RuleType.REQUIRED,
            section = RulebookSection.OUTFIT_CONSTRUCTION
        ),
        FashionRuleDefinition(
            id = "R06",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Retain locked items; never violate explicit pairing blocks.",
            title = "Locked Garments & Blocked Pairings",
            explanation = "When you lock a garment, recommendations retain it if eligible and never combine items you explicitly blocked together.",
            reason = "Gives you direct control over anchor items and unwanted pairings.",
            example = "If a navy suit is locked, Regenerate keeps that suit and varies the shirt and tie.",
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R07",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Only choose compatible layers/slots permitted by the template.",
            title = "Valid Garment Roles",
            explanation = "Each garment can only fill roles compatible with its category and composition.",
            reason = "Prevents a suit trouser component from filling a jacket slot or a blazer from filling a full suit slot.",
            example = "A blazer fills the blazer role, whereas a complete suit fulfils both jacket and trousers.",
            ruleType = RuleType.REQUIRED,
            section = RulebookSection.OUTFIT_CONSTRUCTION
        ),
        FashionRuleDefinition(
            id = "R_FORMAL_LAYER",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Formal outfits require an approved formal upper-body layer (not shirt-only).",
            title = "Formal Upper-Layer Requirement",
            explanation = "Professional formal combinations must include a blazer, suit jacket, Nehru jacket, or approved formal layer—not just a shirt.",
            reason = "Maintains formal turnout even in warm weather or when an overcoat is removed indoors.",
            example = "If an overcoat is removed indoors, a blazer or Nehru jacket must still be present underneath.",
            ruleType = RuleType.REQUIRED,
            applicableContext = "Formal & Academy templates",
            section = RulebookSection.OUTFIT_CONSTRUCTION
        ),
        FashionRuleDefinition(
            id = "W_LAYER",
            category = RuleCategory.WEATHER,
            effect = RuleEffect.HardReject,
            summary = "Include weather layers marked Required by your weather preferences.",
            title = "Weather-Required Layering",
            explanation = "When temperatures drop below your configured thresholds and a layer rule is set to Required, that layer must be included.",
            reason = "Respects your personal cold-weather comfort rules.",
            example = "Below 5°C outdoors, an overcoat is included if your overcoat rule is set to Required.",
            isConfigurable = true,
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.WEATHER_AND_COMFORT
        ),
        FashionRuleDefinition(
            id = "ACADEMY_PATTERN",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Academy Formal prohibits pairing checks with stripes.",
            title = "Academy Formal Pattern Discipline",
            explanation = "Within the Academy Formal profile, checked garments and striped garments are not paired together.",
            reason = "Follows executive dressing guidance to keep formal patterns restrained and balanced with solids.",
            example = "A checked shirt is paired with a solid tie rather than a striped tie.",
            ruleType = RuleType.REQUIRED,
            applicableContext = "Academy Formal (LBSNAA)",
            section = RulebookSection.DRESS_CODES
        ),
        FashionRuleDefinition(
            id = "ACADEMY_BELT_SHOE",
            category = RuleCategory.HARD_CONSTRAINT,
            effect = RuleEffect.HardReject,
            summary = "Academy Formal coordinates black belts with black shoes and brown belts with brown shoes.",
            title = "Academy Belt & Footwear Coordination",
            explanation = "When wearing a belt and formal shoes under Academy Formal, black leather pairs with black and brown pairs with brown.",
            reason = "Reflects standard gentlemanly formal turnout details.",
            example = "Black Oxford shoes are paired with a black belt.",
            ruleType = RuleType.REQUIRED,
            applicableContext = "Academy Formal (LBSNAA)",
            section = RulebookSection.DRESS_CODES
        ),
        FashionRuleDefinition(
            id = "R08",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Light shirt with dark jacket preferred for conservative and classic formal.",
            title = "Light Shirt & Dark Jacket Contrast",
            explanation = "Pairs a light-coloured shirt with a dark blazer, suit, or Nehru jacket for clean formal contrast.",
            reason = "Creates crisp, classic professional framing.",
            example = "White or light blue shirt under a navy blazer.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R09",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.MatrixLookup,
            summary = "Jacket-trouser colour matrix (separates only; skip for matching sets).",
            title = "Jacket & Trouser Colour Coordination",
            explanation = "Evaluates how well separate jacket and trouser colours complement each other (skipped for matching suits).",
            reason = "Helps separates look intentional rather than clashing.",
            example = "Navy blazer with dark grey or beige trousers.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R10",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.MatrixLookup,
            summary = "Shirt-tie colour matrix.",
            title = "Shirt & Tie Colour Coordination",
            explanation = "Evaluates compatibility between the shirt colour and tie colour.",
            reason = "Keeps the focal point around the collar harmonious.",
            example = "Light blue shirt paired with a maroon or navy tie.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R11",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.MatrixLookup,
            summary = "Trouser-shoe colour matrix.",
            title = "Trouser & Shoe Colour Coordination",
            explanation = "Evaluates compatibility between trouser colour and formal shoe colour.",
            reason = "Anchors the lower half of the outfit cleanly.",
            example = "Dark grey trousers with black formal shoes.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R12",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(-10),
            summary = "Separate jacket and trousers with identical broad colour code (do not stack with negative R09).",
            title = "Avoid Near-Match Separates",
            explanation = "Discourages pairing an unlinked jacket and trousers of the exact same broad colour.",
            reason = "Unlinked garments of the same colour often look like a mismatched suit.",
            example = "An unlinked navy blazer paired with unlinked navy trousers.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R13",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Belt and leather shoes in matching broad colour family.",
            title = "Matching Belt & Shoe Family",
            explanation = "Rewards pairing a belt and shoes from the same colour family.",
            reason = "Creates a tidy, cohesive formal finish.",
            example = "Dark brown belt with brown leather shoes.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R14",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Belt and leather shoes clearly different colour families.",
            title = "Contrasting Belt & Shoes",
            explanation = "Slightly deprioritises mixing black and brown leather between belt and shoes.",
            reason = "Matching leather tones is generally cleaner in formal wear.",
            example = "Brown belt worn with black shoes.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R15",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Neutral foundation with a restrained accent.",
            title = "Neutral Foundation & Restrained Accent",
            explanation = "Rewards outfits grounded in neutral tones (white, grey, navy, black) with at most a restrained accent.",
            reason = "Produces balanced, understated professional outfits.",
            example = "White shirt, grey trousers, navy blazer, and maroon tie.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R16",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(-10),
            summary = "More than two prominent accent colour families among visible upper garments.",
            title = "Avoid Competing Accent Colours",
            explanation = "Penalises combining three or more bright accent colours across visible upper layers.",
            reason = "Too many competing accents look visually busy in formal settings.",
            example = "Red tie with purple shirt and yellow sweater.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R17",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Tie visibly darker than a light shirt.",
            title = "Tie Darker Than Shirt",
            explanation = "Prefers a tie that is darker than a light-coloured shirt.",
            reason = "Provides clear visual definition at the collar.",
            example = "Navy or maroon tie over a white or light blue shirt.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R18",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Shirt and tie have the same broad non-neutral colour and no distinguishing pattern.",
            title = "Avoid Same-Colour Shirt & Tie",
            explanation = "Slightly deprioritises a solid tie that is the exact same non-neutral colour as the shirt.",
            reason = "A tie blends into the shirt without contrast or pattern.",
            example = "Solid blue tie on a solid blue shirt.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R19",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Patterned tie with solid shirt.",
            title = "Patterned Tie on Solid Shirt",
            explanation = "Rewards pairing a subtle patterned tie with a solid-coloured shirt.",
            reason = "Easy, classic way to add interest without clashing.",
            example = "Striped tie over a solid white shirt.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R20",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Solid tie with striped or checked shirt.",
            title = "Solid Tie on Patterned Shirt",
            explanation = "Rewards balancing a striped or checked shirt with a solid tie.",
            reason = "Keeps one garment patterned and the other calm.",
            example = "Solid navy tie over a light blue striped shirt.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R21",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(-10),
            summary = "Striped shirt + striped tie or checked shirt + checked tie.",
            title = "Avoid Matching Shirt & Tie Patterns",
            explanation = "Discourages wearing a striped tie with a striped shirt or checks with checks.",
            reason = "Similar pattern types often clash visually.",
            example = "Checked tie over a checked shirt.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R22",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Different patterned shirt and tie (do not stack with R21).",
            title = "Restrain Mixed Shirt & Tie Patterns",
            explanation = "Slightly deprioritises combining two patterned items on shirt and tie.",
            reason = "Balancing one pattern with a solid is cleaner in formal wear.",
            example = "Checked shirt with a striped tie.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R23",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Patterned jacket with solid shirt and solid tie.",
            title = "Patterned Jacket with Solid Base",
            explanation = "Rewards pairing a checked or striped jacket with both a solid shirt and solid tie.",
            reason = "Lets the jacket pattern stand out cleanly.",
            example = "Checked blazer over a white shirt and solid navy tie.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R24",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(-10),
            summary = "Three or more prominent patterned upper garments.",
            title = "Limit Simultaneous Patterns",
            explanation = "Discourages wearing three or more patterned upper-body garments at once.",
            reason = "Prevents overwhelming visual clutter.",
            example = "Patterned shirt + patterned tie + patterned jacket.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R25",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Patterned trousers with a prominent patterned jacket (except linked set).",
            title = "Patterned Separates Restraint",
            explanation = "Slightly deprioritises unlinked patterned trousers with a patterned jacket.",
            reason = "Matching suits may share a pattern, but unlinked patterned separates rarely align.",
            example = "Checked blazer with striped separate trousers.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R26",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Plain and muted matching suit for Conservative Formal.",
            title = "Conservative Suit Restraint",
            explanation = "Rewards solid dark/grey matching suits in Conservative Formal mode.",
            reason = "Aligns with traditional ceremonial and formal expectations.",
            example = "Solid navy or charcoal suit in Conservative Formal.",
            isConfigurable = true,
            section = RulebookSection.DRESS_CODES
        ),
        FashionRuleDefinition(
            id = "R27",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Bright accent shirt or trousers in Conservative Formal (do not stack with R16).",
            title = "Muted Base in Conservative Formal",
            explanation = "Discourages bright accent shirts or trousers when Conservative Formal is selected.",
            reason = "Keeps formal attire understated.",
            example = "Red or bright yellow shirt in Conservative Formal.",
            isConfigurable = true,
            section = RulebookSection.DRESS_CODES
        ),
        FashionRuleDefinition(
            id = "R28",
            category = RuleCategory.PATTERN_AND_STYLE,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Known coarse casual texture paired with shiny formal accessory.",
            title = "Texture Consistency",
            explanation = "Slightly deprioritises pairing noticeably coarse casual fabrics with glossy formal accessories.",
            reason = "Keeps formality levels consistent across the outfit.",
            example = "Heavy casual knit paired with a glossy silk tie.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R29",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(5),
            summary = "Sweater in a neutral or compatible base colour with shirt and jacket.",
            title = "Neutral Layering Sweater",
            explanation = "Rewards sweaters in versatile neutral tones (grey, navy, black, cream, brown) over shirts and under jackets.",
            reason = "Blends smoothly with formal shirt and jacket colours.",
            example = "Charcoal V-neck sweater over a white shirt under a navy blazer.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R30",
            category = RuleCategory.COLOUR,
            effect = RuleEffect.ScoreAdjustment(-5),
            summary = "Sweater or coat creates a third competing accent family (do not stack with R16).",
            title = "Outerwear Colour Harmony",
            explanation = "Avoids adding an outer sweater or coat that introduces a third competing bright colour.",
            reason = "Keeps layered winter outfits cohesive.",
            example = "Bright green sweater over a red tie and purple shirt.",
            isConfigurable = true,
            section = RulebookSection.COLOUR_AND_PATTERN
        ),
        FashionRuleDefinition(
            id = "R31",
            category = RuleCategory.WEATHER,
            effect = RuleEffect.Heuristic,
            summary = "Evaluate upper-body layering against effective temperature and seasonal band.",
            title = "Seasonal & Temperature Layering",
            explanation = "Matches approved outfit templates and optional layers (thermal, sweater, overcoat) to the effective temperature.",
            reason = "Helps select practical layers for morning, daytime, or full-day conditions.",
            example = "Suggesting a sweater or overcoat below 12°C while keeping light layers in summer.",
            isConfigurable = true,
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.WEATHER_AND_COMFORT
        ),
        FashionRuleDefinition(
            id = "R32",
            category = RuleCategory.WEATHER,
            effect = RuleEffect.Heuristic,
            summary = "Adjust layering target for indoor/outdoor exposure, daily comfort, and rain.",
            title = "Exposure & Daily Comfort Adjustment",
            explanation = "Refines layering based on whether you are mostly indoors or outdoors and how you feel today.",
            reason = "Accounts for personal comfort that raw forecast numbers cannot capture.",
            example = "Recommending an overcoat for an open-air session or trimming optional layers indoors.",
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.WEATHER_AND_COMFORT
        ),
        FashionRuleDefinition(
            id = "R33",
            category = RuleCategory.WEATHER,
            effect = RuleEffect.Heuristic,
            summary = "Skip weather component and renormalise weights when weather is unknown.",
            title = "Offline / Missing Weather Fallback",
            explanation = "When weather data is unavailable, Attire skips weather scoring and evaluates style and rotation normally.",
            reason = "Keeps the app fully usable offline without inventing fake weather.",
            example = "Generating an outfit in airplane mode without cached weather.",
            section = RulebookSection.WEATHER_AND_COMFORT
        ),
        FashionRuleDefinition(
            id = "R34",
            category = RuleCategory.ROTATION,
            effect = RuleEffect.Heuristic,
            summary = "Prioritise garments that have not been worn recently.",
            title = "Wardrobe Rotation",
            explanation = "Favours shirts, trousers, jackets, suits, and ties that have rested longer since their last confirmed wear.",
            reason = "Prevents repeatedly wearing the same few garments while others sit unused.",
            example = "Choosing an unworn tie today instead of yesterday's tie.",
            isConfigurable = true,
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R35",
            category = RuleCategory.ROTATION,
            effect = RuleEffect.Heuristic,
            summary = "Shoes and belts have no mandatory rotation interval.",
            title = "Flexible Accessory Rotation",
            explanation = "Formal shoes, belts, and socks are not penalised for frequent wear.",
            reason = "Everyday formal footwear and belts are naturally worn more often.",
            example = "Wearing your primary black Oxford shoes multiple days in a week.",
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R36",
            category = RuleCategory.PREFERENCE_AND_NOVELTY,
            effect = RuleEffect.Heuristic,
            summary = "Deprioritise repeating the exact recently worn outfit combination.",
            title = "Outfit Combination Novelty",
            explanation = "Avoids repeating the exact same combination of core garments if you wore it recently.",
            reason = "Keeps daily combinations fresh without forcing awkward pairings.",
            example = "Pairing the same navy blazer with a different shirt and tie.",
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R37",
            category = RuleCategory.PREFERENCE_AND_NOVELTY,
            effect = RuleEffect.Heuristic,
            summary = "Favourites and positive feedback provide a bounded preference boost.",
            title = "Favourites & Personal Feedback",
            explanation = "Garments you mark as Favourite and combinations you like receive a modest preference boost.",
            reason = "Reflects your taste without locking out other good wardrobe items.",
            example = "A favourite shirt gets a gentle boost when other options are tied.",
            isConfigurable = true,
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R38",
            category = RuleCategory.PREFERENCE_AND_NOVELTY,
            effect = RuleEffect.Heuristic,
            summary = "No permanent penalty for pressing Regenerate.",
            title = "Safe Regeneration Browsing",
            explanation = "Pressing Regenerate only varies suggestions in the current session and never permanently penalises garments.",
            reason = "Browsing alternatives should never distort your long-term preferences or wear history.",
            example = "Regenerating past a grey suit today does not mark it disliked tomorrow.",
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R39",
            category = RuleCategory.DIVERSITY_AND_FALLBACK,
            effect = RuleEffect.Heuristic,
            summary = "Select from quality-controlled bands with meaningful core-garment diversity.",
            title = "Quality-Controlled Outfit Diversity",
            explanation = "Selects from sufficiently good outfits based on your Recommendation Style (Consistent, Balanced, or Varied).",
            reason = "Avoids always picking the exact same top-scoring outfit when several great options exist.",
            example = "Offering varied combinations across shirts, jackets, and ties while keeping good colour harmony.",
            isConfigurable = true,
            ruleType = RuleType.PERSONAL_PREFERENCE,
            section = RulebookSection.ROTATION_AND_PREFERENCES
        ),
        FashionRuleDefinition(
            id = "R40",
            category = RuleCategory.DIVERSITY_AND_FALLBACK,
            effect = RuleEffect.Heuristic,
            summary = "Explain missing requirements or low-confidence fallback clearly.",
            title = "Transparent Diagnostics & Fallback",
            explanation = "When no preferred combination is available, explains what is missing or lets you inspect less-preferred options.",
            reason = "Never silently violates dress rules or hides why an outfit wasn't suggested.",
            example = "Explaining that all ties are in laundry rather than dropping the tie silently.",
            section = RulebookSection.OUTFIT_CONSTRUCTION
        )
    )

    val rulesById: Map<String, FashionRuleDefinition> = rules.associateBy { it.id }

    fun humanReadableDiagnostic(diagnostic: RejectionDiagnostic): HumanReadableDiagnostic {
        val rule = rulesById[diagnostic.ruleId]
        return if (rule != null) {
            HumanReadableDiagnostic(
                title = rule.title,
                message = diagnostic.reason,
                ruleId = rule.id,
                hasRuleEntry = true
            )
        } else {
            HumanReadableDiagnostic(
                title = "Recommendation Notice",
                message = diagnostic.reason,
                ruleId = diagnostic.ruleId,
                hasRuleEntry = false
            )
        }
    }
}
