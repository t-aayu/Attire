package com.attire.wardrobe.data.repository

import com.attire.wardrobe.core.database.OutfitFeedbackDao
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import com.attire.wardrobe.domain.preference.PreferenceContract
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FeedbackRepository(
    private val dao: OutfitFeedbackDao,
    private val preferencesRepository: AppearancePreferencesRepository
) : PreferenceContract {

    fun observeAll(): Flow<List<OutfitFeedback>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeBlockedPairings(): Flow<List<OutfitFeedback>> =
        observeAll().map { list -> list.filter { it.type == FeedbackType.PAIRING_BLOCK } }

    fun observePreferenceFeedback(): Flow<List<OutfitFeedback>> =
        observeAll().map { list -> list.filter { it.type != FeedbackType.PAIRING_BLOCK } }

    override suspend fun recordFeedback(feedback: OutfitFeedback) {
        dao.upsert(feedback.toEntity())
    }

    suspend fun blockPairing(
        garmentAId: String,
        garmentBId: String,
        notes: String? = null
    ) {
        val sorted = listOf(garmentAId, garmentBId).sorted()
        val key = "${sorted[0]}|${sorted[1]}"
        dao.upsert(
            OutfitFeedback(
                id = UUID.randomUUID().toString(),
                targetKey = key,
                type = FeedbackType.PAIRING_BLOCK,
                garmentIds = sorted,
                notes = notes,
                createdAtEpochMs = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun deleteFeedback(id: String) {
        dao.deleteById(id)
    }

    override suspend fun setLearningEnabled(enabled: Boolean) {
        preferencesRepository.setPreferenceLearningEnabled(enabled)
    }

    /**
     * Resets derived/learned like-dislike feedback while preserving wardrobe,
     * wear history, favourite outfits, and explicit pairing blocks.
     */
    override suspend fun resetLearnedPreferences() {
        dao.deleteAllLearnedFeedback()
    }
}
