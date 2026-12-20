package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.GarmentDao
import com.attire.wardrobe.core.database.GarmentSetDao
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GarmentSetRepository(
    private val database: AttireDatabase,
    private val garmentDao: GarmentDao,
    private val garmentSetDao: GarmentSetDao
) {
    fun observeAllSets(): Flow<List<GarmentSet>> =
        garmentSetDao.observeAllSets().map { list -> list.map { it.toDomain() } }

    fun observeSet(id: String): Flow<GarmentSet?> =
        garmentSetDao.observeSetById(id).map { it?.toDomain() }

    suspend fun saveSet(set: GarmentSet) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            garmentDao.clearSetIdForSet(set.id, now)
            garmentSetDao.deleteMembersForSet(set.id)
            garmentSetDao.upsertSet(set.copy(updatedAtEpochMs = now).toEntity())
            if (set.members.isNotEmpty()) {
                garmentSetDao.upsertMembers(set.members.map { it.copy(setId = set.id).toEntity() })
                set.members.forEach { member ->
                    garmentDao.updateSetId(member.garmentId, set.id, now)
                }
            }
        }
    }

    suspend fun dissolveSet(setId: String) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            garmentDao.clearSetIdForSet(setId, now)
            garmentSetDao.deleteMembersForSet(setId)
            garmentSetDao.deleteSetById(setId)
        }
    }
}
