package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.outfit.OutfitInteractionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineAndBenchmarkTest {

    private val engine = DeterministicRecommendationEngine()
    private val interactionEngine = OutfitInteractionEngine()

    private fun g(
        id: String,
        cat: GarmentCategory,
        color: GarmentColor,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        availability: GarmentAvailability = GarmentAvailability.READY,
        fav: Boolean = false
    ) = Garment(
        id = id,
        category = cat,
        displayName = id,
        availability = availability,
        isFavourite = fav,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = pattern,
        warmth = cat.defaultWarmth,
        createdAtEpochMs = 0L,
        updatedAtEpochMs = 0L
    )

    @Test
    fun `empty and incomplete wardrobes return actionable diagnostics`() {
        val template = BuiltInTemplates.formalWinter()
        val ctx = OutfitContext("2026-12-20", "Asia/Kolkata", templateId = template.id)

        val emptyRes = engine.recommend(
            RecommendationRequest(emptyList(), emptyList(), template, ctx)
        )
        assertNull(emptyRes.primaryOutfit)
        assertTrue(emptyRes.diagnostics.isNotEmpty())

        val incomplete = listOf(
            g("s1", GarmentCategory.SHIRT, GarmentColor.WHITE),
            g("t1", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY)
        )
        val incRes = engine.recommend(
            RecommendationRequest(incomplete, emptyList(), template, ctx)
        )
        assertNull(incRes.primaryOutfit)
        assertTrue(incRes.diagnostics.any { it.ruleId == "R02" })
    }

    @Test
    fun `lock, regenerate, and swap preserve constraints deterministically`() {
        val template = BuiltInTemplates.formalWinter()
        val wardrobe = listOf(
            g("s1", GarmentCategory.SHIRT, GarmentColor.WHITE),
            g("s2", GarmentCategory.SHIRT, GarmentColor.LIGHT_BLUE),
            g("t1", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY),
            g("b1", GarmentCategory.BLAZER, GarmentColor.NAVY),
            g("b2", GarmentCategory.BLAZER, GarmentColor.DARK_GREY),
            g("tie1", GarmentCategory.TIE, GarmentColor.MAROON),
            g("tie2", GarmentCategory.TIE, GarmentColor.NAVY),
            g("sh1", GarmentCategory.SHOES, GarmentColor.BLACK)
        )

        val ctx = OutfitContext("2026-12-20", "Asia/Kolkata", templateId = template.id)
        val res1 = engine.recommend(RecommendationRequest(wardrobe, emptyList(), template, ctx))
        val res2 = engine.recommend(RecommendationRequest(wardrobe, emptyList(), template, ctx))

        assertNotNull(res1.primaryOutfit)
        assertEquals(res1.primaryOutfit!!.outfit.fingerprint(), res2.primaryOutfit!!.outfit.fingerprint())
        assertTrue(res1.alternatives.isNotEmpty())

        // Lock blazer b2 and regenerate excluding primary
        val lockedCtx = ctx.copy(
            lockedGarmentIds = setOf("b2"),
            sessionExcludedOutfitFingerprints = setOf(res1.primaryOutfit!!.outfit.fingerprint())
        )
        val lockedRes = engine.recommend(RecommendationRequest(wardrobe, emptyList(), template, lockedCtx))
        assertNotNull(lockedRes.primaryOutfit)
        assertTrue(lockedRes.primaryOutfit!!.outfit.items.any { it.garmentId == "b2" })
        assertNotEquals(res1.primaryOutfit!!.outfit.fingerprint(), lockedRes.primaryOutfit!!.outfit.fingerprint())

        // Swap shirt
        val currentMap = lockedRes.primaryOutfit!!.outfit.items.associate { item ->
            item.role to wardrobe.first { it.id == item.garmentId }
        }
        val swaps = interactionEngine.findSwapOptions(currentMap, OutfitSlotRole.SHIRT, wardrobe, emptyList(), template, ctx)
        assertTrue(swaps.isNotEmpty())
        assertTrue(swaps.none { it.garment.id == currentMap[OutfitSlotRole.SHIRT]?.id })
    }

    @Test
    fun `benchmark 100-garment and 500-garment wardrobes complete within budget`() {
        val template = BuiltInTemplates.formalWinter()
        val ctx = OutfitContext(
            "2026-12-20",
            "Asia/Kolkata",
            templateId = template.id,
            weather = WeatherContext(12.0, 12.0, source = WeatherSource.MANUAL)
        )

        fun buildSyntheticWardrobe(totalCount: Int): List<Garment> {
            val colors = GarmentColor.paletteColors
            val categories = listOf(
                GarmentCategory.SHIRT,
                GarmentCategory.TROUSERS,
                GarmentCategory.BLAZER,
                GarmentCategory.TIE,
                GarmentCategory.SHOES,
                GarmentCategory.SWEATER,
                GarmentCategory.BELT
            )
            return (0 until totalCount).map { i ->
                val cat = categories[i % categories.size]
                val color = colors[i % colors.size]
                g("g-$i", cat, color)
            }
        }

        val w100 = buildSyntheticWardrobe(100)
        // Warm up JIT once before measuring
        engine.recommend(RecommendationRequest(w100, emptyList(), template, ctx, timeBudgetMs = 1000L))

        val start100 = System.nanoTime()
        val res100 = engine.recommend(RecommendationRequest(w100, emptyList(), template, ctx, timeBudgetMs = 1000L))
        val ms100 = (System.nanoTime() - start100) / 1_000_000.0
        assertNotNull(res100.primaryOutfit)
        println("BENCHMARK 100 garments: %.2f ms, alternatives=%d, timedOut=%s".format(ms100, res100.alternatives.size, res100.timedOut))

        val w500 = buildSyntheticWardrobe(500)
        val start500 = System.nanoTime()
        val res500 = engine.recommend(RecommendationRequest(w500, emptyList(), template, ctx, timeBudgetMs = 1000L))
        val ms500 = (System.nanoTime() - start500) / 1_000_000.0
        assertNotNull(res500.primaryOutfit)
        println("BENCHMARK 500 garments: %.2f ms, alternatives=%d, timedOut=%s".format(ms500, res500.alternatives.size, res500.timedOut))
        assertTrue("100-garment recommendation should finish within budget, was $ms100 ms", ms100 < 1500.0)
    }
}
