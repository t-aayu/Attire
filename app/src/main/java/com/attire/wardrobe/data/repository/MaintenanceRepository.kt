package com.attire.wardrobe.data.repository

import com.attire.wardrobe.core.database.GarmentMaintenanceEventDao
import com.attire.wardrobe.core.database.GarmentMaintenanceEventEntity
import com.attire.wardrobe.core.model.GarmentMaintenanceEvent
import com.attire.wardrobe.core.model.MaintenanceEventType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class MaintenanceRepository(
    private val dao: GarmentMaintenanceEventDao
) {
    fun observeAll(): Flow<List<GarmentMaintenanceEvent>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeForGarment(garmentId: String): Flow<List<GarmentMaintenanceEvent>> =
        dao.observeForGarment(garmentId).map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<GarmentMaintenanceEvent> =
        dao.getAll().map { it.toDomain() }

    suspend fun markAsIroned(garmentId: String, notes: String? = null) {
        record(garmentId, MaintenanceEventType.IRONED, alsoMarkedPresentable = true, notes = notes)
    }

    suspend fun markAsClean(garmentId: String, alsoPresentable: Boolean = true, notes: String? = null) {
        record(garmentId, MaintenanceEventType.CLEANED, alsoMarkedPresentable = alsoPresentable, notes = notes)
    }

    suspend fun markInspectedReusable(garmentId: String, notes: String? = null) {
        record(garmentId, MaintenanceEventType.INSPECTED_REUSABLE, alsoMarkedPresentable = false, notes = notes)
    }

    private suspend fun record(
        garmentId: String,
        type: MaintenanceEventType,
        alsoMarkedPresentable: Boolean,
        notes: String?
    ) {
        dao.upsert(
            GarmentMaintenanceEventEntity(
                id = UUID.randomUUID().toString(),
                garmentId = garmentId,
                eventTypeCode = type.code,
                timestampEpochMs = System.currentTimeMillis(),
                alsoMarkedPresentable = alsoMarkedPresentable,
                notes = notes
            )
        )
    }
}

fun GarmentMaintenanceEventEntity.toDomain(): GarmentMaintenanceEvent = GarmentMaintenanceEvent(
    id = id,
    garmentId = garmentId,
    eventType = MaintenanceEventType.fromCode(eventTypeCode),
    timestampEpochMs = timestampEpochMs,
    alsoMarkedPresentable = alsoMarkedPresentable,
    notes = notes
)

fun GarmentMaintenanceEvent.toEntity(): GarmentMaintenanceEventEntity = GarmentMaintenanceEventEntity(
    id = id,
    garmentId = garmentId,
    eventTypeCode = eventType.code,
    timestampEpochMs = timestampEpochMs,
    alsoMarkedPresentable = alsoMarkedPresentable,
    notes = notes
)
