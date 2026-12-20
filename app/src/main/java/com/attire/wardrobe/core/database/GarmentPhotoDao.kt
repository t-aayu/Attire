package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GarmentPhotoDao {
    @Query("SELECT * FROM garment_photos ORDER BY isPrimary DESC, createdAtEpochMs ASC")
    fun observeAllPhotos(): Flow<List<GarmentPhotoEntity>>

    @Query("SELECT * FROM garment_photos WHERE garmentId = :garmentId ORDER BY isPrimary DESC, createdAtEpochMs ASC")
    fun observePhotosForGarment(garmentId: String): Flow<List<GarmentPhotoEntity>>

    @Query("SELECT * FROM garment_photos WHERE garmentId = :garmentId ORDER BY isPrimary DESC, createdAtEpochMs ASC")
    suspend fun getPhotosForGarment(garmentId: String): List<GarmentPhotoEntity>

    @Query("SELECT * FROM garment_photos WHERE garmentId IN (:garmentIds)")
    suspend fun getPhotosForGarments(garmentIds: List<String>): List<GarmentPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(photos: List<GarmentPhotoEntity>)

    @Query("DELETE FROM garment_photos WHERE garmentId = :garmentId")
    suspend fun deleteForGarment(garmentId: String)

    @Query("DELETE FROM garment_photos WHERE id = :photoId")
    suspend fun deleteById(photoId: String)
}
