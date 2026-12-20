package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.AvailabilityEventDao
import com.attire.wardrobe.core.database.GarmentDao
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LaundryRepository(
    private val database: AttireDatabase,
    private val garmentDao: GarmentDao,
    private val availabilityEventDao: AvailabilityEventDao
) {
    fun observeAllEvents(): Flow<List<AvailabilityEvent>> =
        availabilityEventDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeEventsForGarment(garmentId: String): Flow<List<AvailabilityEvent>> =
        availabilityEventDao.observeForGarment(garmentId).map { list -> list.map { it.toDomain() } }

    suspend fun updateGarmentAvailability(
        garmentIds: List<String>,
        newAvailability: GarmentAvailability,
        expectedReturnDateIso: String? = null,
        notes: String? = null
    ) {
        if (garmentIds.isEmpty()) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            for (garmentId in garmentIds.distinct()) {
                val entity = garmentDao.getById(garmentId) ?: continue
                val previous = GarmentAvailability.fromCode(entity.availabilityCode)

                // Close any open laundry/dry-cleaning event when returning to wearable status
                val openEvent = availabilityEventDao.getLatestOpenEventForGarment(garmentId)
                if (openEvent != null && newAvailability.isWearableCandidate) {
                    availabilityEventDao.upsert(
                        openEvent.copy(actualReturnTimestampEpochMs = now)
                    )
                }

                garmentDao.updateAvailability(listOf(garmentId), newAvailability.code, now)

                val event = AvailabilityEvent(
                    id = UUID.randomUUID().toString(),
                    garmentId = garmentId,
                    previousAvailability = previous,
                    newAvailability = newAvailability,
                    eventTimestampEpochMs = now,
                    expectedReturnDateIso = expectedReturnDateIso?.takeIf {
                        newAvailability == GarmentAvailability.LAUNDRY ||
                            newAvailability == GarmentAvailability.DRY_CLEANING
                    },
                    actualReturnTimestampEpochMs = if (newAvailability.isWearableCandidate) now else null,
                    notes = notes?.takeIf { it.isNotBlank() }
                )
                availabilityEventDao.upsert(event.toEntity())
            }
        }
    }

    suspend fun deleteEvent(eventId: String) {
        availabilityEventDao.deleteById(eventId)
    }
}
