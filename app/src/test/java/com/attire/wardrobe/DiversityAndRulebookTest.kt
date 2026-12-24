package com.attire.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherSource
import com.attire.wardrobe.domain.compatibility.ComponentScores
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.OutfitQualityBand
import com.attire.wardrobe.domain.compatibility.QualityThresholds
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RecommendationStyle
import com.attire.wardrobe.domain.compatibility.RejectionDiagnostic
import com.attire.wardrobe.domain.compatibility.RulebookCatalog
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiversityAndRulebookTest {

    private val engine = DeterministicRecommendationEngine()
    private val formalWinterTemplate = BuiltInTemplates.formalWinter()

    private fun g(
        id: String,
        category: GarmentCategory,
        color: GarmentColor,
        pattern: GarmentPattern = GarmentPattern.SOLID,
        condition: GarmentCondition = GarmentCondition.READY,
        availability: GarmentAvailability = GarmentAvailability.READY,
        isFavourite: Boolean = false
    ): Garment = Garment(
        id = id,
        category = category,
        displayName = id,
        availability = availability,
        condition = condition,
        isFavourite = isFavourite,
        primaryColor = ColorSpec(color, source = ColorSource.MANUAL, isConfirmed = true),
        pattern = pattern,
        warmth = category.defaultWarmth,
        createdAtEpochMs = 1L,
        updatedAtEpochMs = 1L
    )

    private fun ctx(
        templateId: String = formalWinterTemplate.id,
        tempC: Double = 20.0,
        excluded: Set<String> = emptySet(),
        locked: Set<String> = emptySet(),
        avoidRepeat: Set<String> = emptySet()
    ) = OutfitContext(
        localDateIso = "2026-12-23",
        zoneId = "Asia/Kolkata",
        segment = TimeSegment.ACADEMIC,
        templateId = templateId,
        weather = WeatherContext(effectiveTempC = tempC, ambientTempC = tempC, source = WeatherSource.MANUAL),
        excludedGarmentIds = excluded,
        lockedGarmentIds = locked,
        sessionAvoidRepeatGarmentIds = avoidRepeat
    )

    private fun diverseWardrobe(): List<Garment> = listOf(
        g("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE, isFavourite = true),
        g("shirt-blue", GarmentCategory.SHIRT, GarmentColor.LIGHT_BLUE),
        g("shirt-cream", GarmentCategory.SHIRT, GarmentColor.CREAM),
        g("tr-charcoal", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY, isFavourite = true),
        g("tr-navy", GarmentCategory.TROUSERS, GarmentColor.NAVY),
        g("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY, isFavourite = true),
        g("blazer-charcoal", GarmentCategory.BLAZER, GarmentColor.DARK_GREY),
        g("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON, isFavourite = true),
        g("tie-navy", GarmentCategory.TIE, GarmentColor.NAVY),
        g("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)
    )

    @Test
    fun qualityBandClassification_respectsThresholds() {
        val good = ComponentScores(colour = 85.0, patternAndStyle = 80.0, weather = 80.0, rotation = 70.0, preference = 60.0, novelty = 60.0)
        assertEquals(OutfitQualityBand.PREFERRED, QualityThresholds.classify(82.0, good))

        val acceptable = ComponentScores(colour = 65.0, patternAndStyle = 65.0, weather = 70.0, rotation = 60.0, preference = 50.0, novelty = 50.0)
        assertEquals(OutfitQualityBand.ACCEPTABLE, QualityThresholds.classify(68.0, acceptable))

        val low = ComponentScores(colour = 55.0, patternAndStyle = 55.0, weather = 60.0, rotation = 50.0, preference = 50.0, novelty = 50.0)
        assertEquals(OutfitQualityBand.LOW_CONFIDENCE, QualityThresholds.classify(55.0, low))
    }

    @Test
    fun componentGuard_preventsHighTotalFromHidingPoorColourOrPattern() {
        val badColour = ComponentScores(colour = 40.0, patternAndStyle = 95.0, weather = 95.0, rotation = 95.0, preference = 95.0, novelty = 95.0)
        assertEquals(OutfitQualityBand.LOW_CONFIDENCE, QualityThresholds.classify(85.0, badColour))

        val badPattern = ComponentScores(colour = 95.0, patternAndStyle = 45.0, weather = 95.0, rotation = 95.0, preference = 95.0, novelty = 95.0)
        assertEquals(OutfitQualityBand.LOW_CONFIDENCE, QualityThresholds.classify(85.0, badPattern))
    }

    @Test
    fun balancedDiversity_variesPrimaryAcrossSeedsWithoutAlwaysPickingTop1() {
        val wardrobe = diverseWardrobe()
        val chosenFingerprints = (0 until 12).mapNotNull { seed ->
            engine.recommend(
                RecommendationRequest(
                    wardrobe = wardrobe,
                    garmentSets = emptyList(),
                    template = formalWinterTemplate,
                    context = ctx(),
                    recommendationStyle = RecommendationStyle.BALANCED,
                    diversitySeed = seed
                )
            ).primaryOutfit?.outfit?.fingerprint()
        }.toSet()

        assertTrue("Expected multiple distinct preferred outfits across seeds, got $chosenFingerprints", chosenFingerprints.size >= 2)
    }

    @Test
    fun consistentStyle_usesNarrowerWindowThanVaried() {
        val wardrobe = diverseWardrobe()
        val consistentFingerprints = (0 until 10).mapNotNull { seed ->
            engine.recommend(
                RecommendationRequest(
                    wardrobe = wardrobe,
                    garmentSets = emptyList(),
                    template = formalWinterTemplate,
                    context = ctx(),
                    recommendationStyle = RecommendationStyle.CONSISTENT,
                    diversitySeed = seed
                )
            ).primaryOutfit?.outfit?.fingerprint()
        }.toSet()

        val variedFingerprints = (0 until 10).mapNotNull { seed ->
            engine.recommend(
                RecommendationRequest(
                    wardrobe = wardrobe,
                    garmentSets = emptyList(),
                    template = formalWinterTemplate,
                    context = ctx(),
                    recommendationStyle = RecommendationStyle.VARIED,
                    diversitySeed = seed
                )
            ).primaryOutfit?.outfit?.fingerprint()
        }.toSet()

        assertTrue("CONSISTENT should stay <= VARIED spread", consistentFingerprints.size <= variedFingerprints.size)
        assertTrue("VARIED should explore at least 2 distinct outfits", variedFingerprints.size >= 2)
    }

    @Test
    fun hardConstraints_neverBypassedUnderVariedOrFallback() {
        val dirtyShirt = g("shirt-dirty", GarmentCategory.SHIRT, GarmentColor.WHITE, condition = GarmentCondition.DIRTY)
        val laundryTrousers = g("tr-laundry", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY, availability = GarmentAvailability.LAUNDRY)
        val blazer = g("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY)
        val tie = g("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON)
        val shoes = g("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)

        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(dirtyShirt, laundryTrousers, blazer, tie, shoes),
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx(),
                recommendationStyle = RecommendationStyle.VARIED,
                allowLowConfidenceFallback = true
            )
        )
        assertNull(res.primaryOutfit)
    }

    @Test
    fun blockedPairing_neverRecommendedUnderVariedOrFallback() {
        val shirt = g("shirt-white", GarmentCategory.SHIRT, GarmentColor.WHITE)
        val tr = g("tr-charcoal", GarmentCategory.TROUSERS, GarmentColor.DARK_GREY)
        val blazer = g("blazer-navy", GarmentCategory.BLAZER, GarmentColor.NAVY)
        val tie = g("tie-maroon", GarmentCategory.TIE, GarmentColor.MAROON)
        val shoes = g("shoes-black", GarmentCategory.SHOES, GarmentColor.BLACK)

        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = listOf(shirt, tr, blazer, tie, shoes),
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx(),
                feedback = listOf(
                    OutfitFeedback(
                        targetKey = "shirt-white|tie-maroon",
                        type = FeedbackType.PAIRING_BLOCK,
                        garmentIds = listOf("shirt-white", "tie-maroon"),
                        createdAtEpochMs = 1L
                    )
                ),
                recommendationStyle = RecommendationStyle.VARIED,
                allowLowConfidenceFallback = true
            )
        )
        assertNull(res.primaryOutfit)
    }

    @Test
    fun regeneration_producesDistinctOutfitWhenAlternativesExist() {
        val wardrobe = diverseWardrobe()
        val first = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx(),
                diversitySeed = 1
            )
        ).primaryOutfit
        assertNotNull(first)

        val firstIds = first!!.outfit.items.map { it.garmentId }.toSet()
        val second = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx(avoidRepeat = firstIds),
                diversitySeed = 2
            )
        ).primaryOutfit
        assertNotNull(second)
        assertNotEquals(first.outfit.fingerprint(), second!!.outfit.fingerprint())
    }

    @Test
    fun regeneration_isPureAndDoesNotMutateFeedbackOrWardrobe() {
        val wardrobe = diverseWardrobe()
        val feedback = emptyList<com.attire.wardrobe.core.model.OutfitFeedback>()
        val wearHistory = emptyList<com.attire.wardrobe.core.model.WearRecord>()

        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx(avoidRepeat = setOf("shirt-white", "tie-maroon")),
                feedback = feedback,
                wearHistory = wearHistory,
                diversitySeed = 3
            )
        )
        assertNotNull(res.primaryOutfit)
        assertTrue(feedback.isEmpty())
        assertTrue(wearHistory.isEmpty())
        assertTrue(wardrobe.all { it.condition == GarmentCondition.READY && it.availability == GarmentAvailability.READY })
    }

    @Test
    fun limitedWardrobe_usesAcceptableBeforeFailing() {
        val wardrobe = listOf(
            g("shirt-green-check", GarmentCategory.SHIRT, GarmentColor.LIGHT_GREEN, pattern = GarmentPattern.CHECKED),
            g("tr-brown", GarmentCategory.TROUSERS, GarmentColor.DARK_BROWN, pattern = GarmentPattern.STRIPED),
            g("blazer-grey", GarmentCategory.BLAZER, GarmentColor.DARK_GREY),
            g("tie-yellow", GarmentCategory.TIE, GarmentColor.YELLOW, pattern = GarmentPattern.OTHER),
            g("shoes-brown", GarmentCategory.SHOES, GarmentColor.DARK_BROWN)
        )
        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx().copy(styleProfile = StyleProfile.CONSERVATIVE_FORMAL),
                allowLowConfidenceFallback = false
            )
        )
        if (res.primaryOutfit != null) {
            assertTrue(res.primaryOutfit!!.qualityBand != OutfitQualityBand.LOW_CONFIDENCE)
        } else {
            assertTrue(res.hasOnlyLowConfidenceOutfits)
        }
    }

    @Test
    fun lowConfidenceOnly_returnsNullPrimaryAndFlagWhenFallbackDisabled() {
        val wardrobe = listOf(
            g("shirt-pink-check", GarmentCategory.SHIRT, GarmentColor.PINK, pattern = GarmentPattern.CHECKED),
            g("tr-green-stripe", GarmentCategory.TROUSERS, GarmentColor.DARK_GREEN, pattern = GarmentPattern.STRIPED),
            g("blazer-green-plaid", GarmentCategory.BLAZER, GarmentColor.LIGHT_GREEN, pattern = GarmentPattern.CHECKED),
            g("tie-orange-bold", GarmentCategory.TIE, GarmentColor.ORANGE, pattern = GarmentPattern.CHECKED),
            g("shoes-light-brown", GarmentCategory.SHOES, GarmentColor.LIGHT_BROWN)
        )
        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx().copy(styleProfile = StyleProfile.CONSERVATIVE_FORMAL),
                allowLowConfidenceFallback = false
            )
        )
        assertNull(res.primaryOutfit)
        assertTrue(res.hasOnlyLowConfidenceOutfits)
        assertTrue(res.diagnostics.isNotEmpty())
    }

    @Test
    fun explicitLowConfidenceFallback_allowsLessPreferredOutfits() {
        val wardrobe = listOf(
            g("shirt-pink-check", GarmentCategory.SHIRT, GarmentColor.PINK, pattern = GarmentPattern.CHECKED),
            g("tr-green-stripe", GarmentCategory.TROUSERS, GarmentColor.DARK_GREEN, pattern = GarmentPattern.STRIPED),
            g("blazer-green-plaid", GarmentCategory.BLAZER, GarmentColor.LIGHT_GREEN, pattern = GarmentPattern.CHECKED),
            g("tie-orange-bold", GarmentCategory.TIE, GarmentColor.ORANGE, pattern = GarmentPattern.CHECKED),
            g("shoes-light-brown", GarmentCategory.SHOES, GarmentColor.LIGHT_BROWN)
        )
        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx().copy(styleProfile = StyleProfile.CONSERVATIVE_FORMAL),
                allowLowConfidenceFallback = true
            )
        )
        assertNotNull(res.primaryOutfit)
        assertEquals(OutfitQualityBand.LOW_CONFIDENCE, res.primaryOutfit!!.qualityBand)
        assertFalse(res.hasOnlyLowConfidenceOutfits)
    }

    @Test
    fun rulebookCatalog_allRulesHaveCompletePlainLanguageMetadata() {
        assertTrue(RulebookCatalog.rules.size >= 44)
        RulebookCatalog.rules.forEach { rule ->
            assertTrue("Rule ${rule.id} missing title", rule.title.isNotBlank())
            assertTrue("Rule ${rule.id} missing explanation", rule.explanation.isNotBlank())
            assertTrue("Rule ${rule.id} missing reason", rule.reason.isNotBlank())
            assertTrue("Rule ${rule.id} missing example", rule.example.isNotBlank())
        }
    }

    @Test
    fun humanReadableDiagnostic_translatesRawRuleIdsIntoPlainLanguage() {
        val diag = RejectionDiagnostic("R04", "No complete matching suit or linked suit set is available.")
        val hr = RulebookCatalog.humanReadableDiagnostic(diag)
        assertEquals("Matching Suit and Garment Set Integrity", hr.title)
        assertTrue(hr.hasRuleEntry)
        assertFalse(hr.message.contains("R04"))
    }

    @Test
    fun qualityBandDisplayLabels_matchUserFacingCopy() {
        assertEquals("Recommended", OutfitQualityBand.PREFERRED.displayLabel)
        assertEquals("Good alternative", OutfitQualityBand.ACCEPTABLE.displayLabel)
        assertEquals("Less preferred", OutfitQualityBand.LOW_CONFIDENCE.displayLabel)
    }

    @Test
    fun recommendationStyle_fromCodeRoundTripsAndDefaultsToBalanced() {
        assertEquals(RecommendationStyle.CONSISTENT, RecommendationStyle.fromCode("CONSISTENT"))
        assertEquals(RecommendationStyle.BALANCED, RecommendationStyle.fromCode("BALANCED"))
        assertEquals(RecommendationStyle.VARIED, RecommendationStyle.fromCode("VARIED"))
        assertEquals(RecommendationStyle.BALANCED, RecommendationStyle.fromCode(null))
        assertEquals(RecommendationStyle.BALANCED, RecommendationStyle.fromCode("UNKNOWN"))
    }

    @Test
    fun deterministicSeededSelection_isReproducibleForSameInputs() {
        val wardrobe = diverseWardrobe()
        val req = RecommendationRequest(
            wardrobe = wardrobe,
            garmentSets = emptyList(),
            template = formalWinterTemplate,
            context = ctx(),
            recommendationStyle = RecommendationStyle.BALANCED,
            diversitySeed = 42
        )
        val r1 = engine.recommend(req)
        val r2 = engine.recommend(req)
        assertEquals(r1.primaryOutfit?.outfit?.fingerprint(), r2.primaryOutfit?.outfit?.fingerprint())
        assertEquals(
            r1.alternatives.map { it.outfit.fingerprint() },
            r2.alternatives.map { it.outfit.fingerprint() }
        )
    }

    @Test
    fun alternatives_excludeLowConfidenceOutfitsByDefault() {
        val wardrobe = diverseWardrobe() + listOf(
            g("shirt-pink-check", GarmentCategory.SHIRT, GarmentColor.PINK, pattern = GarmentPattern.CHECKED),
            g("tie-yellow-bold", GarmentCategory.TIE, GarmentColor.YELLOW, pattern = GarmentPattern.OTHER)
        )
        val res = engine.recommend(
            RecommendationRequest(
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                template = formalWinterTemplate,
                context = ctx().copy(styleProfile = StyleProfile.CONSERVATIVE_FORMAL),
                allowLowConfidenceFallback = false
            )
        )
        assertNotNull(res.primaryOutfit)
        assertTrue(res.alternatives.none { it.qualityBand == OutfitQualityBand.LOW_CONFIDENCE })
    }
}
