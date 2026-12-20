package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibilityMatricesAndRulesTest {

    private fun garment(
        id: String,
        cat: GarmentCategory,
        color: GarmentColor,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        warmth: GarmentWarmth = cat.defaultWarmth,
        fav: Boolean = false
    ) = Garment(
        id = id,
        category = cat,
        displayName = id,
        isFavourite = fav,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = pattern,
        warmth = warmth,
        createdAtEpochMs = 0L,
        updatedAtEpochMs = 0L
    )

    @Test
    fun `all three compatibility matrices match rulebook tables and handle unknown neutrally`() {
        // Jacket & Trousers
        assertEquals(MatrixRating.PREFERRED, CompatibilityMatrices.jacketAndTrousers(GarmentColor.NAVY, GarmentColor.LIGHT_GREY))
        assertEquals(MatrixRating.LESS_PREFERRED, CompatibilityMatrices.jacketAndTrousers(GarmentColor.NAVY, GarmentColor.NAVY))
        assertEquals(MatrixRating.LESS_PREFERRED, CompatibilityMatrices.jacketAndTrousers(GarmentColor.BLACK, GarmentColor.BLACK))
        assertEquals(MatrixRating.NEUTRAL, CompatibilityMatrices.jacketAndTrousers(GarmentColor.NAVY, GarmentColor.UNKNOWN))

        // Shirt & Tie
        assertEquals(MatrixRating.PREFERRED, CompatibilityMatrices.shirtAndTie(GarmentColor.WHITE, GarmentColor.MAROON))
        assertEquals(MatrixRating.PREFERRED, CompatibilityMatrices.shirtAndTie(GarmentColor.PINK, GarmentColor.PURPLE))
        assertEquals(MatrixRating.NEUTRAL, CompatibilityMatrices.shirtAndTie(GarmentColor.NAVY, GarmentColor.MAROON))
        assertEquals(MatrixRating.NEUTRAL, CompatibilityMatrices.shirtAndTie(GarmentColor.WHITE, GarmentColor.OTHER))

        // Trousers & Shoes
        assertEquals(MatrixRating.PREFERRED, CompatibilityMatrices.trousersAndShoes(GarmentColor.BLACK, GarmentColor.BLACK))
        assertEquals(MatrixRating.LESS_PREFERRED, CompatibilityMatrices.trousersAndShoes(GarmentColor.BLACK, GarmentColor.DARK_BROWN))
        assertEquals(MatrixMatricesExpected(), CompatibilityMatrices.trousersAndShoes(GarmentColor.BEIGE, GarmentColor.LIGHT_BROWN))
        assertEquals(MatrixRating.NEUTRAL, CompatibilityMatrices.trousersAndShoes(GarmentColor.UNKNOWN, GarmentColor.BLACK))
    }

    private fun MatrixMatricesExpected() = MatrixRating.PREFERRED

    @Test
    fun `missing weather omits weather component and renormalises weights`() {
        val assignments = mapOf(
            OutfitSlotRole.SHIRT to garment("s", GarmentCategory.SHIRT, GarmentColor.WHITE),
            OutfitSlotRole.TROUSERS to garment("t", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY),
            OutfitSlotRole.BLAZER to garment("b", GarmentCategory.BLAZER, GarmentColor.NAVY),
            OutfitSlotRole.TIE to garment("tie", GarmentCategory.TIE, GarmentColor.MAROON),
            OutfitSlotRole.SHOES to garment("sh", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val ctx = OutfitContext("2026-12-20", "Asia/Kolkata", templateId = "t")
        val eval = StyleAndWeatherEvaluator.evaluate(assignments, ctx, ScoringWeights())

        assertFalse(eval.weatherUsed)
        assertNull(eval.componentScores.weather)
        assertTrue(eval.warnings.any { it.contains("Weather has not been considered") })
        assertTrue("R33" in eval.triggeredRuleIds)
        assertEquals(50.0, eval.componentScores.rotation, 1e-6)
        assertEquals(50.0, eval.componentScores.novelty, 1e-6)
    }

    @Test
    fun `weather warmth scoring accounts for cold tolerance and exposure`() {
        val assignments = mapOf(
            OutfitSlotRole.SHIRT to garment("s", GarmentCategory.SHIRT, GarmentColor.WHITE, warmth = GarmentWarmth.NORMAL),
            OutfitSlotRole.BLAZER to garment("b", GarmentCategory.BLAZER, GarmentColor.NAVY, warmth = GarmentWarmth.WARM),
            OutfitSlotRole.TROUSERS to garment("t", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY),
            OutfitSlotRole.SHOES to garment("sh", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        // Upper-body warmth = 2 (shirt) + 3 (blazer) = 5
        // At 12C (8..16C base range 4..7): Normal/Mixed -> 100.0
        val normalCtx = OutfitContext(
            "2026-12-20",
            "Asia/Kolkata",
            templateId = "t",
            weather = WeatherContext(12.0, 12.0, source = WeatherSource.MANUAL)
        )
        val normalEval = StyleAndWeatherEvaluator.evaluate(assignments, normalCtx, ScoringWeights())
        assertEquals(100.0, normalEval.componentScores.weather!!, 1e-6)

        // At 6C (<8C base 6..10) + FEEL_COLD_EASILY (+1) + PROLONGED_OUTDOORS (+1) => target 8..12 => 5 is 3 below -> 100 - 45 = 55
        val coldCtx = normalCtx.copy(
            coldTolerance = ColdTolerance.FEEL_COLD_EASILY,
            exposure = ExposureLevel.PROLONGED_OUTDOORS,
            weather = WeatherContext(6.0, 6.0, source = WeatherSource.MANUAL)
        )
        val coldEval = StyleAndWeatherEvaluator.evaluate(assignments, coldCtx, ScoringWeights())
        assertEquals(55.0, coldEval.componentScores.weather!!, 1e-6)
    }

    @Test
    fun `conservative formal penalises competing accents more than relaxed profile`() {
        val assignments = mapOf(
            OutfitSlotRole.SHIRT to garment("s", GarmentCategory.SHIRT, GarmentColor.RED),
            OutfitSlotRole.BLAZER to garment("b", GarmentCategory.BLAZER, GarmentColor.PURPLE),
            OutfitSlotRole.TIE to garment("tie", GarmentCategory.TIE, GarmentColor.YELLOW),
            OutfitSlotRole.TROUSERS to garment("t", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            OutfitSlotRole.SHOES to garment("sh", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val conservative = StyleAndWeatherEvaluator.evaluate(
            assignments,
            OutfitContext("2026-12-20", "Asia/Kolkata", templateId = "t", styleProfile = StyleProfile.CONSERVATIVE_FORMAL),
            ScoringWeights()
        )
        val relaxed = StyleAndWeatherEvaluator.evaluate(
            assignments,
            OutfitContext("2026-12-20", "Asia/Kolkata", templateId = "t", styleProfile = StyleProfile.RELAXED),
            ScoringWeights()
        )
        assertTrue(relaxed.componentScores.colour > conservative.componentScores.colour)
    }
}
