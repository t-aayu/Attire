package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.DailyThermalPreference
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentSetMember
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.LayerRuleMode
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SetType
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherLayerPreferences
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.WeatherLayerEvaluator
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.outfit.MultiDayPlannerEngine
import com.attire.wardrobe.domain.outfit.OutfitAdjustmentEngine
import com.attire.wardrobe.domain.wardrobe.WardrobeCoverageEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimplifiedTemplateEngineAndQuickCheckTest {

    private val engine = DeterministicRecommendationEngine()

    private fun garment(
        id: String,
        category: GarmentCategory,
        color: GarmentColor,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        warmth: GarmentWarmth = category.defaultWarmth,
        condition: GarmentCondition = GarmentCondition.READY,
        availability: GarmentAvailability = GarmentAvailability.READY,
        setId: String? = null
    ): Garment = Garment(
        id = id,
        category = category,
        displayName = id,
        availability = availability,
        condition = condition,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = pattern,
        warmth = warmth,
        setId = setId,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L
    )

    private fun baseContext(
        templateId: String = BuiltInTemplates.formalWinter().id,
        tempC: Double? = 15.0,
        exposure: ExposureLevel = ExposureLevel.MIXED,
        dailyThermal: DailyThermalPreference = DailyThermalPreference.NORMAL,
        layering: LayeringPreference = LayeringPreference.REMOVABLE,
        overcoatRemovedIndoors: Boolean = true
    ): OutfitContext = OutfitContext(
        localDateIso = "2026-12-22",
        zoneId = "Asia/Kolkata",
        segment = TimeSegment.ACADEMIC,
        templateId = templateId,
        exposure = exposure,
        coldTolerance = ColdTolerance.NORMAL,
        weather = tempC?.let {
            WeatherContext(
                effectiveTempC = it,
                ambientTempC = it,
                source = WeatherSource.MANUAL,
                associatedDateIso = "2026-12-22"
            )
        },
        overcoatRemovedIndoors = overcoatRemovedIndoors,
        dailyThermalPreference = dailyThermal,
        layeringPreference = layering
    )

    @Test
    fun formalUpperLayerRequirement_rejectsShirtOnlyEvenInSummer() {
        val wardrobe = listOf(
            garment("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val nehruSummerTemplate = BuiltInTemplates.startingPersonalTemplates().first()
        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = nehruSummerTemplate,
                context = baseContext(templateId = nehruSummerTemplate.id, tempC = 32.0)
            )
        )
        assertNull("Formal template must not fall back to shirt-only outfit in summer", result.primaryOutfit)
        assertTrue(result.diagnostics.isNotEmpty())
    }

    @Test
    fun removableOvercoat_validatesUnderlyingFormalJacket() {
        val customWithOvercoat = DressCodeTemplate(
            id = "tpl-overcoat-test",
            name = "Overcoat Test",
            slots = listOf(
                DressCodeSlot(OutfitSlotRole.SHIRT, setOf(GarmentCategory.SHIRT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.OVERCOAT, setOf(GarmentCategory.OVERCOAT), SlotRequirement.MANDATORY),
                DressCodeSlot(OutfitSlotRole.SHOES, setOf(GarmentCategory.SHOES), SlotRequirement.MANDATORY)
            ),
            requiresFormalOuterLayer = true
        )
        val wardrobe = listOf(
            garment("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("coat-navy", GarmentCategory.OVERCOAT, GarmentColor.NAVY),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = customWithOvercoat,
                context = baseContext(templateId = customWithOvercoat.id, tempC = 6.0, overcoatRemovedIndoors = true)
            )
        )
        assertNull("If overcoat is removed indoors, underlying outfit without blazer/Bandi is invalid", result.primaryOutfit)
    }

    @Test
    fun weatherRequiredThermalAndOvercoat_enforcedWithClearDiagnosticsWhenMissing() {
        val tpl = BuiltInTemplates.formalWinter()
        val wardrobe = listOf(
            garment("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY),
            garment("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val prefs = WeatherLayerPreferences(
            upperThermalBelowC = 8.0,
            upperThermalRule = LayerRuleMode.REQUIRED,
            overcoatBelowC = 5.0,
            overcoatRule = LayerRuleMode.REQUIRED
        )
        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = tpl,
                context = baseContext(templateId = tpl.id, tempC = 4.0, exposure = ExposureLevel.PROLONGED_OUTDOORS),
                weatherLayerPreferences = prefs
            )
        )
        assertNull("Missing required thermal/overcoat should fail cleanly", result.primaryOutfit)
        assertTrue(result.diagnostics.any { it.ruleId == "W_LAYER" })
    }

    @Test
    fun academyFormal_enforcesLightShirt_noChecksAndStripes_beltShoe_noWhiteSocks() {
        val tpl = BuiltInTemplates.academyFormal()
        val wardrobe = listOf(
            garment("shirt-navy-dark", GarmentCategory.SHIRT, GarmentColor.NAVY, GarmentPattern.CHECKED),
            garment("shirt-white-light", GarmentCategory.SHIRT, GarmentColor.WHITE, GarmentPattern.CHECKED),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY),
            garment("tie-striped", GarmentCategory.TIE, GarmentColor.MAROON, GarmentPattern.STRIPED),
            garment("tie-solid", GarmentCategory.TIE, GarmentColor.MAROON, GarmentPattern.SOLID),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK),
            garment("belt-brown", GarmentCategory.BELT, GarmentColor.DARK_BROWN),
            garment("belt-black", GarmentCategory.BELT, GarmentColor.BLACK),
            garment("socks-white", GarmentCategory.SOCKS, GarmentColor.WHITE),
            garment("socks-navy", GarmentCategory.SOCKS, GarmentColor.NAVY)
        )
        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = tpl,
                context = baseContext(templateId = tpl.id, tempC = 16.0)
            )
        )
        val items = result.primaryOutfit?.outfit?.items?.associateBy { it.role }.orEmpty()
        assertEquals("shirt-white-light", items[OutfitSlotRole.SHIRT]?.garmentId)
        assertEquals("tie-solid", items[OutfitSlotRole.TIE]?.garmentId)
        assertEquals("belt-black", items[OutfitSlotRole.BELT]?.garmentId)
        assertEquals("socks-navy", items[OutfitSlotRole.SOCKS]?.garmentId)
        assertTrue(result.appearanceReminders.isNotEmpty())
    }

    @Test
    fun academyCeremonial_requiresBlackOrWhiteMatchingBandhgala() {
        val tpl = BuiltInTemplates.academyCeremonial()
        val setId = "bandhgala-black-set"
        val wardrobe = listOf(
            garment("bandhgala-j", GarmentCategory.SUIT, GarmentColor.BLACK, setId = setId),
            garment("bandhgala-t", GarmentCategory.TROUSERS, GarmentColor.BLACK, setId = setId),
            garment("navy-j", GarmentCategory.SUIT, GarmentColor.NAVY, setId = "navy-set"),
            garment("navy-t", GarmentCategory.TROUSERS, GarmentColor.NAVY, setId = "navy-set"),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val sets = listOf(
            GarmentSet(
                id = setId,
                label = "Black Bandhgala",
                type = SetType.MATCHING_SUIT,
                standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
                members = listOf(
                    GarmentSetMember(setId, "bandhgala-j", OutfitSlotRole.SUIT_JACKET, true),
                    GarmentSetMember(setId, "bandhgala-t", OutfitSlotRole.SUIT_TROUSERS, true)
                ),
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        )
        val result = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = sets,
                template = tpl,
                context = baseContext(templateId = tpl.id, tempC = 14.0)
            )
        )
        val items = result.primaryOutfit?.outfit?.items?.associateBy { it.role }.orEmpty()
        assertEquals("bandhgala-j", items[OutfitSlotRole.SUIT_JACKET]?.garmentId)
        assertEquals("bandhgala-t", items[OutfitSlotRole.SUIT_TROUSERS]?.garmentId)
    }

    @Test
    fun quickOutfitCheck_colderPreferenceProposesAddingThermalOrOvercoatToExistingOutfit() {
        val tpl = BuiltInTemplates.formalWinter()
        val wardrobe = listOf(
            garment("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("nehru-navy", GarmentCategory.NEHRU_JACKET, GarmentColor.NAVY),
            garment("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK),
            garment("thermal-top", GarmentCategory.THERMAL_INNERWEAR, GarmentColor.BLACK),
            garment("overcoat-charcoal", GarmentCategory.OVERCOAT, GarmentColor.DARK_GREY)
        )
        val initialResult = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = tpl,
                context = baseContext(templateId = tpl.id, tempC = 15.0)
            )
        )
        val originalOutfit = initialResult.primaryOutfit!!.outfit

        val colderContext = baseContext(
            templateId = tpl.id,
            tempC = 6.0,
            exposure = ExposureLevel.PROLONGED_OUTDOORS,
            dailyThermal = DailyThermalPreference.COLDER_THAN_USUAL
        )
        val proposal = OutfitAdjustmentEngine.proposeAdjustments(
            currentOutfit = originalOutfit,
            template = tpl,
            updatedContext = colderContext,
            wardrobe = wardrobe,
            garmentSets = emptyList(),
            recommendationEngine = engine
        )
        assertFalse(proposal.requiresFullRegeneration)
        assertTrue(proposal.addedItems.any { it.role == OutfitSlotRole.THERMAL_TOP || it.role == OutfitSlotRole.OVERCOAT })
        assertTrue(proposal.retainedItems.any { it.garmentId == "shirt-white" })
    }

    @Test
    fun dirtyGarmentExcludedAndDeterminismPreserved() {
        val tpl = BuiltInTemplates.formalWinter()
        val wardrobe = listOf(
            garment("shirt-dirty", GarmentCategory.SHIRT, GarmentColor.WHITE, condition = GarmentCondition.DIRTY),
            garment("shirt-ready", GarmentCategory.SHIRT, GarmentColor.LIGHT_BLUE, condition = GarmentCondition.READY),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY),
            garment("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
        )
        val req = RecommendationRequest(
            wardrobe = wardrobe,
            garmentSets = emptyList(),
            template = tpl,
            context = baseContext(templateId = tpl.id, tempC = 14.0)
        )
        val r1 = engine.recommend(req)
        val r2 = engine.recommend(req)
        assertEquals(r1.primaryOutfit?.outfit?.fingerprint(), r2.primaryOutfit?.outfit?.fingerprint())
        assertEquals("shirt-ready", r1.primaryOutfit?.outfit?.items?.first { it.role == OutfitSlotRole.SHIRT }?.garmentId)
    }

    @Test
    fun seasonalClassification_resolvesCorrectBands() {
        val prefs = WeatherLayerPreferences()
        assertEquals(SeasonalClassification.SUMMER, prefs.classify(26.0))
        assertEquals(SeasonalClassification.LIGHT_SUMMER, prefs.classify(20.0))
        assertEquals(SeasonalClassification.LIGHT_WINTER, prefs.classify(14.0))
        assertEquals(SeasonalClassification.WINTER, prefs.classify(8.0))
        val eval = WeatherLayerEvaluator.evaluate(
            baseContext(tempC = 10.0, dailyThermal = DailyThermalPreference.COLDER_THAN_USUAL),
            prefs
        )
        assertEquals(SeasonalClassification.WINTER, eval.resolvedSeason)
    }

    @Test
    fun regenerateAndWeeklyPlanner_rotateTiesInsteadOfRepeatingOneTie() {
        val tpl = BuiltInTemplates.formalWinter()
        val wardrobe = listOf(
            garment("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE),
            garment("shirt-blue", GarmentCategory.SHIRT, GarmentColor.LIGHT_BLUE),
            garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY),
            garment("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY),
            garment("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON).copy(isFavourite = true),
            garment("tie-navy", GarmentCategory.TIE, GarmentColor.NAVY),
            garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
        )

        // 1. Regenerate avoids repeating the first tie
        val first = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = tpl,
                context = baseContext(templateId = tpl.id, tempC = 15.0)
            )
        ).primaryOutfit!!.outfit
        val firstTieId = first.items.first { it.role == OutfitSlotRole.TIE }.garmentId

        val regen = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = tpl,
                context = baseContext(templateId = tpl.id, tempC = 15.0).copy(
                    sessionExcludedOutfitFingerprints = setOf(first.fingerprint()),
                    sessionAvoidRepeatGarmentIds = setOf(firstTieId)
                )
            )
        ).primaryOutfit!!.outfit
        val regenTieId = regen.items.first { it.role == OutfitSlotRole.TIE }.garmentId
        assertFalse("Regenerate should pick a different tie", firstTieId == regenTieId)

        // 2. Weekly planner rotates across available ties
        val planner = MultiDayPlannerEngine(engine)
        val slots = (0..3).map { offset ->
            DayPlanSlotConfig(
                localDateIso = "2026-12-${24 + offset}",
                segment = TimeSegment.ACADEMIC,
                template = tpl
            )
        }
        val planResult = planner.generatePlan(
            MultiDayPlanRequest(
                slots = slots,
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                zoneId = "Asia/Kolkata"
            )
        )
        val plannedTieIds = planResult.candidates
            .mapNotNull { cand -> cand.plan?.items?.firstOrNull { it.role == OutfitSlotRole.TIE }?.garmentId }
            .toSet()
        assertEquals("Weekly planner should use both ties", 2, plannedTieIds.size)
    }

    @Test
    fun suitIsNotTreatedAsBlazer_andCoverageRecognizesSuitGarment() {
        val suitOnly = garment("suit-navy", GarmentCategory.SUIT, GarmentColor.NAVY)
        val shirt = garment("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val trousers = garment("trousers-grey", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val tie = garment("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON)
        val shoes = garment("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)

        // Suit must NOT satisfy a blazer-only separates slot in Formal Winter
        val formalResult = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(suitOnly, shirt, trousers, tie, shoes),
                garmentSets = emptyList(),
                template = BuiltInTemplates.formalWinter(),
                context = baseContext(templateId = BuiltInTemplates.formalWinter().id, tempC = 14.0)
            )
        )
        assertNull("Suit (jacket+trousers) should not be treated as a standalone blazer", formalResult.primaryOutfit)

        // Coverage & Gap Analysis must recognize a SUIT garment as covering Lounge Suit
        val report = WardrobeCoverageEngine.analyze(
            wardrobe = listOf(suitOnly, shirt, trousers, tie, shoes),
            garmentSets = emptyList(),
            templates = listOf(BuiltInTemplates.loungeSuit())
        )
        assertFalse(
            "Suit garment should satisfy matching suit coverage without false missing-suit gap",
            report.items.any { it.category == GarmentCategory.SUIT }
        )
    }
}
