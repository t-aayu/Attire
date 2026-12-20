package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WearRecordDao {
    @Transaction
    @Query("SELECT * FROM wear_records ORDER BY localDateIso DESC, wornAtEpochMs DESC")
    fun observeAll(): Flow<List<WearRecordWithItems>>

    @Transaction
    @Query("SELECT * FROM wear_records ORDER BY localDateIso DESC, wornAtEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<WearRecordWithItems>>

    @Transaction
    @Query("SELECT * FROM wear_records WHERE localDateIso = :localDateIso ORDER BY wornAtEpochMs DESC")
    fun observeForDate(localDateIso: String): Flow<List<WearRecordWithItems>>

    @Transaction
    @Query("SELECT * FROM wear_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WearRecordWithItems?

    @Transaction
    @Query("SELECT * FROM wear_records WHERE localDateIso = :localDateIso AND segmentCode = :segmentCode LIMIT 1")
    suspend fun getByDateAndSegment(localDateIso: String, segmentCode: String): WearRecordWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(entity: WearRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<WearRecordItemEntity>)

    @Query("DELETE FROM wear_record_items WHERE wearRecordId = :wearRecordId")
    suspend fun deleteItems(wearRecordId: String)

    @Query("DELETE FROM wear_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface FavouriteOutfitDao {
    @Transaction
    @Query("SELECT * FROM favourite_outfits ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<FavouriteOutfitWithItems>>

    @Transaction
    @Query("SELECT * FROM favourite_outfits WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FavouriteOutfitWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOutfit(entity: FavouriteOutfitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<FavouriteOutfitItemEntity>)

    @Query("DELETE FROM favourite_outfit_items WHERE favouriteOutfitId = :favouriteOutfitId")
    suspend fun deleteItems(favouriteOutfitId: String)

    @Query("DELETE FROM favourite_outfits WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OutfitFeedbackDao {
    @Query("SELECT * FROM outfit_feedback ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<OutfitFeedbackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OutfitFeedbackEntity)

    @Query("DELETE FROM outfit_feedback WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM outfit_feedback WHERE typeCode IN ('LIKE', 'DISLIKE')")
    suspend fun deleteAllLearnedFeedback()
}

@Dao
interface AvailabilityEventDao {
    @Query("SELECT * FROM availability_events ORDER BY eventTimestampEpochMs DESC")
    fun observeAll(): Flow<List<AvailabilityEventEntity>>

    @Query("SELECT * FROM availability_events WHERE garmentId = :garmentId ORDER BY eventTimestampEpochMs DESC")
    fun observeForGarment(garmentId: String): Flow<List<AvailabilityEventEntity>>

    @Query(
        "SELECT * FROM availability_events WHERE garmentId = :garmentId AND actualReturnTimestampEpochMs IS NULL ORDER BY eventTimestampEpochMs DESC LIMIT 1"
    )
    suspend fun getLatestOpenEventForGarment(garmentId: String): AvailabilityEventEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AvailabilityEventEntity)

    @Query("DELETE FROM availability_events WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface OutfitPlanDao {
    @Transaction
    @Query("SELECT * FROM outfit_plans ORDER BY localDateIso ASC, segmentCode ASC")
    fun observeAll(): Flow<List<OutfitPlanWithItems>>

    @Transaction
    @Query("SELECT * FROM outfit_plans WHERE localDateIso >= :fromDateIso ORDER BY localDateIso ASC, segmentCode ASC")
    fun observeUpcoming(fromDateIso: String): Flow<List<OutfitPlanWithItems>>

    @Transaction
    @Query("SELECT * FROM outfit_plans WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OutfitPlanWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(entity: OutfitPlanEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<OutfitPlanItemEntity>)

    @Query("DELETE FROM outfit_plan_items WHERE planId = :planId")
    suspend fun deleteItems(planId: String)

    @Query("DELETE FROM outfit_plans WHERE id = :id")
    suspend fun deleteById(id: String)
}
