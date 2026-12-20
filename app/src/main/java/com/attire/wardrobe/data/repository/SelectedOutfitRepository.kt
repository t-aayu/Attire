package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.SelectedOutfitDao
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.data.local.PersistedOutfitSelection
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SelectedOutfitRepository(
    private val database: AttireDatabase,
    private val dao: SelectedOutfitDao
) {
    fun observeForDateAndSegment(
        dateIso: String,
        segment: TimeSegment
    ): Flow<PersistedOutfitSelection?> =
        dao.observeForDateAndSegment(dateIso, segment.code).map { it?.toDomain() }

    suspend fun getForDateAndSegment(
        dateIso: String,
        segment: TimeSegment
    ): PersistedOutfitSelection? =
        dao.getForDateAndSegment(dateIso, segment.code)?.toDomain()

    suspend fun saveSelection(
        selection: PersistedOutfitSelection,
        garmentCategories: Map<String, GarmentCategory>
    ) {
        val (outfitEntity, itemEntities) = selection.toEntity(garmentCategories)
        database.withTransaction {
            dao.deleteForDateAndSegment(selection.context.localDateIso, selection.context.segment.code)
            dao.upsertOutfit(outfitEntity)
            if (itemEntities.isNotEmpty()) {
                dao.upsertItems(itemEntities)
            }
        }
    }

    suspend fun clearForDateAndSegment(dateIso: String, segment: TimeSegment) {
        dao.deleteForDateAndSegment(dateIso, segment.code)
    }
}
