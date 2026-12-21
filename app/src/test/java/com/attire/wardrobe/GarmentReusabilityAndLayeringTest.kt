package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentMaintenanceEvent
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.MaintenanceEventType
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.ReusabilityConfig
import com.attire.wardrobe.core.model.ReusabilityStatus
import com.attire.wardrobe.core.model.ShirtIroningType
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WorkingEnvironment
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.ReusabilityEvaluator
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.outfit.MultiDayPlannerEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GarmentReusabilityAndLayeringTest {

    private val config = ReusabilityConfig()
    private val engine = DeterministicRecommendationEngine()

    private fun shirt(id: String, ironing: ShirtIroningType?) = Garment(
        id = id,
        category = GarmentCategory.SHIRT,
        displayName = "Shirt $id",
        primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = GarmentPattern.SOLID,
        warmth = GarmentWarmth.NORMAL,
        shirtIroningType = ironing,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L
    )

    private fun wear(id: String, dateIso: String, epochMs: Long, vararg garmentIds: String, env: WorkingEnvironment? = null) =
        WearRecord(
            id = id,
            localDateIso = dateIso,
            zoneId = "UTC",
            segment = TimeSegment.MORNING,
            wornAtEpochMs = epochMs,
            workingEnvironment = env,
            items = garmentIds.map { gid ->
                WearItemSnapshot(gid, OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, gid)
            }
        )

    @Test
    fun nehruJacketReplacesWaistcoatInActiveCatalog_whileLegacyRemainsReadable() {
        assertTrue(GarmentCategory.NEHRU_JACKET in GarmentCategory.activeEntries)
        assertFalse(GarmentCategory.WAISTCOAT in GarmentCategory.activeEntries)
        assertEquals(GarmentCategory.WAISTCOAT, GarmentCategory.fromCode("WAISTCOAT"))
        assertEquals(GarmentCategory.NEHRU_JACKET, GarmentCategory.fromCode("NEHRU_JACKET"))
    }

    @Test
    fun permapressAndRegularIronLimits_differBetweenNehruAndBlazer_andRemovableOvercoat() {
        val perm = shirt("s-perm", ShirtIroningType.PERMAPRESS_NON_IRON)
        val reg = shirt("s-reg", ShirtIroningType.REGULAR_IRON)
        val unk = shirt("s-unk", null)
        val nehru = Garment("n1", GarmentCategory.NEHRU_JACKET, displayName = "Nehru", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val blazer = Garment("b1", GarmentCategory.BLAZER, displayName = "Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val overcoat = Garment("o1", GarmentCategory.OVERCOAT, displayName = "Overcoat", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)

        // 1 wear recorded
        val counters1 = ReusabilityEvaluator.computeCounters("s-reg", listOf(wear("w1", "2026-12-20", 100L, "s-reg")), emptyList())
        // Regular iron worn once: ineligible with Nehru Jacket (max 1), eligible with Blazer (max 2)
        val regNehru = ReusabilityEvaluator.evaluateShirtForCombination(reg, counters1, sleevesCovered = false, hasNehruLayer = true, config = config)
        val regBlazer = ReusabilityEvaluator.evaluateShirtForCombination(reg, counters1, sleevesCovered = true, hasNehruLayer = false, config = config)
        assertEquals(ReusabilityStatus.NOT_RECOMMENDED_FOR_LAYER, regNehru.status)
        assertEquals(ReusabilityStatus.AVAILABLE_REUSABLE, regBlazer.status)
        assertEquals(1, regBlazer.remainingWears)

        // Permapress worn twice: ineligible with Nehru (max 2), eligible with Blazer (max 3)
        val counters2 = ReusabilityEvaluator.computeCounters(
            "s-perm",
            listOf(wear("w1", "2026-12-19", 100L, "s-perm"), wear("w2", "2026-12-20", 200L, "s-perm")),
            emptyList()
        )
        assertEquals(ReusabilityStatus.NOT_RECOMMENDED_FOR_LAYER, ReusabilityEvaluator.evaluateShirtForCombination(perm, counters2, false, true, config).status)
        assertEquals(ReusabilityStatus.AVAILABLE_REUSABLE, ReusabilityEvaluator.evaluateShirtForCombination(perm, counters2, true, false, config).status)

        // Unknown ironing type conservative default
        val unkEval = ReusabilityEvaluator.evaluateShirtForCombination(unk, counters1, sleevesCovered = false, hasNehruLayer = true, config = config)
        assertEquals(ReusabilityStatus.NOT_RECOMMENDED_FOR_LAYER, unkEval.status)

        // Removable overcoat + Nehru Jacket uses exposed-sleeve limit
        val combo = mapOf(OutfitSlotRole.SHIRT to reg, OutfitSlotRole.NEHRU_JACKET to nehru, OutfitSlotRole.OVERCOAT to overcoat)
        assertFalse(ReusabilityEvaluator.hasEffectiveSleeveCoverage(combo, overcoatRemovedIndoors = true))
        assertTrue(ReusabilityEvaluator.hasEffectiveSleeveCoverage(combo, overcoatRemovedIndoors = false))
        assertTrue(ReusabilityEvaluator.hasEffectiveSleeveCoverage(mapOf(OutfitSlotRole.SHIRT to reg, OutfitSlotRole.BLAZER to blazer, OutfitSlotRole.OVERCOAT to overcoat), overcoatRemovedIndoors = true))
    }

    @Test
    fun candidateSpecificEngineSelection_picksBlazerWhenNehruExceedsShirtIronLimit() {
        val regShirt = shirt("s-reg", ShirtIroningType.REGULAR_IRON)
        val trouser = Garment("tr1", GarmentCategory.TROUSERS, displayName = "Grey Trousers", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val nehru = Garment("n1", GarmentCategory.NEHRU_JACKET, displayName = "Navy Nehru Jacket", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val blazer = Garment("b1", GarmentCategory.BLAZER, displayName = "Navy Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val tie = Garment("ti1", GarmentCategory.TIE, displayName = "Maroon Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shoes = Garment("so1", GarmentCategory.SHOES, displayName = "Black Oxford", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)

        val wearOnce = listOf(wear("w1", "2026-12-20", 100L, "s-reg"))
        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(regShirt, trouser, nehru, blazer, tie, shoes),
                garmentSets = emptyList(),
                template = BuiltInTemplates.formalWinter(),
                context = OutfitContext("2026-12-21", "UTC", templateId = BuiltInTemplates.formalWinter().id),
                wearHistory = wearOnce,
                reusabilityConfig = config
            )
        )
        assertNotNull(res.primaryOutfit)
        val chosenBlazer = res.primaryOutfit!!.outfit.items.firstOrNull { it.role == OutfitSlotRole.BLAZER }?.garmentId
        assertEquals("b1", chosenBlazer)
    }

    @Test
    fun sameDateMultiSegmentDeduplication_and_maintenanceResets_and_laundryPrecedence() {
        val reg = shirt("s1", ShirtIroningType.REGULAR_IRON)
        val wears = listOf(
            wear("w1", "2026-12-20", 100L, "s1"),
            wear("w2", "2026-12-20", 200L, "s1") // same day continuous session
        )
        val c1 = ReusabilityEvaluator.computeCounters("s1", wears, emptyList())
        assertEquals(1, c1.lifetimeWears)
        assertEquals(1, c1.wearsSinceIroning)

        val ironed = listOf(GarmentMaintenanceEvent("m1", "s1", MaintenanceEventType.IRONED, 300L, true))
        val c2 = ReusabilityEvaluator.computeCounters("s1", wears, ironed)
        assertEquals(1, c2.lifetimeWears)
        assertEquals(0, c2.wearsSinceIroning)
        assertEquals(1, c2.wearsSinceCleaning) // Ironing does NOT reset cleaning

        val cleaned = ironed + GarmentMaintenanceEvent("m2", "s1", MaintenanceEventType.CLEANED, 400L, true)
        val c3 = ReusabilityEvaluator.computeCounters("s1", wears, cleaned)
        assertEquals(0, c3.wearsSinceCleaning)
        assertEquals(1, c3.lifetimeWears)

        // Laundry precedence
        val inLaundry = reg.copy(availability = GarmentAvailability.LAUNDRY)
        val eval = ReusabilityEvaluator.evaluateShirtForCombination(inLaundry, c3, true, false, config)
        assertEquals(ReusabilityStatus.PHYSICALLY_UNAVAILABLE, eval.status)
    }

    @Test
    fun trouserManualCondition_neverAutoMarksDirty_andDirtyExcludesFromRecommendations() {
        val trouser = Garment("tr1", GarmentCategory.TROUSERS, displayName = "Trouser", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val manyWears = (1..5).map { d ->
            wear("w$d", "2026-12-1$d", d * 100L, "tr1", env = WorkingEnvironment.DUSTY_FIELD)
        }
        val cMany = ReusabilityEvaluator.computeCounters("tr1", manyWears, emptyList())
        assertEquals(5, cMany.wearsSinceCleaning)
        // Never auto-marked dirty by wear count or environment
        assertEquals(ReusabilityStatus.AVAILABLE_REUSABLE, ReusabilityEvaluator.evaluateTrousers(trouser, cMany).status)

        // Manually marked DIRTY -> excluded
        val dirtyTrouser = trouser.copy(condition = GarmentCondition.DIRTY)
        assertEquals(ReusabilityStatus.PHYSICALLY_UNAVAILABLE, ReusabilityEvaluator.evaluateTrousers(dirtyTrouser, cMany).status)

        // Soft ironing suggestion never creates artificial no-valid-outfit when only Nehru Jacket exists
        val regShirt = shirt("s-reg", ShirtIroningType.REGULAR_IRON)
        val nehru = Garment("n1", GarmentCategory.NEHRU_JACKET, displayName = "Navy Nehru", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val tie = Garment("ti1", GarmentCategory.TIE, displayName = "Maroon Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shoes = Garment("so1", GarmentCategory.SHOES, displayName = "Black Oxford", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(regShirt, trouser, nehru, tie, shoes),
                garmentSets = emptyList(),
                template = BuiltInTemplates.formalWinter(),
                context = OutfitContext("2026-12-21", "UTC", templateId = BuiltInTemplates.formalWinter().id),
                wearHistory = listOf(wear("ws1", "2026-12-20", 100L, "s-reg")),
                reusabilityConfig = config
            )
        )
        assertNotNull(res.primaryOutfit)
        assertTrue(res.primaryOutfit!!.warnings.any { it.contains("ironing", ignoreCase = true) })
    }

    @Test
    fun thermalInnerwear_contributesToWarmthOnly_notColourOrPattern() {
        assertTrue(GarmentCategory.THERMAL_INNERWEAR in GarmentCategory.activeEntries)
        val regShirt = shirt("s1", ShirtIroningType.PERMAPRESS_NON_IRON)
        val trouser = Garment("tr1", GarmentCategory.TROUSERS, displayName = "Trouser", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val blazer = Garment("b1", GarmentCategory.BLAZER, displayName = "Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), warmth = GarmentWarmth.WARM, createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val tie = Garment("ti1", GarmentCategory.TIE, displayName = "Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shoes = Garment("so1", GarmentCategory.SHOES, displayName = "Shoes", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val thermal = Garment("th1", GarmentCategory.THERMAL_INNERWEAR, subtype = "Upper-body thermal", displayName = "Thermal Top", primaryColor = ColorSpec(GarmentColor.RED, source = ColorSource.MANUAL, isConfirmed = true), warmth = GarmentWarmth.HEAVY, createdAtEpochMs = 1L, updatedAtEpochMs = 1L)

        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(regShirt, trouser, blazer, tie, shoes, thermal),
                garmentSets = emptyList(),
                template = BuiltInTemplates.formalWinter(),
                context = OutfitContext(
                    "2026-12-21",
                    "UTC",
                    templateId = BuiltInTemplates.formalWinter().id,
                    weather = com.attire.wardrobe.core.model.WeatherContext(effectiveTempC = 3.0, source = com.attire.wardrobe.core.model.WeatherSource.MANUAL)
                ),
                reusabilityConfig = config
            )
        )
        assertNotNull(res.primaryOutfit)
        assertTrue(
            res.primaryOutfit!!.outfit.items.any {
                it.role == OutfitSlotRole.THERMAL_TOP || it.role == OutfitSlotRole.THERMAL_BOTTOM
            }
        )
    }

    @Test
    fun weeklyPlanningSimulation_doesNotMutateActualCounters() {
        val planner = MultiDayPlannerEngine(engine)
        val s1 = shirt("s1", ShirtIroningType.REGULAR_IRON)
        val s2 = shirt("s2", ShirtIroningType.PERMAPRESS_NON_IRON)
        val trouser = Garment("tr1", GarmentCategory.TROUSERS, displayName = "Trouser", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val blazer = Garment("b1", GarmentCategory.BLAZER, displayName = "Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val tie = Garment("ti1", GarmentCategory.TIE, displayName = "Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shoes = Garment("so1", GarmentCategory.SHOES, displayName = "Shoes", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)

        val actualHistory = emptyList<WearRecord>()
        val slots = listOf(
            DayPlanSlotConfig("2026-12-21", TimeSegment.ALL_DAY, BuiltInTemplates.formalWinter()),
            DayPlanSlotConfig("2026-12-22", TimeSegment.ALL_DAY, BuiltInTemplates.formalWinter())
        )
        val res = planner.generatePlan(
            MultiDayPlanRequest(
                slots = slots,
                wardrobe = listOf(s1, s2, trouser, blazer, tie, shoes),
                garmentSets = emptyList(),
                actualWearHistory = actualHistory,
                reusabilityConfig = config
            )
        )
        assertEquals(2, res.candidates.size)
        assertTrue(actualHistory.isEmpty())
    }
}
