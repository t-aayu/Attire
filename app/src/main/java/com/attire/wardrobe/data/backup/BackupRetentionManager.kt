package com.attire.wardrobe.data.backup

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.WeekFields
import java.util.Locale

data class TrackedAutoBackup(
    val identifier: String, // DocumentFile URI or File path
    val fileName: String,
    val createdAtEpochMs: Long
)

/**
 * Implements the 7 daily + 4 weekly automatic backup retention policy.
 * A single backup may satisfy both a daily and a weekly slot.
 * Never deletes manual backups, pre-restore safety backups, unrelated files,
 * or the last remaining known-good backup.
 */
object BackupRetentionManager {

    const val AUTO_BACKUP_PREFIX = "Attire_Auto_"
    const val BACKUP_EXTENSION = ".attirebackup"
    const val MAX_DAILY_BACKUPS = 7
    const val MAX_WEEKLY_BACKUPS = 4

    fun isTrackedAutoBackupName(fileName: String): Boolean =
        fileName.startsWith(AUTO_BACKUP_PREFIX) && fileName.endsWith(BACKUP_EXTENSION)

    /**
     * Returns the list of [TrackedAutoBackup] identifiers that may be pruned,
     * preserving at least 1 known-good backup, up to 7 most recent daily backups,
     * and up to 4 most recent distinct ISO-week backups.
     */
    fun selectBackupsToPrune(
        trackedBackups: List<TrackedAutoBackup>,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<TrackedAutoBackup> {
        val eligible = trackedBackups
            .filter { isTrackedAutoBackupName(it.fileName) }
            .sortedByDescending { it.createdAtEpochMs }

        if (eligible.size <= 1) return emptyList()

        val keepIds = HashSet<String>()
        // Always preserve the newest known-good backup
        keepIds += eligible.first().identifier

        // Keep up to 7 most recent distinct days (latest backup per day)
        val dailyKept = HashSet<LocalDate>()
        for (item in eligible) {
            val date = Instant.ofEpochMilli(item.createdAtEpochMs).atZone(zoneId).toLocalDate()
            if (dailyKept.size < MAX_DAILY_BACKUPS && date !in dailyKept) {
                dailyKept += date
                keepIds += item.identifier
            }
        }

        // Keep up to 4 most recent distinct weeks (latest backup per week)
        val weekFields = WeekFields.of(Locale.ROOT)
        val weeklyKept = HashSet<String>()
        for (item in eligible) {
            val date = Instant.ofEpochMilli(item.createdAtEpochMs).atZone(zoneId).toLocalDate()
            val weekKey = "${date.get(weekFields.weekBasedYear())}-W${date.get(weekFields.weekOfWeekBasedYear())}"
            if (weeklyKept.size < MAX_WEEKLY_BACKUPS && weekKey !in weeklyKept) {
                weeklyKept += weekKey
                keepIds += item.identifier
            }
        }

        return eligible.filter { it.identifier !in keepIds }
    }
}
