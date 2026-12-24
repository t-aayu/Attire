package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.CoverageStatus
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentSetMember
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SetType
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WearRecordSource
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.ReusabilityEvaluator
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.wardrobe.GarmentRoleResolver
import com.attire.wardrobe.domain.wardrobe.WardrobeCoverageEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuitCoverageAndFairnessTest {

    private val engine = DeterministicRecommendationEngine()

    private fun g(
        id: String,
        category: GarmentCategory,
        color: GarmentColor,
        subtype: String? = null,
        brand: String? = null,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        condition: GarmentCondition = GarmentCondition.READY,
        availability: GarmentAvailability = GarmentAvailability.READY,
        isFavourite: Boolean = false,
        setId: String? = null
    ): Garment = Garment(
        id = id,
        category = category,
        subtype = subtype,
        displayName = id,
        availability = availability,
        condition = condition,
        isFavourite = isFavourite,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = pattern,
        warmth = category.defaultWarmth,
        brand = brand,
        setId = setId,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L
    )

    private fun ctx(templateId: String, tempC: Double = 15.0) = OutfitContext(
        localDateIso = "2026-12-23",
        zoneId = "Asia/Kolkata",
        segment = TimeSegment.ACADEMIC,
        templateId = templateId,
        weather = WeatherContext(effectiveTempC = tempC, ambientTempC = tempC, source = WeatherSource.MANUAL)
    )

    @Test
    fun suitSemantics_completeSuit_linkedSuit_unrelated_andComponentSubtype() {
        val suit = g("suit-navy", GarmentCategory.SUIT, GarmentColor.NAVY)
        val shirt = g("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val greyTrousers = g("tr-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val tie = g("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON)
        val shoes = g("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)

        // 1 & 2: Complete suit without separate records & without adding unrelated grey trousers
        val res1 = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(suit, shirt, greyTrousers, tie, shoes),
                garmentSets = emptyList(),
                template = BuiltInTemplates.loungeSuit(),
                context = ctx(BuiltInTemplates.loungeSuit().id)
            )
        )
        val items1 = res1.primaryOutfit?.outfit?.items.orEmpty()
        assertEquals("suit-navy", items1.firstOrNull { it.role == OutfitSlotRole.COMPLETE_SUIT }?.garmentId)
        assertNull(items1.firstOrNull { it.role == OutfitSlotRole.TROUSERS })
        assertNull(items1.firstOrNull { it.role == OutfitSlotRole.SUIT_TROUSERS })

        // 3: Blazer without trousers cannot satisfy blazer-based outfit
        val blazer = g("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY)
        val resBlazerNoTrousers = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(blazer, shirt, tie, shoes),
                garmentSets = emptyList(),
                template = BuiltInTemplates.formalWinter(),
                context = ctx(BuiltInTemplates.formalWinter().id)
            )
        )
        assertNull(resBlazerNoTrousers.primaryOutfit)

        // 4: Linked suit jacket + trousers still works
        val setId = "linked-set"
        val linkedJ = g("j-charcoal", GarmentCategory.BLAZER, GarmentColor.DARK_GREY, setId = setId)
        val linkedT = g("t-charcoal", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY, setId = setId)
        val linkedSet = GarmentSet(
            id = setId,
            label = "Charcoal Suit",
            type = SetType.MATCHING_SUIT,
            standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
            members = listOf(
                GarmentSetMember(setId, linkedJ.id, OutfitSlotRole.SUIT_JACKET, true),
                GarmentSetMember(setId, linkedT.id, OutfitSlotRole.SUIT_TROUSERS, true)
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        val resLinked = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(linkedJ, linkedT, shirt, tie, shoes),
                garmentSets = listOf(linkedSet),
                template = BuiltInTemplates.loungeSuit(),
                context = ctx(BuiltInTemplates.loungeSuit().id)
            )
        )
        assertNotNull(resLinked.primaryOutfit)

        // 5 & 6: Suit trouser component under SUIT subtype cannot satisfy jacket/complete suit
        val suitTrouserComp = g("comp-tr", GarmentCategory.SUIT, GarmentColor.BLACK, subtype = "Suit trousers")
        assertEquals(GarmentRoleResolver.SuitComposition.SUIT_TROUSERS_COMPONENT, GarmentRoleResolver.suitComposition(suitTrouserComp))
        val resComp = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(suitTrouserComp, shirt, tie, shoes),
                garmentSets = emptyList(),
                template = BuiltInTemplates.loungeSuit(),
                context = ctx(BuiltInTemplates.loungeSuit().id)
            )
        )
        assertNull(resComp.primaryOutfit)
    }

    @Test
    fun wardrobeCoverage_deduplicatesGaps_distinguishesDirty_disabled_incompleteSet() {
        val shirt = g("s1", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val trousers = g("t1", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val blazer = g("b1", GarmentCategory.BLAZER, GarmentColor.NAVY)
        val suit = g("suit1", GarmentCategory.SUIT, GarmentColor.NAVY)
        val shoes = g("sh1", GarmentCategory.SHOES, GarmentColor.BLACK)

        // Missing tie across 5 templates -> 1 consolidated gap listing 5 affected templates
        val templates = listOf(
            BuiltInTemplates.formalWinter(),
            BuiltInTemplates.loungeSuit(),
            BuiltInTemplates.academyFormal(),
            BuiltInTemplates.startingPersonalTemplates()[1], // Shirt+Trousers+Blazer+Tie
            BuiltInTemplates.startingPersonalTemplates()[2]  // Suit+Tie
        )
        val report = WardrobeCoverageEngine.analyze(
            wardrobe = listOf(shirt, trousers, blazer, suit, shoes),
            garmentSets = emptyList(),
            templates = templates
        )
        val tieGaps = report.items.filter { it.category == GarmentCategory.TIE }
        assertEquals(1, tieGaps.size)
        assertEquals(5, tieGaps.first().affectedTemplateIds.size)
        assertFalse("Complete suit should prevent false missing-suit gap", report.items.any { it.category == GarmentCategory.SUIT })
        assertFalse("No misleading warm shirt/trouser gap", report.items.any { it.title.contains("cold-weather", ignoreCase = true) })

        // Dirty garment -> TEMPORARILY_UNAVAILABLE, not MISSING_FROM_WARDROBE
        val dirtyTie = g("tie-dirty", GarmentCategory.TIE, GarmentColor.MAROON, condition = GarmentCondition.DIRTY)
        val dirtyReport = WardrobeCoverageEngine.analyze(
            wardrobe = listOf(shirt, trousers, blazer, suit, shoes, dirtyTie),
            garmentSets = emptyList(),
            templates = listOf(BuiltInTemplates.formalWinter())
        )
        val dirtyTieGap = dirtyReport.items.first { it.category == GarmentCategory.TIE }
        assertEquals(CoverageStatus.TEMPORARILY_UNAVAILABLE, dirtyTieGap.status)

        // Disabled template -> no gap generated
        val disabledPt = BuiltInTemplates.physicalTraining().copy(isEnabled = false)
        val disabledReport = WardrobeCoverageEngine.analyze(
            wardrobe = listOf(shirt, trousers, blazer, suit, shoes),
            garmentSets = emptyList(),
            templates = listOf(disabledPt)
        )
        assertTrue(disabledReport.items.none { it.templateId == disabledPt.id })

        // Incomplete linked set -> INCOMPLETE_MATCHING_SET
        val incSet = GarmentSet(
            id = "inc-set",
            label = "Incomplete Suit",
            type = SetType.MATCHING_SUIT,
            standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
            members = listOf(GarmentSetMember("inc-set", blazer.id, OutfitSlotRole.SUIT_JACKET, true)),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        val incReport = WardrobeCoverageEngine.analyze(
            wardrobe = listOf(shirt, trousers, blazer, shoes),
            garmentSets = listOf(incSet),
            templates = listOf(BuiltInTemplates.loungeSuit())
        )
        assertTrue(incReport.items.any { it.status == CoverageStatus.INCOMPLETE_MATCHING_SET })
    }

    @Test
    fun fairnessAndExploration_25Shirts_identicalColors_automaticVsSpecific_andExhaustion() {
        // 25 shirts including identical white shirts by 3 brands; 20 favourites + 5 non-favourites
        val shirts = (1..25).map { idx ->
            val brand = when (idx % 3) {
                0 -> "Van Heusen"
                1 -> "Raymond"
                else -> "Louis Philippe"
            }
            g("shirt-$idx", GarmentCategory.SHIRT, GarmentColor.WHITE, brand = brand, isFavourite = idx <= 20)
        }
        val trousers = g("tr-1", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val blazer = g("bl-1", GarmentCategory.BLAZER, GarmentColor.NAVY)
        val nehru = g("nh-1", GarmentCategory.NEHRU_JACKET, GarmentColor.NAVY)
        val tie = g("tie-1", GarmentCategory.TIE, GarmentColor.MAROON)
        val shoes = g("sh-1", GarmentCategory.SHOES, GarmentColor.BLACK)

        // Mark shirts 1..24 as worn recently so shirt-25 (non-favourite beyond index 16) is least recently worn
        val wearRecords = (1..24).map { idx ->
            WearRecord(
                id = "wr-$idx",
                localDateIso = "2026-12-22",
                zoneId = "Asia/Kolkata",
                segment = TimeSegment.ACADEMIC,
                wornAtEpochMs = idx.toLong(),
                items = listOf(WearItemSnapshot("shirt-$idx", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "shirt-$idx", GarmentColor.WHITE)),
                source = WearRecordSource.CONFIRMED_RECOMMENDATION,
                createdAtEpochMs = idx.toLong(),
                updatedAtEpochMs = idx.toLong()
            )
        }

        val tplNehru = BuiltInTemplates.startingPersonalTemplates()[0]
        val tplBlazer = BuiltInTemplates.startingPersonalTemplates()[1]
        val resFair = engine.recommend(
            RecommendationRequest(
                wardrobe = shirts + listOf(trousers, blazer, nehru, tie, shoes),
                garmentSets = emptyList(),
                template = tplBlazer,
                context = ctx(tplBlazer.id),
                wearHistory = wearRecords,
                approvedTemplates = listOf(tplNehru, tplBlazer),
                automaticTemplateExploration = true
            )
        )
        val chosenShirt = resFair.primaryOutfit?.outfit?.items?.firstOrNull { it.role == OutfitSlotRole.SHIRT }?.garmentId
        assertEquals("Non-favourite unworn shirt-25 beyond first-16 should be chosen", "shirt-25", chosenShirt)

        // Specific mode must NOT silently switch away from tplNehru
        val resSpecific = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(shirts.first(), trousers, blazer, nehru, tie, shoes),
                garmentSets = emptyList(),
                template = tplNehru,
                context = ctx(tplNehru.id),
                approvedTemplates = listOf(tplNehru, tplBlazer),
                automaticTemplateExploration = false
            )
        )
        assertEquals(tplNehru.id, resSpecific.selectedTemplateId)

        // Only 1 valid outfit -> regenerating marks exhaustedAllAlternatives = true
        val onlyOneReq = RecommendationRequest(
            wardrobe = listOf(shirts.first(), trousers, nehru, shoes),
            garmentSets = emptyList(),
            template = tplNehru,
            context = ctx(tplNehru.id)
        )
        val firstOnly = engine.recommend(onlyOneReq).primaryOutfit!!.outfit
        val secondOnly = engine.recommend(
            onlyOneReq.copy(context = onlyOneReq.context.copy(sessionExcludedOutfitFingerprints = setOf(firstOnly.fingerprint())))
        )
        assertTrue(secondOnly.exhaustedAllAlternatives)
    }

    @Test
    fun completeSuitWearCountIsNotDuplicated() {
        val suit = g("suit-1", GarmentCategory.SUIT, GarmentColor.NAVY)
        val record = WearRecord(
            id = "wr-suit",
            localDateIso = "2026-12-22",
            zoneId = "UTC",
            segment = TimeSegment.ACADEMIC,
            wornAtEpochMs = 100L,
            items = listOf(WearItemSnapshot(suit.id, OutfitSlotRole.COMPLETE_SUIT, GarmentCategory.SUIT, suit.displayName, GarmentColor.NAVY)),
            source = WearRecordSource.CONFIRMED_RECOMMENDATION,
            createdAtEpochMs = 100L,
            updatedAtEpochMs = 100L
        )
        val counters = ReusabilityEvaluator.computeAllCounters(listOf(suit.id), listOf(record), emptyList())
        assertEquals(1, counters[suit.id]?.lifetimeWears)
    }

    @Test
    fun performanceBenchmark_50_100_250_500_garments() {
        val sizes = listOf(50, 100, 250, 500)
        val templates = BuiltInTemplates.all().filter { it.isEnabled }
        val tpl = BuiltInTemplates.formalWinter()

        for (size in sizes) {
            val wardrobe = (1..size).map { i ->
                val cat = when (i % 6) {
                    0 -> GarmentCategory.SHIRT
                    1 -> GarmentCategory.TROUSERS
                    2 -> GarmentCategory.BLAZER
                    3 -> GarmentCategory.TIE
                    4 -> GarmentCategory.SHOES
                    else -> GarmentCategory.SUIT
                }
                val color = GarmentColor.entries[i % 10]
                g("g-$size-$i", cat, color)
            }
            val t0 = System.nanoTime()
            val rec = engine.recommend(
                RecommendationRequest(
                    wardrobe = wardrobe,
                    garmentSets = emptyList(),
                    template = tpl,
                    context = ctx(tpl.id),
                    approvedTemplates = templates,
                    automaticTemplateExploration = true
                )
            )
            val recMs = (System.nanoTime() - t0) / 1_000_000.0

            val t1 = System.nanoTime()
            val cov = WardrobeCoverageEngine.analyze(wardrobe, emptyList(), templates)
            val covMs = (System.nanoTime() - t1) / 1_000_000.0

            println("BENCHMARK size=$size recommendMs=$recMs coverageMs=$covMs hasOutfit=${rec.primaryOutfit != null} gaps=${cov.items.size}")
            assertTrue("Recommendation at $size garments should complete within 2000ms", recMs < 2000.0)
            assertTrue("Coverage at $size garments should complete within 1000ms", covMs < 1000.0)
        }
    }
}
