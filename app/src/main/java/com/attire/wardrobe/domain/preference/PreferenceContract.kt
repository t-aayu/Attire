package com.attire.wardrobe.domain.preference

import com.attire.wardrobe.core.model.OutfitFeedback

/**
 * Contract for Phase 3 bounded preference learning and reset.
 */
interface PreferenceContract {
    suspend fun recordFeedback(feedback: OutfitFeedback)
    suspend fun setLearningEnabled(enabled: Boolean)
    suspend fun resetLearnedPreferences()
}
