package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentSetMember
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SetType
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Executable test fixtures for all 50 reference outfits in Rulebook v1.0 §8-10.
 */
class Rulebook50FixturesTest {

    private enum class ExpectedVerdict { GOOD, CONDITIONAL, INVALID }

    private data class Fixture(
        val id: Int,
        val assignments: Map<OutfitSlotRole, Garment>,
        val template: DressCodeTemplate,
        val expected: ExpectedVerdict,
        val expectedRuleId: String? = null,
        val sets: List<GarmentSet> = emptyList(),
        val styleProfile: StyleProfile = StyleProfile.CLASSIC_FORMAL,
        val weather: WeatherContext? = null,
        val exposure: ExposureLevel = ExposureLevel.MIXED,
        val lockedIds: Set<String> = emptySet(),
        val excludedIds: Set<String> = emptySet()
    )

    private fun g(
        id: String,
        cat: GarmentCategory,
        color: GarmentColor,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        warmth: GarmentWarmth = cat.defaultWarmth,
        availability: GarmentAvailability = GarmentAvailability.READY,
        setId: String? = null,
        subtype: String? = null
    ) = Garment(
        id = id,
        category = cat,
        subtype = subtype,
        displayName = "$id ($color $cat)",
        availability = availability,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = pattern,
        warmth = warmth,
        setId = setId,
        createdAtEpochMs = 0L,
        updatedAtEpochMs = 0L
    )

    private fun suitSet(id: String, jId: String, tId: String, type: SetType = SetType.MATCHING_SUIT) =
        GarmentSet(
            id = id,
            label = id,
            type = type,
            standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
            members = listOf(
                GarmentSetMember(id, jId, OutfitSlotRole.SUIT_JACKET),
                GarmentSetMember(id, tId, OutfitSlotRole.SUIT_TROUSERS)
            ),
            createdAtEpochMs = 0L,
            updatedAtEpochMs = 0L
        )

    private fun suitAssignments(
        idPrefix: String,
        jacketColor: GarmentColor,
        shirtColor: GarmentColor,
        trouserColor: GarmentColor,
        tieColor: GarmentColor,
        shoeColor: GarmentColor,
        shirtPattern: GarmentPattern = GarmentPattern.SOLID,
        tiePattern: GarmentPattern = GarmentPattern.SOLID,
        extraLayer: Pair<OutfitSlotRole, Garment>? = null
    ): Pair<Map<OutfitSlotRole, Garment>, List<GarmentSet>> {
        val setId = "set-$idPrefix"
        val j = g("j-$idPrefix", GarmentCategory.SUIT, jacketColor, setId = setId)
        val t = g("t-$idPrefix", GarmentCategory.TROUSERS, trouserColor, setId = setId)
        val s = g("s-$idPrefix", GarmentCategory.SHIRT, shirtColor, shirtPattern)
        val tie = g("tie-$idPrefix", GarmentCategory.TIE, tieColor, tiePattern)
        val sh = g("sh-$idPrefix", GarmentCategory.SHOES, shoeColor)
        val map = mutableMapOf(
            OutfitSlotRole.SUIT_JACKET to j,
            OutfitSlotRole.SUIT_TROUSERS to t,
            OutfitSlotRole.SHIRT to s,
            OutfitSlotRole.TIE to tie,
            OutfitSlotRole.SHOES to sh
        )
        if (extraLayer != null) map[extraLayer.first] = extraLayer.second
        return map to listOf(suitSet(setId, j.id, t.id))
    }

    private fun blazerAssignments(
        idPrefix: String,
        jacketColor: GarmentColor,
        shirtColor: GarmentColor,
        trouserColor: GarmentColor,
        tieColor: GarmentColor?,
        shoeColor: GarmentColor,
        jacketPattern: GarmentPattern = GarmentPattern.SOLID,
        shirtPattern: GarmentPattern = GarmentPattern.SOLID,
        tiePattern: GarmentPattern = GarmentPattern.SOLID,
        jacketAvailability: GarmentAvailability = GarmentAvailability.READY,
        extraLayer: Pair<OutfitSlotRole, Garment>? = null
    ): Map<OutfitSlotRole, Garment> {
        val map = mutableMapOf(
            OutfitSlotRole.BLAZER to g("j-$idPrefix", GarmentCategory.BLAZER, jacketColor, jacketPattern, availability = jacketAvailability),
            OutfitSlotRole.SHIRT to g("s-$idPrefix", GarmentCategory.SHIRT, shirtColor, shirtPattern),
            OutfitSlotRole.TROUSERS to g("t-$idPrefix", GarmentCategory.TROUSERS, trouserColor),
            OutfitSlotRole.SHOES to g("sh-$idPrefix", GarmentCategory.SHOES, shoeColor)
        )
        if (tieColor != null) {
            map[OutfitSlotRole.TIE] = g("tie-$idPrefix", GarmentCategory.TIE, tieColor, tiePattern)
        }
        if (extraLayer != null) map[extraLayer.first] = extraLayer.second
        return map
    }

    @Test
    fun `all 50 rulebook reference outfits evaluate to expected eligibility and relative ranking`() {
        val suitT = BuiltInTemplates.loungeSuit()
        val formalW = BuiltInTemplates.formalWinter()
        val formalS = BuiltInTemplates.formalSummer()
        val bizCas = BuiltInTemplates.businessCasual()
        val trad = BuiltInTemplates.traditionalFormal()
        val relaxedT = BuiltInTemplates.casual()
        val noSweaterTemplate = formalW.copy(
            slots = formalW.slots.map {
                if (it.role == OutfitSlotRole.SWEATER) it.copy(requirement = SlotRequirement.PROHIBITED) else it
            }
        )
        val noJeansBizCas = bizCas.copy(
            prohibitedCategories = bizCas.prohibitedCategories + GarmentCategory.CASUAL
        )

        val fixtures = mutableListOf<Fixture>()

        // 01-08: Good suits
        listOf(
            Triple(1, GarmentColor.NAVY, GarmentColor.MAROON),
            Triple(2, GarmentColor.DARK_GREY, GarmentColor.NAVY),
            Triple(3, GarmentColor.BLACK, GarmentColor.MAROON),
            Triple(4, GarmentColor.NAVY, GarmentColor.NAVY),
            Triple(5, GarmentColor.DARK_GREY, GarmentColor.DARK_GREEN),
            Triple(6, GarmentColor.LIGHT_GREY, GarmentColor.NAVY),
            Triple(7, GarmentColor.DARK_BROWN, GarmentColor.MAROON)
        ).forEach { (id, suitC, tieC) ->
            val shirtC = when (id) {
                2 -> GarmentColor.LIGHT_BLUE
                4 -> GarmentColor.PINK
                7 -> GarmentColor.CREAM
                else -> GarmentColor.WHITE
            }
            val shoeC = if (id in setOf(4, 7)) GarmentColor.DARK_BROWN else GarmentColor.BLACK
            val (a, sets) = suitAssignments("f$id", suitC, shirtC, suitC, tieC, shoeC)
            fixtures += Fixture(id, a, suitT, ExpectedVerdict.GOOD, sets = sets)
        }
        run {
            val (a, sets) = suitAssignments("f8", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.NAVY, GarmentColor.BLACK, shirtPattern = GarmentPattern.STRIPED)
            fixtures += Fixture(8, a, suitT, ExpectedVerdict.GOOD, sets = sets)
        }
        // 09: Invalid R04 (unrelated jacket & trousers for matching suit)
        fixtures += Fixture(
            9,
            mapOf(
                OutfitSlotRole.SUIT_JACKET to g("j9", GarmentCategory.SUIT, GarmentColor.NAVY, setId = "set-9a"),
                OutfitSlotRole.SUIT_TROUSERS to g("t9", GarmentCategory.TROUSERS, GarmentColor.NAVY, setId = "set-9b"),
                OutfitSlotRole.SHIRT to g("s9", GarmentCategory.SHIRT, GarmentColor.WHITE),
                OutfitSlotRole.TIE to g("tie9", GarmentCategory.TIE, GarmentColor.NAVY),
                OutfitSlotRole.SHOES to g("sh9", GarmentCategory.SHOES, GarmentColor.BLACK)
            ),
            suitT,
            ExpectedVerdict.INVALID,
            expectedRuleId = "R04",
            sets = listOf(suitSet("set-9a", "j9", "other-t"), suitSet("set-9b", "other-j", "t9"))
        )
        // 10: Conditional (black suit + tan shoes)
        run {
            val (a, sets) = suitAssignments("f10", GarmentColor.BLACK, GarmentColor.WHITE, GarmentColor.BLACK, GarmentColor.RED, GarmentColor.LIGHT_BROWN)
            fixtures += Fixture(10, a, suitT, ExpectedVerdict.CONDITIONAL, sets = sets)
        }

        // 11-20: Blazer separates
        fixtures += Fixture(11, blazerAssignments("f11", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.MAROON, GarmentColor.BLACK), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(12, blazerAssignments("f12", GarmentColor.NAVY, GarmentColor.LIGHT_BLUE, GarmentColor.DARK_GREY, GarmentColor.NAVY, GarmentColor.BLACK), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(13, blazerAssignments("f13", GarmentColor.DARK_GREY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.MAROON, GarmentColor.DARK_BROWN), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(14, blazerAssignments("f14", GarmentColor.DARK_BROWN, GarmentColor.CREAM, GarmentColor.LIGHT_GREY, GarmentColor.DARK_GREEN, GarmentColor.DARK_BROWN), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(15, blazerAssignments("f15", GarmentColor.BEIGE, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.NAVY, GarmentColor.DARK_BROWN), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(16, blazerAssignments("f16", GarmentColor.DARK_GREEN, GarmentColor.CREAM, GarmentColor.DARK_GREY, GarmentColor.MAROON, GarmentColor.DARK_BROWN), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(17, blazerAssignments("f17", GarmentColor.NAVY, GarmentColor.PINK, GarmentColor.BEIGE, GarmentColor.MAROON, GarmentColor.DARK_BROWN), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(18, blazerAssignments("f18", GarmentColor.BLACK, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.BLACK, GarmentColor.BLACK), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(19, blazerAssignments("f19", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.NAVY, GarmentColor.BLACK), formalW, ExpectedVerdict.CONDITIONAL)
        fixtures += Fixture(20, blazerAssignments("f20", GarmentColor.DARK_GREY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.MAROON, GarmentColor.BLACK, jacketAvailability = GarmentAvailability.LAUNDRY), formalW, ExpectedVerdict.INVALID, expectedRuleId = "R01")

        // 21-30: Patterns & constraints
        fixtures += Fixture(21, blazerAssignments("f21", GarmentColor.NAVY, GarmentColor.LIGHT_BLUE, GarmentColor.LIGHT_GREY, GarmentColor.NAVY, GarmentColor.BLACK, tiePattern = GarmentPattern.STRIPED), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(22, blazerAssignments("f22", GarmentColor.DARK_GREY, GarmentColor.BLUE, GarmentColor.NAVY, GarmentColor.MAROON, GarmentColor.BLACK, shirtPattern = GarmentPattern.STRIPED), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(23, blazerAssignments("f23", GarmentColor.DARK_BROWN, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.DARK_GREEN, GarmentColor.DARK_BROWN, jacketPattern = GarmentPattern.CHECKED), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(24, blazerAssignments("f24", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.NAVY, GarmentColor.BLACK, shirtPattern = GarmentPattern.CHECKED), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(25, blazerAssignments("f25", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.BLUE, GarmentColor.BLACK, shirtPattern = GarmentPattern.STRIPED, tiePattern = GarmentPattern.STRIPED), formalW, ExpectedVerdict.CONDITIONAL)
        fixtures += Fixture(26, blazerAssignments("f26", GarmentColor.DARK_GREY, GarmentColor.LIGHT_BLUE, GarmentColor.NAVY, GarmentColor.MAROON, GarmentColor.BLACK, jacketPattern = GarmentPattern.CHECKED, shirtPattern = GarmentPattern.CHECKED, tiePattern = GarmentPattern.CHECKED), formalW, ExpectedVerdict.CONDITIONAL)
        fixtures += Fixture(27, blazerAssignments("f27", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.BEIGE, GarmentColor.MAROON, GarmentColor.DARK_BROWN, tiePattern = GarmentPattern.STRIPED), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(28, blazerAssignments("f28", GarmentColor.DARK_GREY, GarmentColor.PINK, GarmentColor.NAVY, GarmentColor.PURPLE, GarmentColor.BLACK), formalW, ExpectedVerdict.GOOD)
        fixtures += Fixture(29, blazerAssignments("f29", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, null, GarmentColor.BLACK), formalW, ExpectedVerdict.INVALID, expectedRuleId = "R02")
        fixtures += Fixture(30, blazerAssignments("f30", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.MAROON, GarmentColor.BLACK), formalW, ExpectedVerdict.INVALID, expectedRuleId = "R03", excludedIds = setOf("tie-f30"))

        // 31-40: Winter & locks
        val w10 = WeatherContext(10.0, 10.0, source = WeatherSource.MANUAL)
        val w9 = WeatherContext(9.0, 9.0, source = WeatherSource.MANUAL)
        val w5 = WeatherContext(5.0, 5.0, source = WeatherSource.MANUAL)
        val w3 = WeatherContext(3.0, 3.0, source = WeatherSource.MANUAL)
        val w26 = WeatherContext(26.0, 26.0, source = WeatherSource.MANUAL)
        val w12 = WeatherContext(12.0, 12.0, source = WeatherSource.MANUAL)
        val w7 = WeatherContext(7.0, 7.0, source = WeatherSource.MANUAL)

        fixtures += Fixture(31, blazerAssignments("f31", GarmentColor.NAVY, GarmentColor.LIGHT_BLUE, GarmentColor.LIGHT_GREY, GarmentColor.NAVY, GarmentColor.BLACK, extraLayer = OutfitSlotRole.SWEATER to g("sw31", GarmentCategory.SWEATER, GarmentColor.LIGHT_GREY)), formalW, ExpectedVerdict.GOOD, weather = w10)
        fixtures += Fixture(32, blazerAssignments("f32", GarmentColor.DARK_BROWN, GarmentColor.CREAM, GarmentColor.DARK_GREY, GarmentColor.MAROON, GarmentColor.DARK_BROWN, extraLayer = OutfitSlotRole.SWEATER to g("sw32", GarmentCategory.SWEATER, GarmentColor.CREAM)), formalW, ExpectedVerdict.GOOD, weather = w9)
        run {
            val (a, sets) = suitAssignments("f33", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.MAROON, GarmentColor.BLACK, extraLayer = OutfitSlotRole.OVERCOAT to g("oc33", GarmentCategory.OVERCOAT, GarmentColor.DARK_GREY))
            fixtures += Fixture(33, a, suitT, ExpectedVerdict.GOOD, sets = sets, weather = w5)
        }
        fixtures += Fixture(34, blazerAssignments("f34", GarmentColor.DARK_GREY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.NAVY, GarmentColor.DARK_BROWN, extraLayer = OutfitSlotRole.SWEATER to g("sw34", GarmentCategory.SWEATER, GarmentColor.NAVY)), formalW, ExpectedVerdict.GOOD, weather = w10)
        fixtures += Fixture(35, blazerAssignments("f35", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.BLUE, GarmentColor.BLACK), formalW, ExpectedVerdict.CONDITIONAL, weather = w3, exposure = ExposureLevel.PROLONGED_OUTDOORS)
        fixtures += Fixture(36, blazerAssignments("f36", GarmentColor.DARK_BROWN, GarmentColor.CREAM, GarmentColor.LIGHT_GREY, GarmentColor.DARK_GREEN, GarmentColor.DARK_BROWN, extraLayer = OutfitSlotRole.OVERCOAT to g("oc36", GarmentCategory.OVERCOAT, GarmentColor.DARK_BROWN, warmth = GarmentWarmth.HEAVY)), formalW, ExpectedVerdict.CONDITIONAL, weather = w26)
        fixtures += Fixture(37, blazerAssignments("f37", GarmentColor.NAVY, GarmentColor.LIGHT_BLUE, GarmentColor.LIGHT_GREY, GarmentColor.MAROON, GarmentColor.BLACK, extraLayer = OutfitSlotRole.SWEATER to g("sw37", GarmentCategory.SWEATER, GarmentColor.LIGHT_GREY)), noSweaterTemplate, ExpectedVerdict.INVALID, expectedRuleId = "R07")
        fixtures += Fixture(38, blazerAssignments("f38", GarmentColor.DARK_GREY, GarmentColor.WHITE, GarmentColor.NAVY, GarmentColor.NAVY, GarmentColor.BLACK, extraLayer = OutfitSlotRole.SWEATER to g("sw38", GarmentCategory.SWEATER, GarmentColor.CREAM)), formalW, ExpectedVerdict.GOOD, weather = w12)
        run {
            val (a, sets) = suitAssignments("f39", GarmentColor.DARK_GREY, GarmentColor.LIGHT_BLUE, GarmentColor.DARK_GREY, GarmentColor.NAVY, GarmentColor.BLACK, extraLayer = OutfitSlotRole.OVERCOAT to g("oc39", GarmentCategory.OVERCOAT, GarmentColor.BLACK))
            fixtures += Fixture(39, a, suitT, ExpectedVerdict.GOOD, sets = sets, weather = w7)
        }
        fixtures += Fixture(40, blazerAssignments("f40", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.LIGHT_GREY, GarmentColor.NAVY, GarmentColor.BLACK), formalW, ExpectedVerdict.INVALID, expectedRuleId = "R06", lockedIds = setOf("locked-pink-shirt"))

        // 41-50: Other occasions & validation
        fixtures += Fixture(41, blazerAssignments("f41", GarmentColor.NAVY, GarmentColor.WHITE, GarmentColor.BEIGE, null, GarmentColor.DARK_BROWN), bizCas, ExpectedVerdict.GOOD)
        fixtures += Fixture(
            42,
            mapOf(
                OutfitSlotRole.SHIRT to g("s42", GarmentCategory.SHIRT, GarmentColor.LIGHT_BLUE),
                OutfitSlotRole.TROUSERS to g("t42", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY),
                OutfitSlotRole.SHOES to g("sh42", GarmentCategory.SHOES, GarmentColor.BLACK)
            ),
            formalS,
            ExpectedVerdict.GOOD
        )
        fixtures += Fixture(43, blazerAssignments("f43", GarmentColor.DARK_GREY, GarmentColor.BLUE, GarmentColor.NAVY, null, GarmentColor.DARK_BROWN), bizCas, ExpectedVerdict.GOOD, styleProfile = StyleProfile.RELAXED)
        fixtures += Fixture(
            44,
            mapOf(
                OutfitSlotRole.SHIRT to g("s44", GarmentCategory.SHIRT, GarmentColor.WHITE),
                OutfitSlotRole.TROUSERS to g("t44", GarmentCategory.TROUSERS, GarmentColor.BEIGE),
                OutfitSlotRole.SHOES to g("sh44", GarmentCategory.SHOES, GarmentColor.DARK_BROWN)
            ),
            relaxedT,
            ExpectedVerdict.GOOD,
            styleProfile = StyleProfile.RELAXED
        )
        fixtures += Fixture(
            45,
            mapOf(
                OutfitSlotRole.TRADITIONAL_TOP to g("tt45", GarmentCategory.TRADITIONAL_WEAR, GarmentColor.CREAM),
                OutfitSlotRole.TRADITIONAL_JACKET to g("tj45", GarmentCategory.TRADITIONAL_WEAR, GarmentColor.NAVY),
                OutfitSlotRole.TRADITIONAL_BOTTOM to g("tb45", GarmentCategory.TROUSERS, GarmentColor.CREAM),
                OutfitSlotRole.SHOES to g("sh45", GarmentCategory.SHOES, GarmentColor.DARK_BROWN)
            ),
            trad,
            ExpectedVerdict.GOOD
        )
        fixtures += Fixture(
            46,
            mapOf(
                OutfitSlotRole.TRADITIONAL_TOP to g("tt46", GarmentCategory.TRADITIONAL_WEAR, GarmentColor.WHITE),
                OutfitSlotRole.TRADITIONAL_JACKET to g("tj46", GarmentCategory.TRADITIONAL_WEAR, GarmentColor.MAROON),
                OutfitSlotRole.TRADITIONAL_BOTTOM to g("tb46", GarmentCategory.TROUSERS, GarmentColor.CREAM),
                OutfitSlotRole.SHOES to g("sh46", GarmentCategory.SHOES, GarmentColor.DARK_BROWN)
            ),
            trad,
            ExpectedVerdict.GOOD
        )
        run {
            val set47 = GarmentSet(
                id = "set-47",
                label = "Black Bandhgala",
                type = SetType.TRADITIONAL_ENSEMBLE,
                standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
                members = listOf(
                    GarmentSetMember("set-47", "tt47", OutfitSlotRole.TRADITIONAL_TOP),
                    GarmentSetMember("set-47", "tb47", OutfitSlotRole.TRADITIONAL_BOTTOM)
                ),
                createdAtEpochMs = 0L,
                updatedAtEpochMs = 0L
            )
            fixtures += Fixture(
                47,
                mapOf(
                    OutfitSlotRole.TRADITIONAL_TOP to g("tt47", GarmentCategory.TRADITIONAL_WEAR, GarmentColor.BLACK, setId = "set-47"),
                    OutfitSlotRole.TRADITIONAL_BOTTOM to g("tb47", GarmentCategory.TROUSERS, GarmentColor.BLACK, setId = "set-47"),
                    OutfitSlotRole.SHOES to g("sh47", GarmentCategory.SHOES, GarmentColor.BLACK)
                ),
                trad,
                ExpectedVerdict.GOOD,
                sets = listOf(set47)
            )
        }
        // 48: Invalid R04 (traditional matching set required, unrelated trousers substituted)
        run {
            val set48 = GarmentSet(
                id = "set-48",
                label = "Traditional Set",
                type = SetType.TRADITIONAL_ENSEMBLE,
                standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
                members = listOf(
                    GarmentSetMember("set-48", "tt48", OutfitSlotRole.TRADITIONAL_TOP),
                    GarmentSetMember("set-48", "tb48-linked", OutfitSlotRole.TRADITIONAL_BOTTOM)
                ),
                createdAtEpochMs = 0L,
                updatedAtEpochMs = 0L
            )
            fixtures += Fixture(
                48,
                mapOf(
                    OutfitSlotRole.TRADITIONAL_TOP to g("tt48", GarmentCategory.TRADITIONAL_WEAR, GarmentColor.BLACK, setId = "set-48"),
                    OutfitSlotRole.TRADITIONAL_BOTTOM to g("tb48-unrelated", GarmentCategory.TROUSERS, GarmentColor.BLACK),
                    OutfitSlotRole.SHOES to g("sh48", GarmentCategory.SHOES, GarmentColor.BLACK)
                ),
                trad,
                ExpectedVerdict.INVALID,
                expectedRuleId = "R04",
                sets = listOf(set48)
            )
        }
        // 49: Invalid R02/R03 (prohibited casual jeans in business casual)
        fixtures += Fixture(
            49,
            mapOf(
                OutfitSlotRole.SHIRT to g("s49", GarmentCategory.SHIRT, GarmentColor.WHITE),
                OutfitSlotRole.TROUSERS to g("t49", GarmentCategory.CASUAL, GarmentColor.NAVY, subtype = "Jeans"),
                OutfitSlotRole.SHOES to g("sh49", GarmentCategory.SHOES, GarmentColor.DARK_BROWN)
            ),
            noJeansBizCas,
            ExpectedVerdict.INVALID,
            expectedRuleId = "R02"
        )
        // 50: Invalid R02 (casual sneakers forbidden by suit template)
        run {
            val set50 = suitSet("set-50", "j50", "t50")
            fixtures += Fixture(
                50,
                mapOf(
                    OutfitSlotRole.SUIT_JACKET to g("j50", GarmentCategory.SUIT, GarmentColor.NAVY, setId = "set-50"),
                    OutfitSlotRole.SUIT_TROUSERS to g("t50", GarmentCategory.TROUSERS, GarmentColor.NAVY, setId = "set-50"),
                    OutfitSlotRole.SHIRT to g("s50", GarmentCategory.SHIRT, GarmentColor.WHITE),
                    OutfitSlotRole.TIE to g("tie50", GarmentCategory.TIE, GarmentColor.NAVY),
                    OutfitSlotRole.SHOES to g("sh50", GarmentCategory.CASUAL, GarmentColor.WHITE, subtype = "Sneakers")
                ),
                suitT,
                ExpectedVerdict.INVALID,
                expectedRuleId = "R02",
                sets = listOf(set50)
            )
        }

        assertEquals(50, fixtures.size)

        val scoresById = HashMap<Int, Double>()
        for (fx in fixtures) {
            val context = OutfitContext(
                localDateIso = "2026-12-20",
                zoneId = "Asia/Kolkata",
                templateId = fx.template.id,
                styleProfile = fx.styleProfile,
                exposure = fx.exposure,
                weather = fx.weather,
                lockedGarmentIds = fx.lockedIds,
                excludedGarmentIds = fx.excludedIds
            )
            val setById = fx.sets.associateBy { it.id }
            val violations = HardConstraintEvaluator.validateAssignment(
                assignments = fx.assignments,
                template = fx.template,
                context = context,
                setById = setById,
                blockedPairs = emptySet()
            )

            when (fx.expected) {
                ExpectedVerdict.GOOD, ExpectedVerdict.CONDITIONAL -> {
                    assertTrue(
                        "Fixture ${fx.id} expected valid, got violations: $violations",
                        violations.isEmpty()
                    )
                    val eval = StyleAndWeatherEvaluator.evaluate(fx.assignments, context, ScoringWeights())
                    scoresById[fx.id] = eval.totalScore
                }
                ExpectedVerdict.INVALID -> {
                    assertTrue("Fixture ${fx.id} expected INVALID", violations.isNotEmpty())
                    fx.expectedRuleId?.let { ruleId ->
                        assertTrue(
                            "Fixture ${fx.id} expected $ruleId, got ${violations.map { it.ruleId }}",
                            violations.any { it.ruleId == ruleId }
                        )
                    }
                }
            }
        }

        // Verify relative preference ordering between Good and Conditional pairs
        assertTrue("Good suit 03 should outscore conditional 10", scoresById.getValue(3) > scoresById.getValue(10))
        assertTrue("Good separates 11 should outscore near-match 19", scoresById.getValue(11) > scoresById.getValue(19))
        assertTrue("Good pattern 21 should outscore double-stripe 25", scoresById.getValue(21) > scoresById.getValue(25))
        assertTrue("Good pattern 21 should outscore triple-check 26", scoresById.getValue(21) > scoresById.getValue(26))
        assertTrue("Warm coat 33 should outscore unlayered 35 at 3-5C", scoresById.getValue(33) > scoresById.getValue(35))
        assertTrue("Warmth-matched 32 should outscore heavy overcoat 36 at 26C", scoresById.getValue(32) > scoresById.getValue(36))
    }
}
