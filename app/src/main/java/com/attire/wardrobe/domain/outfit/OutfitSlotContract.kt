package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitSlotRole

data class ReplacementCandidate(
    val garment: Garment,
    val scoreDelta: Double,
    val explanation: String
)

/**
 * Contract for Phase 2 lock-and-replace and manual outfit validation.
 */
interface OutfitInteractionContract {
    fun validateManualOutfit(outfit: Outfit, template: DressCodeTemplate): List<String>
    fun findReplacements(
        currentOutfit: Outfit,
        slotToReplace: OutfitSlotRole,
        lockedGarmentIds: Set<String>
    ): List<ReplacementCandidate>
}
