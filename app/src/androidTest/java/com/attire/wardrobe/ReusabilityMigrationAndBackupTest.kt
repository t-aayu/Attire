package com.attire.wardrobe

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentCondition
import com.attire.wardrobe.core.model.RestoreMode
import com.attire.wardrobe.core.model.ShirtIroningType
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WorkingEnvironment
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.backup.BackupArchiveManager
import com.attire.wardrobe.data.backup.BackupVerificationStatus
import com.attire.wardrobe.data.backup.MergeConflictPolicy
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.MaintenanceRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ReusabilityMigrationAndBackupTest {

    @Test
    fun migrate7To8_preservesDataAndCreatesMaintenanceEventsTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "reusability_mig7_8.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS garments (id TEXT NOT NULL PRIMARY KEY, categoryCode TEXT NOT NULL, subtype TEXT, displayName TEXT NOT NULL, availabilityCode TEXT NOT NULL, isFavourite INTEGER NOT NULL, primaryColorCode TEXT NOT NULL, primaryColorSourceCode TEXT NOT NULL, primaryColorConfirmed INTEGER NOT NULL, primaryColorSampledRgb INTEGER, primaryColorDetectionVersion TEXT, secondaryColorCode TEXT, secondaryColorSourceCode TEXT, secondaryColorConfirmed INTEGER NOT NULL DEFAULT 0, secondaryColorSampledRgb INTEGER, patternCode TEXT NOT NULL, warmthCode TEXT NOT NULL, formalityTagsCsv TEXT NOT NULL DEFAULT '', brand TEXT, fabricOrTexture TEXT, seasonTagsCsv TEXT NOT NULL DEFAULT '', fit TEXT, isWaterproof INTEGER, careNotes TEXT, notes TEXT, setId TEXT, availabilityUpdatedAtEpochMs INTEGER, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL, archivedAtEpochMs INTEGER)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS wear_records (id TEXT NOT NULL PRIMARY KEY, localDateIso TEXT NOT NULL, zoneId TEXT NOT NULL, segmentCode TEXT NOT NULL, wornAtEpochMs INTEGER NOT NULL, outfitId TEXT, templateId TEXT, templateNameSnapshot TEXT, styleProfileCode TEXT NOT NULL, occasion TEXT, notes TEXT, overrideReason TEXT, weatherTempC REAL, weatherConditionText TEXT, weatherPlaceName TEXT, sourceCode TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO garments (id, categoryCode, displayName, availabilityCode, isFavourite, primaryColorCode, primaryColorSourceCode, primaryColorConfirmed, patternCode, warmthCode, createdAtEpochMs, updatedAtEpochMs) VALUES ('w1', 'WAISTCOAT', 'Legacy Waistcoat', 'READY', 0, 'NAVY', 'MANUAL', 1, 'SOLID', 'NORMAL', 1000, 1000)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlDb = helper.writableDatabase
        AttireDatabase.MIGRATION_7_8.migrate(sqlDb)
        AttireDatabase.MIGRATION_8_9.migrate(sqlDb)
        sqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='garment_maintenance_events'").use { c ->
            assertTrue(c.moveToFirst())
        }
        sqlDb.query("SELECT conditionCode FROM garments WHERE id='w1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("READY", c.getString(0))
        }
        sqlDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun waistcoatConversion_bulkIroning_and_backupV3RoundTrip(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AttireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = AppearancePreferencesRepository(context)
        val photoMgr = PhotoStorageManager(context)
        val wardrobeRepo = WardrobeRepository(db, db.garmentDao(), db.garmentPhotoDao(), photoMgr)
        val maintRepo = MaintenanceRepository(db.maintenanceEventDao())
        val wearRepo = WearHistoryRepository(db, db.wearRecordDao())
        val backupMgr = BackupArchiveManager(context, db, prefs, photoMgr)

        val legacyWaistcoat = Garment("wc1", GarmentCategory.WAISTCOAT, displayName = "Navy Waistcoat", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shirt = Garment("sh1", GarmentCategory.SHIRT, displayName = "White Shirt", condition = GarmentCondition.NEEDS_IRONING, primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val thermal = Garment("th1", GarmentCategory.THERMAL_INNERWEAR, subtype = "Upper-body thermal", displayName = "Thermal Top", condition = GarmentCondition.DIRTY, primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        wardrobeRepo.saveGarment(legacyWaistcoat, emptyList())
        wardrobeRepo.saveGarment(shirt, emptyList())
        wardrobeRepo.saveGarment(thermal, emptyList())

        val converted = wardrobeRepo.convertWaistcoatsToNehruJackets()
        assertEquals(1, converted)
        assertEquals(GarmentCategory.NEHRU_JACKET, wardrobeRepo.getGarmentWithPhotos("wc1")?.garment?.category)

        wardrobeRepo.bulkSetShirtIroningType(listOf("sh1"), ShirtIroningType.PERMAPRESS_NON_IRON)
        assertEquals(ShirtIroningType.PERMAPRESS_NON_IRON, wardrobeRepo.getGarmentWithPhotos("sh1")?.garment?.shirtIroningType)

        maintRepo.markAsIroned("sh1")
        wearRepo.saveWearRecord(
            WearRecord(
                id = "wr-1",
                localDateIso = "2026-12-21",
                zoneId = "UTC",
                segment = TimeSegment.MORNING,
                wornAtEpochMs = 100L,
                workingEnvironment = WorkingEnvironment.DUSTY_FIELD,
                items = listOf(WearItemSnapshot("sh1", com.attire.wardrobe.core.model.OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt"))
            )
        )

        val backupFile = File(context.cacheDir, "reusability_v3_test.attirebackup")
        val pass = "Pass123!".toCharArray()
        assertTrue(backupMgr.createBackupToFile(backupFile, pass, encrypt = true).success)
        assertEquals(BackupVerificationStatus.VALID, backupMgr.verifyBackupFromFile(backupFile, pass).status)

        val restore = backupMgr.restoreFromBytes(backupFile.readBytes(), pass, RestoreMode.FULL_REPLACE, MergeConflictPolicy.USE_NEWER, pass)
        assertTrue(restore.success)
        assertEquals(ShirtIroningType.PERMAPRESS_NON_IRON, wardrobeRepo.getGarmentWithPhotos("sh1")?.garment?.shirtIroningType)
        assertEquals(GarmentCondition.NEEDS_IRONING, wardrobeRepo.getGarmentWithPhotos("sh1")?.garment?.condition)
        assertEquals(GarmentCondition.DIRTY, wardrobeRepo.getGarmentWithPhotos("th1")?.garment?.condition)
        assertEquals(1, maintRepo.getAll().size)
        assertEquals(WorkingEnvironment.DUSTY_FIELD, wearRepo.observeAllRecords().first().first().workingEnvironment)

        backupFile.delete()
        db.close()
    }
}
