package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.ScoringWeights
import com.attire.wardrobe.domain.compatibility.HardConstraintEvaluator
import com.attire.wardrobe.domain.compatibility.RejectionDiagnostic
import com.attire.wardrobe.domain.compatibility.RulebookCatalog
import com.attire.wardrobe.domain.compatibility.StyleAndWeatherEvaluator
import com.attire.wardrobe.domain.wardrobe.GarmentRoleResolver
import java.util.UUID

data class SwapOption(
    val garment: Garment,
    val resultingScore: Double,
    val scoreDelta: Double,
    val explanation: String,
    val requiresLinkedSetChange: Boolean = false
)

data class ManualOutfitValidationResult(
    val isCompliant: Boolean,
    val hardViolations: List<RejectionDiagnostic>,
    val evaluation: StyleAndWeatherEvaluator.EvaluationOutput
)

/**
 * Pure Kotlin engine supporting Phase 2 component swap and Manual Outfit Builder validation.
 */
class OutfitInteractionEngine {

    fun validateManualOutfit(
        assignments: Map<OutfitSlotRole, Garment>,
        template: DressCodeTemplate,
        context: OutfitContext,
        sets: List<GarmentSet>,
        feedback: List<OutfitFeedback> = emptyList(),
        weights: ScoringWeights = ScoringWeights()
    ): ManualOutfitValidationResult {
        val prep = HardConstraintEvaluator.prepareEligiblePools(
            wardrobe = assignments.values.toList(),
            sets = sets,
            template = template,
            context = context,
            feedback = feedback
        )
        val hardViolations = HardConstraintEvaluator.validateAssignment(
            assignments = assignments,
            template = template,
            context = context,
            setById = prep.setById,
            blockedPairs = prep.blockedPairs
        )
        val evaluation = StyleAndWeatherEvaluator.evaluate(
            assignments = assignments,
            context = context,
            weights = weights
        )
        return ManualOutfitValidationResult(
            isCompliant = hardViolations.isEmpty(),
            hardViolations = hardViolations,
            evaluation = evaluation
        )
    }

    fun buildOutfitFromAssignments(
        assignments: Map<OutfitSlotRole, Garment>,
        template: DressCodeTemplate,
        source: OutfitSource,
        isCompliant: Boolean,
        scoreSnapshot: Double?
    ): Outfit {
        val items = assignments.entries.map { (role, garment) ->
            OutfitItem(
                garmentId = garment.id,
                role = role,
                displayNameSnapshot = garment.displayName,
                primaryColorSnapshot = garment.primaryColor.color
            )
        }
        return Outfit(
            id = UUID.randomUUID().toString(),
            templateId = template.id,
            templateVersion = template.version,
            source = source,
            items = items,
            scoreSnapshot = scoreSnapshot,
            rulePackVersion = RulebookCatalog.metadata.version,
            isCompliantWithTemplate = isCompliant,
            createdAtEpochMs = System.currentTimeMillis()
        )
    }

    fun findSwapOptions(
        currentAssignments: Map<OutfitSlotRole, Garment>,
        slotToReplace: OutfitSlotRole,
        wardrobe: List<Garment>,
        sets: List<GarmentSet>,
        template: DressCodeTemplate,
        context: OutfitContext,
        feedback: List<OutfitFeedback> = emptyList(),
        weights: ScoringWeights = ScoringWeights()
    ): List<SwapOption> {
        val isCompleteSuitSwap = slotToReplace == OutfitSlotRole.COMPLETE_SUIT &&
            GarmentRoleResolver.isMatchingSuitTemplate(template)
        if (!isCompleteSuitSwap && template.slots.none { it.role == slotToReplace }) {
            return emptyList()
        }
        val currentGarment = currentAssignments[slotToReplace]
        val baselineScore = StyleAndWeatherEvaluator.evaluate(currentAssignments, context, weights).totalScore

        val prep = HardConstraintEvaluator.prepareEligiblePools(
            wardrobe = wardrobe,
            sets = sets,
            template = template,
            context = context.copy(lockedGarmentIds = context.lockedGarmentIds - setOfNotNull(currentGarment?.id)),
            feedback = feedback
        )

        val candidates = prep.eligibleByRole[slotToReplace].orEmpty()
            .filter { it.id != currentGarment?.id }

        val options = mutableListOf<SwapOption>()
        for (candidate in candidates) {
            val proposed = currentAssignments.toMutableMap().apply {
                this[slotToReplace] = candidate
            }
            val hardFailures = HardConstraintEvaluator.validateAssignment(
                assignments = proposed,
                template = template,
                context = context.copy(lockedGarmentIds = context.lockedGarmentIds - setOfNotNull(currentGarment?.id)),
                setById = prep.setById,
                blockedPairs = prep.blockedPairs
            )
            if (hardFailures.isEmpty()) {
                val eval = StyleAndWeatherEvaluator.evaluate(proposed, context, weights)
                val delta = eval.totalScore - baselineScore
                options += SwapOption(
                    garment = candidate,
                    resultingScore = eval.totalScore,
                    scoreDelta = delta,
                    explanation = eval.explanations.firstOrNull()
                        ?: "${candidate.primaryColor.color.displayName} ${candidate.category.displayName.lowercase()}",
                    requiresLinkedSetChange = false
                )
            } else if (hardFailures.all { it.ruleId == "R04" } && candidate.setId != null) {
                // Candidate belongs to a linked set that would require updating the partner slot
                options += SwapOption(
                    garment = candidate,
                    resultingScore = baselineScore,
                    scoreDelta = 0.0,
                    explanation = "Requires updating linked set partner garment.",
                    requiresLinkedSetChange = true
                )
            }
        }

        return options.sortedWith(
            compareBy<SwapOption> { it.requiresLinkedSetChange }
                .thenByDescending { it.resultingScore }
                .thenBy { it.garment.displayName }
        )
    }
}
