package com.attire.wardrobe.data.repository

import com.attire.wardrobe.core.database.GarmentDao
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.data.local.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WardrobeRepository(
    private val garmentDao: GarmentDao
) {
    fun observeActiveGarments(): Flow<List<Garment>> =
        garmentDao.observeActiveGarments().map { entities ->
            entities.map { it.toDomain() }
        }

    fun observeActiveGarmentCount(): Flow<Int> =
        garmentDao.observeActiveGarmentCount()
}
