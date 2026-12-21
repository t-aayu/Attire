package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.GarmentDao
import com.attire.wardrobe.core.database.GarmentPhotoDao
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentPhoto
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

data class GarmentWithPhotos(
    val garment: Garment,
    val photos: List<GarmentPhoto>
) {
    val primaryPhoto: GarmentPhoto?
        get() = photos.firstOrNull { it.isPrimary } ?: photos.firstOrNull()
}

class WardrobeRepository(
    private val database: AttireDatabase,
    private val garmentDao: GarmentDao,
    private val photoDao: GarmentPhotoDao,
    private val photoStorageManager: PhotoStorageManager
) {
    fun observeActiveGarments(): Flow<List<Garment>> =
        garmentDao.observeActiveGarments().map { list -> list.map { it.toDomain() } }

    fun observeActiveGarmentsWithPhotos(): Flow<List<GarmentWithPhotos>> =
        combine(
            garmentDao.observeActiveGarments(),
            photoDao.observeAllPhotos()
        ) { garments, photos ->
            val photosByGarment = photos.groupBy { it.garmentId }
            garments.map { entity ->
                GarmentWithPhotos(
                    garment = entity.toDomain(),
                    photos = photosByGarment[entity.id].orEmpty().map { it.toDomain() }
                )
            }
        }

    fun observeArchivedGarmentsWithPhotos(): Flow<List<GarmentWithPhotos>> =
        combine(
            garmentDao.observeArchivedGarments(),
            photoDao.observeAllPhotos()
        ) { garments, photos ->
            val photosByGarment = photos.groupBy { it.garmentId }
            garments.map { entity ->
                GarmentWithPhotos(
                    garment = entity.toDomain(),
                    photos = photosByGarment[entity.id].orEmpty().map { it.toDomain() }
                )
            }
        }

    fun observeGarmentWithPhotos(id: String): Flow<GarmentWithPhotos?> =
        combine(
            garmentDao.observeById(id),
            photoDao.observePhotosForGarment(id)
        ) { garment, photos ->
            garment?.let {
                GarmentWithPhotos(
                    garment = it.toDomain(),
                    photos = photos.map { p -> p.toDomain() }
                )
            }
        }

    fun observeActiveGarmentCount(): Flow<Int> =
        garmentDao.observeActiveGarmentCount()

    suspend fun getGarmentWithPhotos(id: String): GarmentWithPhotos? {
        val garment = garmentDao.getById(id)?.toDomain() ?: return null
        val photos = photoDao.getPhotosForGarment(id).map { it.toDomain() }
        return GarmentWithPhotos(garment, photos)
    }

    suspend fun saveGarment(garment: Garment, photos: List<GarmentPhoto>) {
        val existingPhotos = photoDao.getPhotosForGarment(garment.id).map { it.toDomain() }
        val retainedIds = photos.map { it.id }.toSet()
        val removedPhotos = existingPhotos.filter { it.id !in retainedIds }

        val normalizedPhotos = if (photos.isNotEmpty() && photos.none { it.isPrimary }) {
            photos.mapIndexed { idx, photo -> photo.copy(isPrimary = idx == 0) }
        } else {
            photos
        }

        database.withTransaction {
            garmentDao.upsert(garment.toEntity())
            photoDao.deleteForGarment(garment.id)
            if (normalizedPhotos.isNotEmpty()) {
                photoDao.upsertAll(normalizedPhotos.map { it.toEntity() })
            }
        }

        removedPhotos.forEach { photoStorageManager.deletePhotoFiles(it) }
    }

    suspend fun updateAvailability(ids: List<String>, availability: GarmentAvailability) {
        if (ids.isEmpty()) return
        garmentDao.updateAvailability(
            ids = ids,
            availabilityCode = availability.code,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun toggleFavourite(id: String, isFavourite: Boolean) {
        garmentDao.updateFavourite(
            id = id,
            isFavourite = isFavourite,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun archiveGarments(ids: List<String>) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        garmentDao.archiveByIds(
            ids = ids,
            archivedAt = now,
            availabilityCode = GarmentAvailability.ARCHIVED.code,
            updatedAt = now
        )
    }

    suspend fun restoreGarment(id: String) {
        garmentDao.restoreById(
            id = id,
            availabilityCode = GarmentAvailability.READY.code,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun duplicateGarment(sourceId: String): String? {
        val source = getGarmentWithPhotos(sourceId) ?: return null
        val newId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val copiedPhotos = source.photos.mapIndexedNotNull { index, photo ->
            photoStorageManager.copyPhotoForDuplicate(
                source = photo,
                targetGarmentId = newId,
                isPrimary = photo.isPrimary || index == 0
            )
        }

        val duplicatedGarment = source.garment.copy(
            id = newId,
            displayName = "${source.garment.displayName} (Copy)",
            availability = GarmentAvailability.READY,
            setId = null,
            availabilityUpdatedAtEpochMs = now,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
            archivedAtEpochMs = null
        )

        database.withTransaction {
            garmentDao.upsert(duplicatedGarment.toEntity())
            if (copiedPhotos.isNotEmpty()) {
                photoDao.upsertAll(copiedPhotos.map { it.toEntity() })
            }
        }
        return newId
    }

    suspend fun deleteGarmentsPermanently(ids: List<String>) {
        if (ids.isEmpty()) return
        database.withTransaction {
            garmentDao.deleteByIds(ids)
        }
        ids.forEach { photoStorageManager.deleteGarmentDirectory(it) }
    }

    suspend fun bulkSetShirtIroningType(
        ids: List<String>,
        ironingType: com.attire.wardrobe.core.model.ShirtIroningType
    ) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            ids.forEach { id ->
                val entity = garmentDao.getById(id) ?: return@forEach
                if (entity.categoryCode == com.attire.wardrobe.core.model.GarmentCategory.SHIRT.code) {
                    garmentDao.upsert(
                        entity.copy(
                            shirtIroningTypeCode = ironingType.code,
                            updatedAtEpochMs = now
                        )
                    )
                }
            }
        }
    }

    suspend fun updateCondition(
        ids: List<String>,
        condition: com.attire.wardrobe.core.model.GarmentCondition
    ) {
        if (ids.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            ids.forEach { id ->
                val entity = garmentDao.getById(id) ?: return@forEach
                garmentDao.upsert(
                    entity.copy(
                        conditionCode = condition.code,
                        updatedAtEpochMs = now
                    )
                )
            }
        }
    }

    suspend fun convertWaistcoatsToNehruJackets(): Int {
        val now = System.currentTimeMillis()
        var converted = 0
        database.withTransaction {
            val all = garmentDao.observeActiveGarments().first() + garmentDao.observeArchivedGarments().first()
            all.filter { it.categoryCode == com.attire.wardrobe.core.model.GarmentCategory.WAISTCOAT.code }
                .forEach { entity ->
                    garmentDao.upsert(
                        entity.copy(
                            categoryCode = com.attire.wardrobe.core.model.GarmentCategory.NEHRU_JACKET.code,
                            updatedAtEpochMs = now
                        )
                    )
                    converted++
                }
        }
        return converted
    }
}
