package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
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
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RulebookCatalog
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase6ReleaseGateTest {

    private val engine = DeterministicRecommendationEngine()

    @Test
    fun rulebookCatalog_containsAll40UniqueRules_andWeightsSumTo100Percent() {
        assertTrue(RulebookCatalog.rules.size >= 40)
        assertEquals(RulebookCatalog.rules.size, RulebookCatalog.rules.map { it.id }.distinct().size)
        val w = ScoringWeights()
        val sum = w.colour + w.patternAndStyle + w.weather + w.rotation + w.preference + w.novelty
        assertEquals(1.0, sum, 0.0001)
    }

    @Test
    fun scenarioC_matchingSuitRejectsIncompleteSetWhenTrousersInLaundry() {
        val jacket = Garment("sj1", GarmentCategory.SUIT, displayName = "Charcoal Suit Jacket", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), setId = "suit-1", createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val trousers = Garment("st1", GarmentCategory.SUIT, displayName = "Charcoal Suit Trousers", availability = GarmentAvailability.LAUNDRY, primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), setId = "suit-1", createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val unrelatedTrouser = Garment("tr1", GarmentCategory.TROUSERS, displayName = "Navy Trousers", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shirt = Garment("sh1", GarmentCategory.SHIRT, displayName = "White Shirt", primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val tie = Garment("ti1", GarmentCategory.TIE, displayName = "Navy Tie", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shoes = Garment("so1", GarmentCategory.SHOES, displayName = "Black Oxford", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)

        val suitSet = GarmentSet(
            id = "suit-1",
            label = "Charcoal Lounge Suit",
            type = SetType.COORDINATED_SET,
            standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
            members = listOf(
                GarmentSetMember("suit-1", "sj1", OutfitSlotRole.SUIT_JACKET, true),
                GarmentSetMember("suit-1", "st1", OutfitSlotRole.SUIT_TROUSERS, true)
            ),
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )

        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(jacket, trousers, unrelatedTrouser, shirt, tie, shoes),
                garmentSets = listOf(suitSet),
                template = BuiltInTemplates.loungeSuit(),
                context = OutfitContext("2026-12-21", "UTC", templateId = BuiltInTemplates.loungeSuit().id)
            )
        )
        assertNull(res.primaryOutfit)
        assertTrue(res.diagnostics.isNotEmpty())
    }

    @Test
    fun performanceBenchmark_20_100_500_garments_dailyGeneration() {
        fun buildWardrobe(count: Int): List<Garment> {
            val list = mutableListOf(
                Garment("b1", GarmentCategory.BLAZER, displayName = "Navy Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), warmth = GarmentWarmth.WARM, createdAtEpochMs = 1L, updatedAtEpochMs = 1L),
                Garment("t1", GarmentCategory.TIE, displayName = "Maroon Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L),
                Garment("s1", GarmentCategory.SHOES, displayName = "Black Oxford", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
            )
            repeat(count) { i ->
                val cat = if (i % 2 == 0) GarmentCategory.SHIRT else GarmentCategory.TROUSERS
                val col = if (cat == GarmentCategory.SHIRT) GarmentColor.WHITE else GarmentColor.DARK_GREY
                list += Garment("g-$i", cat, displayName = "${cat.displayName} $i", primaryColor = ColorSpec(col, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, warmth = GarmentWarmth.NORMAL, createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
            }
            return list
        }

        val tpl = BuiltInTemplates.formalWinter()
        val ctx = OutfitContext(
            localDateIso = "2026-12-21",
            zoneId = "UTC",
            templateId = tpl.id,
            styleProfile = StyleProfile.CLASSIC_FORMAL,
            weather = WeatherContext(effectiveTempC = 11.0, source = WeatherSource.MANUAL)
        )

        listOf(20, 100, 500).forEach { size ->
            val w = buildWardrobe(size)
            val t0 = System.nanoTime()
            val res = engine.recommend(RecommendationRequest(wardrobe = w, garmentSets = emptyList(), template = tpl, context = ctx))
            val ms = (System.nanoTime() - t0) / 1_000_000L
            assertNotNull("Expected valid outfit for size=$size", res.primaryOutfit)
            println("PHASE6_DAILY_PERF: wardrobeSize=$size durationMs=$ms")
        }
    }
}
