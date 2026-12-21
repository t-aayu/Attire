package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DressScheduleDao {
    @Transaction
    @Query("SELECT * FROM dress_schedules ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<DressScheduleWithEntries>>

    @Transaction
    @Query("SELECT * FROM dress_schedules WHERE id = :id")
    suspend fun getById(id: String): DressScheduleWithEntries?

    @Transaction
    @Query("SELECT * FROM dress_schedules ORDER BY updatedAtEpochMs DESC")
    suspend fun getAll(): List<DressScheduleWithEntries>

    @Upsert
    suspend fun upsertSchedule(entity: DressScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<DressScheduleEntryEntity>)

    @Query("DELETE FROM dress_schedule_entries WHERE scheduleId = :scheduleId")
    suspend fun deleteEntries(scheduleId: String)

    @Query("DELETE FROM dress_schedules WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM dress_schedules")
    suspend fun deleteAll()
}

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY startDateIso ASC, updatedAtEpochMs DESC")
    fun observeAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE isActiveTripMode = 1 LIMIT 1")
    fun observeActiveTrip(): Flow<TripEntity?>

    @Query("SELECT * FROM trips WHERE isActiveTripMode = 1 LIMIT 1")
    suspend fun getActiveTrip(): TripEntity?

    @Query("SELECT * FROM trips ORDER BY startDateIso ASC, updatedAtEpochMs DESC")
    suspend fun getAllTrips(): List<TripEntity>

    @Query("SELECT * FROM trips WHERE id = :id")
    suspend fun getTripById(id: String): TripEntity?

    @Upsert
    suspend fun upsertTrip(entity: TripEntity)

    @Query("UPDATE trips SET isActiveTripMode = 0 WHERE id != :activeTripId")
    suspend fun deactivateOtherTrips(activeTripId: String)

    @Query("UPDATE trips SET isActiveTripMode = 0")
    suspend fun deactivateAllTrips()

    @Query("DELETE FROM trips WHERE id = :id")
    suspend fun deleteTripById(id: String)

    @Query("DELETE FROM trips")
    suspend fun deleteAllTrips()

    @Query("SELECT * FROM trip_activities WHERE tripId = :tripId ORDER BY localDateIso ASC")
    fun observeActivitiesForTrip(tripId: String): Flow<List<TripActivityEntity>>

    @Query("SELECT * FROM trip_activities ORDER BY localDateIso ASC")
    suspend fun getAllActivities(): List<TripActivityEntity>

    @Query("SELECT * FROM trip_activities WHERE tripId = :tripId ORDER BY localDateIso ASC")
    suspend fun getActivitiesForTrip(tripId: String): List<TripActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(items: List<TripActivityEntity>)

    @Query("DELETE FROM trip_activities WHERE tripId = :tripId")
    suspend fun deleteActivitiesForTrip(tripId: String)

    @Query("DELETE FROM trip_activities WHERE id = :id")
    suspend fun deleteActivityById(id: String)

    @Query("SELECT * FROM packing_items WHERE tripId = :tripId ORDER BY categoryCode ASC")
    fun observePackingItemsForTrip(tripId: String): Flow<List<PackingItemEntity>>

    @Query("SELECT * FROM packing_items ORDER BY tripId ASC, categoryCode ASC")
    suspend fun getAllPackingItems(): List<PackingItemEntity>

    @Query("SELECT * FROM packing_items WHERE tripId = :tripId ORDER BY categoryCode ASC")
    suspend fun getPackingItemsForTrip(tripId: String): List<PackingItemEntity>

    @Upsert
    suspend fun upsertPackingItems(items: List<PackingItemEntity>)

    @Query("DELETE FROM packing_items WHERE tripId = :tripId")
    suspend fun deletePackingItemsForTrip(tripId: String)

    @Query("DELETE FROM packing_items WHERE id = :id")
    suspend fun deletePackingItemById(id: String)
}

@Dao
interface RuleCustomizationDao {
    @Query("SELECT * FROM rule_preference_overrides ORDER BY ruleId ASC")
    fun observeRuleOverrides(): Flow<List<RulePreferenceOverrideEntity>>

    @Query("SELECT * FROM rule_preference_overrides ORDER BY ruleId ASC")
    suspend fun getAllRuleOverrides(): List<RulePreferenceOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRuleOverride(entity: RulePreferenceOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRuleOverrides(entities: List<RulePreferenceOverrideEntity>)

    @Query("DELETE FROM rule_preference_overrides")
    suspend fun deleteAllRuleOverrides()

    @Query("SELECT * FROM compatibility_matrix_overrides")
    fun observeMatrixOverrides(): Flow<List<CompatibilityMatrixOverrideEntity>>

    @Query("SELECT * FROM compatibility_matrix_overrides")
    suspend fun getAllMatrixOverrides(): List<CompatibilityMatrixOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatrixOverride(entity: CompatibilityMatrixOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMatrixOverrides(entities: List<CompatibilityMatrixOverrideEntity>)

    @Query("DELETE FROM compatibility_matrix_overrides")
    suspend fun deleteAllMatrixOverrides()

    @Query("SELECT * FROM imported_rule_packs ORDER BY importedAtEpochMs DESC")
    fun observeImportedRulePacks(): Flow<List<ImportedRulePackEntity>>

    @Query("SELECT * FROM imported_rule_packs ORDER BY importedAtEpochMs DESC")
    suspend fun getAllImportedRulePacks(): List<ImportedRulePackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertImportedRulePack(entity: ImportedRulePackEntity)

    @Query("UPDATE imported_rule_packs SET isActive = 0")
    suspend fun deactivateAllRulePacks()

    @Query("DELETE FROM imported_rule_packs WHERE packId = :packId")
    suspend fun deleteImportedRulePack(packId: String)

    @Query("DELETE FROM imported_rule_packs")
    suspend fun deleteAllImportedRulePacks()
}

@Dao
interface ImportSourceDao {
    @Query("SELECT * FROM import_source_records ORDER BY importedAtEpochMs DESC")
    fun observeAll(): Flow<List<ImportSourceRecordEntity>>

    @Query("SELECT * FROM import_source_records ORDER BY importedAtEpochMs DESC")
    suspend fun getAll(): List<ImportSourceRecordEntity>

    @Query("SELECT * FROM import_source_records WHERE sourceHash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): ImportSourceRecordEntity?

    @Query("SELECT * FROM import_source_records WHERE sourceIdentifier = :identifier LIMIT 1")
    suspend fun findByIdentifier(identifier: String): ImportSourceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ImportSourceRecordEntity)

    @Query("DELETE FROM import_source_records")
    suspend fun deleteAll()
}
