package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SelectedOutfitDao {
    @Transaction
    @Query("SELECT * FROM selected_outfits ORDER BY localDateIso DESC")
    fun observeAll(): Flow<List<SelectedOutfitWithItems>>

    @Transaction
    @Query("SELECT * FROM selected_outfits WHERE localDateIso = :dateIso AND segmentCode = :segmentCode LIMIT 1")
    fun observeForDateAndSegment(dateIso: String, segmentCode: String): Flow<SelectedOutfitWithItems?>

    @Transaction
    @Query("SELECT * FROM selected_outfits WHERE localDateIso = :dateIso AND segmentCode = :segmentCode LIMIT 1")
    suspend fun getForDateAndSegment(dateIso: String, segmentCode: String): SelectedOutfitWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutfit(outfit: SelectedOutfitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<SelectedOutfitItemEntity>)

    @Query("DELETE FROM selected_outfit_items WHERE selectedOutfitId = :outfitId")
    suspend fun deleteItemsForOutfit(outfitId: String)

    @Query("DELETE FROM selected_outfits WHERE localDateIso = :dateIso AND segmentCode = :segmentCode")
    suspend fun deleteForDateAndSegment(dateIso: String, segmentCode: String)
}
