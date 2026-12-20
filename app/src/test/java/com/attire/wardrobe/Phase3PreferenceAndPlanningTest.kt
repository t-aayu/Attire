package com.attire.wardrobe

import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FavouriteOutfitItem
import com.attire.wardrobe.core.model.FeedbackReason
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.HistoryAndPreferenceEvaluator
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase3PreferenceAndPlanningTest {

    private val engine = DeterministicRecommendationEngine()
    private val template = BuiltInTemplates.formalSummer()

    private fun garment(id: String, category: GarmentCategory, color: GarmentColor) = Garment(
        id = id,
        category = category,
        displayName = id,
        availability = GarmentAvailability.READY,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = GarmentPattern.SOLID,
        warmth = category.defaultWarmth,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L
    )

    @Test
    fun blockedPairingHardRejectsAndProvidesDiagnosticWhenOnlyOption() {
        val shirt = garment("s1", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val trousers = garment("t1", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val shoes = garment("sh1", GarmentCategory.SHOES, GarmentColor.BLACK)

        val block = OutfitFeedback(
            targetKey = "s1|t1",
            type = FeedbackType.PAIRING_BLOCK,
            garmentIds = listOf("s1", "t1"),
            createdAtEpochMs = 100L
        )

        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(shirt, trousers, shoes),
                garmentSets = emptyList(),
                template = template,
                context = OutfitContext("2026-12-20", "Asia/Kolkata", templateId = template.id),
                feedback = listOf(block)
            )
        )

        assertNull(result.primaryOutfit)
        assertTrue(result.diagnostics.isNotEmpty())
    }

    @Test
    fun preferenceLearningIsBoundedAndRespectsDisabledFlag() {
        val shirt = garment("s1", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val trousers = garment("t1", GarmentCategory.TROUSERS, GarmentColor.NAVY)
        val shoes = garment("sh1", GarmentCategory.SHOES, GarmentColor.BLACK)
        val ctx = OutfitContext("2026-12-20", "Asia/Kolkata", templateId = template.id)
        val assignments = mapOf(
            OutfitSlotRole.SHIRT to shirt,
            OutfitSlotRole.TROUSERS to trousers,
            OutfitSlotRole.SHOES to shoes
        )
        val fp = HistoryAndPreferenceEvaluator.coreFingerprintFromItems(assignments.entries.map { it.key to it.value.id })

        val favOutfit = FavouriteOutfit(
            name = "Go-To",
            items = listOf(
                FavouriteOutfitItem("s1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "s1"),
                FavouriteOutfitItem("t1", OutfitSlotRole.TROUSERS, GarmentCategory.TROUSERS, "t1")
            ),
            createdAtEpochMs = 1L
        )

        val manyLikes = (1..10).map {
            OutfitFeedback(
                targetKey = fp,
                type = FeedbackType.LIKE,
                contextTemplateId = template.id,
                garmentIds = listOf("s1", "t1"),
                createdAtEpochMs = it.toLong()
            )
        }

        val enabledSnap = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = listOf(shirt, trousers, shoes),
            wearHistory = emptyList(),
            feedback = manyLikes,
            favouriteOutfits = listOf(favOutfit),
            context = ctx,
            rotationConfig = RotationConfig(),
            preferenceLearningEnabled = true
        )
        val enabledScore = HistoryAndPreferenceEvaluator.evaluate(assignments, enabledSnap).preferenceScore
        assertTrue(enabledScore in 70.0..100.0)

        // Weather-only dislike must not heavily penalise colour/style
        val warmDislike = OutfitFeedback(
            targetKey = fp,
            type = FeedbackType.DISLIKE,
            reason = FeedbackReason.TOO_WARM,
            contextTemplateId = template.id,
            garmentIds = listOf("s1", "t1"),
            createdAtEpochMs = 50L
        )
        val disabledSnap = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = listOf(shirt, trousers, shoes),
            wearHistory = emptyList(),
            feedback = listOf(warmDislike),
            favouriteOutfits = emptyList(),
            context = ctx,
            rotationConfig = RotationConfig(),
            preferenceLearningEnabled = false
        )
        assertEquals(50.0, HistoryAndPreferenceEvaluator.evaluate(assignments, disabledSnap).preferenceScore, 0.01)
    }

    @Test
    fun wearStatsDistinguishSessionsFromDistinctDays() {
        val today = LocalDate.of(2026, 12, 20)
        val r1 = WearRecord(
            localDateIso = today.minusDays(2).toString(),
            zoneId = "Asia/Kolkata",
            segment = TimeSegment.MORNING,
            wornAtEpochMs = 100L,
            items = listOf(WearItemSnapshot("g1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt"))
        )
        val r2 = WearRecord(
            localDateIso = today.minusDays(2).toString(),
            zoneId = "Asia/Kolkata",
            segment = TimeSegment.EVENING,
            wornAtEpochMs = 200L,
            items = listOf(WearItemSnapshot("g1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt"))
        )
        val stats = WearHistoryRepository.computeGarmentStats("g1", listOf(r1, r2), today)
        assertEquals(1, stats.distinctWearDays)
        assertEquals(2, stats.wearSessionCount)
        assertEquals(2, stats.daysSinceLastWear)

        val emptyStats = WearHistoryRepository.computeGarmentStats("g2", listOf(r1, r2), today)
        assertEquals(0, emptyStats.distinctWearDays)
        assertNull(emptyStats.lastWornDateIso)
    }

    @Test
    fun plannedOutfitDetectsLaundryAndExpectedReturnConflicts() {
        val shirt = garment("s1", GarmentCategory.SHIRT, GarmentColor.WHITE)
            .copy(availability = GarmentAvailability.LAUNDRY)
        val trousers = garment("t1", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
            .copy(archivedAtEpochMs = 1000L, availability = GarmentAvailability.ARCHIVED)

        val plan = OutfitPlan(
            localDateIso = "2026-12-22",
            zoneId = "Asia/Kolkata",
            segment = TimeSegment.ALL_DAY,
            templateId = template.id,
            items = listOf(
                OutfitPlanItem("s1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt"),
                OutfitPlanItem("t1", OutfitSlotRole.TROUSERS, GarmentCategory.TROUSERS, "Grey Trousers")
            ),
            createdAtEpochMs = 100L
        )
        val openEvents = mapOf(
            "s1" to AvailabilityEvent(
                garmentId = "s1",
                previousAvailability = GarmentAvailability.READY,
                newAvailability = GarmentAvailability.LAUNDRY,
                eventTimestampEpochMs = 100L,
                expectedReturnDateIso = "2026-12-25"
            )
        )

        val conflicts = OutfitPlanRepository.detectConflicts(
            plan = plan,
            garmentsById = mapOf("s1" to shirt, "t1" to trousers),
            openAvailabilityEvents = openEvents
        )
        assertEquals(2, conflicts.size)
        assertTrue(conflicts.any { it.contains("after planned date") })
        assertTrue(conflicts.any { it.contains("archived") })
    }
}
