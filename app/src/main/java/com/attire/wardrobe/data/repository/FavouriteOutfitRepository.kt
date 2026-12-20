package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.FavouriteOutfitDao
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class FavouriteOutfitRepository(
    private val database: AttireDatabase,
    private val dao: FavouriteOutfitDao
) {
    fun observeAll(): Flow<List<FavouriteOutfit>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: String): FavouriteOutfit? =
        dao.getById(id)?.toDomain()

    suspend fun save(outfit: FavouriteOutfit) {
        database.withTransaction {
            dao.upsertOutfit(outfit.toEntity())
            dao.deleteItems(outfit.id)
            dao.insertItems(outfit.items.map { it.toEntity(outfit.id) })
        }
    }

    suspend fun rename(id: String, newName: String) {
        val existing = getById(id) ?: return
        save(existing.copy(name = newName.trim(), updatedAtEpochMs = System.currentTimeMillis()))
    }

    suspend fun duplicate(id: String): FavouriteOutfit? {
        val existing = getById(id) ?: return null
        val now = System.currentTimeMillis()
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            name = "${existing.name} (Copy)",
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        save(copy)
        return copy
    }

    suspend fun delete(id: String) {
        database.withTransaction {
            dao.deleteItems(id)
            dao.deleteById(id)
        }
    }
}
