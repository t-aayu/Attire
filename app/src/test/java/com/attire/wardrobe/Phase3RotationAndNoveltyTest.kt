package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.RotationPreferenceMode
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.HistoryAndPreferenceEvaluator
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import kotlin.system.measureTimeMillis

class Phase3RotationAndNoveltyTest {

    private val engine = DeterministicRecommendationEngine()
    private val template = BuiltInTemplates.formalSummer()

    private fun garment(
        id: String,
        category: GarmentCategory,
        color: GarmentColor,
        name: String = id
    ) = Garment(
        id = id,
        category = category,
        displayName = name,
        availability = GarmentAvailability.READY,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = GarmentPattern.SOLID,
        warmth = category.defaultWarmth,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L
    )

    private fun wearRecord(
        dateIso: String,
        segment: TimeSegment = TimeSegment.ALL_DAY,
        items: List<Pair<OutfitSlotRole, Garment>>
    ) = WearRecord(
        localDateIso = dateIso,
        zoneId = "Asia/Kolkata",
        segment = segment,
        wornAtEpochMs = 1000L,
        items = items.map { (role, g) ->
            WearItemSnapshot(g.id, role, g.category, g.displayName, g.primaryColor.color)
        }
    )

    @Test
    fun rotationPrefersUnwornShirtAndExcludesShoesFromDivisionByZero() {
        val shirtA = garment("shirt-a", GarmentCategory.SHIRT, GarmentColor.WHITE, "White Shirt A")
        val shirtB = garment("shirt-b", GarmentCategory.SHIRT, GarmentColor.WHITE, "White Shirt B")
        val trousers = garment("tr-1", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY, "Grey Trousers")
        val shoes = garment("shoes-1", GarmentCategory.SHOES, GarmentColor.BLACK, "Black Oxford")

        val today = LocalDate.of(2026, 12, 20)
        val yesterday = today.minusDays(1).toString()

        // Shirt A was worn yesterday (two sessions same day should not crash or break)
        val history = listOf(
            wearRecord(yesterday, TimeSegment.MORNING, listOf(OutfitSlotRole.SHIRT to shirtA, OutfitSlotRole.SHOES to shoes)),
            wearRecord(yesterday, TimeSegment.EVENING, listOf(OutfitSlotRole.SHIRT to shirtA, OutfitSlotRole.TROUSERS to trousers))
        )

        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(shirtA, shirtB, trousers, shoes),
                garmentSets = emptyList(),
                template = template,
                context = OutfitContext(today.toString(), "Asia/Kolkata", templateId = template.id),
                wearHistory = history
            )
        )

        val chosenShirt = result.primaryOutfit?.outfit?.items?.firstOrNull { it.role == OutfitSlotRole.SHIRT }
        assertNotNull(chosenShirt)
        assertEquals("shirt-b", chosenShirt?.garmentId)
    }

    @Test
    fun disabledRotationReturnsNeutralScoreAndSmallWardrobeRemainsValid() {
        val shirt = garment("shirt-only", GarmentCategory.SHIRT, GarmentColor.WHITE, "Only Shirt")
        val trousers = garment("tr-only", GarmentCategory.TROUSERS, GarmentColor.NAVY, "Only Trousers")
        val shoes = garment("shoes-only", GarmentCategory.SHOES, GarmentColor.BLACK, "Only Shoes")
        val today = LocalDate.of(2026, 12, 20)

        val history = listOf(
            wearRecord(
                today.minusDays(1).toString(),
                items = listOf(OutfitSlotRole.SHIRT to shirt, OutfitSlotRole.TROUSERS to trousers)
            )
        )

        val ignoredResult = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(shirt, trousers, shoes),
                garmentSets = emptyList(),
                template = template,
                context = OutfitContext(today.toString(), "Asia/Kolkata", templateId = template.id),
                wearHistory = history,
                rotationConfig = RotationConfig(mode = RotationPreferenceMode.IGNORE)
            )
        )

        assertNotNull(ignoredResult.primaryOutfit)
        assertEquals(50.0, ignoredResult.primaryOutfit!!.componentScores.rotation, 0.01)
    }

    @Test
    fun noveltyScoresReflectDaysSinceExactCoreCombination() {
        val shirt = garment("s1", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val trousers = garment("t1", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val shoes = garment("sh1", GarmentCategory.SHOES, GarmentColor.BLACK)
        val today = LocalDate.of(2026, 12, 20)
        val ctx = OutfitContext(today.toString(), "Asia/Kolkata", templateId = template.id)
        val assignments = mapOf(
            OutfitSlotRole.SHIRT to shirt,
            OutfitSlotRole.TROUSERS to trousers,
            OutfitSlotRole.SHOES to shoes
        )

        // Worn 1 day ago -> 25.0 novelty
        val recentSnap = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = listOf(shirt, trousers, shoes),
            wearHistory = listOf(wearRecord(today.minusDays(1).toString(), items = listOf(OutfitSlotRole.SHIRT to shirt, OutfitSlotRole.TROUSERS to trousers))),
            feedback = emptyList(),
            favouriteOutfits = emptyList(),
            context = ctx,
            rotationConfig = RotationConfig(),
            preferenceLearningEnabled = true
        )
        assertEquals(25.0, HistoryAndPreferenceEvaluator.evaluate(assignments, recentSnap).noveltyScore, 0.01)

        // Worn 4 days ago -> 65.0 novelty
        val midSnap = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = listOf(shirt, trousers, shoes),
            wearHistory = listOf(wearRecord(today.minusDays(4).toString(), items = listOf(OutfitSlotRole.SHIRT to shirt, OutfitSlotRole.TROUSERS to trousers))),
            feedback = emptyList(),
            favouriteOutfits = emptyList(),
            context = ctx,
            rotationConfig = RotationConfig(),
            preferenceLearningEnabled = true
        )
        assertEquals(65.0, HistoryAndPreferenceEvaluator.evaluate(assignments, midSnap).noveltyScore, 0.01)

        // Worn 10 days ago -> 100.0 novelty
        val oldSnap = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = listOf(shirt, trousers, shoes),
            wearHistory = listOf(wearRecord(today.minusDays(10).toString(), items = listOf(OutfitSlotRole.SHIRT to shirt, OutfitSlotRole.TROUSERS to trousers))),
            feedback = emptyList(),
            favouriteOutfits = emptyList(),
            context = ctx,
            rotationConfig = RotationConfig(),
            preferenceLearningEnabled = true
        )
        assertEquals(100.0, HistoryAndPreferenceEvaluator.evaluate(assignments, oldSnap).noveltyScore, 0.01)
    }

    @Test
    fun benchmark500GarmentsWith1000WearRecordsCompletesWithinBudget() {
        val wardrobe = buildList {
            repeat(150) { i -> add(garment("sh-$i", GarmentCategory.SHIRT, GarmentColor.WHITE)) }
            repeat(150) { i -> add(garment("tr-$i", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)) }
            repeat(100) { i -> add(garment("bl-$i", GarmentCategory.BLAZER, GarmentColor.NAVY)) }
            repeat(50) { i -> add(garment("tie-$i", GarmentCategory.TIE, GarmentColor.MAROON)) }
            repeat(50) { i -> add(garment("shoe-$i", GarmentCategory.SHOES, GarmentColor.BLACK)) }
        }
        val today = LocalDate.of(2026, 12, 20)
        val wearHistory = (0 until 1000).map { i ->
            val d = today.minusDays((i % 90).toLong()).toString()
            wearRecord(
                dateIso = d,
                items = listOf(
                    OutfitSlotRole.SHIRT to wardrobe[i % 150],
                    OutfitSlotRole.TROUSERS to wardrobe[150 + (i % 150)]
                )
            )
        }

        lateinit var result: com.attire.wardrobe.domain.compatibility.RecommendationResult
        val elapsedMs = measureTimeMillis {
            result = engine.recommend(
                RecommendationRequest(
                    wardrobe = wardrobe,
                    garmentSets = emptyList(),
                    template = template,
                    context = OutfitContext(today.toString(), "Asia/Kolkata", templateId = template.id),
                    wearHistory = wearHistory,
                    timeBudgetMs = 1000L
                )
            )
        }

        assertNotNull(result.primaryOutfit)
        assertTrue("Expected <= 1500ms, was ${elapsedMs}ms", elapsedMs <= 1500L)
    }
}
