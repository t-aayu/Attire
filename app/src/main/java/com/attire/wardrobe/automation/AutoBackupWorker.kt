package com.attire.wardrobe.automation

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.attire.wardrobe.AttireApplication
import com.attire.wardrobe.core.model.BackupOrigin
import com.attire.wardrobe.data.backup.BackupRetentionManager
import com.attire.wardrobe.data.backup.TrackedAutoBackup
import com.attire.wardrobe.notifications.AttireNotificationManager
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as AttireApplication).container
        val prefs = container.appearancePreferencesRepository.preferencesFlow.first()
        if (!prefs.autoBackupEnabled) return Result.success()

        val treeUriStr = prefs.autoBackupTreeUri
        if (treeUriStr.isNullOrBlank()) {
            val msg = "Automatic backup destination needs to be configured."
            container.appearancePreferencesRepository.recordBackupOutcome(null, null, msg)
            if (prefs.backupFailureNotificationEnabled) {
                AttireNotificationManager(applicationContext).postBackupFailureNotification(msg)
            }
            return Result.success()
        }

        val password = container.backupCredentialStore.getAutoBackupPassword()
        if (password.isNullOrEmpty()) {
            val msg = "Automatic backup password is missing or Keystore credential expired."
            container.appearancePreferencesRepository.recordBackupOutcome(null, null, msg)
            if (prefs.backupFailureNotificationEnabled) {
                AttireNotificationManager(applicationContext).postBackupFailureNotification(msg)
            }
            return Result.success()
        }

        val currentHash = container.backupArchiveManager.computeAuthoritativeContentHash()
        if (currentHash == prefs.lastAutoBackupContentHash) {
            container.appearancePreferencesRepository.recordBackupOutcome(
                contentHash = currentHash,
                successTimestampMs = null,
                statusMessage = "Skipped automatic backup: no wardrobe or history changes."
            )
            return Result.success()
        }

        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
        val stamp = formatter.format(Instant.now().atZone(ZoneId.systemDefault()))
        val fileName = "${BackupRetentionManager.AUTO_BACKUP_PREFIX}$stamp${BackupRetentionManager.BACKUP_EXTENSION}"
        val treeUri = Uri.parse(treeUriStr)

        val result = container.backupArchiveManager.createBackupToSafDirectory(
            treeUri = treeUri,
            fileName = fileName,
            destinationLabel = prefs.autoBackupFolderLabel ?: "Selected Backup Folder",
            password = password.toCharArray(),
            encrypt = true,
            origin = BackupOrigin.AUTOMATIC
        )

        return if (result.success) {
            val now = System.currentTimeMillis()
            container.appearancePreferencesRepository.recordBackupOutcome(
                contentHash = result.contentHash,
                successTimestampMs = now,
                statusMessage = "Last automatic backup succeeded ($fileName)."
            )
            pruneOldAutoBackups(treeUri)
            Result.success()
        } else {
            val msg = result.errorMessage ?: "Automatic backup failed."
            container.appearancePreferencesRepository.recordBackupOutcome(null, null, msg)
            if (prefs.backupFailureNotificationEnabled) {
                AttireNotificationManager(applicationContext).postBackupFailureNotification(msg)
            }
            Result.success()
        }
    }

    private fun pruneOldAutoBackups(treeUri: Uri) {
        val dir = DocumentFile.fromTreeUri(applicationContext, treeUri) ?: return
        val tracked = dir.listFiles().mapNotNull { doc ->
            val name = doc.name ?: return@mapNotNull null
            if (!BackupRetentionManager.isTrackedAutoBackupName(name)) return@mapNotNull null
            TrackedAutoBackup(
                identifier = doc.uri.toString(),
                fileName = name,
                createdAtEpochMs = doc.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
            )
        }
        val toPrune = BackupRetentionManager.selectBackupsToPrune(tracked)
        toPrune.forEach { item ->
            runCatching {
                DocumentFile.fromSingleUri(applicationContext, Uri.parse(item.identifier))?.delete()
            }
        }
    }
}
