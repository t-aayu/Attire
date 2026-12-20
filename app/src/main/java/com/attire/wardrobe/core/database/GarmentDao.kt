package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GarmentDao {
    @Query("SELECT * FROM garments WHERE archivedAtEpochMs IS NULL ORDER BY createdAtEpochMs DESC")
    fun observeActiveGarments(): Flow<List<GarmentEntity>>

    @Query("SELECT * FROM garments WHERE archivedAtEpochMs IS NOT NULL ORDER BY archivedAtEpochMs DESC")
    fun observeArchivedGarments(): Flow<List<GarmentEntity>>

    @Query("SELECT * FROM garments WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<GarmentEntity?>

    @Query("SELECT * FROM garments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GarmentEntity?

    @Query("SELECT COUNT(*) FROM garments WHERE archivedAtEpochMs IS NULL")
    fun observeActiveGarmentCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GarmentEntity)

    @Query(
        "UPDATE garments SET availabilityCode = :availabilityCode, availabilityUpdatedAtEpochMs = :updatedAt, updatedAtEpochMs = :updatedAt WHERE id IN (:ids)"
    )
    suspend fun updateAvailability(ids: List<String>, availabilityCode: String, updatedAt: Long)

    @Query("UPDATE garments SET isFavourite = :isFavourite, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun updateFavourite(id: String, isFavourite: Boolean, updatedAt: Long)

    @Query(
        "UPDATE garments SET archivedAtEpochMs = :archivedAt, availabilityCode = :availabilityCode, updatedAtEpochMs = :updatedAt WHERE id IN (:ids)"
    )
    suspend fun archiveByIds(ids: List<String>, archivedAt: Long, availabilityCode: String, updatedAt: Long)

    @Query(
        "UPDATE garments SET archivedAtEpochMs = NULL, availabilityCode = :availabilityCode, updatedAtEpochMs = :updatedAt WHERE id = :id"
    )
    suspend fun restoreById(id: String, availabilityCode: String, updatedAt: Long)

    @Query("UPDATE garments SET setId = :setId, updatedAtEpochMs = :updatedAt WHERE id = :garmentId")
    suspend fun updateSetId(garmentId: String, setId: String?, updatedAt: Long)

    @Query("UPDATE garments SET setId = NULL, updatedAtEpochMs = :updatedAt WHERE setId = :setId")
    suspend fun clearSetIdForSet(setId: String, updatedAt: Long)

    @Query("DELETE FROM garments WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}
