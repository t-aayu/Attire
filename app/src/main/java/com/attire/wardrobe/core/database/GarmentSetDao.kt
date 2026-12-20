package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GarmentSetDao {
    @Transaction
    @Query("SELECT * FROM garment_sets ORDER BY updatedAtEpochMs DESC")
    fun observeAllSets(): Flow<List<GarmentSetWithMembers>>

    @Transaction
    @Query("SELECT * FROM garment_sets WHERE id = :setId LIMIT 1")
    fun observeSetById(setId: String): Flow<GarmentSetWithMembers?>

    @Transaction
    @Query("SELECT * FROM garment_sets WHERE id = :setId LIMIT 1")
    suspend fun getSetById(setId: String): GarmentSetWithMembers?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSet(set: GarmentSetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMembers(members: List<GarmentSetMemberEntity>)

    @Query("DELETE FROM garment_set_members WHERE setId = :setId")
    suspend fun deleteMembersForSet(setId: String)

    @Query("DELETE FROM garment_set_members WHERE garmentId = :garmentId")
    suspend fun deleteMembershipForGarment(garmentId: String)

    @Query("DELETE FROM garment_sets WHERE id = :setId")
    suspend fun deleteSetById(setId: String)
}
