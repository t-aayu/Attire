package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.DressScheduleDao
import com.attire.wardrobe.core.database.ImportSourceDao
import com.attire.wardrobe.core.database.RuleCustomizationDao
import com.attire.wardrobe.core.database.TripDao
import com.attire.wardrobe.core.model.CompatibilityMatrixOverride
import com.attire.wardrobe.core.model.CompatibilityMatrixType
import com.attire.wardrobe.core.model.DressSchedule
import com.attire.wardrobe.core.model.ImportSourceRecord
import com.attire.wardrobe.core.model.ImportedRulePack
import com.attire.wardrobe.core.model.PackingItem
import com.attire.wardrobe.core.model.RulePreferenceOverride
import com.attire.wardrobe.core.model.Trip
import com.attire.wardrobe.core.model.TripActivity
import com.attire.wardrobe.core.model.TripStatus
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import com.attire.wardrobe.domain.compatibility.MatrixRating
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import com.attire.wardrobe.domain.compatibility.RulePackValidationResult
import com.attire.wardrobe.domain.compatibility.RulePackValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class DressScheduleRepository(
    private val database: AttireDatabase,
    private val dao: DressScheduleDao
) {
    fun observeAll(): Flow<List<DressSchedule>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<DressSchedule> =
        dao.getAll().map { it.toDomain() }

    suspend fun getById(id: String): DressSchedule? =
        dao.getById(id)?.toDomain()

    suspend fun save(schedule: DressSchedule) {
        database.withTransaction {
            dao.upsertSchedule(schedule.toEntity())
            dao.deleteEntries(schedule.id)
            dao.insertEntries(schedule.entries.map { it.toEntity() })
        }
    }

    suspend fun delete(id: String) {
        database.withTransaction {
            dao.deleteEntries(id)
            dao.deleteById(id)
        }
    }
}

class TripRepository(
    private val database: AttireDatabase,
    private val tripDao: TripDao
) {
    fun observeAllTrips(): Flow<List<Trip>> =
        tripDao.observeAllTrips().map { list -> list.map { it.toDomain() } }

    fun observeActiveTrip(): Flow<Trip?> =
        tripDao.observeActiveTrip().map { it?.toDomain() }

    suspend fun getActiveTrip(): Trip? =
        tripDao.getActiveTrip()?.toDomain()

    suspend fun getActiveTripPackedGarmentIds(): Set<String>? {
        val active = tripDao.getActiveTrip() ?: return null
        return tripDao.getPackingItemsForTrip(active.id)
            .filter { it.isPacked && it.garmentId != null }
            .mapNotNull { it.garmentId }
            .toSet()
    }

    fun observeActivitiesForTrip(tripId: String): Flow<List<TripActivity>> =
        tripDao.observeActivitiesForTrip(tripId).map { list -> list.map { it.toDomain() } }

    fun observePackingItemsForTrip(tripId: String): Flow<List<PackingItem>> =
        tripDao.observePackingItemsForTrip(tripId).map { list -> list.map { it.toDomain() } }

    suspend fun getTripById(id: String): Trip? = tripDao.getTripById(id)?.toDomain()
    suspend fun getActivitiesForTrip(tripId: String): List<TripActivity> =
        tripDao.getActivitiesForTrip(tripId).map { it.toDomain() }
    suspend fun getPackingItemsForTrip(tripId: String): List<PackingItem> =
        tripDao.getPackingItemsForTrip(tripId).map { it.toDomain() }

    suspend fun saveTrip(trip: Trip) {
        tripDao.upsertTrip(trip.toEntity())
    }

    suspend fun replaceActivitiesAndPacking(
        tripId: String,
        activities: List<TripActivity>,
        packingItems: List<PackingItem>
    ) {
        database.withTransaction {
            tripDao.deleteActivitiesForTrip(tripId)
            tripDao.insertActivities(activities.map { it.toEntity() })
            tripDao.deletePackingItemsForTrip(tripId)
            tripDao.upsertPackingItems(packingItems.map { it.toEntity() })
        }
    }

    suspend fun upsertPackingItem(item: PackingItem) {
        tripDao.upsertPackingItems(listOf(item.toEntity()))
    }

    suspend fun upsertPackingItems(items: List<PackingItem>) {
        tripDao.upsertPackingItems(items.map { it.toEntity() })
    }

    suspend fun deletePackingItem(itemId: String) {
        tripDao.deletePackingItemById(itemId)
    }

    suspend fun startTripMode(tripId: String) {
        database.withTransaction {
            val existing = tripDao.getTripById(tripId) ?: return@withTransaction
            tripDao.deactivateOtherTrips(tripId)
            tripDao.upsertTrip(
                existing.copy(
                    isActiveTripMode = true,
                    statusCode = TripStatus.ONGOING.code,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun endTripMode(tripId: String, markCompleted: Boolean = true) {
        database.withTransaction {
            val existing = tripDao.getTripById(tripId) ?: return@withTransaction
            tripDao.upsertTrip(
                existing.copy(
                    isActiveTripMode = false,
                    statusCode = if (markCompleted) TripStatus.COMPLETED.code else existing.statusCode,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteTrip(tripId: String) {
        tripDao.deleteTripById(tripId)
    }
}

class RuleCustomizationRepository(
    private val database: AttireDatabase,
    private val dao: RuleCustomizationDao
) {
    fun observeRuleOverrides(): Flow<List<RulePreferenceOverride>> =
        dao.observeRuleOverrides().map { list -> list.map { it.toDomain() } }

    fun observeMatrixOverrides(): Flow<List<CompatibilityMatrixOverride>> =
        dao.observeMatrixOverrides().map { list -> list.map { it.toDomain() } }

    fun observeImportedRulePacks(): Flow<List<ImportedRulePack>> =
        dao.observeImportedRulePacks().map { list -> list.map { it.toDomain() } }

    fun observeCustomizationState(): Flow<RuleCustomizationState> = combine(
        observeRuleOverrides(),
        observeMatrixOverrides()
    ) { rules, matrix ->
        RuleCustomizationState.fromEntities(rules, matrix)
    }

    suspend fun getCustomizationState(): RuleCustomizationState {
        val rules = dao.getAllRuleOverrides().map { it.toDomain() }
        val matrix = dao.getAllMatrixOverrides().map { it.toDomain() }
        return RuleCustomizationState.fromEntities(rules, matrix)
    }

    suspend fun setRuleEnabled(ruleId: String, enabled: Boolean) {
        dao.upsertRuleOverride(
            RulePreferenceOverride(
                ruleId = ruleId,
                isEnabled = enabled,
                updatedAtEpochMs = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun setMatrixRating(
        matrixType: CompatibilityMatrixType,
        keyA: String,
        keyB: String,
        rating: MatrixRating
    ) {
        dao.upsertMatrixOverride(
            CompatibilityMatrixOverride(
                matrixType = matrixType,
                keyA = keyA,
                keyB = keyB,
                rating = rating,
                updatedAtEpochMs = System.currentTimeMillis()
            ).toEntity()
        )
    }

    suspend fun importAndActivateRulePack(rawJson: String): RulePackValidationResult {
        val validation = RulePackValidator.parseAndValidate(rawJson)
        if (validation !is RulePackValidationResult.Valid) return validation

        val payload = validation.payload
        val now = System.currentTimeMillis()
        database.withTransaction {
            dao.deactivateAllRulePacks()
            dao.upsertImportedRulePack(
                ImportedRulePack(
                    packId = payload.packId,
                    name = payload.name,
                    schemaVersion = payload.schemaVersion,
                    version = payload.version,
                    isActive = true,
                    rawJson = rawJson,
                    importedAtEpochMs = now
                ).toEntity()
            )
            val ruleEntities = payload.softRuleOverrides.map { (ruleId, enabled) ->
                RulePreferenceOverride(ruleId, enabled, now).toEntity()
            }
            if (ruleEntities.isNotEmpty()) dao.upsertRuleOverrides(ruleEntities)

            val matrixEntities = payload.matrixOverrides.map { item ->
                CompatibilityMatrixOverride(
                    matrixType = CompatibilityMatrixType.fromCode(item.matrixTypeCode),
                    keyA = item.keyA,
                    keyB = item.keyB,
                    rating = MatrixRating.entries.firstOrNull { it.name == item.ratingCode } ?: MatrixRating.NEUTRAL,
                    updatedAtEpochMs = now
                ).toEntity()
            }
            if (matrixEntities.isNotEmpty()) dao.upsertMatrixOverrides(matrixEntities)
        }
        return validation
    }

    suspend fun rollbackRulePacks() {
        database.withTransaction {
            dao.deactivateAllRulePacks()
            dao.deleteAllRuleOverrides()
            dao.deleteAllMatrixOverrides()
        }
    }

    suspend fun resetAllCustomizations() {
        database.withTransaction {
            dao.deleteAllRuleOverrides()
            dao.deleteAllMatrixOverrides()
        }
    }
}

class ScheduleImportRepository(
    private val dao: ImportSourceDao
) {
    fun observeAll(): Flow<List<ImportSourceRecord>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun getAll(): List<ImportSourceRecord> =
        dao.getAll().map { it.toDomain() }

    suspend fun recordImport(record: ImportSourceRecord) {
        dao.upsert(record.toEntity())
    }
}
