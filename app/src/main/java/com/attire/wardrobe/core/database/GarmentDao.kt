package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GarmentDao {
    @Query("SELECT * FROM garments WHERE archivedAtEpochMs IS NULL ORDER BY updatedAtEpochMs DESC")
    fun observeActiveGarments(): Flow<List<GarmentEntity>>

    @Query("SELECT COUNT(*) FROM garments WHERE archivedAtEpochMs IS NULL")
    fun observeActiveGarmentCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GarmentEntity)
}
