package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.OutfitPlanDao
import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class OutfitPlanRepository(
    private val database: AttireDatabase,
    private val dao: OutfitPlanDao
) {
    fun observeAll(): Flow<List<OutfitPlan>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeUpcoming(fromDateIso: String = LocalDate.now().toString()): Flow<List<OutfitPlan>> =
        dao.observeUpcoming(fromDateIso).map { list -> list.map { it.toDomain() } }

    suspend fun getById(id: String): OutfitPlan? =
        dao.getById(id)?.toDomain()

    suspend fun savePlan(plan: OutfitPlan) {
        database.withTransaction {
            dao.upsertPlan(plan.toEntity())
            dao.deleteItems(plan.id)
            dao.insertItems(plan.items.map { it.toEntity(plan.id) })
        }
    }

    suspend fun markConfirmedAsWorn(planId: String, wearRecordId: String) {
        val existing = getById(planId) ?: return
        savePlan(
            existing.copy(
                confirmedWearRecordId = wearRecordId,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deletePlan(planId: String) {
        database.withTransaction {
            dao.deleteItems(planId)
            dao.deleteById(planId)
        }
    }

    companion object {
        /**
         * Flags foreseeable conflicts for a planned outfit without assuming laundry returns will happen.
         */
        fun detectConflicts(
            plan: OutfitPlan,
            garmentsById: Map<String, Garment>,
            openAvailabilityEvents: Map<String, AvailabilityEvent>
        ): List<String> {
            val conflicts = mutableListOf<String>()
            val planDate = runCatching { LocalDate.parse(plan.localDateIso) }.getOrNull()

            for (item in plan.items) {
                val garment = garmentsById[item.garmentId]
                if (garment == null) {
                    conflicts += "${item.displayNameSnapshot} is no longer in your wardrobe."
                    continue
                }
                if (garment.archivedAtEpochMs != null || garment.availability == GarmentAvailability.ARCHIVED) {
                    conflicts += "${garment.displayName} is archived."
                } else if (garment.availability == GarmentAvailability.LAUNDRY ||
                    garment.availability == GarmentAvailability.DRY_CLEANING
                ) {
                    val event = openAvailabilityEvents[garment.id]
                    val expectedIso = event?.expectedReturnDateIso
                    val expectedDate = expectedIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                    if (expectedDate != null && planDate != null && expectedDate.isAfter(planDate)) {
                        conflicts += "${garment.displayName} is in ${garment.availability.displayName.lowercase()} (expected $expectedIso, after planned date)."
                    } else if (expectedIso != null) {
                        conflicts += "${garment.displayName} is currently in ${garment.availability.displayName.lowercase()} (expected $expectedIso; return not confirmed)."
                    } else {
                        conflicts += "${garment.displayName} is currently in ${garment.availability.displayName.lowercase()}."
                    }
                } else if (!garment.availability.isWearableCandidate) {
                    conflicts += "${garment.displayName} is marked ${garment.availability.displayName}."
                }
            }
            return conflicts.distinct()
        }
    }
}
