package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.WearRecordDao
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class GarmentWearStats(
    val garmentId: String,
    val lastWornDateIso: String?,
    val distinctWearDays: Int,
    val wearSessionCount: Int,
    val daysSinceLastWear: Int?,
    val recentRecords: List<WearRecord>
)

class WearHistoryRepository(
    private val database: AttireDatabase,
    private val wearRecordDao: WearRecordDao
) {
    fun observeAllRecords(): Flow<List<WearRecord>> =
        wearRecordDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeRecentRecords(limit: Int = 180): Flow<List<WearRecord>> =
        wearRecordDao.observeRecent(limit).map { list -> list.map { it.toDomain() } }

    fun observeRecordsForDate(localDateIso: String): Flow<List<WearRecord>> =
        wearRecordDao.observeForDate(localDateIso).map { list -> list.map { it.toDomain() } }

    suspend fun getRecord(id: String): WearRecord? =
        wearRecordDao.getById(id)?.toDomain()

    /**
     * Saves or updates a wear record transactionally.
     * Prevents accidental duplicate confirmations for the exact same (date, segment, coreFingerprint)
     * when [deduplicateIdentical] is true, while still allowing intentional multiple outfits per day.
     */
    suspend fun saveWearRecord(
        record: WearRecord,
        deduplicateIdentical: Boolean = true
    ): WearRecord {
        return database.withTransaction {
            if (deduplicateIdentical) {
                val existingSameSegment = wearRecordDao.getByDateAndSegment(record.localDateIso, record.segment.code)?.toDomain()
                if (existingSameSegment != null &&
                    existingSameSegment.id != record.id &&
                    existingSameSegment.coreFingerprint() == record.coreFingerprint()
                ) {
                    return@withTransaction existingSameSegment
                }
            }
            wearRecordDao.upsertRecord(record.toEntity())
            wearRecordDao.deleteItems(record.id)
            wearRecordDao.insertItems(record.items.map { it.toEntity(record.id) })
            record
        }
    }

    suspend fun deleteWearRecord(id: String) {
        database.withTransaction {
            wearRecordDao.deleteItems(id)
            wearRecordDao.deleteById(id)
        }
    }

    companion object {
        fun computeGarmentStats(
            garmentId: String,
            allRecords: List<WearRecord>,
            todayDate: LocalDate = LocalDate.now()
        ): GarmentWearStats {
            val matching = allRecords.filter { rec ->
                rec.items.any { it.garmentId == garmentId }
            }.sortedWith(compareByDescending<WearRecord> { it.localDateIso }.thenByDescending { it.wornAtEpochMs })

            val distinctDates = matching.map { it.localDateIso }.distinct()
            val lastWornIso = distinctDates.firstOrNull()
            val daysSince = lastWornIso?.let { iso ->
                runCatching {
                    ChronoUnit.DAYS.between(LocalDate.parse(iso), todayDate).toInt().coerceAtLeast(0)
                }.getOrNull()
            }
            return GarmentWearStats(
                garmentId = garmentId,
                lastWornDateIso = lastWornIso,
                distinctWearDays = distinctDates.size,
                wearSessionCount = matching.size,
                daysSinceLastWear = daysSince,
                recentRecords = matching.take(10)
            )
        }
    }
}
