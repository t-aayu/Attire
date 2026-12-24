package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FeedbackReason
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.WearRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure Kotlin Phase 3 evaluator for:
 * - R34–R35: Category-based garment rotation
 * - R36: Historical outfit novelty
 * - R37–R38: Bounded local preference learning
 *
 * Precomputes a bounded [HistorySnapshot] once per recommendation request so candidate
 * evaluation remains O(outfit_size) without scanning history per candidate.
 */
object HistoryAndPreferenceEvaluator {

    private val CORE_ROLES = setOf(
        OutfitSlotRole.SHIRT,
        OutfitSlotRole.TROUSERS,
        OutfitSlotRole.BLAZER,
        OutfitSlotRole.COMPLETE_SUIT,
        OutfitSlotRole.SUIT_JACKET,
        OutfitSlotRole.SUIT_TROUSERS,
        OutfitSlotRole.TIE,
        OutfitSlotRole.SWEATER,
        OutfitSlotRole.WAISTCOAT,
        OutfitSlotRole.OVERCOAT,
        OutfitSlotRole.TRADITIONAL_TOP,
        OutfitSlotRole.TRADITIONAL_BOTTOM,
        OutfitSlotRole.TRADITIONAL_JACKET
    )

    private val ACCESSORY_ROLES = setOf(
        OutfitSlotRole.SHOES,
        OutfitSlotRole.BELT,
        OutfitSlotRole.SOCKS,
        OutfitSlotRole.ACCESSORY,
        OutfitSlotRole.OTHER
    )

    data class HistorySnapshot(
        val targetDate: LocalDate,
        val hasAnyWearHistory: Boolean,
        val lastWornDateByGarment: Map<String, LocalDate>,
        val lastWornDateByCoreFingerprint: Map<String, LocalDate>,
        val favouriteCoreFingerprints: Set<String>,
        val outfitFeedbackDeltas: Map<String, Double>,
        val garmentPairDeltas: Map<Pair<String, String>, Double>,
        val colourPairDeltas: Map<Pair<String, String>, Double>,
        val laundryUnavailableCount: Int,
        val rotationConfig: RotationConfig,
        val preferenceLearningEnabled: Boolean
    )

    data class HistoryEvaluationResult(
        val rotationScore: Double,
        val noveltyScore: Double,
        val preferenceScore: Double,
        val explanations: List<String>,
        val triggeredRules: List<String>
    )

    fun buildSnapshot(
        wardrobe: List<Garment>,
        wearHistory: List<WearRecord>,
        feedback: List<OutfitFeedback>,
        favouriteOutfits: List<FavouriteOutfit>,
        context: OutfitContext,
        rotationConfig: RotationConfig,
        preferenceLearningEnabled: Boolean
    ): HistorySnapshot {
        val targetDate = runCatching { LocalDate.parse(context.localDateIso) }
            .getOrElse { LocalDate.now() }

        val lastWornByGarment = HashMap<String, LocalDate>()
        val lastWornByFingerprint = HashMap<String, LocalDate>()

        for (record in wearHistory) {
            val wearDate = runCatching { LocalDate.parse(record.localDateIso) }.getOrNull() ?: continue
            if (wearDate.isAfter(targetDate)) continue

            for (item in record.items) {
                val existing = lastWornByGarment[item.garmentId]
                if (existing == null || wearDate.isAfter(existing)) {
                    lastWornByGarment[item.garmentId] = wearDate
                }
            }

            val fp = record.coreFingerprint()
            if (fp.isNotBlank()) {
                val existingFp = lastWornByFingerprint[fp]
                if (existingFp == null || wearDate.isAfter(existingFp)) {
                    lastWornByFingerprint[fp] = wearDate
                }
            }
        }

        val favFingerprints = favouriteOutfits.map { fav ->
            coreFingerprintFromItems(fav.items.map { it.role to it.garmentId })
        }.filter { it.isNotBlank() }.toSet()

        val outfitDeltas = HashMap<String, Double>()
        val pairDeltas = HashMap<Pair<String, String>, Double>()
        val colourPairEvidence = HashMap<Pair<String, String>, MutableList<Double>>()
        val garmentById = wardrobe.associateBy { it.id }

        if (preferenceLearningEnabled) {
            for (fb in feedback) {
                if (fb.type == FeedbackType.PAIRING_BLOCK) continue
                // Context-aware scoping: if feedback was tied to a specific template, only apply to that template
                if (fb.contextTemplateId != null && fb.contextTemplateId != context.templateId) continue
                // Weather/fit dislikes must not become permanent colour/style penalties
                val isWeatherOrFitOnly = fb.reason in setOf(
                    FeedbackReason.TOO_WARM,
                    FeedbackReason.TOO_COLD,
                    FeedbackReason.WARMTH,
                    FeedbackReason.FIT
                )
                val baseDelta = when (fb.type) {
                    FeedbackType.LIKE -> 10.0
                    FeedbackType.DISLIKE -> if (isWeatherOrFitOnly) -3.0 else -10.0
                    FeedbackType.PAIRING_BLOCK -> 0.0
                }
                outfitDeltas[fb.targetKey] = ((outfitDeltas[fb.targetKey] ?: 0.0) + baseDelta)
                    .coerceIn(-20.0, 20.0)

                val ids = fb.garmentIds.distinct().sorted()
                if (ids.size >= 2 && !isWeatherOrFitOnly) {
                    val pairDelta = if (fb.type == FeedbackType.LIKE) 5.0 else -6.0
                    for (i in ids.indices) {
                        for (j in i + 1 until ids.size) {
                            val key = ids[i] to ids[j]
                            pairDeltas[key] = ((pairDeltas[key] ?: 0.0) + pairDelta)
                                .coerceIn(-15.0, 15.0)

                            val g1 = garmentById[ids[i]]
                            val g2 = garmentById[ids[j]]
                            if (g1 != null && g2 != null &&
                                g1.primaryColor.color != GarmentColor.UNKNOWN &&
                                g2.primaryColor.color != GarmentColor.UNKNOWN
                            ) {
                                val cKey = listOf(g1.primaryColor.color.code, g2.primaryColor.color.code)
                                    .sorted()
                                    .let { it[0] to it[1] }
                                colourPairEvidence.getOrPut(cKey) { mutableListOf() }.add(pairDelta)
                            }
                        }
                    }
                }
            }
        }

        // Minimum evidence requirement (>= 2 distinct signals) before broad colour pair generalisation
        val colourDeltas = colourPairEvidence
            .filterValues { it.size >= 2 }
            .mapValues { (_, values) -> values.average().coerceIn(-8.0, 8.0) }

        val laundryCount = wardrobe.count {
            it.archivedAtEpochMs == null &&
                (it.availability == GarmentAvailability.LAUNDRY ||
                    it.availability == GarmentAvailability.DRY_CLEANING)
        }

        return HistorySnapshot(
            targetDate = targetDate,
            hasAnyWearHistory = lastWornByGarment.isNotEmpty(),
            lastWornDateByGarment = lastWornByGarment,
            lastWornDateByCoreFingerprint = lastWornByFingerprint,
            favouriteCoreFingerprints = favFingerprints,
            outfitFeedbackDeltas = outfitDeltas,
            garmentPairDeltas = pairDeltas,
            colourPairDeltas = colourDeltas,
            laundryUnavailableCount = laundryCount,
            rotationConfig = rotationConfig,
            preferenceLearningEnabled = preferenceLearningEnabled
        )
    }

    fun evaluate(
        assignments: Map<OutfitSlotRole, Garment>,
        snapshot: HistorySnapshot
    ): HistoryEvaluationResult {
        val triggered = mutableListOf<String>()
        val explanations = mutableListOf<String>()

        // --- 1. Rotation Score (R34–R35) ---
        val rotationScore = if (!snapshot.rotationConfig.isEnabled) {
            50.0
        } else {
            val applicableScores = mutableListOf<Double>()
            var staleHighlightGarment: Garment? = null
            var recentGarmentWarningCandidate: Garment? = null

            for ((role, garment) in assignments) {
                if (role in ACCESSORY_ROLES) {
                    triggered += "R35"
                    continue
                }
                val desiredInterval = snapshot.rotationConfig.desiredIntervalDays(garment.category)
                if (desiredInterval == null || desiredInterval <= 0) {
                    triggered += "R35"
                    continue
                }
                triggered += "R34"
                val lastWorn = snapshot.lastWornDateByGarment[garment.id]
                val recency = if (lastWorn == null) {
                    if (snapshot.hasAnyWearHistory && staleHighlightGarment == null) {
                        staleHighlightGarment = garment
                    }
                    100.0
                } else {
                    val elapsedDays = ChronoUnit.DAYS.between(lastWorn, snapshot.targetDate).coerceAtLeast(0L)
                    if (elapsedDays >= 7 && staleHighlightGarment == null) {
                        staleHighlightGarment = garment
                    }
                    if (elapsedDays <= 1 && recentGarmentWarningCandidate == null) {
                        recentGarmentWarningCandidate = garment
                    }
                    ((100.0 * elapsedDays.toDouble()) / desiredInterval.toDouble()).coerceIn(0.0, 100.0)
                }
                applicableScores += recency
            }

            if (staleHighlightGarment != null) {
                explanations += "${staleHighlightGarment.displayName} has not been worn recently."
            } else if (recentGarmentWarningCandidate != null) {
                explanations += "${recentGarmentWarningCandidate.displayName} was worn recently but remains the best available option."
            }

            if (applicableScores.isEmpty()) {
                50.0
            } else {
                val avg = applicableScores.average()
                val minRecency = applicableScores.min()
                (avg * 0.65 + minRecency * 0.35).coerceIn(0.0, 100.0)
            }
        }

        // --- 2. Historical Novelty Score (R36) ---
        val coreFp = coreFingerprintFromItems(assignments.entries.map { it.key to it.value.id })
        val lastExactWorn = snapshot.lastWornDateByCoreFingerprint[coreFp]
        val noveltyScore = if (lastExactWorn == null) {
            if (snapshot.hasAnyWearHistory) {
                triggered += "R36"
                explanations += "Avoids repeating a recently worn combination."
            }
            if (snapshot.hasAnyWearHistory) 100.0 else 50.0
        } else {
            triggered += "R36"
            val elapsed = ChronoUnit.DAYS.between(lastExactWorn, snapshot.targetDate).coerceAtLeast(0L)
            when {
                elapsed >= 7L -> {
                    explanations += "Avoids repeating a recently worn combination."
                    100.0
                }
                elapsed in 3L..6L -> 65.0
                else -> 25.0
            }
        }

        // --- 3. Personal Preferences Score (R37–R38) ---
        var prefScore = 50.0
        val favCount = assignments.values.count { it.isFavourite }
        if (favCount > 0) {
            prefScore += (favCount * 8.0).coerceAtMost(20.0)
            triggered += "R37"
        }
        if (coreFp in snapshot.favouriteCoreFingerprints) {
            prefScore += 12.0
            triggered += "R37"
            explanations += "Matches one of your saved favourite outfits."
        }

        if (snapshot.preferenceLearningEnabled) {
            val outfitDelta = snapshot.outfitFeedbackDeltas[coreFp] ?: 0.0
            prefScore += outfitDelta

            val sortedGarments = assignments.values.distinctBy { it.id }.sortedBy { it.id }
            var pairSum = 0.0
            var colourSum = 0.0
            for (i in sortedGarments.indices) {
                for (j in i + 1 until sortedGarments.size) {
                    val g1 = sortedGarments[i]
                    val g2 = sortedGarments[j]
                    pairSum += snapshot.garmentPairDeltas[g1.id to g2.id] ?: 0.0
                    val cKey = listOf(g1.primaryColor.color.code, g2.primaryColor.color.code)
                        .sorted()
                        .let { it[0] to it[1] }
                    colourSum += snapshot.colourPairDeltas[cKey] ?: 0.0
                }
            }
            prefScore += pairSum.coerceIn(-15.0, 15.0)
            prefScore += colourSum.coerceIn(-8.0, 8.0)
            if (outfitDelta > 0.0 || pairSum > 0.0) {
                triggered += "R37"
            }
        }

        if (snapshot.laundryUnavailableCount > 0) {
            explanations += "Other wardrobe items are currently in laundry or dry cleaning."
        }

        return HistoryEvaluationResult(
            rotationScore = rotationScore.coerceIn(0.0, 100.0),
            noveltyScore = noveltyScore.coerceIn(0.0, 100.0),
            preferenceScore = prefScore.coerceIn(0.0, 100.0),
            explanations = explanations.distinct(),
            triggeredRules = triggered.distinct()
        )
    }

    fun coreFingerprintFromItems(items: List<Pair<OutfitSlotRole, String>>): String {
        val coreItems = items.filter { (role, _) -> role in CORE_ROLES }
        val target = if (coreItems.isNotEmpty()) coreItems else items
        return target
            .sortedWith(compareBy({ it.first.code }, { it.second }))
            .joinToString("|") { "${it.first.code}:${it.second}" }
    }
}
