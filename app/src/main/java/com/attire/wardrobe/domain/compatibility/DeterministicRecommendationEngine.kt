package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.domain.wardrobe.GarmentRoleResolver
import java.util.UUID

/**
 * Pure Kotlin deterministic outfit recommendation engine (Phase 2).
 * Uses lazy backtracking with smallest-pool-first ordering, early hard-constraint
 * pruning, bounded evaluation budget, style-floor prioritisation, and core-item diversity.
 */
class DeterministicRecommendationEngine(
    private val maxEvaluatedCandidates: Int = 4_000
) : OutfitRecommendationEngine {

    override val rulePackMetadata: RulePackMetadata = RulebookCatalog.metadata

    private data class SlotPool(
        val slot: DressCodeSlot,
        val candidates: List<Garment?> // null represents skipping an OPTIONAL slot
    )

    override fun recommend(request: RecommendationRequest): RecommendationResult {
        val weatherEval = WeatherLayerEvaluator.evaluate(
            context = request.context,
            prefs = request.weatherLayerPreferences
        )

        if (!request.automaticTemplateExploration || request.approvedTemplates.size <= 1) {
            val candidateTemplates = if (request.automaticTemplateExploration) {
                WeatherLayerEvaluator.rankTemplatesForContext(
                    requestedTemplate = request.template,
                    approvedTemplates = request.approvedTemplates,
                    context = request.context,
                    weatherEval = weatherEval
                ).ifEmpty { listOf(request.template) }
            } else {
                listOf(request.template)
            }

            var lastFailedResult: RecommendationResult? = null
            for (templateCandidate in candidateTemplates) {
                val result = recommendForTemplate(
                    request = request.copy(template = templateCandidate),
                    weatherEval = weatherEval
                )
                if (result.primaryOutfit != null) {
                    return result
                }
                if (lastFailedResult == null) {
                    lastFailedResult = result
                }
            }
            return lastFailedResult ?: RecommendationResult(
                primaryOutfit = null,
                alternatives = emptyList(),
                diagnostics = listOf(RejectionDiagnostic("R02", "No enabled approved outfit template is available.")),
                weatherUsed = weatherEval.weatherUsed,
                lowStyleConfidence = false,
                resolvedSeason = weatherEval.resolvedSeason,
                recommendedLayers = weatherEval.recommendedLayers,
                requiredLayers = weatherEval.requiredLayers
            )
        }

        // Automatic combination exploration across enabled approved templates (§10.1)
        val candidateTemplates = WeatherLayerEvaluator.rankTemplatesForContext(
            requestedTemplate = request.template,
            approvedTemplates = request.approvedTemplates,
            context = request.context,
            weatherEval = weatherEval
        ).ifEmpty { listOf(request.template) }

        val perTemplateBudget = (request.timeBudgetMs / candidateTemplates.size.coerceAtLeast(1)).coerceAtLeast(120L)
        val allSuccesses = mutableListOf<Pair<DressCodeTemplate, RecommendationResult>>()
        var firstFailure: RecommendationResult? = null
        var anyTimedOut = false

        for (templateCandidate in candidateTemplates) {
            val res = recommendForTemplate(
                request = request.copy(
                    template = templateCandidate,
                    timeBudgetMs = perTemplateBudget
                ),
                weatherEval = weatherEval
            )
            if (res.timedOut) anyTimedOut = true
            if (res.primaryOutfit != null) {
                allSuccesses += templateCandidate to res
            } else if (firstFailure == null) {
                firstFailure = res
            }
        }

        if (allSuccesses.isEmpty()) {
            return firstFailure ?: RecommendationResult(
                primaryOutfit = null,
                alternatives = emptyList(),
                diagnostics = listOf(RejectionDiagnostic("R02", "No enabled approved outfit template is available.")),
                weatherUsed = weatherEval.weatherUsed,
                lowStyleConfidence = false,
                timedOut = anyTimedOut,
                resolvedSeason = weatherEval.resolvedSeason,
                recommendedLayers = weatherEval.recommendedLayers,
                requiredLayers = weatherEval.requiredLayers
            )
        }

        val combinedPool = allSuccesses.flatMap { (_, res) ->
            listOfNotNull(res.primaryOutfit) + res.alternatives
        }.distinctBy { it.outfit.fingerprint() }

        return finalizeRankedSelection(
            allValid = combinedPool,
            request = request,
            weatherEval = weatherEval,
            timedOut = anyTimedOut,
            candidateTemplates = candidateTemplates
        )
    }

    private fun finalizeRankedSelection(
        allValid: List<RankedOutfit>,
        request: RecommendationRequest,
        weatherEval: WeatherLayerEvaluator.Evaluation,
        timedOut: Boolean,
        candidateTemplates: List<DressCodeTemplate>
    ): RecommendationResult {
        val avoidIds = request.context.sessionAvoidRepeatGarmentIds
        val nonExcluded = allValid.filter {
            it.outfit.fingerprint() !in request.context.sessionExcludedOutfitFingerprints
        }
        val basePool = if (nonExcluded.isNotEmpty()) nonExcluded else allValid

        val goodPool = basePool.filter { it.qualityBand != OutfitQualityBand.LOW_CONFIDENCE }
        val effectivePool = when {
            goodPool.isNotEmpty() -> goodPool
            request.allowLowConfidenceFallback -> basePool
            else -> emptyList()
        }

        if (effectivePool.isEmpty()) {
            val onlyLowConfidence = basePool.isNotEmpty()
            return RecommendationResult(
                primaryOutfit = null,
                alternatives = emptyList(),
                diagnostics = listOf(
                    RejectionDiagnostic(
                        "R40",
                        if (onlyLowConfidence) {
                            "Only less-preferred combinations are currently available. You can show less preferred combinations or adjust your wardrobe."
                        } else {
                            "No more suitable alternatives found. Try changing the combination or unlocking a garment."
                        }
                    )
                ),
                weatherUsed = weatherEval.weatherUsed,
                lowStyleConfidence = onlyLowConfidence,
                hasOnlyLowConfidenceOutfits = onlyLowConfidence,
                timedOut = timedOut,
                exhaustedAllAlternatives = !timedOut && nonExcluded.isEmpty() && allValid.isNotEmpty(),
                resolvedSeason = weatherEval.resolvedSeason,
                selectedTemplateId = request.template.id,
                selectedTemplateName = request.template.name,
                recommendedLayers = weatherEval.recommendedLayers,
                requiredLayers = weatherEval.requiredLayers,
                appearanceReminders = academyRemindersFor(request.template)
            )
        }

        val sorted = effectivePool.sortedWith(
            compareBy<RankedOutfit> { it.qualityBand == OutfitQualityBand.LOW_CONFIDENCE }
                .thenBy { candidate ->
                    if (avoidIds.isEmpty()) 0
                    else candidate.outfit.items.count { it.garmentId in avoidIds }
                }
                .thenByDescending { it.totalScore }
                .thenBy { it.outfit.fingerprint() }
        )

        val primaryRaw = selectQualityControlledPrimary(sorted, request)
        val isVariedPick = primaryRaw.totalScore + 0.01 < sorted.first().totalScore &&
            primaryRaw.outfit.items.none { it.garmentId in avoidIds }
        val primary = if (isVariedPick) {
            primaryRaw.copy(
                explanations = (listOf("Selected for wardrobe variety and rotation among your recommended combinations.") + primaryRaw.explanations)
                    .distinct()
                    .take(4)
            )
        } else {
            primaryRaw
        }

        val chosenTemplate = candidateTemplates.firstOrNull { it.id == primary.outfit.templateId } ?: request.template
        val alternativePool = sorted.filter {
            it.outfit.fingerprint() != primary.outfit.fingerprint() &&
                (request.allowLowConfidenceFallback || it.qualityBand != OutfitQualityBand.LOW_CONFIDENCE)
        }
        val alternatives = selectDiverseAlternatives(
            primary = primary,
            sortedCandidates = alternativePool,
            maxAlternatives = (request.maxAlternatives - 1).coerceAtLeast(0)
        )
        val exhausted = !timedOut && nonExcluded.isEmpty() && allValid.isNotEmpty()
        return RecommendationResult(
            primaryOutfit = primary,
            alternatives = alternatives,
            diagnostics = if (timedOut) listOf(RejectionDiagnostic("R40", "Search stopped early due to time budget; showing best found.")) else emptyList(),
            weatherUsed = primary.componentScores.weather != null,
            lowStyleConfidence = primary.qualityBand == OutfitQualityBand.LOW_CONFIDENCE,
            hasOnlyLowConfidenceOutfits = false,
            timedOut = timedOut,
            exhaustedAllAlternatives = exhausted,
            resolvedSeason = weatherEval.resolvedSeason,
            selectedTemplateId = chosenTemplate.id,
            selectedTemplateName = chosenTemplate.name,
            recommendedLayers = weatherEval.recommendedLayers,
            requiredLayers = weatherEval.requiredLayers,
            appearanceReminders = academyRemindersFor(chosenTemplate)
        )
    }

    private fun selectQualityControlledPrimary(
        sorted: List<RankedOutfit>,
        request: RecommendationRequest
    ): RankedOutfit {
        if (sorted.size <= 1 || request.recommendationStyle == RecommendationStyle.CONSISTENT) {
            return sorted.first()
        }
        val avoidIds = request.context.sessionAvoidRepeatGarmentIds
        val minAvoidCount = if (avoidIds.isEmpty()) 0 else sorted.minOf { c ->
            c.outfit.items.count { it.garmentId in avoidIds }
        }
        val eligibleTier = sorted.filter { c ->
            avoidIds.isEmpty() || c.outfit.items.count { it.garmentId in avoidIds } == minAvoidCount
        }.ifEmpty { sorted }

        val topBand = eligibleTier.first().qualityBand
        val coreRoles = setOf(
            OutfitSlotRole.SHIRT,
            OutfitSlotRole.TRADITIONAL_TOP,
            OutfitSlotRole.TROUSERS,
            OutfitSlotRole.SUIT_TROUSERS,
            OutfitSlotRole.TRADITIONAL_BOTTOM,
            OutfitSlotRole.COMPLETE_SUIT,
            OutfitSlotRole.BLAZER,
            OutfitSlotRole.SUIT_JACKET,
            OutfitSlotRole.NEHRU_JACKET,
            OutfitSlotRole.WAISTCOAT,
            OutfitSlotRole.TRADITIONAL_JACKET,
            OutfitSlotRole.TIE
        )
        val bandCandidates = eligibleTier
            .filter { it.qualityBand == topBand }
            .distinctBy { ranked ->
                val coreKey = ranked.outfit.items
                    .filter { it.role in coreRoles }
                    .sortedBy { it.role.name }
                    .joinToString("|") { "${it.role.name}:${it.garmentId}" }
                "${ranked.outfit.templateId}::$coreKey"
            }
        val topScore = bandCandidates.first().totalScore
        val topRotation = bandCandidates.first().componentScores.rotation

        val scoreWindow = when (request.recommendationStyle) {
            RecommendationStyle.CONSISTENT -> 0.0
            RecommendationStyle.BALANCED -> 6.0
            RecommendationStyle.VARIED -> 16.0
        }
        val maxWindowSize = when (request.recommendationStyle) {
            RecommendationStyle.CONSISTENT -> 1
            RecommendationStyle.BALANCED -> 6
            RecommendationStyle.VARIED -> 10
        }

        val window = bandCandidates
            .filter {
                it.totalScore >= topScore - scoreWindow &&
                    (request.recommendationStyle != RecommendationStyle.BALANCED ||
                        it.componentScores.rotation >= topRotation - 15.0)
            }
            .let { list ->
                if (request.recommendationStyle == RecommendationStyle.VARIED) {
                    list.sortedWith(
                        compareByDescending<RankedOutfit> { it.componentScores.rotation }
                            .thenByDescending { it.totalScore }
                            .thenBy { it.outfit.fingerprint() }
                    )
                } else {
                    list
                }
            }
            .take(maxWindowSize)

        if (window.size <= 1) return bandCandidates.first()

        // Deterministic seeded selection across dates & exploration sessions
        val seedBase = request.context.localDateIso.hashCode() * 31 +
            request.context.sessionExcludedOutfitFingerprints.size * 17 +
            request.diversitySeed
        val index = kotlin.math.abs(seedBase) % window.size
        return window[index]
    }

    private fun recommendForTemplate(
        request: RecommendationRequest,
        weatherEval: WeatherLayerEvaluator.Evaluation
    ): RecommendationResult {
        val prep = HardConstraintEvaluator.prepareEligiblePools(
            wardrobe = request.wardrobe,
            sets = request.garmentSets,
            template = request.template,
            context = request.context,
            feedback = request.feedback,
            requiredWeatherLayers = weatherEval.requiredLayers
        )

        val mandatoryDiagnostics = prep.diagnostics.filter {
            it.ruleId in setOf("R01", "R02", "R03", "R04", "R06", "R07", "W_LAYER")
        }
        val isSuitTemplate = GarmentRoleResolver.isMatchingSuitTemplate(request.template)
        val hasCompleteSuits = isSuitTemplate && prep.eligibleByRole[OutfitSlotRole.COMPLETE_SUIT].orEmpty().isNotEmpty()
        val missingMandatorySlot = request.template.slots.any { slot ->
            val coveredByCompleteSuit = hasCompleteSuits &&
                (slot.role == OutfitSlotRole.SUIT_JACKET || slot.role == OutfitSlotRole.SUIT_TROUSERS)
            (slot.requirement == SlotRequirement.MANDATORY || slot.role in weatherEval.requiredLayers) &&
                !coveredByCompleteSuit &&
                prep.eligibleByRole[slot.role].orEmpty().isEmpty()
        }

        if (missingMandatorySlot || mandatoryDiagnostics.isNotEmpty()) {
            return RecommendationResult(
                primaryOutfit = null,
                alternatives = emptyList(),
                diagnostics = prep.diagnostics.distinctBy { "${it.ruleId}:${it.reason}" },
                weatherUsed = weatherEval.weatherUsed,
                lowStyleConfidence = false,
                timedOut = false,
                resolvedSeason = weatherEval.resolvedSeason,
                selectedTemplateId = request.template.id,
                selectedTemplateName = request.template.name,
                recommendedLayers = weatherEval.recommendedLayers,
                requiredLayers = weatherEval.requiredLayers,
                appearanceReminders = academyRemindersFor(request.template)
            )
        }

        val historySnapshot = HistoryAndPreferenceEvaluator.buildSnapshot(
            wardrobe = request.wardrobe,
            wearHistory = request.wearHistory,
            feedback = request.feedback,
            favouriteOutfits = request.favouriteOutfits,
            context = request.context,
            rotationConfig = request.rotationConfig,
            preferenceLearningEnabled = request.preferenceLearningEnabled
        )
        val slotPoolBranches: List<List<SlotPool>> = buildSuitAwareBranches(
            request = request,
            prep = prep,
            weatherEval = weatherEval,
            historySnapshot = historySnapshot,
            widened = false
        )
        val deadlineNanos = System.nanoTime() + request.timeBudgetMs.coerceAtLeast(50L) * 1_000_000L

        val countersByGarmentId = if (request.reusabilityConfig.enabled) {
            ReusabilityEvaluator.computeAllCounters(
                garmentIds = request.wardrobe.map { it.id },
                wearRecords = request.wearHistory,
                maintenanceEvents = request.maintenanceEvents
            )
        } else {
            emptyMap()
        }
        val reusabilityDiagnostics = mutableListOf<String>()
        val validRanked = ArrayList<RankedOutfit>()
        var evaluatedCount = 0
        var timedOut = false

        fun runBacktrackingForBranch(slotPools: List<SlotPool>) {
            val currentAssignments = LinkedHashMap<OutfitSlotRole, Garment>()
            val usedGarmentIds = HashSet<String>()

            fun backtrack(slotIndex: Int) {
                if (timedOut) return
                if (evaluatedCount >= maxEvaluatedCandidates || System.nanoTime() >= deadlineNanos) {
                    timedOut = true
                    return
                }

                if (slotIndex == slotPools.size) {
                    val hardFailures = HardConstraintEvaluator.validateAssignment(
                        assignments = currentAssignments,
                        template = request.template,
                        context = request.context,
                        setById = prep.setById,
                        blockedPairs = prep.blockedPairs,
                        requiredWeatherLayers = weatherEval.requiredLayers
                    )
                    if (hardFailures.isNotEmpty()) return

                    val reuseResult = ReusabilityEvaluator.evaluateCombinationSoft(
                        assignments = currentAssignments,
                        countersByGarmentId = countersByGarmentId,
                        overcoatRemovedIndoors = request.context.overcoatRemovedIndoors,
                        config = request.reusabilityConfig
                    )

                    evaluatedCount++
                    val eval = StyleAndWeatherEvaluator.evaluate(
                        assignments = currentAssignments,
                        context = request.context,
                        weights = request.weights,
                        historySnapshot = historySnapshot,
                        ruleCustomization = request.ruleCustomization,
                        dressCodeKind = request.template.dressCodeKind
                    )
                    val adjustedScore = (eval.totalScore - reuseResult.softPenalty).coerceIn(0.0, 100.0)
                    val items = currentAssignments.entries.map { (role, garment) ->
                        OutfitItem(
                            garmentId = garment.id,
                            role = role,
                            displayNameSnapshot = garment.displayName,
                            primaryColorSnapshot = garment.primaryColor.color
                        )
                    }
                    val outfit = Outfit(
                        id = UUID.nameUUIDFromBytes(
                            items.sortedBy { it.role.code }.joinToString("|") { "${it.role.code}:${it.garmentId}" }.toByteArray()
                        ).toString(),
                        templateId = request.template.id,
                        templateVersion = request.template.version,
                        source = OutfitSource.ENGINE_RECOMMENDED,
                        items = items,
                        scoreSnapshot = adjustedScore,
                        rulePackVersion = rulePackMetadata.version,
                        isCompliantWithTemplate = true,
                        createdAtEpochMs = 0L
                    )
                    validRanked += RankedOutfit(
                        outfit = outfit,
                        totalScore = adjustedScore,
                        componentScores = eval.componentScores,
                        explanations = (weatherEval.explanations + eval.explanations).distinct(),
                        warnings = eval.warnings + reuseResult.warnings,
                        triggeredRuleIds = eval.triggeredRuleIds
                    )
                    return
                }

                val pool = slotPools[slotIndex]
                for (candidate in pool.candidates) {
                    if (timedOut) return

                    if (candidate == null) {
                        backtrack(slotIndex + 1)
                        continue
                    }

                    // R05: No duplicate physical garment
                    if (candidate.id in usedGarmentIds) continue

                    // R06: Early pairing block pruning against already-chosen items
                    if (usedGarmentIds.any { existingId -> (existingId to candidate.id) in prep.blockedPairs }) {
                        continue
                    }

                    // R04: Early matching-set pruning for suit jacket & trousers
                    if (!isCompatibleWithAssignedSet(pool.slot, candidate, currentAssignments, prep.setById, request.template.requiresMatchingSet)) {
                        continue
                    }

                    currentAssignments[pool.slot.role] = candidate
                    usedGarmentIds += candidate.id
                    backtrack(slotIndex + 1)
                    usedGarmentIds -= candidate.id
                    currentAssignments.remove(pool.slot.role)
                }
            }

            backtrack(0)
        }

        for (branch in slotPoolBranches) {
            runBacktrackingForBranch(branch)
        }

        // Progressive widening (§9.2): if initial shortlist yielded no valid outfit and budget remains, widen pools
        if (validRanked.isEmpty() && !timedOut) {
            val widenedBranches = buildSuitAwareBranches(
                request = request,
                prep = prep,
                weatherEval = weatherEval,
                historySnapshot = historySnapshot,
                widened = true
            )
            for (branch in widenedBranches) {
                runBacktrackingForBranch(branch)
            }
        }

        if (validRanked.isEmpty()) {
            val noOutfitDiagnostics = if (reusabilityDiagnostics.isNotEmpty()) {
                reusabilityDiagnostics.distinct().take(4).map { RejectionDiagnostic("REUSE", it) }
            } else {
                listOf(
                    RejectionDiagnostic(
                        "R40",
                        if (timedOut) {
                            "Search budget reached before finding a valid outfit."
                        } else {
                            "No valid outfit satisfies all template, lock, and matching-set constraints."
                        }
                    )
                )
            }
            return RecommendationResult(
                primaryOutfit = null,
                alternatives = emptyList(),
                diagnostics = noOutfitDiagnostics,
                weatherUsed = weatherEval.weatherUsed,
                lowStyleConfidence = false,
                timedOut = timedOut,
                resolvedSeason = weatherEval.resolvedSeason,
                selectedTemplateId = request.template.id,
                selectedTemplateName = request.template.name,
                recommendedLayers = weatherEval.recommendedLayers,
                requiredLayers = weatherEval.requiredLayers,
                appearanceReminders = academyRemindersFor(request.template)
            )
        }

        return finalizeRankedSelection(
            allValid = validRanked,
            request = request,
            weatherEval = weatherEval,
            timedOut = timedOut,
            candidateTemplates = listOf(request.template)
        )
    }

    private fun academyRemindersFor(template: DressCodeTemplate): List<String> =
        if (template.dressCodeKind.isAcademyProfile) {
            listOf(
                "Academy ID card displayed",
                "Ironed clothes",
                "Polished formal shoes",
                "Appropriate dark socks"
            )
        } else {
            emptyList()
        }

    private fun buildSuitAwareBranches(
        request: RecommendationRequest,
        prep: HardConstraintEvaluator.EligibilityResult,
        weatherEval: WeatherLayerEvaluator.Evaluation,
        historySnapshot: HistoryAndPreferenceEvaluator.HistorySnapshot,
        widened: Boolean
    ): List<List<SlotPool>> {
        if (!GarmentRoleResolver.isMatchingSuitTemplate(request.template)) {
            return listOf(buildOrderedSlotPools(request, prep, weatherEval, historySnapshot, widened, useCompleteSuit = false))
        }
        val branches = mutableListOf<List<SlotPool>>()
        if (prep.eligibleByRole[OutfitSlotRole.COMPLETE_SUIT].orEmpty().isNotEmpty()) {
            branches += buildOrderedSlotPools(request, prep, weatherEval, historySnapshot, widened, useCompleteSuit = true)
        }
        if (prep.eligibleByRole[OutfitSlotRole.SUIT_JACKET].orEmpty().isNotEmpty() &&
            prep.eligibleByRole[OutfitSlotRole.SUIT_TROUSERS].orEmpty().isNotEmpty()
        ) {
            branches += buildOrderedSlotPools(request, prep, weatherEval, historySnapshot, widened, useCompleteSuit = false)
        }
        return branches
    }

    private fun buildOrderedSlotPools(
        request: RecommendationRequest,
        prep: HardConstraintEvaluator.EligibilityResult,
        weatherEval: WeatherLayerEvaluator.Evaluation,
        historySnapshot: HistoryAndPreferenceEvaluator.HistorySnapshot,
        widened: Boolean = false,
        useCompleteSuit: Boolean = false
    ): List<SlotPool> {
        val lockedIds = request.context.lockedGarmentIds
        val avoidIds = request.context.sessionAvoidRepeatGarmentIds
        val baseSlots = request.template.slots.filter { it.requirement != SlotRequirement.PROHIBITED }
        val activeSlots = if (useCompleteSuit) {
            listOf(
                DressCodeSlot(
                    role = OutfitSlotRole.COMPLETE_SUIT,
                    allowedCategories = setOf(com.attire.wardrobe.core.model.GarmentCategory.SUIT),
                    requirement = SlotRequirement.MANDATORY,
                    requiresMatchingSet = true
                )
            ) + baseSlots.filter {
                it.role != OutfitSlotRole.SUIT_JACKET && it.role != OutfitSlotRole.SUIT_TROUSERS
            }
        } else {
            baseSlots
        }

        val rawPools = activeSlots.map { slot ->
            val eligible = prep.eligibleByRole[slot.role].orEmpty()
                .sortedWith(
                    compareBy<Garment> { it.id in avoidIds }
                        .thenBy { historySnapshot.lastWornDateByGarment[it.id] ?: java.time.LocalDate.MIN }
                        .thenByDescending { it.isFavourite }
                        .thenBy { it.id }
                )

            // If a locked garment fits this slot and isn't already forced elsewhere, restrict to it
            val lockedForSlot = eligible.filter { it.id in lockedIds }
            val bounded = if (lockedForSlot.isNotEmpty()) {
                lockedForSlot
            } else if (widened) {
                eligible
            } else if (slot.requirement == SlotRequirement.OPTIONAL && eligible.size > 12) {
                eligible.take(12)
            } else if (eligible.size > 24) {
                eligible.take(24)
            } else {
                eligible
            }

            val isWeatherRequired = slot.role in weatherEval.requiredLayers
            val candidates: List<Garment?> = if (slot.requirement == SlotRequirement.OPTIONAL && lockedForSlot.isEmpty() && !isWeatherRequired) {
                val preferLayerFirst = request.context.layeringPreference != LayeringPreference.MINIMAL &&
                    slot.role in weatherEval.recommendedLayers
                if (preferLayerFirst) {
                    bounded + null
                } else {
                    listOf(null) + bounded
                }
            } else {
                bounded
            }

            SlotPool(slot = slot, candidates = candidates)
        }

        // Smallest / most restrictive pools first, mandatory before optional
        return rawPools.sortedWith(
            compareBy<SlotPool> { it.slot.requirement != SlotRequirement.MANDATORY }
                .thenBy { it.candidates.size }
                .thenBy { it.slot.role.code }
        )
    }

    private fun isCompatibleWithAssignedSet(
        slot: DressCodeSlot,
        candidate: Garment,
        assigned: Map<OutfitSlotRole, Garment>,
        setById: Map<String, GarmentSet>,
        templateRequiresMatchingSet: Boolean
    ): Boolean {
        val needsSet = slot.requiresMatchingSet || templateRequiresMatchingSet
        if (needsSet && slot.role == OutfitSlotRole.SUIT_TROUSERS) {
            val jacket = assigned[OutfitSlotRole.SUIT_JACKET] ?: assigned[OutfitSlotRole.BLAZER]
            if (jacket != null && (candidate.setId == null || candidate.setId != jacket.setId)) {
                return false
            }
        }
        if (needsSet && slot.role == OutfitSlotRole.SUIT_JACKET) {
            val trousers = assigned[OutfitSlotRole.SUIT_TROUSERS] ?: assigned[OutfitSlotRole.TROUSERS]
            if (trousers != null && (candidate.setId == null || candidate.setId != trousers.setId)) {
                return false
            }
        }
        val setId = candidate.setId
        if (setId != null) {
            val set = setById[setId]
            if (set != null && set.standalonePolicy == SetStandalonePolicy.LINKED_ONLY) {
                // If another member of a different set is already assigned in a suit role, skip
                val conflicting = assigned.values.any { other ->
                    other.setId != null && other.setId != setId &&
                        setById[other.setId]?.standalonePolicy == SetStandalonePolicy.LINKED_ONLY &&
                        other.category == candidate.category
                }
                if (conflicting) return false
            }
        }
        return true
    }

    private fun selectDiverseAlternatives(
        primary: RankedOutfit,
        sortedCandidates: List<RankedOutfit>,
        maxAlternatives: Int
    ): List<RankedOutfit> {
        if (maxAlternatives <= 0 || sortedCandidates.isEmpty()) return emptyList()

        val selected = mutableListOf(primary)
        val alternatives = mutableListOf<RankedOutfit>()

        for (candidate in sortedCandidates) {
            if (alternatives.size >= maxAlternatives) break
            val tooSimilar = selected.any { existing ->
                coreOverlapRatio(existing.outfit, candidate.outfit) >= 0.85
            }
            if (!tooSimilar) {
                alternatives += candidate
                selected += candidate
            }
        }
        return alternatives
    }

    private fun coreOverlapRatio(a: Outfit, b: Outfit): Double {
        val coreRoles = setOf(
            OutfitSlotRole.SHIRT,
            OutfitSlotRole.TROUSERS,
            OutfitSlotRole.SUIT_TROUSERS,
            OutfitSlotRole.BLAZER,
            OutfitSlotRole.COMPLETE_SUIT,
            OutfitSlotRole.SUIT_JACKET,
            OutfitSlotRole.NEHRU_JACKET,
            OutfitSlotRole.TIE,
            OutfitSlotRole.OVERCOAT,
            OutfitSlotRole.TRADITIONAL_TOP,
            OutfitSlotRole.TRADITIONAL_BOTTOM
        )
        val coreA = a.items.filter { it.role in coreRoles }.map { it.garmentId }.toSet()
        val coreB = b.items.filter { it.role in coreRoles }.map { it.garmentId }.toSet()
        if (coreA.isEmpty() || coreB.isEmpty()) return 0.0
        val intersection = coreA.intersect(coreB).size.toDouble()
        val union = maxOf(coreA.size, coreB.size).toDouble()
        return intersection / union
    }
}
