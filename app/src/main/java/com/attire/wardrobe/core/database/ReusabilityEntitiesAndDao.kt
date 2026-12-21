package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "garment_maintenance_events",
    foreignKeys = [
        ForeignKey(
            entity = GarmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["garmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["garmentId"]),
        Index(value = ["timestampEpochMs"])
    ]
)
data class GarmentMaintenanceEventEntity(
    @PrimaryKey val id: String,
    val garmentId: String,
    val eventTypeCode: String,
    val timestampEpochMs: Long,
    val alsoMarkedPresentable: Boolean,
    val notes: String?
)

@Dao
interface GarmentMaintenanceEventDao {
    @Query("SELECT * FROM garment_maintenance_events ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<GarmentMaintenanceEventEntity>>

    @Query("SELECT * FROM garment_maintenance_events WHERE garmentId = :garmentId ORDER BY timestampEpochMs DESC")
    fun observeForGarment(garmentId: String): Flow<List<GarmentMaintenanceEventEntity>>

    @Query("SELECT * FROM garment_maintenance_events ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<GarmentMaintenanceEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GarmentMaintenanceEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<GarmentMaintenanceEventEntity>)

    @Query("DELETE FROM garment_maintenance_events")
    suspend fun deleteAll()
}
