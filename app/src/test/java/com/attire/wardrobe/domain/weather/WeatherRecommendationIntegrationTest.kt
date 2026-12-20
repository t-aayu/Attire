package com.attire.wardrobe.domain.weather

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.StyleAndWeatherEvaluator
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherRecommendationIntegrationTest {

    private fun g(
        id: String,
        cat: GarmentCategory,
        color: GarmentColor,
        warmth: GarmentWarmth = cat.defaultWarmth
    ) = Garment(
        id = id,
        category = cat,
        displayName = id,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = GarmentPattern.SOLID,
        warmth = warmth,
        createdAtEpochMs = 0L,
        updatedAtEpochMs = 0L
    )

    @Test
    fun `cold morning and warmer afternoon prefers removable sweater and explains adaptability`() {
        val baseOutfit = mapOf(
            OutfitSlotRole.SHIRT to g("s", GarmentCategory.SHIRT, GarmentColor.WHITE),
            OutfitSlotRole.BLAZER to g("b", GarmentCategory.BLAZER, GarmentColor.NAVY),
            OutfitSlotRole.TROUSERS to g("t", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY),
            OutfitSlotRole.TIE to g("tie", GarmentCategory.TIE, GarmentColor.MAROON),
            OutfitSlotRole.SHOES to g("sh", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val withSweater = baseOutfit + (OutfitSlotRole.SWEATER to g("sw", GarmentCategory.SWEATER, GarmentColor.LIGHT_GREY))

        val variableWeather = WeatherContext(
            effectiveTempC = 7.0,
            ambientTempC = 8.0,
            minTempC = 4.0,
            maxTempC = 14.0,
            rainChancePct = 50,
            isRainy = true,
            source = WeatherSource.WEATHER_API,
            placeName = "Mussoorie"
        )
        val ctx = OutfitContext(
            localDateIso = "2026-12-20",
            zoneId = "Asia/Kolkata",
            templateId = "builtin-formal-winter",
            weather = variableWeather
        )

        val evalSweater = StyleAndWeatherEvaluator.evaluate(withSweater, ctx, ScoringWeights())
        val evalNoSweater = StyleAndWeatherEvaluator.evaluate(baseOutfit, ctx, ScoringWeights())

        assertTrue(evalSweater.totalScore >= evalNoSweater.totalScore)
        assertTrue(evalSweater.explanations.any { it.contains("Removable layer") })
        assertTrue(evalSweater.warnings.any { it.contains("Rain is forecast") })
    }

    @Test
    fun `mandatory dress code overrides weather comfort preference`() {
        val summerTemplate = BuiltInTemplates.formalSummer()
        val wardrobe = listOf(
            g("s", GarmentCategory.SHIRT, GarmentColor.WHITE, GarmentWarmth.LIGHT),
            g("t", GarmentCategory.TROUSERS, GarmentColor.LIGHT_GREY, GarmentWarmth.NORMAL),
            g("sh", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val coldWeather = WeatherContext(
            effectiveTempC = 4.0,
            ambientTempC = 5.0,
            source = WeatherSource.WEATHER_API
        )
        val ctx = OutfitContext(
            localDateIso = "2026-12-20",
            zoneId = "Asia/Kolkata",
            templateId = summerTemplate.id,
            weather = coldWeather
        )
        val res = DeterministicRecommendationEngine().recommend(
            RecommendationRequest(wardrobe, emptyList(), summerTemplate, ctx)
        )
        assertNotNull(res.primaryOutfit)
        assertTrue(res.primaryOutfit!!.warnings.any { it.contains("may feel cool") })
    }
}
