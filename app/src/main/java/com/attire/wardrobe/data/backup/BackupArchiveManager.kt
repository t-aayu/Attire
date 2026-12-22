package com.attire.wardrobe.data.backup

import android.content.Context
import android.net.Uri
import android.os.StatFs
import androidx.documentfile.provider.DocumentFile
import androidx.room.withTransaction
import com.attire.wardrobe.BuildConfig
import com.attire.wardrobe.core.common.AppVersionInfo
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.AvailabilityEventEntity
import com.attire.wardrobe.core.database.BackupHistoryEntity
import com.attire.wardrobe.core.database.CompatibilityMatrixOverrideEntity
import com.attire.wardrobe.core.database.DressScheduleEntity
import com.attire.wardrobe.core.database.DressScheduleEntryEntity
import com.attire.wardrobe.core.database.DressTemplateEntity
import com.attire.wardrobe.core.database.DressTemplateSlotEntity
import com.attire.wardrobe.core.database.FavouriteOutfitEntity
import com.attire.wardrobe.core.database.FavouriteOutfitItemEntity
import com.attire.wardrobe.core.database.GarmentEntity
import com.attire.wardrobe.core.database.GarmentMaintenanceEventEntity
import com.attire.wardrobe.core.database.GarmentPhotoEntity
import com.attire.wardrobe.core.database.GarmentSetEntity
import com.attire.wardrobe.core.database.GarmentSetMemberEntity
import com.attire.wardrobe.core.database.ImportSourceRecordEntity
import com.attire.wardrobe.core.database.ImportedRulePackEntity
import com.attire.wardrobe.core.database.OutfitFeedbackEntity
import com.attire.wardrobe.core.database.OutfitPlanEntity
import com.attire.wardrobe.core.database.OutfitPlanItemEntity
import com.attire.wardrobe.core.database.PackingItemEntity
import com.attire.wardrobe.core.database.RulePreferenceOverrideEntity
import com.attire.wardrobe.core.database.SelectedOutfitEntity
import com.attire.wardrobe.core.database.SelectedOutfitItemEntity
import com.attire.wardrobe.core.database.TripActivityEntity
import com.attire.wardrobe.core.database.TripEntity
import com.attire.wardrobe.core.database.WearRecordEntity
import com.attire.wardrobe.core.database.WearRecordItemEntity
import com.attire.wardrobe.core.database.WeatherLocationEntity
import com.attire.wardrobe.core.model.BackupHistoryRecord
import com.attire.wardrobe.core.model.BackupOperationType
import com.attire.wardrobe.core.model.BackupOrigin
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.NotificationPrivacyMode
import com.attire.wardrobe.core.model.RestoreMode
import com.attire.wardrobe.core.model.RotationPreferenceMode
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WidgetPrivacyMode
import com.attire.wardrobe.core.model.BackgroundWeatherInterval
import com.attire.wardrobe.core.model.WeatherRefreshInterval
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.core.preferences.ThemeMode
import com.attire.wardrobe.core.preferences.WardrobeViewMode
import com.attire.wardrobe.data.local.PhotoStorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class BackupVerificationStatus(val displayName: String) {
    VALID("Valid backup"),
    INCORRECT_PASSWORD("Incorrect password or authentication failure"),
    CORRUPTED("Corrupted backup"),
    UNSUPPORTED_VERSION("Unsupported backup version"),
    INCOMPLETE("Incomplete archive"),
    LIMIT_EXCEEDED("Resource limit exceeded")
}

enum class MergeConflictPolicy(val displayName: String) {
    KEEP_LOCAL("Keep local version"),
    USE_BACKUP("Use backup version"),
    USE_NEWER("Use newer timestamp")
}

data class BackupPreview(
    val status: BackupVerificationStatus,
    val message: String,
    val manifest: BackupManifest? = null,
    val estimatedSizeBytes: Long = 0L,
    val newGarments: Int = 0,
    val identicalGarments: Int = 0,
    val conflictingGarments: Int = 0
)

data class BackupCreationResult(
    val success: Boolean,
    val fileName: String,
    val sizeBytes: Long,
    val contentHash: String,
    val manifest: BackupManifest? = null,
    val errorMessage: String? = null
)

data class RestoreResult(
    val success: Boolean,
    val message: String,
    val safetyBackupPath: String? = null,
    val importedGarments: Int = 0,
    val skippedIdentical: Int = 0,
    val conflictsResolved: Int = 0
)

class BackupArchiveManager(
    private val context: Context,
    private val database: AttireDatabase,
    private val preferencesRepository: AppearancePreferencesRepository,
    private val photoStorageManager: PhotoStorageManager
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val operationMutex = Mutex()

    private val stagingRoot: File
        get() = File(context.filesDir, "backup_staging").apply { mkdirs() }

    private val safetyBackupRoot: File
        get() = File(context.filesDir, "safety_backups").apply { mkdirs() }

    private val restoreJournalFile: File
        get() = File(context.filesDir, "restore_journal.json")

    fun observeBackupHistory(limit: Int = 50): Flow<List<BackupHistoryRecord>> =
        database.backupHistoryDao().observeRecent(limit).map { list ->
            list.map { e ->
                BackupHistoryRecord(
                    id = e.id,
                    operationType = BackupOperationType.fromCode(e.operationTypeCode),
                    origin = BackupOrigin.fromCode(e.originCode),
                    timestampEpochMs = e.timestampEpochMs,
                    fileName = e.fileName,
                    destinationLabel = e.destinationLabel,
                    sizeBytes = e.sizeBytes,
                    verificationPassed = e.verificationPassed,
                    success = e.success,
                    restoreMode = e.restoreModeCode?.let(RestoreMode::fromCode),
                    summaryMessage = e.summaryMessage
                )
            }
        }

    suspend fun computeAuthoritativeContentHash(): String = withContext(Dispatchers.IO) {
        val snapshot = captureSnapshot(createdAtMs = 0L, isEncrypted = true)
        val digest = MessageDigest.getInstance("SHA-256")
        listOf(
            json.encodeToString(snapshot.garments),
            json.encodeToString(snapshot.sets),
            json.encodeToString(snapshot.templates),
            json.encodeToString(snapshot.selectedOutfits),
            json.encodeToString(snapshot.wearRecords),
            json.encodeToString(snapshot.plans),
            json.encodeToString(snapshot.favourites),
            json.encodeToString(snapshot.feedback),
            json.encodeToString(snapshot.events),
            json.encodeToString(snapshot.locations),
            json.encodeToString(snapshot.settings)
        ).forEach { part ->
            digest.update(part.toByteArray(Charsets.UTF_8))
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun createBackupToUri(
        destinationUri: Uri,
        fileName: String,
        destinationLabel: String,
        password: CharArray?,
        encrypt: Boolean,
        origin: BackupOrigin
    ): BackupCreationResult = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            if (encrypt && (password == null || password.isEmpty())) {
                return@withContext BackupCreationResult(false, fileName, 0L, "", errorMessage = "Password is required for encrypted backup.")
            }
            val stagedFile = File(stagingRoot, "stage_${UUID.randomUUID()}.attirebackup")
            try {
                val built = buildAndVerifyStagedArchive(stagedFile, password, encrypt)
                if (!built.success) {
                    recordHistory(
                        BackupOperationType.BACKUP, origin, fileName, destinationLabel,
                        0L, false, false, null, built.errorMessage
                    )
                    return@withContext built
                }
                context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                    stagedFile.inputStream().use { it.copyTo(out) }
                    out.flush()
                } ?: return@withContext BackupCreationResult(false, fileName, 0L, built.contentHash, errorMessage = "Could not open destination output stream.")

                recordHistory(
                    BackupOperationType.BACKUP, origin, fileName, destinationLabel,
                    built.sizeBytes, true, true, null,
                    "Verified ${built.manifest?.counts?.garments ?: 0} garments, ${built.manifest?.counts?.photos ?: 0} photos."
                )
                built
            } catch (e: Exception) {
                recordHistory(
                    BackupOperationType.BACKUP, origin, fileName, destinationLabel,
                    0L, false, false, null, "Backup failed: ${e.javaClass.simpleName}"
                )
                BackupCreationResult(false, fileName, 0L, "", errorMessage = "Backup failed: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                stagedFile.delete()
            }
        }
    }

    suspend fun createBackupToSafDirectory(
        treeUri: Uri,
        fileName: String,
        destinationLabel: String,
        password: CharArray?,
        encrypt: Boolean,
        origin: BackupOrigin
    ): BackupCreationResult = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            if (encrypt && (password == null || password.isEmpty())) {
                return@withContext BackupCreationResult(false, fileName, 0L, "", errorMessage = "Password is required for encrypted backup.")
            }
            val dir = DocumentFile.fromTreeUri(context, treeUri)
            if (dir == null || !dir.exists() || !dir.canWrite()) {
                val msg = "Backup folder permission is unavailable or revoked."
                recordHistory(BackupOperationType.BACKUP, origin, fileName, destinationLabel, 0L, false, false, null, msg)
                return@withContext BackupCreationResult(false, fileName, 0L, "", errorMessage = msg)
            }
            val stagedFile = File(stagingRoot, "stage_${UUID.randomUUID()}.attirebackup")
            val tempDocName = ".tmp_$fileName"
            var tempDoc: DocumentFile? = null
            try {
                val built = buildAndVerifyStagedArchive(stagedFile, password, encrypt)
                if (!built.success) {
                    recordHistory(BackupOperationType.BACKUP, origin, fileName, destinationLabel, 0L, false, false, null, built.errorMessage)
                    return@withContext built
                }

                tempDoc = dir.createFile("application/octet-stream", tempDocName)
                if (tempDoc == null) {
                    val msg = "Could not create backup file in destination folder."
                    recordHistory(BackupOperationType.BACKUP, origin, fileName, destinationLabel, 0L, false, false, null, msg)
                    return@withContext BackupCreationResult(false, fileName, 0L, built.contentHash, errorMessage = msg)
                }

                context.contentResolver.openOutputStream(tempDoc.uri)?.use { out ->
                    stagedFile.inputStream().use { it.copyTo(out) }
                    out.flush()
                } ?: throw IllegalStateException("Unable to write to SAF file.")

                val renamed = tempDoc.renameTo(fileName)
                if (!renamed) {
                    // Some SAF providers do not support renameTo; fallback to direct create + delete temp
                    val finalDoc = dir.createFile("application/octet-stream", fileName)
                        ?: throw IllegalStateException("Destination provider could not finalize backup file.")
                    context.contentResolver.openOutputStream(finalDoc.uri)?.use { out ->
                        stagedFile.inputStream().use { it.copyTo(out) }
                        out.flush()
                    } ?: throw IllegalStateException("Unable to write finalized SAF file.")
                    tempDoc.delete()
                }

                recordHistory(
                    BackupOperationType.BACKUP, origin, fileName, destinationLabel,
                    built.sizeBytes, true, true, null,
                    "Verified ${built.manifest?.counts?.garments ?: 0} garments, ${built.manifest?.counts?.photos ?: 0} photos."
                )
                built
            } catch (e: Exception) {
                runCatching { tempDoc?.delete() }
                val msg = "Automatic backup failed: ${e.javaClass.simpleName}"
                recordHistory(BackupOperationType.BACKUP, origin, fileName, destinationLabel, 0L, false, false, null, msg)
                BackupCreationResult(false, fileName, 0L, "", errorMessage = msg)
            } finally {
                stagedFile.delete()
            }
        }
    }

    suspend fun createBackupToFile(
        targetFile: File,
        password: CharArray?,
        encrypt: Boolean,
        origin: BackupOrigin = BackupOrigin.MANUAL
    ): BackupCreationResult = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            val staged = File(stagingRoot, "stage_${UUID.randomUUID()}.attirebackup")
            try {
                val built = buildAndVerifyStagedArchive(staged, password, encrypt)
                if (!built.success) return@withContext built
                targetFile.parentFile?.mkdirs()
                staged.copyTo(targetFile, overwrite = true)
                built
            } finally {
                staged.delete()
            }
        }
    }

    suspend fun verifyBackupFromUri(uri: Uri, password: CharArray?): BackupPreview =
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext BackupPreview(BackupVerificationStatus.INCOMPLETE, "Could not open backup file.")
            val preview = previewFromBytes(bytes, password)
            recordHistory(
                BackupOperationType.VERIFY,
                BackupOrigin.MANUAL,
                uri.lastPathSegment,
                null,
                bytes.size.toLong(),
                preview.status == BackupVerificationStatus.VALID,
                preview.status == BackupVerificationStatus.VALID,
                null,
                preview.message
            )
            preview
        }

    suspend fun verifyBackupFromFile(file: File, password: CharArray?): BackupPreview =
        withContext(Dispatchers.IO) {
            if (!file.exists()) {
                return@withContext BackupPreview(BackupVerificationStatus.INCOMPLETE, "Backup file does not exist.")
            }
            previewFromBytes(file.readBytes(), password)
        }

    suspend fun previewBackupFromBytes(bytes: ByteArray, password: CharArray?): BackupPreview =
        withContext(Dispatchers.IO) { previewFromBytes(bytes, password) }

    suspend fun restoreFromUri(
        uri: Uri,
        password: CharArray?,
        mode: RestoreMode,
        conflictPolicy: MergeConflictPolicy,
        safetyPassword: CharArray?
    ): RestoreResult = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext RestoreResult(false, "Could not read selected backup file.")
            restoreFromBytesInternal(bytes, password, mode, conflictPolicy, safetyPassword)
        }
    }

    suspend fun restoreFromBytes(
        bytes: ByteArray,
        password: CharArray?,
        mode: RestoreMode,
        conflictPolicy: MergeConflictPolicy,
        safetyPassword: CharArray?
    ): RestoreResult = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            restoreFromBytesInternal(bytes, password, mode, conflictPolicy, safetyPassword)
        }
    }

    /**
     * Detects and cleans up any interrupted restore operation recorded in [restoreJournalFile].
     */
    suspend fun recoverInterruptedRestoreIfAny(): String? = withContext(Dispatchers.IO) {
        val journalFile = restoreJournalFile
        if (!journalFile.exists()) return@withContext null
        val journal = runCatching {
            json.decodeFromString<RestoreJournal>(journalFile.readText())
        }.getOrNull()
        runCatching { File(journal?.stagingDirPath.orEmpty()).deleteRecursively() }
        journalFile.delete()
        if (journal != null) {
            val msg = "Recovered from interrupted restore (${journal.phase}); temporary staging cleaned."
            recordHistory(BackupOperationType.RESTORE, BackupOrigin.SAFETY, null, null, null, false, false, null, msg)
            msg
        } else {
            null
        }
    }

    suspend fun clearReplaceableCaches(): Long = withContext(Dispatchers.IO) {
        var freed = 0L
        stagingRoot.listFiles()?.forEach { f ->
            freed += f.length()
            f.deleteRecursively()
        }
        // Clear expired/stale weather cache only (never touch managed garment photos or safety backups)
        database.weatherDao().clearAllCache()
        freed
    }

    suspend fun estimateStorageUsage(): StorageUsageSummary = withContext(Dispatchers.IO) {
        val garments = database.garmentDao().observeActiveGarments().first().size +
            database.garmentDao().observeArchivedGarments().first().size
        val photosDir = File(context.filesDir, "photos")
        val thumbsDir = File(context.filesDir, "thumbnails")
        val photoBytes = folderSize(photosDir)
        val thumbBytes = folderSize(thumbsDir)
        val dbFile = context.getDatabasePath("attire_wardrobe.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
        val safetyBytes = folderSize(safetyBackupRoot)
        StorageUsageSummary(
            garmentCount = garments,
            photoBytes = photoBytes,
            thumbnailBytes = thumbBytes,
            databaseBytes = dbBytes,
            safetyBackupBytes = safetyBytes
        )
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private suspend fun buildAndVerifyStagedArchive(
        stagedFile: File,
        password: CharArray?,
        encrypt: Boolean
    ): BackupCreationResult {
        val now = System.currentTimeMillis()
        val snapshot = captureSnapshot(createdAtMs = now, isEncrypted = encrypt)

        val rawZip = ByteArrayOutputStream()
        val fileHashes = LinkedHashMap<String, String>()
        val photoBytesByEntry = LinkedHashMap<String, ByteArray>()

        for (photo in snapshot.garments.photos) {
            val file = photoStorageManager.resolveFile(photo.relativePath)
            if (file.exists() && file.isFile) {
                val bytes = file.readBytes()
                photoBytesByEntry[photo.archiveEntryPath] = bytes
            }
        }

        val jsonEntries = linkedMapOf(
            "garments.json" to json.encodeToString(snapshot.garments).toByteArray(Charsets.UTF_8),
            "garment_sets.json" to json.encodeToString(snapshot.sets).toByteArray(Charsets.UTF_8),
            "dress_templates.json" to json.encodeToString(snapshot.templates).toByteArray(Charsets.UTF_8),
            "selected_outfits.json" to json.encodeToString(snapshot.selectedOutfits).toByteArray(Charsets.UTF_8),
            "wear_history.json" to json.encodeToString(snapshot.wearRecords).toByteArray(Charsets.UTF_8),
            "outfit_plans.json" to json.encodeToString(snapshot.plans).toByteArray(Charsets.UTF_8),
            "favourites.json" to json.encodeToString(snapshot.favourites).toByteArray(Charsets.UTF_8),
            "feedback.json" to json.encodeToString(snapshot.feedback).toByteArray(Charsets.UTF_8),
            "availability_events.json" to json.encodeToString(snapshot.events).toByteArray(Charsets.UTF_8),
            "weather_locations.json" to json.encodeToString(snapshot.locations).toByteArray(Charsets.UTF_8),
            "settings.json" to json.encodeToString(snapshot.settings).toByteArray(Charsets.UTF_8),
            "phase5.json" to json.encodeToString(snapshot.phase5).toByteArray(Charsets.UTF_8)
        )

        jsonEntries.forEach { (name, bytes) -> fileHashes[name] = sha256(bytes) }
        photoBytesByEntry.forEach { (name, bytes) -> fileHashes[name] = sha256(bytes) }

        val manifest = BackupManifest(
            formatVersion = BackupManifest.CURRENT_FORMAT_VERSION,
            appVersion = BuildConfig.VERSION_NAME,
            dbSchemaVersion = 10,
            rulePackVersion = AppVersionInfo.RULEBOOK_VERSION,
            createdAtEpochMs = now,
            isEncrypted = encrypt,
            counts = BackupRecordCounts(
                garments = snapshot.garments.garments.size,
                photos = photoBytesByEntry.size,
                garmentSets = snapshot.sets.size,
                dressTemplates = snapshot.templates.size,
                selectedOutfits = snapshot.selectedOutfits.size,
                wearRecords = snapshot.wearRecords.size,
                outfitPlans = snapshot.plans.size,
                favouriteOutfits = snapshot.favourites.size,
                feedback = snapshot.feedback.size,
                availabilityEvents = snapshot.events.size,
                weatherLocations = snapshot.locations.size,
                dressSchedules = snapshot.phase5.dressSchedules.size,
                trips = snapshot.phase5.trips.size,
                packingItems = snapshot.phase5.packingItems.size,
                ruleOverrides = snapshot.phase5.ruleOverrides.size + snapshot.phase5.matrixOverrides.size
            ),
            fileSha256 = fileHashes
        )

        ZipOutputStream(rawZip).use { zos ->
            fun writeEntry(name: String, bytes: ByteArray) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(bytes)
                zos.closeEntry()
            }
            writeEntry("manifest.json", json.encodeToString(manifest).toByteArray(Charsets.UTF_8))
            jsonEntries.forEach { (name, bytes) -> writeEntry(name, bytes) }
            photoBytesByEntry.forEach { (name, bytes) -> writeEntry(name, bytes) }
        }

        val finalBytes = if (encrypt) {
            BackupCrypto.encrypt(rawZip.toByteArray(), password!!)
        } else {
            rawZip.toByteArray()
        }

        stagedFile.parentFile?.mkdirs()
        stagedFile.writeBytes(finalBytes)

        // Verify the staged archive before reporting success
        val verified = previewFromBytes(finalBytes, password)
        if (verified.status != BackupVerificationStatus.VALID) {
            return BackupCreationResult(
                success = false,
                fileName = stagedFile.name,
                sizeBytes = 0L,
                contentHash = "",
                errorMessage = "Post-write verification failed: ${verified.message}"
            )
        }

        val contentHash = sha256(
            jsonEntries.values.fold(ByteArrayOutputStream()) { acc, b -> acc.apply { write(b) } }.toByteArray()
        )

        return BackupCreationResult(
            success = true,
            fileName = stagedFile.name,
            sizeBytes = stagedFile.length(),
            contentHash = contentHash,
            manifest = manifest
        )
    }

    private suspend fun previewFromBytes(bytes: ByteArray, password: CharArray?): BackupPreview {
        val extracted = extractAndValidateZip(bytes, password)
        if (extracted.status != BackupVerificationStatus.VALID || extracted.parsed == null) {
            return BackupPreview(extracted.status, extracted.message, estimatedSizeBytes = bytes.size.toLong())
        }
        val parsed = extracted.parsed
        val existingGarments = (database.garmentDao().observeActiveGarments().first() +
            database.garmentDao().observeArchivedGarments().first()).associateBy { it.id }

        var newCount = 0
        var identicalCount = 0
        var conflictCount = 0
        for (bg in parsed.garments.garments) {
            val local = existingGarments[bg.id]
            if (local == null) {
                newCount++
            } else if (local.updatedAtEpochMs == bg.updatedAtEpochMs && local.displayName == bg.displayName) {
                identicalCount++
            } else {
                conflictCount++
            }
        }

        return BackupPreview(
            status = BackupVerificationStatus.VALID,
            message = "Backup verified (${parsed.manifest.counts.garments} garments, ${parsed.manifest.counts.photos} photos).",
            manifest = parsed.manifest,
            estimatedSizeBytes = bytes.size.toLong(),
            newGarments = newCount,
            identicalGarments = identicalCount,
            conflictingGarments = conflictCount
        )
    }

    private data class ExtractedArchive(
        val status: BackupVerificationStatus,
        val message: String,
        val parsed: ParsedArchive? = null
    )

    private data class ParsedArchive(
        val manifest: BackupManifest,
        val garments: BackupGarmentsPayload,
        val sets: List<BackupGarmentSet>,
        val templates: List<BackupDressTemplate>,
        val selectedOutfits: List<BackupSelectedOutfit>,
        val wearRecords: List<BackupWearRecord>,
        val plans: List<BackupOutfitPlan>,
        val favourites: List<BackupFavouriteOutfit>,
        val feedback: List<BackupOutfitFeedback>,
        val events: List<BackupAvailabilityEvent>,
        val locations: List<BackupWeatherLocation>,
        val settings: BackupSettingsPayload,
        val phase5: BackupPhase5Payload,
        val photoBytes: Map<String, ByteArray>
    )

    private fun extractAndValidateZip(bytes: ByteArray, password: CharArray?): ExtractedArchive {
        if (bytes.size < 4) {
            return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "File is empty or truncated.")
        }
        val zipBytes = when {
            BackupCrypto.isEncryptedContainer(bytes) -> {
                if (password == null || password.isEmpty()) {
                    return ExtractedArchive(BackupVerificationStatus.INCORRECT_PASSWORD, "Backup password is required.")
                }
                try {
                    BackupCrypto.decrypt(bytes, password)
                } catch (e: BackupCrypto.InvalidPasswordException) {
                    return ExtractedArchive(BackupVerificationStatus.INCORRECT_PASSWORD, e.message ?: "Incorrect password.")
                } catch (e: BackupCrypto.UnsupportedFormatException) {
                    return ExtractedArchive(BackupVerificationStatus.UNSUPPORTED_VERSION, e.message ?: "Unsupported format.")
                } catch (e: Exception) {
                    return ExtractedArchive(BackupVerificationStatus.CORRUPTED, e.message ?: "Corrupted encrypted container.")
                }
            }
            BackupCrypto.isZipContainer(bytes) -> bytes
            else -> return ExtractedArchive(BackupVerificationStatus.UNSUPPORTED_VERSION, "Unrecognised backup file header.")
        }

        val entries = LinkedHashMap<String, ByteArray>()
        var totalExpanded = 0L

        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        if (entries.size >= MAX_ENTRIES) {
                            return ExtractedArchive(BackupVerificationStatus.LIMIT_EXCEEDED, "Archive exceeds maximum entry count ($MAX_ENTRIES).")
                        }
                        val name = entry.name
                        if (!isSafeArchivePath(name)) {
                            return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Unsafe archive entry path: $name")
                        }
                        if (name in entries) {
                            return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Duplicate archive entry: $name")
                        }
                        val maxEntrySize = if (name.startsWith("photos/")) MAX_PHOTO_BYTES else MAX_JSON_BYTES
                        val buf = ByteArray(8192)
                        val out = ByteArrayOutputStream()
                        var entryBytes = 0L
                        var read = zis.read(buf)
                        while (read > 0) {
                            entryBytes += read
                            totalExpanded += read
                            if (entryBytes > maxEntrySize || totalExpanded > MAX_TOTAL_EXPANDED_BYTES) {
                                return ExtractedArchive(BackupVerificationStatus.LIMIT_EXCEEDED, "Archive exceeds safety size limit.")
                            }
                            out.write(buf, 0, read)
                            read = zis.read(buf)
                        }
                        entries[name] = out.toByteArray()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Invalid ZIP archive: ${e.javaClass.simpleName}")
        }

        val manifestBytes = entries["manifest.json"]
            ?: return ExtractedArchive(BackupVerificationStatus.INCOMPLETE, "Missing manifest.json.")

        val manifest = runCatching {
            json.decodeFromString<BackupManifest>(manifestBytes.toString(Charsets.UTF_8))
        }.getOrElse {
            return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Malformed manifest.json.")
        }

        if (manifest.formatVersion > BackupManifest.CURRENT_FORMAT_VERSION) {
            return ExtractedArchive(
                BackupVerificationStatus.UNSUPPORTED_VERSION,
                "Backup format v${manifest.formatVersion} is newer than supported v${BackupManifest.CURRENT_FORMAT_VERSION}."
            )
        }

        val requiredJson = listOf(
            "garments.json", "garment_sets.json", "dress_templates.json",
            "selected_outfits.json", "wear_history.json", "outfit_plans.json",
            "favourites.json", "feedback.json", "availability_events.json",
            "weather_locations.json", "settings.json"
        )
        for (req in requiredJson) {
            if (req !in entries) {
                return ExtractedArchive(BackupVerificationStatus.INCOMPLETE, "Missing required entry: $req")
            }
        }

        for ((path, expectedHash) in manifest.fileSha256) {
            val actualBytes = entries[path]
                ?: return ExtractedArchive(BackupVerificationStatus.INCOMPLETE, "Missing file referenced in manifest: $path")
            if (sha256(actualBytes) != expectedHash) {
                return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Integrity checksum mismatch for $path.")
            }
        }

        return try {
            val garmentsPayload = json.decodeFromString<BackupGarmentsPayload>(entries["garments.json"]!!.toString(Charsets.UTF_8))
            val photos = LinkedHashMap<String, ByteArray>()
            for (photo in garmentsPayload.photos) {
                val pBytes = entries[photo.archiveEntryPath]
                    ?: return ExtractedArchive(BackupVerificationStatus.INCOMPLETE, "Missing photograph ${photo.archiveEntryPath}.")
                if (!hasValidImageMagic(pBytes)) {
                    return ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Invalid image data in ${photo.archiveEntryPath}.")
                }
                photos[photo.archiveEntryPath] = pBytes
            }

            ExtractedArchive(
                status = BackupVerificationStatus.VALID,
                message = "Valid backup",
                parsed = ParsedArchive(
                    manifest = manifest,
                    garments = garmentsPayload,
                    sets = json.decodeFromString(entries["garment_sets.json"]!!.toString(Charsets.UTF_8)),
                    templates = json.decodeFromString(entries["dress_templates.json"]!!.toString(Charsets.UTF_8)),
                    selectedOutfits = json.decodeFromString(entries["selected_outfits.json"]!!.toString(Charsets.UTF_8)),
                    wearRecords = json.decodeFromString(entries["wear_history.json"]!!.toString(Charsets.UTF_8)),
                    plans = json.decodeFromString(entries["outfit_plans.json"]!!.toString(Charsets.UTF_8)),
                    favourites = json.decodeFromString(entries["favourites.json"]!!.toString(Charsets.UTF_8)),
                    feedback = json.decodeFromString(entries["feedback.json"]!!.toString(Charsets.UTF_8)),
                    events = json.decodeFromString(entries["availability_events.json"]!!.toString(Charsets.UTF_8)),
                    locations = json.decodeFromString(entries["weather_locations.json"]!!.toString(Charsets.UTF_8)),
                    settings = json.decodeFromString(entries["settings.json"]!!.toString(Charsets.UTF_8)),
                    phase5 = entries["phase5.json"]?.let {
                        json.decodeFromString<BackupPhase5Payload>(it.toString(Charsets.UTF_8))
                    } ?: BackupPhase5Payload(),
                    photoBytes = photos
                )
            )
        } catch (e: Exception) {
            ExtractedArchive(BackupVerificationStatus.CORRUPTED, "Malformed JSON payload: ${e.javaClass.simpleName}")
        }
    }

    private suspend fun restoreFromBytesInternal(
        bytes: ByteArray,
        password: CharArray?,
        mode: RestoreMode,
        conflictPolicy: MergeConflictPolicy,
        safetyPassword: CharArray?
    ): RestoreResult {
        val extracted = extractAndValidateZip(bytes, password)
        if (extracted.status != BackupVerificationStatus.VALID || extracted.parsed == null) {
            return RestoreResult(false, extracted.message)
        }
        val parsed = extracted.parsed

        // Check available internal storage before destructive operations
        val statFs = StatFs(context.filesDir.absolutePath)
        val neededBytes = parsed.photoBytes.values.sumOf { it.size.toLong() } + (bytes.size * 2L) + 1024L * 1024L
        if (statFs.availableBytes < neededBytes) {
            return RestoreResult(false, "Insufficient free storage to safely stage and restore backup.")
        }

        // Mandatory pre-restore safety backup when existing data is present
        val existingCount = database.garmentDao().observeActiveGarments().first().size +
            database.wearRecordDao().observeAll().first().size
        var safetyPath: String? = null
        if (existingCount > 0) {
            val safetyName = "Safety_${DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").format(Instant.now().atZone(ZoneId.systemDefault()))}.attirebackup"
            val safetyFile = File(safetyBackupRoot, safetyName)
            val useSafetyPass = safetyPassword?.takeIf { it.isNotEmpty() } ?: password?.takeIf { it.isNotEmpty() }
            val safetyRes = buildAndVerifyStagedArchive(safetyFile, useSafetyPass, encrypt = useSafetyPass != null)
            if (!safetyRes.success) {
                return RestoreResult(false, "Aborted: could not create pre-restore safety backup (${safetyRes.errorMessage}).")
            }
            safetyPath = safetyFile.absolutePath
            recordHistory(
                BackupOperationType.SAFETY_BACKUP, BackupOrigin.SAFETY, safetyName,
                "Internal Safety Backups", safetyRes.sizeBytes, true, true, null,
                "Pre-restore safety backup verified."
            )
        }

        val opId = UUID.randomUUID().toString()
        val opStaging = File(stagingRoot, "restore_$opId").apply { mkdirs() }
        fun writeJournal(phase: String) {
            restoreJournalFile.writeText(
                json.encodeToString(
                    RestoreJournal(
                        operationId = opId,
                        phase = phase,
                        stagingDirPath = opStaging.absolutePath,
                        safetyBackupPath = safetyPath,
                        startedAtEpochMs = System.currentTimeMillis()
                    )
                )
            )
        }

        return try {
            writeJournal("STAGING")
            // Stage photo files into app-private staging before touching live DB
            val stagedPhotos = LinkedHashMap<String, File>()
            for ((entryPath, pBytes) in parsed.photoBytes) {
                val safeName = entryPath.replace("/", "_")
                val f = File(opStaging, safeName)
                f.writeBytes(pBytes)
                stagedPhotos[entryPath] = f
            }

            var importedGarments = 0
            var skippedIdentical = 0
            var conflictsResolved = 0

            database.withTransaction {
                if (mode == RestoreMode.FULL_REPLACE) {
                    clearAuthoritativeTablesForFullReplace()
                    insertFullParsedData(parsed)
                    importedGarments = parsed.garments.garments.size
                } else {
                    val mergeStats = mergeParsedData(parsed, conflictPolicy)
                    importedGarments = mergeStats.first
                    skippedIdentical = mergeStats.second
                    conflictsResolved = mergeStats.third
                }
            }
            writeJournal("DB_APPLIED")

            // Commit managed photo files (copy into relativePath if absent)
            for (photo in parsed.garments.photos) {
                val stagedFile = stagedPhotos[photo.archiveEntryPath] ?: continue
                val destFile = photoStorageManager.resolveFile(photo.relativePath)
                destFile.parentFile?.mkdirs()
                if (!destFile.exists()) {
                    stagedFile.copyTo(destFile, overwrite = false)
                }
            }
            writeJournal("FILES_COMMITTED")

            if (mode == RestoreMode.FULL_REPLACE) {
                restorePortableSettings(parsed.settings)
            }

            restoreJournalFile.delete()
            opStaging.deleteRecursively()

            val msg = if (mode == RestoreMode.FULL_REPLACE) {
                "Full replacement restore completed ($importedGarments garments)."
            } else {
                "Merge restore completed ($importedGarments new, $skippedIdentical identical, $conflictsResolved conflict(s) resolved)."
            }
            recordHistory(
                BackupOperationType.RESTORE, BackupOrigin.MANUAL, null, null,
                bytes.size.toLong(), true, true, mode, msg
            )
            RestoreResult(true, msg, safetyPath, importedGarments, skippedIdentical, conflictsResolved)
        } catch (e: Exception) {
            val msg = "Restore failed and was rolled back: ${e.message ?: e.javaClass.simpleName}"
            recordHistory(
                BackupOperationType.RESTORE, BackupOrigin.MANUAL, null, null,
                bytes.size.toLong(), true, false, mode, msg
            )
            RestoreResult(false, msg, safetyPath)
        }
    }

    private fun clearAuthoritativeTablesForFullReplace() {
        val sqlDb = database.openHelper.writableDatabase
        sqlDb.execSQL("DELETE FROM outfit_plan_items")
        sqlDb.execSQL("DELETE FROM outfit_plans")
        sqlDb.execSQL("DELETE FROM availability_events")
        sqlDb.execSQL("DELETE FROM outfit_feedback")
        sqlDb.execSQL("DELETE FROM favourite_outfit_items")
        sqlDb.execSQL("DELETE FROM favourite_outfits")
        sqlDb.execSQL("DELETE FROM wear_record_items")
        sqlDb.execSQL("DELETE FROM wear_records")
        sqlDb.execSQL("DELETE FROM garment_maintenance_events")
        sqlDb.execSQL("DELETE FROM packing_items")
        sqlDb.execSQL("DELETE FROM trip_activities")
        sqlDb.execSQL("DELETE FROM trips")
        sqlDb.execSQL("DELETE FROM dress_schedule_entries")
        sqlDb.execSQL("DELETE FROM dress_schedules")
        sqlDb.execSQL("DELETE FROM rule_preference_overrides")
        sqlDb.execSQL("DELETE FROM compatibility_matrix_overrides")
        sqlDb.execSQL("DELETE FROM imported_rule_packs")
        sqlDb.execSQL("DELETE FROM import_source_records")
        sqlDb.execSQL("DELETE FROM selected_outfit_items")
        sqlDb.execSQL("DELETE FROM selected_outfits")
        sqlDb.execSQL("DELETE FROM dress_template_slots")
        sqlDb.execSQL("DELETE FROM dress_templates")
        sqlDb.execSQL("DELETE FROM garment_set_members")
        sqlDb.execSQL("DELETE FROM garment_sets")
        sqlDb.execSQL("DELETE FROM garment_photos")
        sqlDb.execSQL("DELETE FROM garments")
        sqlDb.execSQL("DELETE FROM weather_cache")
        sqlDb.execSQL("DELETE FROM weather_locations")
    }

    private suspend fun insertFullParsedData(parsed: ParsedArchive) {
        parsed.garments.garments.forEach { database.garmentDao().upsert(it.toEntity()) }
        database.garmentPhotoDao().upsertAll(parsed.garments.photos.map { it.toEntity() })
        parsed.sets.forEach { s ->
            database.garmentSetDao().upsertSet(s.toEntity())
            if (s.members.isNotEmpty()) database.garmentSetDao().upsertMembers(s.members.map { it.toEntity() })
        }
        parsed.templates.forEach { t ->
            database.dressTemplateDao().upsertTemplate(t.toEntity())
            if (t.slots.isNotEmpty()) database.dressTemplateDao().upsertSlots(t.slots.map { it.toEntity() })
        }
        parsed.selectedOutfits.forEach { o ->
            database.selectedOutfitDao().upsertOutfit(o.toEntity())
            if (o.items.isNotEmpty()) database.selectedOutfitDao().upsertItems(o.items.map { it.toEntity() })
        }
        parsed.wearRecords.forEach { w ->
            database.wearRecordDao().upsertRecord(w.toEntity())
            if (w.items.isNotEmpty()) database.wearRecordDao().insertItems(w.items.map { it.toEntity() })
        }
        parsed.plans.forEach { p ->
            database.outfitPlanDao().upsertPlan(p.toEntity())
            if (p.items.isNotEmpty()) database.outfitPlanDao().insertItems(p.items.map { it.toEntity() })
        }
        parsed.favourites.forEach { f ->
            database.favouriteOutfitDao().upsertOutfit(f.toEntity())
            if (f.items.isNotEmpty()) database.favouriteOutfitDao().insertItems(f.items.map { it.toEntity() })
        }
        parsed.feedback.forEach { database.outfitFeedbackDao().upsert(it.toEntity()) }
        parsed.events.forEach { database.availabilityEventDao().upsert(it.toEntity()) }
        parsed.locations.forEach { database.weatherDao().upsertLocation(it.toEntity()) }

        parsed.phase5.dressSchedules.forEach { s ->
            database.dressScheduleDao().upsertSchedule(s.toEntity())
            if (s.entries.isNotEmpty()) database.dressScheduleDao().insertEntries(s.entries.map { it.toEntity() })
        }
        parsed.phase5.trips.forEach { database.tripDao().upsertTrip(it.toEntity()) }
        if (parsed.phase5.tripActivities.isNotEmpty()) {
            database.tripDao().insertActivities(parsed.phase5.tripActivities.map { it.toEntity() })
        }
        if (parsed.phase5.packingItems.isNotEmpty()) {
            database.tripDao().upsertPackingItems(parsed.phase5.packingItems.map { it.toEntity() })
        }
        if (parsed.phase5.ruleOverrides.isNotEmpty()) {
            database.ruleCustomizationDao().upsertRuleOverrides(parsed.phase5.ruleOverrides.map { it.toEntity() })
        }
        if (parsed.phase5.matrixOverrides.isNotEmpty()) {
            database.ruleCustomizationDao().upsertMatrixOverrides(parsed.phase5.matrixOverrides.map { it.toEntity() })
        }
        parsed.phase5.importedRulePacks.forEach { database.ruleCustomizationDao().upsertImportedRulePack(it.toEntity()) }
        parsed.phase5.importSourceRecords.forEach { database.importSourceDao().upsert(it.toEntity()) }
        if (parsed.phase5.maintenanceEvents.isNotEmpty()) {
            database.maintenanceEventDao().upsertAll(parsed.phase5.maintenanceEvents.map { it.toEntity() })
        }
    }

    private suspend fun mergeParsedData(
        parsed: ParsedArchive,
        policy: MergeConflictPolicy
    ): Triple<Int, Int, Int> {
        var newCount = 0
        var identicalCount = 0
        var conflictCount = 0

        for (bg in parsed.garments.garments) {
            val existing = database.garmentDao().getById(bg.id)
            if (existing == null) {
                database.garmentDao().upsert(bg.toEntity())
                newCount++
            } else if (existing.updatedAtEpochMs == bg.updatedAtEpochMs && existing.displayName == bg.displayName) {
                identicalCount++
            } else {
                conflictCount++
                val useBackup = when (policy) {
                    MergeConflictPolicy.KEEP_LOCAL -> false
                    MergeConflictPolicy.USE_BACKUP -> true
                    MergeConflictPolicy.USE_NEWER -> bg.updatedAtEpochMs > existing.updatedAtEpochMs
                }
                if (useBackup) {
                    database.garmentDao().upsert(bg.toEntity())
                }
            }
        }

        for (bp in parsed.garments.photos) {
            val existingPhotos = database.garmentPhotoDao().getPhotosForGarment(bp.garmentId)
            if (existingPhotos.none { it.id == bp.id }) {
                database.garmentPhotoDao().upsertAll(listOf(bp.toEntity()))
            }
        }

        for (bs in parsed.sets) {
            val existing = database.garmentSetDao().getSetById(bs.id)
            if (existing == null) {
                database.garmentSetDao().upsertSet(bs.toEntity())
                if (bs.members.isNotEmpty()) database.garmentSetDao().upsertMembers(bs.members.map { it.toEntity() })
            }
        }

        for (bt in parsed.templates) {
            val existing = database.dressTemplateDao().getTemplateById(bt.id)
            if (existing == null) {
                database.dressTemplateDao().upsertTemplate(bt.toEntity())
                if (bt.slots.isNotEmpty()) database.dressTemplateDao().upsertSlots(bt.slots.map { it.toEntity() })
            }
        }

        for (bw in parsed.wearRecords) {
            val existing = database.wearRecordDao().getById(bw.id)
            if (existing == null) {
                database.wearRecordDao().upsertRecord(bw.toEntity())
                if (bw.items.isNotEmpty()) database.wearRecordDao().insertItems(bw.items.map { it.toEntity() })
            }
        }

        for (bp in parsed.plans) {
            val existing = database.outfitPlanDao().getById(bp.id)
            if (existing == null) {
                database.outfitPlanDao().upsertPlan(bp.toEntity())
                if (bp.items.isNotEmpty()) database.outfitPlanDao().insertItems(bp.items.map { it.toEntity() })
            }
        }

        for (bf in parsed.favourites) {
            val existing = database.favouriteOutfitDao().getById(bf.id)
            if (existing == null) {
                database.favouriteOutfitDao().upsertOutfit(bf.toEntity())
                if (bf.items.isNotEmpty()) database.favouriteOutfitDao().insertItems(bf.items.map { it.toEntity() })
            }
        }

        val existingFeedbackIds = database.outfitFeedbackDao().observeAll().first().map { it.id }.toSet()
        parsed.feedback.filter { it.id !in existingFeedbackIds }.forEach {
            database.outfitFeedbackDao().upsert(it.toEntity())
        }

        val existingEventIds = database.availabilityEventDao().observeAll().first().map { it.id }.toSet()
        parsed.events.filter { it.id !in existingEventIds }.forEach {
            database.availabilityEventDao().upsert(it.toEntity())
        }

        val existingLocIds = database.weatherDao().observeLocations().first().map { it.id }.toSet()
        parsed.locations.filter { it.id !in existingLocIds }.forEach {
            database.weatherDao().upsertLocation(it.toEntity())
        }

        // Phase 5 merge-first
        for (bs in parsed.phase5.dressSchedules) {
            val existing = database.dressScheduleDao().getById(bs.id)
            if (existing == null) {
                database.dressScheduleDao().upsertSchedule(bs.toEntity())
                if (bs.entries.isNotEmpty()) database.dressScheduleDao().insertEntries(bs.entries.map { it.toEntity() })
                newCount++
            } else {
                identicalCount++
            }
        }
        val existingTripIds = database.tripDao().getAllTrips().map { it.id }.toSet()
        parsed.phase5.trips.filter { it.id !in existingTripIds }.forEach {
            database.tripDao().upsertTrip(it.copy(isActiveTripMode = false).toEntity())
            newCount++
        }
        val existingActivityIds = database.tripDao().getAllActivities().map { it.id }.toSet()
        val newActivities = parsed.phase5.tripActivities.filter { it.id !in existingActivityIds }
        if (newActivities.isNotEmpty()) database.tripDao().insertActivities(newActivities.map { it.toEntity() })

        val existingPackingIds = database.tripDao().getAllPackingItems().map { it.id }.toSet()
        val newPacking = parsed.phase5.packingItems.filter { it.id !in existingPackingIds }
        if (newPacking.isNotEmpty()) database.tripDao().upsertPackingItems(newPacking.map { it.toEntity() })

        val existingRuleOverrideIds = database.ruleCustomizationDao().getAllRuleOverrides().map { it.ruleId }.toSet()
        val newRuleOverrides = parsed.phase5.ruleOverrides.filter { it.ruleId !in existingRuleOverrideIds }
        if (newRuleOverrides.isNotEmpty()) database.ruleCustomizationDao().upsertRuleOverrides(newRuleOverrides.map { it.toEntity() })

        val existingMatrixKeys = database.ruleCustomizationDao().getAllMatrixOverrides()
            .map { "${it.matrixTypeCode}:${it.keyA}:${it.keyB}" }.toSet()
        val newMatrixOverrides = parsed.phase5.matrixOverrides.filter {
            "${it.matrixTypeCode}:${it.keyA}:${it.keyB}" !in existingMatrixKeys
        }
        if (newMatrixOverrides.isNotEmpty()) database.ruleCustomizationDao().upsertMatrixOverrides(newMatrixOverrides.map { it.toEntity() })

        val existingPackIds = database.ruleCustomizationDao().getAllImportedRulePacks().map { it.packId }.toSet()
        parsed.phase5.importedRulePacks.filter { it.packId !in existingPackIds }.forEach {
            database.ruleCustomizationDao().upsertImportedRulePack(it.copy(isActive = false).toEntity())
        }

        val existingImportIds = database.importSourceDao().getAll().map { it.id }.toSet()
        parsed.phase5.importSourceRecords.filter { it.id !in existingImportIds }.forEach {
            database.importSourceDao().upsert(it.toEntity())
        }

        val existingMaintIds = database.maintenanceEventDao().getAll().map { it.id }.toSet()
        val newMaint = parsed.phase5.maintenanceEvents.filter { it.id !in existingMaintIds }
        if (newMaint.isNotEmpty()) {
            database.maintenanceEventDao().upsertAll(newMaint.map { it.toEntity() })
        }

        return Triple(newCount, identicalCount, conflictCount)
    }

    private suspend fun restorePortableSettings(settings: BackupSettingsPayload) {
        preferencesRepository.setThemeMode(ThemeMode.fromCode(settings.themeModeCode))
        preferencesRepository.setUseDynamicColor(settings.useDynamicColor)
        preferencesRepository.setDefaultStyleProfile(StyleProfile.fromCode(settings.defaultStyleProfileCode))
        preferencesRepository.setWardrobeViewMode(WardrobeViewMode.fromCode(settings.wardrobeViewModeCode))
        preferencesRepository.setColdTolerance(ColdTolerance.fromCode(settings.coldToleranceCode))
        preferencesRepository.setLastContext(
            templateId = settings.lastTemplateId ?: "",
            exposure = ExposureLevel.fromCode(settings.lastExposureCode),
            segment = TimeSegment.fromCode(settings.lastSegmentCode)
        )
        preferencesRepository.setAutoWeatherEnabled(settings.autoWeatherEnabled)
        preferencesRepository.setWeatherRefreshInterval(WeatherRefreshInterval.fromCode(settings.weatherRefreshIntervalCode))
        preferencesRepository.setRotationMode(RotationPreferenceMode.fromCode(settings.rotationModeCode))
        preferencesRepository.setPreferenceLearningEnabled(settings.preferenceLearningEnabled)
        preferencesRepository.setDefaultWearSegment(TimeSegment.fromCode(settings.defaultWearSegmentCode))
        preferencesRepository.setPostWearPromptEnabled(settings.postWearPromptEnabled)
        preferencesRepository.setAutoPrepSettings(settings.autoPrepEnabled, settings.autoPrepHour, settings.autoPrepMinute)
        preferencesRepository.setNotificationSettings(
            morningEnabled = settings.morningReminderEnabled,
            morningHour = settings.morningReminderHour,
            morningMinute = settings.morningReminderMinute,
            morningNotifyEvenIfNone = settings.morningNotifyEvenIfNoOutfit,
            eveningEnabled = settings.eveningPlanningReminderEnabled,
            eveningHour = settings.eveningPlanningHour,
            eveningMinute = settings.eveningPlanningMinute,
            wearConfirmEnabled = settings.wearConfirmReminderEnabled,
            wearConfirmHour = settings.wearConfirmHour,
            wearConfirmMinute = settings.wearConfirmMinute,
            laundryEnabled = settings.laundryReminderEnabled,
            backupFailureEnabled = settings.backupFailureNotificationEnabled,
            privacyMode = NotificationPrivacyMode.fromCode(settings.notificationPrivacyModeCode),
            weekdaysCsv = settings.reminderWeekdaysCsv
        )
        preferencesRepository.setBackgroundWeatherInterval(BackgroundWeatherInterval.fromCode(settings.backgroundWeatherIntervalCode))
        preferencesRepository.setWidgetPrivacyMode(WidgetPrivacyMode.fromCode(settings.widgetPrivacyModeCode))
        preferencesRepository.updateReusabilityConfig(
            com.attire.wardrobe.core.model.ReusabilityConfig(
                enabled = settings.reusabilityEnabled,
                permapressCoveredLimit = settings.permapressCoveredLimit,
                permapressExposedLimit = settings.permapressExposedLimit,
                regularCoveredLimit = settings.regularCoveredLimit,
                regularExposedLimit = settings.regularExposedLimit,
                trouserCleanIndoorLimit = settings.trouserCleanIndoorLimit,
                trouserNormalMixedLimit = settings.trouserNormalMixedLimit,
                trouserDustyFieldLimit = settings.trouserDustyFieldLimit,
                trouserCustomLimit = settings.trouserCustomLimit,
                defaultWorkingEnvironment = com.attire.wardrobe.core.model.WorkingEnvironment.fromCode(settings.defaultWorkingEnvironmentCode),
                overcoatRemovedIndoors = settings.overcoatRemovedIndoors
            )
        )
    }

    private data class ArchiveSnapshot(
        val garments: BackupGarmentsPayload,
        val sets: List<BackupGarmentSet>,
        val templates: List<BackupDressTemplate>,
        val selectedOutfits: List<BackupSelectedOutfit>,
        val wearRecords: List<BackupWearRecord>,
        val plans: List<BackupOutfitPlan>,
        val favourites: List<BackupFavouriteOutfit>,
        val feedback: List<BackupOutfitFeedback>,
        val events: List<BackupAvailabilityEvent>,
        val locations: List<BackupWeatherLocation>,
        val settings: BackupSettingsPayload,
        val phase5: BackupPhase5Payload
    )

    private suspend fun captureSnapshot(createdAtMs: Long, isEncrypted: Boolean): ArchiveSnapshot {
        val allGarments = database.garmentDao().observeActiveGarments().first() +
            database.garmentDao().observeArchivedGarments().first()
        val allPhotos = allGarments.flatMap { g ->
            database.garmentPhotoDao().getPhotosForGarment(g.id)
        }
        val sets = database.garmentSetDao().observeAllSets().first()
        val templates = database.dressTemplateDao().observeAllTemplates().first()
        val selected = database.selectedOutfitDao().observeAll().first()
        val wearRecords = database.wearRecordDao().observeAll().first()
        val plans = database.outfitPlanDao().observeAll().first()
        val favourites = database.favouriteOutfitDao().observeAll().first()
        val feedback = database.outfitFeedbackDao().observeAll().first()
        val events = database.availabilityEventDao().observeAll().first()
        val locations = database.weatherDao().observeLocations().first()
        val prefs = preferencesRepository.preferencesFlow.first()
        val schedules = database.dressScheduleDao().getAll()
        val trips = database.tripDao().getAllTrips()
        val tripActivities = database.tripDao().getAllActivities()
        val packingItems = database.tripDao().getAllPackingItems()
        val ruleOverrides = database.ruleCustomizationDao().getAllRuleOverrides()
        val matrixOverrides = database.ruleCustomizationDao().getAllMatrixOverrides()
        val importedRulePacks = database.ruleCustomizationDao().getAllImportedRulePacks()
        val importSourceRecords = database.importSourceDao().getAll()
        val maintenanceEvents = database.maintenanceEventDao().getAll()

        return ArchiveSnapshot(
            garments = BackupGarmentsPayload(
                garments = allGarments.map { it.toBackup() },
                photos = allPhotos.map { p ->
                    BackupGarmentPhoto(
                        id = p.id,
                        garmentId = p.garmentId,
                        archiveEntryPath = "photos/${p.garmentId}/${p.id}.jpg",
                        relativePath = p.relativePath,
                        mimeType = p.mimeType,
                        widthPx = p.widthPx,
                        heightPx = p.heightPx,
                        sha256 = p.sha256,
                        isPrimary = p.isPrimary,
                        createdAtEpochMs = p.createdAtEpochMs
                    )
                }
            ),
            sets = sets.map { s ->
                BackupGarmentSet(
                    id = s.set.id,
                    label = s.set.label,
                    typeCode = s.set.typeCode,
                    standalonePolicyCode = s.set.standalonePolicyCode,
                    createdAtEpochMs = s.set.createdAtEpochMs,
                    updatedAtEpochMs = s.set.updatedAtEpochMs,
                    members = s.members.map { m ->
                        BackupGarmentSetMember(m.setId, m.garmentId, m.roleCode, m.isRequired)
                    }
                )
            },
            templates = templates.map { t ->
                BackupDressTemplate(
                    id = t.template.id,
                    name = t.template.name,
                    description = t.template.description,
                    version = t.template.version,
                    prohibitedCategoriesCsv = t.template.prohibitedCategoriesCsv,
                    requiresMatchingSet = t.template.requiresMatchingSet,
                    isBuiltIn = t.template.isBuiltIn,
                    isDefault = t.template.isDefault,
                    isArchived = t.template.isArchived,
                    dressCodeKindCode = t.template.dressCodeKindCode,
                    associatedDressCodesCsv = t.template.associatedDressCodesCsv,
                    suitableSeasonsCsv = t.template.suitableSeasonsCsv,
                    requiresFormalOuterLayer = t.template.requiresFormalOuterLayer,
                    isEnabled = t.template.isEnabled,
                    isBandhgalaCeremonial = t.template.isBandhgalaCeremonial,
                    approvedWeatherLayersCsv = t.template.approvedWeatherLayersCsv,
                    createdAtEpochMs = t.template.createdAtEpochMs,
                    updatedAtEpochMs = t.template.updatedAtEpochMs,
                    slots = t.slots.map { sl ->
                        BackupDressTemplateSlot(sl.templateId, sl.roleCode, sl.allowedCategoriesCsv, sl.requirementCode, sl.requiresMatchingSet)
                    }
                )
            },
            selectedOutfits = selected.map { so ->
                BackupSelectedOutfit(
                    id = so.outfit.id,
                    localDateIso = so.outfit.localDateIso,
                    zoneId = so.outfit.zoneId,
                    segmentCode = so.outfit.segmentCode,
                    templateId = so.outfit.templateId,
                    templateVersion = so.outfit.templateVersion,
                    styleProfileCode = so.outfit.styleProfileCode,
                    exposureCode = so.outfit.exposureCode,
                    coldToleranceCode = so.outfit.coldToleranceCode,
                    weatherTempC = so.outfit.weatherTempC,
                    weatherIsRainy = so.outfit.weatherIsRainy,
                    weatherIsWindy = so.outfit.weatherIsWindy,
                    weatherSourceCode = so.outfit.weatherSourceCode,
                    sourceCode = so.outfit.sourceCode,
                    rulePackVersion = so.outfit.rulePackVersion,
                    isCompliantWithTemplate = so.outfit.isCompliantWithTemplate,
                    lockedGarmentIdsCsv = so.outfit.lockedGarmentIdsCsv,
                    excludedGarmentIdsCsv = so.outfit.excludedGarmentIdsCsv,
                    dailyThermalPrefCode = so.outfit.dailyThermalPrefCode,
                    layeringPrefCode = so.outfit.layeringPrefCode,
                    manualSeasonCode = so.outfit.manualSeasonCode,
                    updatedAtEpochMs = so.outfit.updatedAtEpochMs,
                    items = so.items.map { i ->
                        BackupSelectedOutfitItem(i.selectedOutfitId, i.roleCode, i.garmentId, i.displayNameSnapshot, i.primaryColorCodeSnapshot, i.categoryCodeSnapshot)
                    }
                )
            },
            wearRecords = wearRecords.map { wr ->
                BackupWearRecord(
                    id = wr.record.id,
                    localDateIso = wr.record.localDateIso,
                    zoneId = wr.record.zoneId,
                    segmentCode = wr.record.segmentCode,
                    wornAtEpochMs = wr.record.wornAtEpochMs,
                    outfitId = wr.record.outfitId,
                    templateId = wr.record.templateId,
                    templateNameSnapshot = wr.record.templateNameSnapshot,
                    styleProfileCode = wr.record.styleProfileCode,
                    occasion = wr.record.occasion,
                    notes = wr.record.notes,
                    overrideReason = wr.record.overrideReason,
                    weatherTempC = wr.record.weatherTempC,
                    weatherConditionText = wr.record.weatherConditionText,
                    weatherPlaceName = wr.record.weatherPlaceName,
                    workingEnvironmentCode = wr.record.workingEnvironmentCode,
                    sourceCode = wr.record.sourceCode,
                    createdAtEpochMs = wr.record.createdAtEpochMs,
                    updatedAtEpochMs = wr.record.updatedAtEpochMs,
                    items = wr.items.map { i ->
                        BackupWearRecordItem(i.wearRecordId, i.roleCode, i.garmentId, i.categoryCode, i.displayNameSnapshot, i.primaryColorCode, i.secondaryColorCode, i.setIdSnapshot)
                    }
                )
            },
            plans = plans.map { p ->
                BackupOutfitPlan(
                    id = p.plan.id,
                    localDateIso = p.plan.localDateIso,
                    zoneId = p.plan.zoneId,
                    segmentCode = p.plan.segmentCode,
                    templateId = p.plan.templateId,
                    templateNameSnapshot = p.plan.templateNameSnapshot,
                    occasion = p.plan.occasion,
                    notes = p.plan.notes,
                    manualWeatherTempC = p.plan.manualWeatherTempC,
                    manualWeatherIsRainy = p.plan.manualWeatherIsRainy,
                    manualWeatherIsWindy = p.plan.manualWeatherIsWindy,
                    confirmedWearRecordId = p.plan.confirmedWearRecordId,
                    createdAtEpochMs = p.plan.createdAtEpochMs,
                    updatedAtEpochMs = p.plan.updatedAtEpochMs,
                    items = p.items.map { i ->
                        BackupOutfitPlanItem(i.planId, i.roleCode, i.garmentId, i.categoryCode, i.displayNameSnapshot, i.primaryColorCode)
                    }
                )
            },
            favourites = favourites.map { f ->
                BackupFavouriteOutfit(
                    id = f.outfit.id,
                    name = f.outfit.name,
                    templateId = f.outfit.templateId,
                    notes = f.outfit.notes,
                    createdAtEpochMs = f.outfit.createdAtEpochMs,
                    updatedAtEpochMs = f.outfit.updatedAtEpochMs,
                    items = f.items.map { i ->
                        BackupFavouriteOutfitItem(i.favouriteOutfitId, i.roleCode, i.garmentId, i.categoryCode, i.displayNameSnapshot, i.primaryColorCode)
                    }
                )
            },
            feedback = feedback.map { fb ->
                BackupOutfitFeedback(fb.id, fb.targetKey, fb.typeCode, fb.reasonCode, fb.contextTemplateId, fb.styleProfileCode, fb.occasion, fb.garmentIdsCsv, fb.notes, fb.createdAtEpochMs)
            },
            events = events.map { ev ->
                BackupAvailabilityEvent(ev.id, ev.garmentId, ev.previousAvailabilityCode, ev.newAvailabilityCode, ev.eventTimestampEpochMs, ev.expectedReturnDateIso, ev.actualReturnTimestampEpochMs, ev.notes)
            },
            locations = locations.map { loc ->
                BackupWeatherLocation(loc.id, loc.name, loc.region, loc.country, loc.latitude, loc.longitude, loc.zoneId, loc.isDefault, loc.createdAtEpochMs)
            },
            settings = BackupSettingsPayload(
                themeModeCode = prefs.themeMode.code,
                useDynamicColor = prefs.useDynamicColor,
                defaultStyleProfileCode = prefs.defaultStyleProfile.code,
                wardrobeViewModeCode = prefs.wardrobeViewMode.code,
                coldToleranceCode = prefs.coldTolerance.code,
                lastTemplateId = prefs.lastTemplateId,
                lastExposureCode = prefs.lastExposure.code,
                lastSegmentCode = prefs.lastSegment.code,
                autoWeatherEnabled = prefs.autoWeatherEnabled,
                weatherRefreshIntervalCode = prefs.weatherRefreshInterval.code,
                rotationModeCode = prefs.rotationMode.code,
                customRotationIntervalsCsv = prefs.customRotationIntervalsCsv,
                preferenceLearningEnabled = prefs.preferenceLearningEnabled,
                defaultWearSegmentCode = prefs.defaultWearSegment.code,
                postWearPromptEnabled = prefs.postWearPromptEnabled,
                autoPrepEnabled = prefs.autoPrepEnabled,
                autoPrepHour = prefs.autoPrepHour,
                autoPrepMinute = prefs.autoPrepMinute,
                morningReminderEnabled = prefs.morningReminderEnabled,
                morningReminderHour = prefs.morningReminderHour,
                morningReminderMinute = prefs.morningReminderMinute,
                morningNotifyEvenIfNoOutfit = prefs.morningNotifyEvenIfNoOutfit,
                eveningPlanningReminderEnabled = prefs.eveningPlanningReminderEnabled,
                eveningPlanningHour = prefs.eveningPlanningHour,
                eveningPlanningMinute = prefs.eveningPlanningMinute,
                wearConfirmReminderEnabled = prefs.wearConfirmReminderEnabled,
                wearConfirmHour = prefs.wearConfirmHour,
                wearConfirmMinute = prefs.wearConfirmMinute,
                laundryReminderEnabled = prefs.laundryReminderEnabled,
                backupFailureNotificationEnabled = prefs.backupFailureNotificationEnabled,
                notificationPrivacyModeCode = prefs.notificationPrivacyMode.code,
                reminderWeekdaysCsv = prefs.reminderWeekdaysCsv,
                backgroundWeatherIntervalCode = prefs.backgroundWeatherInterval.code,
                widgetPrivacyModeCode = prefs.widgetPrivacyMode.code,
                reusabilityEnabled = prefs.reusabilityEnabled,
                permapressCoveredLimit = prefs.permapressCoveredLimit,
                permapressExposedLimit = prefs.permapressExposedLimit,
                regularCoveredLimit = prefs.regularCoveredLimit,
                regularExposedLimit = prefs.regularExposedLimit,
                trouserCleanIndoorLimit = prefs.trouserCleanIndoorLimit,
                trouserNormalMixedLimit = prefs.trouserNormalMixedLimit,
                trouserDustyFieldLimit = prefs.trouserDustyFieldLimit,
                trouserCustomLimit = prefs.trouserCustomLimit,
                defaultWorkingEnvironmentCode = prefs.defaultWorkingEnvironment.code,
                overcoatRemovedIndoors = prefs.overcoatRemovedIndoors
            ),
            phase5 = BackupPhase5Payload(
                dressSchedules = schedules.map { s ->
                    BackupDressSchedule(
                        id = s.schedule.id,
                        name = s.schedule.name,
                        description = s.schedule.description,
                        isArchived = s.schedule.isArchived,
                        createdAtEpochMs = s.schedule.createdAtEpochMs,
                        updatedAtEpochMs = s.schedule.updatedAtEpochMs,
                        entries = s.entries.map { e ->
                            BackupDressScheduleEntry(e.id, e.scheduleId, e.dayOfWeek, e.segmentCode, e.templateId, e.occasion, e.notes)
                        }
                    )
                },
                trips = trips.map { t ->
                    BackupTrip(
                        t.id, t.name, t.destination, t.weatherLocationId, t.startDateIso, t.endDateIso,
                        t.purpose, t.notes, t.expectedTempC, t.expectedIsRainy, t.laundryAssumptionCode,
                        t.packingStyleCode, t.includeBackupClothing, t.includeWarmLayers, t.preferReusableOuterwear,
                        t.maxShoes, t.excludedGarmentIdsCsv, t.alwaysIncludeGarmentIdsCsv, t.defaultTemplateId,
                        t.statusCode, t.isActiveTripMode, t.createdAtEpochMs, t.updatedAtEpochMs
                    )
                },
                tripActivities = tripActivities.map { a ->
                    BackupTripActivity(a.id, a.tripId, a.localDateIso, a.segmentCode, a.title, a.templateId, a.notes, a.plannedOutfitId)
                },
                packingItems = packingItems.map { p ->
                    BackupPackingItem(p.id, p.tripId, p.garmentId, p.manualLabel, p.categoryCode, p.plannedUseCount, p.isPacked, p.isBackup, p.notes, p.addedAfterInitialPacking)
                },
                ruleOverrides = ruleOverrides.map { r ->
                    BackupRulePreferenceOverride(r.ruleId, r.isEnabled, r.updatedAtEpochMs)
                },
                matrixOverrides = matrixOverrides.map { m ->
                    BackupCompatibilityMatrixOverride(m.matrixTypeCode, m.keyA, m.keyB, m.ratingCode, m.updatedAtEpochMs)
                },
                importedRulePacks = importedRulePacks.map { p ->
                    BackupImportedRulePack(p.packId, p.name, p.schemaVersion, p.version, p.isActive, p.rawJson, p.importedAtEpochMs)
                },
                importSourceRecords = importSourceRecords.map { r ->
                    BackupImportSourceRecord(r.id, r.sourceTypeCode, r.sourceIdentifier, r.sourceHash, r.summary, r.importedCount, r.importedAtEpochMs)
                },
                maintenanceEvents = maintenanceEvents.map { m ->
                    BackupMaintenanceEvent(m.id, m.garmentId, m.eventTypeCode, m.timestampEpochMs, m.alsoMarkedPresentable, m.notes)
                }
            )
        )
    }

    private suspend fun recordHistory(
        opType: BackupOperationType,
        origin: BackupOrigin,
        fileName: String?,
        destLabel: String?,
        sizeBytes: Long?,
        verified: Boolean,
        success: Boolean,
        restoreMode: RestoreMode?,
        message: String?
    ) {
        database.backupHistoryDao().insert(
            BackupHistoryEntity(
                id = UUID.randomUUID().toString(),
                operationTypeCode = opType.code,
                originCode = origin.code,
                timestampEpochMs = System.currentTimeMillis(),
                fileName = fileName,
                destinationLabel = destLabel,
                sizeBytes = sizeBytes,
                verificationPassed = verified,
                success = success,
                restoreModeCode = restoreMode?.code,
                summaryMessage = message
            )
        )
        database.backupHistoryDao().pruneOldEntries(50)
    }

    private fun isSafeArchivePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith("/") || path.startsWith("\\")) return false
        if (path.contains("..") || path.contains("\\") || path.contains("\u0000")) return false
        return true
    }

    private fun hasValidImageMagic(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        val isJpeg = bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte() && bytes[2] == 0xFF.toByte()
        val isPng = bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() && bytes[2] == 0x4E.toByte() && bytes[3] == 0x47.toByte()
        val isWebp = bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() && bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
        return isJpeg || isPng || isWebp
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    companion object {
        const val MAX_ENTRIES = 2_000
        const val MAX_TOTAL_EXPANDED_BYTES = 512L * 1024L * 1024L
        const val MAX_PHOTO_BYTES = 25L * 1024L * 1024L
        const val MAX_JSON_BYTES = 32L * 1024L * 1024L
    }
}

data class StorageUsageSummary(
    val garmentCount: Int,
    val photoBytes: Long,
    val thumbnailBytes: Long,
    val databaseBytes: Long,
    val safetyBackupBytes: Long
)

private fun GarmentEntity.toBackup() = BackupGarment(
    id, categoryCode, subtype, displayName, availabilityCode, conditionCode, isFavourite,
    primaryColorCode, primaryColorSourceCode, primaryColorConfirmed, primaryColorSampledRgb,
    primaryColorDetectionVersion, secondaryColorCode, secondaryColorSourceCode,
    secondaryColorConfirmed, secondaryColorSampledRgb, patternCode, warmthCode,
    formalityTagsCsv, brand, fabricOrTexture, seasonTagsCsv, fit, isWaterproof,
    careNotes, notes, setId, shirtIroningTypeCode, customMaxWearsSinceCleaning, customMaxWearsSinceIroning,
    availabilityUpdatedAtEpochMs, createdAtEpochMs, updatedAtEpochMs, archivedAtEpochMs
)

private fun BackupGarment.toEntity() = GarmentEntity(
    id, categoryCode, subtype, displayName, availabilityCode, conditionCode, isFavourite,
    primaryColorCode, primaryColorSourceCode, primaryColorConfirmed, primaryColorSampledRgb,
    primaryColorDetectionVersion, secondaryColorCode, secondaryColorSourceCode,
    secondaryColorConfirmed, secondaryColorSampledRgb, patternCode, warmthCode,
    formalityTagsCsv, brand, fabricOrTexture, seasonTagsCsv, fit, isWaterproof,
    careNotes, notes, setId, shirtIroningTypeCode, customMaxWearsSinceCleaning, customMaxWearsSinceIroning,
    availabilityUpdatedAtEpochMs, createdAtEpochMs, updatedAtEpochMs, archivedAtEpochMs
)

private fun BackupGarmentPhoto.toEntity() = GarmentPhotoEntity(
    id, garmentId, relativePath, null, mimeType, widthPx, heightPx, sha256, isPrimary, createdAtEpochMs
)

private fun BackupGarmentSet.toEntity() = GarmentSetEntity(
    id, label, typeCode, standalonePolicyCode, createdAtEpochMs, updatedAtEpochMs
)

private fun BackupGarmentSetMember.toEntity() = GarmentSetMemberEntity(
    setId, garmentId, roleCode, isRequired
)

private fun BackupDressTemplate.toEntity() = DressTemplateEntity(
    id = id,
    name = name,
    description = description,
    version = version,
    prohibitedCategoriesCsv = prohibitedCategoriesCsv,
    requiresMatchingSet = requiresMatchingSet,
    isBuiltIn = isBuiltIn,
    isDefault = isDefault,
    isArchived = isArchived,
    dressCodeKindCode = dressCodeKindCode,
    associatedDressCodesCsv = associatedDressCodesCsv,
    suitableSeasonsCsv = suitableSeasonsCsv,
    requiresFormalOuterLayer = requiresFormalOuterLayer,
    isEnabled = isEnabled,
    isBandhgalaCeremonial = isBandhgalaCeremonial,
    approvedWeatherLayersCsv = approvedWeatherLayersCsv,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs
)

private fun BackupDressTemplateSlot.toEntity() = DressTemplateSlotEntity(
    templateId, roleCode, allowedCategoriesCsv, requirementCode, requiresMatchingSet
)

private fun BackupSelectedOutfit.toEntity() = SelectedOutfitEntity(
    id = id,
    localDateIso = localDateIso,
    zoneId = zoneId,
    segmentCode = segmentCode,
    templateId = templateId,
    templateVersion = templateVersion,
    styleProfileCode = styleProfileCode,
    exposureCode = exposureCode,
    coldToleranceCode = coldToleranceCode,
    weatherTempC = weatherTempC,
    weatherIsRainy = weatherIsRainy,
    weatherIsWindy = weatherIsWindy,
    weatherSourceCode = weatherSourceCode,
    sourceCode = sourceCode,
    rulePackVersion = rulePackVersion,
    isCompliantWithTemplate = isCompliantWithTemplate,
    lockedGarmentIdsCsv = lockedGarmentIdsCsv,
    excludedGarmentIdsCsv = excludedGarmentIdsCsv,
    dailyThermalPrefCode = dailyThermalPrefCode,
    layeringPrefCode = layeringPrefCode,
    manualSeasonCode = manualSeasonCode,
    updatedAtEpochMs = updatedAtEpochMs
)

private fun BackupSelectedOutfitItem.toEntity() = SelectedOutfitItemEntity(
    selectedOutfitId, roleCode, garmentId, displayNameSnapshot, primaryColorCodeSnapshot, categoryCodeSnapshot
)

private fun BackupWearRecord.toEntity() = WearRecordEntity(
    id, localDateIso, zoneId, segmentCode, wornAtEpochMs, outfitId, templateId, templateNameSnapshot,
    styleProfileCode, occasion, notes, overrideReason, weatherTempC, weatherConditionText, weatherPlaceName,
    workingEnvironmentCode, sourceCode, createdAtEpochMs, updatedAtEpochMs
)

private fun BackupWearRecordItem.toEntity() = WearRecordItemEntity(
    wearRecordId, roleCode, garmentId, categoryCode, displayNameSnapshot, primaryColorCode, secondaryColorCode, setIdSnapshot
)

private fun BackupOutfitPlan.toEntity() = OutfitPlanEntity(
    id, localDateIso, zoneId, segmentCode, templateId, templateNameSnapshot, occasion, notes,
    manualWeatherTempC, manualWeatherIsRainy, manualWeatherIsWindy, confirmedWearRecordId,
    isLocked, tripId, weatherAssumptionCode, needsWeatherReevaluation, createdAtEpochMs, updatedAtEpochMs
)

private fun BackupOutfitPlanItem.toEntity() = OutfitPlanItemEntity(
    planId, roleCode, garmentId, categoryCode, displayNameSnapshot, primaryColorCode
)

private fun BackupFavouriteOutfit.toEntity() = FavouriteOutfitEntity(
    id, name, templateId, notes, createdAtEpochMs, updatedAtEpochMs
)

private fun BackupFavouriteOutfitItem.toEntity() = FavouriteOutfitItemEntity(
    favouriteOutfitId, roleCode, garmentId, categoryCode, displayNameSnapshot, primaryColorCode
)

private fun BackupOutfitFeedback.toEntity() = OutfitFeedbackEntity(
    id, targetKey, typeCode, reasonCode, contextTemplateId, styleProfileCode, occasion, garmentIdsCsv, notes, createdAtEpochMs
)

private fun BackupAvailabilityEvent.toEntity() = AvailabilityEventEntity(
    id, garmentId, previousAvailabilityCode, newAvailabilityCode, eventTimestampEpochMs, expectedReturnDateIso, actualReturnTimestampEpochMs, notes
)

private fun BackupWeatherLocation.toEntity() = WeatherLocationEntity(
    id, name, region, country, latitude, longitude, zoneId, isDefault, createdAtEpochMs
)

private fun BackupDressSchedule.toEntity() = DressScheduleEntity(
    id, name, description, isArchived, createdAtEpochMs, updatedAtEpochMs
)

private fun BackupDressScheduleEntry.toEntity() = DressScheduleEntryEntity(
    id, scheduleId, dayOfWeek, segmentCode, templateId, occasion, notes
)

private fun BackupTrip.toEntity() = TripEntity(
    id, name, destination, weatherLocationId, startDateIso, endDateIso, purpose, notes,
    expectedTempC, expectedIsRainy, laundryAssumptionCode, packingStyleCode,
    includeBackupClothing, includeWarmLayers, preferReusableOuterwear, maxShoes,
    excludedGarmentIdsCsv, alwaysIncludeGarmentIdsCsv, defaultTemplateId, statusCode,
    isActiveTripMode, createdAtEpochMs, updatedAtEpochMs
)

private fun BackupTripActivity.toEntity() = TripActivityEntity(
    id, tripId, localDateIso, segmentCode, title, templateId, notes, plannedOutfitId
)

private fun BackupPackingItem.toEntity() = PackingItemEntity(
    id, tripId, garmentId, manualLabel, categoryCode, plannedUseCount, isPacked, isBackup, notes, addedAfterInitialPacking
)

private fun BackupRulePreferenceOverride.toEntity() = RulePreferenceOverrideEntity(
    ruleId, isEnabled, updatedAtEpochMs
)

private fun BackupCompatibilityMatrixOverride.toEntity() = CompatibilityMatrixOverrideEntity(
    matrixTypeCode, keyA, keyB, ratingCode, updatedAtEpochMs
)

private fun BackupImportedRulePack.toEntity() = ImportedRulePackEntity(
    packId, name, schemaVersion, version, isActive, rawJson, importedAtEpochMs
)

private fun BackupImportSourceRecord.toEntity() = ImportSourceRecordEntity(
    id, sourceTypeCode, sourceIdentifier, sourceHash, summary, importedCount, importedAtEpochMs
)

private fun BackupMaintenanceEvent.toEntity() = GarmentMaintenanceEventEntity(
    id, garmentId, eventTypeCode, timestampEpochMs, alsoMarkedPresentable, notes
)
