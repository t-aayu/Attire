package com.attire.wardrobe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.WorkManagerTestInitHelper
import com.attire.wardrobe.automation.DailyPreparationCoordinator
import com.attire.wardrobe.automation.WorkScheduler
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.RestoreMode
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.backup.BackupArchiveManager
import com.attire.wardrobe.data.backup.BackupVerificationStatus
import com.attire.wardrobe.data.backup.MergeConflictPolicy
import com.attire.wardrobe.data.local.ApiKeyStore
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.remote.WeatherApiClient
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.FeedbackRepository
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.SelectedOutfitRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.data.repository.WeatherRepository
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class Phase4BackupAndAutomationTest {

    private lateinit var context: Context
    private lateinit var sourceDb: AttireDatabase
    private lateinit var targetDb: AttireDatabase
    private lateinit var prefsRepo: AppearancePreferencesRepository
    private lateinit var photoMgr: PhotoStorageManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        sourceDb = Room.inMemoryDatabaseBuilder(context, AttireDatabase::class.java).allowMainThreadQueries().build()
        targetDb = Room.inMemoryDatabaseBuilder(context, AttireDatabase::class.java).allowMainThreadQueries().build()
        prefsRepo = AppearancePreferencesRepository(context)
        photoMgr = PhotoStorageManager(context)
    }

    @After
    fun tearDown() {
        sourceDb.close()
        targetDb.close()
    }

    @Test
    fun encryptedBackupRoundTripMergeIdempotencyAndFullReplace(): Unit = runBlocking {
        val wardrobeRepo = WardrobeRepository(sourceDb, sourceDb.garmentDao(), sourceDb.garmentPhotoDao(), photoMgr)
        val wearRepo = WearHistoryRepository(sourceDb, sourceDb.wearRecordDao())
        val now = System.currentTimeMillis()
        val shirt = Garment("g-1", GarmentCategory.SHIRT, displayName = "White Shirt", primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true), pattern = GarmentPattern.SOLID, createdAtEpochMs = now, updatedAtEpochMs = now)
        wardrobeRepo.saveGarment(shirt, emptyList())
        wearRepo.saveWearRecord(
            WearRecord("w-1", LocalDate.now().toString(), "Asia/Kolkata", TimeSegment.ALL_DAY, now, items = listOf(WearItemSnapshot("g-1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt")))
        )

        val sourceMgr = BackupArchiveManager(context, sourceDb, prefsRepo, photoMgr)
        val backupFile = File(context.cacheDir, "test_phase4.attirebackup")
        backupFile.delete()
        val pass = "secret-pass-42".toCharArray()
        val created = sourceMgr.createBackupToFile(backupFile, pass, encrypt = true)
        assertTrue(created.success)
        assertTrue(backupFile.exists())

        val targetMgr = BackupArchiveManager(context, targetDb, prefsRepo, photoMgr)
        val wrongPassPreview = targetMgr.verifyBackupFromFile(backupFile, "wrong".toCharArray())
        assertEquals(BackupVerificationStatus.INCORRECT_PASSWORD, wrongPassPreview.status)

        val validPreview = targetMgr.verifyBackupFromFile(backupFile, pass)
        assertEquals(BackupVerificationStatus.VALID, validPreview.status)
        assertEquals(1, validPreview.manifest?.counts?.garments)

        val bytes = backupFile.readBytes()
        val merge1 = targetMgr.restoreFromBytes(bytes, pass, RestoreMode.MERGE, MergeConflictPolicy.KEEP_LOCAL, pass)
        assertTrue(merge1.success)
        assertEquals(1, merge1.importedGarments)

        // Repeat merge is idempotent (0 new garments, 1 identical)
        val merge2 = targetMgr.restoreFromBytes(bytes, pass, RestoreMode.MERGE, MergeConflictPolicy.KEEP_LOCAL, pass)
        assertTrue(merge2.success)
        assertEquals(0, merge2.importedGarments)
        assertEquals(1, merge2.skippedIdentical)

        // Full replace restores cleanly after safety backup
        val replaceRes = targetMgr.restoreFromBytes(bytes, pass, RestoreMode.FULL_REPLACE, MergeConflictPolicy.USE_BACKUP, pass)
        assertTrue(replaceRes.success)
        assertNotNull(replaceRes.safetyBackupPath)
        assertEquals(1, targetDb.garmentDao().observeActiveGarments().first().size)
        backupFile.delete()
    }

    @Test
    fun zipSlipTraversalIsRejectedDuringVerification(): Unit = runBlocking {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("../../evil.txt"))
            zos.write("bad".toByteArray())
            zos.closeEntry()
        }
        val mgr = BackupArchiveManager(context, targetDb, prefsRepo, photoMgr)
        val preview = mgr.previewBackupFromBytes(baos.toByteArray(), null)
        assertEquals(BackupVerificationStatus.CORRUPTED, preview.status)
        assertTrue(
            preview.message.contains("Unsafe", ignoreCase = true) ||
                preview.message.contains("Invalid ZIP", ignoreCase = true)
        )
    }

    @Test
    fun crashRecoveryCleansUpInterruptedRestoreJournal(): Unit = runBlocking {
        val journal = File(context.filesDir, "restore_journal.json")
        val staging = File(context.filesDir, "backup_staging/test_interrupted").apply { mkdirs() }
        File(staging, "temp.txt").writeText("leftover")
        journal.writeText("""{"operationId":"op1","phase":"STAGING","stagingDirPath":"${staging.absolutePath.replace("\\", "\\\\")}","startedAtEpochMs":100}""")

        val mgr = BackupArchiveManager(context, targetDb, prefsRepo, photoMgr)
        val msg = mgr.recoverInterruptedRestoreIfAny()
        assertNotNull(msg)
        assertFalse(journal.exists())
        assertFalse(staging.exists())
    }

    @Test
    fun dailyPrepPreservesWornOutfitAndWorkSchedulerEnqueuesWithoutDuplicates(): Unit = runBlocking {
        WorkManagerTestInitHelper.initializeTestWorkManager(context, Configuration.Builder().build())
        val prefs = AppearancePreferences(autoPrepEnabled = true, morningReminderEnabled = true)
        WorkScheduler.syncSchedules(context, prefs)
        val infos = WorkManager.getInstance(context).getWorkInfosForUniqueWork(WorkScheduler.WORK_DAILY_PREP).get()
        assertEquals(1, infos.size)
        assertEquals(WorkInfo.State.ENQUEUED, infos.first().state)

        // Disable cancels unique work
        WorkScheduler.syncSchedules(context, AppearancePreferences(autoPrepEnabled = false))
        val cancelledInfos = WorkManager.getInstance(context).getWorkInfosForUniqueWork(WorkScheduler.WORK_DAILY_PREP).get()
        assertEquals(WorkInfo.State.CANCELLED, cancelledInfos.first().state)

        // Coordinator preserves worn outfit
        val todayIso = LocalDate.now().toString()
        val wearRepo = WearHistoryRepository(sourceDb, sourceDb.wearRecordDao())
        wearRepo.saveWearRecord(
            WearRecord("w-today", todayIso, "Asia/Kolkata", TimeSegment.ALL_DAY, 100L, items = listOf(WearItemSnapshot("g1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "Pinned Shirt")))
        )
        val coordinator = DailyPreparationCoordinator(
            wardrobeRepository = WardrobeRepository(sourceDb, sourceDb.garmentDao(), sourceDb.garmentPhotoDao(), photoMgr),
            garmentSetRepository = GarmentSetRepository(sourceDb, sourceDb.garmentDao(), sourceDb.garmentSetDao()),
            dressTemplateRepository = DressTemplateRepository(sourceDb, sourceDb.dressTemplateDao()),
            selectedOutfitRepository = SelectedOutfitRepository(sourceDb, sourceDb.selectedOutfitDao()),
            wearHistoryRepository = wearRepo,
            outfitPlanRepository = OutfitPlanRepository(sourceDb, sourceDb.outfitPlanDao()),
            favouriteOutfitRepository = FavouriteOutfitRepository(sourceDb, sourceDb.favouriteOutfitDao()),
            feedbackRepository = FeedbackRepository(sourceDb.outfitFeedbackDao(), prefsRepo),
            weatherRepository = WeatherRepository(sourceDb, sourceDb.weatherDao(), object : ApiKeyStore {
                override fun saveKey(apiKey: String) {}
                override fun getKey(): String? = null
                override fun hasKey(): Boolean = false
                override fun clearKey() {}
            }, WeatherApiClient(), prefsRepo),
            preferencesRepository = prefsRepo,
            recommendationEngine = DeterministicRecommendationEngine()
        )
        val outcome = coordinator.prepareForDate(todayIso)
        assertTrue(outcome.preservedExistingSelection)
    }
}
