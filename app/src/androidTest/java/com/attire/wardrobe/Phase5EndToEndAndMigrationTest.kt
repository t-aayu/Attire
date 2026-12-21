package com.attire.wardrobe

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.model.BackupOrigin
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.DayPlanSlotConfig
import com.attire.wardrobe.core.model.DressSchedule
import com.attire.wardrobe.core.model.DressScheduleEntry
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.MultiDayPlanRequest
import com.attire.wardrobe.core.model.PackingStyle
import com.attire.wardrobe.core.model.RestoreMode
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.Trip
import com.attire.wardrobe.core.model.TripLaundryAssumption
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.backup.BackupArchiveManager
import com.attire.wardrobe.data.backup.BackupVerificationStatus
import com.attire.wardrobe.data.backup.MergeConflictPolicy
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.DressScheduleRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.TripRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import com.attire.wardrobe.domain.outfit.MultiDayPlannerEngine
import com.attire.wardrobe.domain.outfit.PackingAssistantEngine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class Phase5EndToEndAndMigrationTest {

    @Test
    fun migrate6To7_preservesExistingDataAndCreatesPhase5Tables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "phase5_mig6_7_test.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS garments (id TEXT NOT NULL PRIMARY KEY, categoryCode TEXT NOT NULL, subtype TEXT, displayName TEXT NOT NULL, availabilityCode TEXT NOT NULL, isFavourite INTEGER NOT NULL, primaryColorCode TEXT NOT NULL, primaryColorSourceCode TEXT NOT NULL, primaryColorConfirmed INTEGER NOT NULL, primaryColorSampledRgb INTEGER, primaryColorDetectionVersion TEXT, secondaryColorCode TEXT, secondaryColorSourceCode TEXT, secondaryColorConfirmed INTEGER NOT NULL DEFAULT 0, secondaryColorSampledRgb INTEGER, patternCode TEXT NOT NULL, warmthCode TEXT NOT NULL, formalityTagsCsv TEXT NOT NULL DEFAULT '', brand TEXT, fabricOrTexture TEXT, seasonTagsCsv TEXT NOT NULL DEFAULT '', fit TEXT, isWaterproof INTEGER, careNotes TEXT, notes TEXT, setId TEXT, availabilityUpdatedAtEpochMs INTEGER, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL, archivedAtEpochMs INTEGER)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS outfit_plans (id TEXT NOT NULL PRIMARY KEY, localDateIso TEXT NOT NULL, zoneId TEXT NOT NULL, segmentCode TEXT NOT NULL, templateId TEXT NOT NULL, templateNameSnapshot TEXT, occasion TEXT, notes TEXT, manualWeatherTempC REAL, manualWeatherIsRainy INTEGER, manualWeatherIsWindy INTEGER, confirmedWearRecordId TEXT, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL)")
                        db.execSQL("INSERT INTO garments (id, categoryCode, displayName, availabilityCode, isFavourite, primaryColorCode, primaryColorSourceCode, primaryColorConfirmed, patternCode, warmthCode, createdAtEpochMs, updatedAtEpochMs) VALUES ('g1', 'SHIRT', 'White Shirt', 'READY', 0, 'WHITE', 'MANUAL', 1, 'SOLID', 'NORMAL', 1000, 1000)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqlDb = helper.writableDatabase
        AttireDatabase.MIGRATION_6_7.migrate(sqlDb)
        sqlDb.query("SELECT displayName FROM garments WHERE id = 'g1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("White Shirt", c.getString(0))
        }
        sqlDb.query("SELECT name FROM sqlite_master WHERE type='table' AND name='trips'").use { c ->
            assertTrue(c.moveToFirst())
        }
        sqlDb.close()
        context.deleteDatabase(dbName)
    }

    @Test
    fun endToEnd_weeklyPlan_tripPacking_and_backupRoundTrip() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AttireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = AppearancePreferencesRepository(context)
        val photoMgr = PhotoStorageManager(context)
        val wardrobeRepo = WardrobeRepository(db, db.garmentDao(), db.garmentPhotoDao(), photoMgr)
        val scheduleRepo = DressScheduleRepository(db, db.dressScheduleDao())
        val planRepo = OutfitPlanRepository(db, db.outfitPlanDao())
        val tripRepo = TripRepository(db, db.tripDao())
        val backupMgr = BackupArchiveManager(context, db, prefs, photoMgr)

        val shirt = Garment("s1", GarmentCategory.SHIRT, displayName = "White Shirt", primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val trouser = Garment("t1", GarmentCategory.TROUSERS, displayName = "Grey Trousers", primaryColor = ColorSpec(GarmentColor.DARK_GREY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val blazer = Garment("b1", GarmentCategory.BLAZER, displayName = "Navy Blazer", primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val tie = Garment("ti1", GarmentCategory.TIE, displayName = "Maroon Tie", primaryColor = ColorSpec(GarmentColor.MAROON, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        val shoes = Garment("sh1", GarmentCategory.SHOES, displayName = "Black Oxford", primaryColor = ColorSpec(GarmentColor.BLACK, source = ColorSource.MANUAL, isConfirmed = true), createdAtEpochMs = 1L, updatedAtEpochMs = 1L)
        listOf(shirt, trouser, blazer, tie, shoes).forEach { wardrobeRepo.saveGarment(it, emptyList()) }

        val template = BuiltInTemplates.formalWinter()
        val schedule = DressSchedule(
            id = "sched-1",
            name = "Academy Schedule",
            entries = (1..7).map { dow ->
                DressScheduleEntry(scheduleId = "sched-1", dayOfWeek = dow, templateId = template.id)
            },
            createdAtEpochMs = 10L
        )
        scheduleRepo.save(schedule)

        val planner = MultiDayPlannerEngine(DeterministicRecommendationEngine())
        val slots = (0 until 3).map { d ->
            DayPlanSlotConfig(LocalDate.of(2026, 12, 21).plusDays(d.toLong()).toString(), TimeSegment.ALL_DAY, template)
        }
        val planRes = planner.generatePlan(
            MultiDayPlanRequest(slots = slots, wardrobe = listOf(shirt, trouser, blazer, tie, shoes), garmentSets = emptyList())
        )
        planRes.candidates.mapNotNull { it.plan }.forEach { planRepo.savePlan(it) }

        val trip = Trip(
            id = "trip-e2e",
            name = "Bharat Darshan",
            destination = "Delhi",
            startDateIso = "2026-12-25",
            endDateIso = "2026-12-26",
            packingStyle = PackingStyle.PACK_LIGHT,
            laundryAssumption = TripLaundryAssumption.NO_LAUNDRY,
            createdAtEpochMs = 20L
        )
        tripRepo.saveTrip(trip)
        val packingEngine = PackingAssistantEngine(planner)
        val packRes = packingEngine.generateTripPlanAndPackingList(
            trip = trip,
            activities = emptyList(),
            templatesById = mapOf(template.id to template),
            fallbackTemplate = template,
            wardrobe = listOf(shirt, trouser, blazer, tie, shoes),
            garmentSets = emptyList()
        )
        assertTrue("Expected packing items, diags=${packRes.diagnostics}", packRes.packingItems.isNotEmpty())
        val packedItems = packRes.packingItems.map { it.copy(isPacked = true) }
        tripRepo.replaceActivitiesAndPacking(trip.id, packRes.plannedActivities, packedItems)

        tripRepo.startTripMode(trip.id)
        val activeIds = tripRepo.getActiveTripPackedGarmentIds()
        assertNotNull(activeIds)
        assertTrue(activeIds!!.contains("s1"))
        tripRepo.endTripMode(trip.id)
        assertNull(tripRepo.getActiveTripPackedGarmentIds())

        val backupFile = File(context.cacheDir, "phase5_e2e_test.attirebackup")
        val pass = "Pass123!".toCharArray()
        val exportRes = backupMgr.createBackupToFile(backupFile, pass, encrypt = true)
        assertTrue(exportRes.success)

        val verify = backupMgr.verifyBackupFromFile(backupFile, pass)
        assertEquals(BackupVerificationStatus.VALID, verify.status)
        assertEquals(1, verify.manifest?.counts?.trips)
        assertEquals(1, verify.manifest?.counts?.dressSchedules)

        val restoreRes = backupMgr.restoreFromBytes(
            bytes = backupFile.readBytes(),
            password = pass,
            mode = RestoreMode.FULL_REPLACE,
            conflictPolicy = MergeConflictPolicy.USE_NEWER,
            safetyPassword = pass
        )
        assertTrue(restoreRes.success)
        assertEquals(1, scheduleRepo.getAll().size)
        assertEquals(1, tripRepo.observeAllTrips().first().size)

        backupFile.delete()
        db.close()
    }
}
