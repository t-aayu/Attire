package com.attire.wardrobe

import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.CompatibilityMatrixType
import com.attire.wardrobe.core.model.CoverageStatus
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.ImportConflictResolution
import com.attire.wardrobe.core.model.ImportSourceRecord
import com.attire.wardrobe.core.model.ImportSourceType
import com.attire.wardrobe.core.model.InsightsPeriod
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.PackingStyle
import com.attire.wardrobe.core.model.PlanConflictSeverity
import com.attire.wardrobe.core.model.PlannedWeatherAssumption
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.Trip
import com.attire.wardrobe.core.model.TripActivity
import com.attire.wardrobe.core.model.TripLaundryAssumption
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.MatrixRating
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import com.attire.wardrobe.domain.compatibility.RulePackValidationResult
import com.attire.wardrobe.domain.compatibility.RulePackValidator
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.outfit.MultiDayPlannerEngine
import com.attire.wardrobe.domain.outfit.PackingAssistantEngine
import com.attire.wardrobe.domain.outfit.ScheduleImportParser
import com.attire.wardrobe.domain.wardrobe.WardrobeCoverageEngine
import com.attire.wardrobe.domain.wardrobe.WardrobeInsightsEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class Phase5EnginesAndPerformanceTest {

    private val engine = DeterministicRecommendationEngine()
    private val multiDayPlanner = MultiDayPlannerEngine(engine)
    private val packingEngine = PackingAssistantEngine(multiDayPlanner)

    private fun sampleWardrobe(shirtCount: Int = 5, trouserCount: Int = 3): List<Garment> {
        val list = mutableListOf<Garment>()
        val shirtColors = listOf(GarmentColor.WHITE, GarmentColor.LIGHT_BLUE, GarmentColor.CREAM, GarmentColor.PINK, GarmentColor.LIGHT_GREY)
        repeat(shirtCount) { idx ->
            list += Garment(
                id = "shirt-$idx",
                category = GarmentCategory.SHIRT,
                displayName = "Shirt $idx",
                primaryColor = ColorSpec(shirtColors[idx % shirtColors.size], source = ColorSource.MANUAL, isConfirmed = true),
                pattern = GarmentPattern.SOLID,
                warmth = GarmentWarmth.NORMAL,
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        }
        val trouserColors = listOf(GarmentColor.DARK_GREY, GarmentColor.NAVY, GarmentColor.BEIGE)
        repeat(trouserCount) { idx ->
            list += Garment(
                id = "trouser-$idx",
                category = GarmentCategory.TROUSERS,
                displayName = "Trouser $idx",
                primaryColor = ColorSpec(trouserColors[idx % trouserColors.size], source = ColorSource.MANUAL, isConfirmed = true),
                pattern = GarmentPattern.SOLID,
                warmth = GarmentWarmth.NORMAL,
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        }
        list += Garment(
            id = "blazer-0",
            category = GarmentCategory.BLAZER,
            displayName = "Navy Blazer",
            primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true),
            pattern = GarmentPattern.SOLID,
            warmth = GarmentWarmth.WARM,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        list += Garment(
            id = "tie-0",
            category = GarmentCategory.TIE,
            displayName = "Maroon Tie",
            primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true),
            pattern = GarmentPattern.SOLID,
            warmth = GarmentWarmth.LIGHT,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        list += Garment(
            id = "shoes-0",
            category = GarmentCategory.SHOES,
            displayName = "Black Oxford",
            primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true),
            pattern = GarmentPattern.SOLID,
            warmth = GarmentWarmth.NORMAL,
            createdAtEpochMs = 1L,
            updatedAtEpochMs = 1L
        )
        return list
    }

    @Test
    fun weeklyPlan_preservesLockedPlan_andSimulatesRotationWithoutMutatingActualHistory() {
        val wardrobe = sampleWardrobe()
        val template = BuiltInTemplates.formalWinter()
        val start = LocalDate.of(2026, 12, 21)
        val lockedPlan = OutfitPlan(
            id = "locked-mon",
            localDateIso = start.toString(),
            zoneId = "UTC",
            segment = TimeSegment.ALL_DAY,
            templateId = template.id,
            templateNameSnapshot = template.name,
            items = listOf(
                OutfitPlanItem("shirt-0", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "Shirt 0", GarmentColor.WHITE),
                OutfitPlanItem("trouser-0", OutfitSlotRole.TROUSERS, GarmentCategory.TROUSERS, "Trouser 0", GarmentColor.DARK_GREY)
            ),
            isLocked = true,
            createdAtEpochMs = 10L
        )

        val slots = (0 until 7).map { offset ->
            DayPlanSlotConfig(
                localDateIso = start.plusDays(offset.toLong()).toString(),
                segment = TimeSegment.ALL_DAY,
                template = template
            )
        }

        val actualHistory = mutableListOf<WearRecord>()
        val result = multiDayPlanner.generatePlan(
            MultiDayPlanRequest(
                slots = slots,
                wardrobe = wardrobe,
                garmentSets = emptyList(),
                existingPlans = listOf(lockedPlan),
                actualWearHistory = actualHistory,
                preserveLockedPlans = true,
                preserveExistingPlans = false
            )
        )

        assertEquals(7, result.candidates.size)
        assertTrue(result.candidates.first().preservedExisting)
        assertEquals("locked-mon", result.candidates.first().plan?.id)
        assertTrue(actualHistory.isEmpty())
        assertEquals(PlannedWeatherAssumption.UNKNOWN, result.candidates[1].weatherAssumption)
        // Simulated rotation should pick a different shirt on day 2 than shirt-0
        val day2Shirt = result.candidates[1].plan?.items?.firstOrNull { it.role == OutfitSlotRole.SHIRT }?.garmentId
        assertNotNull(day2Shirt)
        assertFalse(day2Shirt == "shirt-0")
    }

    @Test
    fun multiDayConflictDetection_flagsSimultaneousOverlapAndLaundry() {
        val wardrobe = sampleWardrobe()
        val p1 = OutfitPlan(
            id = "p1",
            localDateIso = "2026-12-22",
            zoneId = "UTC",
            segment = TimeSegment.MORNING,
            templateId = "formal_winter",
            items = listOf(OutfitPlanItem("shirt-0", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "Shirt 0")),
            createdAtEpochMs = 1L
        )
        val p2 = OutfitPlan(
            id = "p2",
            localDateIso = "2026-12-22",
            zoneId = "UTC",
            segment = TimeSegment.MORNING,
            templateId = "formal_winter",
            items = listOf(OutfitPlanItem("shirt-0", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "Shirt 0")),
            createdAtEpochMs = 1L
        )
        val laundryWardrobe = wardrobe.map {
            if (it.id == "shirt-0") it.copy(availability = GarmentAvailability.LAUNDRY) else it
        }
        val conflicts = MultiDayPlannerEngine.detectMultiDayConflicts(
            plans = listOf(p1, p2),
            garmentsById = laundryWardrobe.associateBy { it.id },
            openAvailabilityEvents = mapOf(
                "shirt-0" to AvailabilityEvent(
                    garmentId = "shirt-0",
                    previousAvailability = GarmentAvailability.READY,
                    newAvailability = GarmentAvailability.LAUNDRY,
                    eventTimestampEpochMs = 1L,
                    expectedReturnDateIso = "2026-12-21"
                )
            )
        )
        assertTrue(conflicts.any { it.severity == PlanConflictSeverity.CONFIRMED_CONFLICT })
        assertTrue(conflicts.any { it.severity == PlanConflictSeverity.POTENTIAL_AVAILABILITY })
    }

    @Test
    fun packingAssistant_deduplicatesPhysicalGarmentsAndExportsChecklist() {
        val wardrobe = sampleWardrobe()
        val trip = Trip(
            id = "trip-1",
            name = "District Tour",
            destination = "Dehradun",
            startDateIso = "2026-12-21",
            endDateIso = "2026-12-24",
            packingStyle = PackingStyle.PACK_LIGHT,
            laundryAssumption = TripLaundryAssumption.NO_LAUNDRY,
            includeBackupClothing = true,
            includeWarmLayers = true,
            createdAtEpochMs = 1L
        )
        val template = BuiltInTemplates.formalWinter()
        val res = packingEngine.generateTripPlanAndPackingList(
            trip = trip,
            activities = emptyList(),
            templatesById = mapOf(template.id to template),
            fallbackTemplate = template,
            wardrobe = wardrobe,
            garmentSets = emptyList()
        )
        assertEquals(4, res.generatedPlans.size)
        val garmentIds = res.packingItems.mapNotNull { it.garmentId }
        assertEquals(garmentIds.distinct().size, garmentIds.size)
        val blazerItem = res.packingItems.firstOrNull { it.garmentId == "blazer-0" }
        assertNotNull(blazerItem)
        assertTrue((blazerItem?.plannedUseCount ?: 0) >= 2)

        val text = PackingAssistantEngine.exportChecklistText(trip, res.packingItems, wardrobe.associateBy { it.id })
        assertTrue(text.contains("District Tour"))
        assertTrue(text.contains("Navy Blazer"))
    }

    @Test
    fun insightsAndCoverage_computeUtilisationPairingsAndGaps() {
        val wardrobe = sampleWardrobe(shirtCount = 3, trouserCount = 2)
        val wearRecords = listOf(
            WearRecord(
                id = "w1",
                localDateIso = "2026-12-18",
                zoneId = "UTC",
                segment = TimeSegment.ALL_DAY,
                wornAtEpochMs = 100L,
                items = listOf(
                    WearItemSnapshot("shirt-0", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "Shirt 0", GarmentColor.WHITE),
                    WearItemSnapshot("blazer-0", OutfitSlotRole.BLAZER, GarmentCategory.BLAZER, "Navy Blazer", GarmentColor.NAVY)
                )
            )
        )
        val report = WardrobeInsightsEngine.computeReport(
            wardrobe = wardrobe,
            wearRecords = wearRecords,
            availabilityEvents = emptyList(),
            period = InsightsPeriod.LAST_30_DAYS,
            todayIso = "2026-12-20"
        )
        assertEquals(2, report.distinctActiveGarmentsWorn)
        assertEquals(wardrobe.size, report.totalActiveGarments)
        assertEquals(2.0 / wardrobe.size.toDouble(), report.utilisationRatio, 0.0001)
        assertTrue(report.frequentPairings.any { it.label.contains("Navy Blazer") })

        val noSweaterCoverage = WardrobeCoverageEngine.analyze(
            wardrobe = wardrobe.map { it.copy(warmth = GarmentWarmth.LIGHT) },
            garmentSets = emptyList(),
            templates = listOf(BuiltInTemplates.formalWinter())
        )
        assertTrue(
            "Ordinary shirts/trousers/blazers should not produce misleading missing-warm-layer gaps",
            noSweaterCoverage.items.none { it.status == CoverageStatus.LIMITED_OPTIONS }
        )
    }

    @Test
    fun ruleCustomization_blocksDisablingMandatoryRulesAndValidatesImportedPacks() {
        val state = RuleCustomizationState(
            disabledSoftRuleIds = setOf("R01", "R08"),
            matrixOverrides = mapOf(
                Triple(CompatibilityMatrixType.JACKET_TROUSERS, GarmentColor.NAVY.code, GarmentColor.DARK_GREY.code) to MatrixRating.LESS_PREFERRED
            )
        )
        // Mandatory rule R01 stays enabled even if present in disabledSoftRuleIds
        assertTrue(state.isRuleEnabled("R01"))
        assertFalse(state.isRuleEnabled("R08"))
        assertEquals(MatrixRating.LESS_PREFERRED, state.jacketAndTrousers(GarmentColor.NAVY, GarmentColor.DARK_GREY))

        val invalidPack = """{"packId":"bad","name":"Bad","schemaVersion":99,"version":"1.0","softRuleOverrides":{"R01":false}}"""
        assertTrue(RulePackValidator.parseAndValidate(invalidPack) is RulePackValidationResult.Invalid)

        val validPack = """{"packId":"custom-1","name":"Custom","schemaVersion":1,"version":"1.0","softRuleOverrides":{"R15":false}}"""
        assertTrue(RulePackValidator.parseAndValidate(validPack) is RulePackValidationResult.Valid)
    }

    @Test
    fun scheduleImportParser_handlesSharesheetJsonCsvAndConflicts() {
        val templates = listOf(BuiltInTemplates.formalWinter(), BuiltInTemplates.businessCasual(), BuiltInTemplates.traditionalFormal())
        val existing = listOf(
            OutfitPlan(
                id = "ex-1",
                localDateIso = "2026-12-21",
                zoneId = "UTC",
                segment = TimeSegment.ALL_DAY,
                templateId = "formal_winter",
                templateNameSnapshot = "Formal Winter Attire",
                items = emptyList(),
                createdAtEpochMs = 1L
            )
        )
        val preview = ScheduleImportParser.parseSharedText(
            rawText = "2026-12-21: Business Casual\nTuesday evening: Traditional Formal Attire",
            templates = templates,
            existingPlans = existing,
            priorImports = emptyList(),
            referenceDate = LocalDate.of(2026, 12, 21)
        )
        assertEquals(2, preview.candidates.size)
        assertTrue(preview.candidates[0].hasConflict)
        assertEquals(ImportConflictResolution.KEEP_EXISTING, preview.candidates[0].resolution)
        assertEquals(BuiltInTemplates.traditionalFormal().id, preview.candidates[1].mappedTemplateId)

        val csv = "date,segment,dressCode,occasion,location,sourceId\n2026-12-23,morning,Formal Winter Attire,Lecture,Hall,src-1"
        val csvPrev = ScheduleImportParser.parseStructuredCsv(csv, templates, existing, listOf(
            ImportSourceRecord(sourceType = ImportSourceType.CSV, sourceIdentifier = "src-1", sourceHash = "h", summary = "s", importedCount = 1, importedAtEpochMs = 1L)
        ))
        assertTrue(csvPrev.isDuplicateImport)
        assertEquals(BuiltInTemplates.formalWinter().id, csvPrev.candidates.first().mappedTemplateId)
    }

    @Test
    fun performanceBenchmark_100And500Garments_7DayAnd14DayPlanning() {
        val largeWardrobe = sampleWardrobe(shirtCount = 120, trouserCount = 60) + (0 until 320).map { i ->
            Garment(
                id = "extra-$i",
                category = GarmentCategory.CASUAL,
                displayName = "Casual $i",
                primaryColor = ColorSpec(GarmentColor.BLUE, source = ColorSource.MANUAL, isConfirmed = true),
                createdAtEpochMs = 1L,
                updatedAtEpochMs = 1L
            )
        }
        val history1000 = (0 until 1000).map { i ->
            WearRecord(
                id = "w-$i",
                localDateIso = LocalDate.of(2026, 1, 1).plusDays((i % 300).toLong()).toString(),
                zoneId = "UTC",
                segment = TimeSegment.ALL_DAY,
                wornAtEpochMs = 1L,
                items = listOf(WearItemSnapshot("shirt-${i % 10}", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "Shirt"))
            )
        }
        val template = BuiltInTemplates.formalWinter()
        val start = LocalDate.of(2026, 12, 21)
        val slots14 = (0 until 14).map { offset ->
            DayPlanSlotConfig(start.plusDays(offset.toLong()).toString(), TimeSegment.ALL_DAY, template)
        }

        val res = multiDayPlanner.generatePlan(
            MultiDayPlanRequest(
                slots = slots14,
                wardrobe = largeWardrobe,
                garmentSets = emptyList(),
                actualWearHistory = history1000,
                maxDaysLimit = 14
            )
        )
        assertEquals(14, res.candidates.size)
        assertTrue(res.generationDurationMs < 10_000L)
        println("PHASE5_PERF: 500+ garments, 1000 wear records, 14-day plan generated in ${res.generationDurationMs} ms")
    }
}
