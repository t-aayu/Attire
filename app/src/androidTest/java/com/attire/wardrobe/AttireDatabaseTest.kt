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
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentSetMember
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SetType
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AttireDatabaseTest {

    private lateinit var context: Context
    private lateinit var db: AttireDatabase
    private lateinit var wardrobeRepository: WardrobeRepository
    private lateinit var setRepository: GarmentSetRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AttireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        wardrobeRepository = WardrobeRepository(
            database = db,
            garmentDao = db.garmentDao(),
            photoDao = db.garmentPhotoDao(),
            photoStorageManager = PhotoStorageManager(context)
        )
        setRepository = GarmentSetRepository(
            database = db,
            garmentDao = db.garmentDao(),
            garmentSetDao = db.garmentSetDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun crudArchiveRestoreDuplicateAndSetsWorkTransactionally(): Unit = runBlocking {
        val now = System.currentTimeMillis()
        val jacket = Garment(
            id = "jacket-1",
            category = GarmentCategory.SUIT,
            displayName = "Navy Suit Jacket",
            primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true),
            pattern = GarmentPattern.SOLID,
            warmth = GarmentWarmth.WARM,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        val trousers = Garment(
            id = "trousers-1",
            category = GarmentCategory.TROUSERS,
            displayName = "Navy Suit Trousers",
            primaryColor = ColorSpec(GarmentColor.NAVY, source = ColorSource.MANUAL, isConfirmed = true),
            pattern = GarmentPattern.SOLID,
            warmth = GarmentWarmth.NORMAL,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )

        wardrobeRepository.saveGarment(jacket, emptyList())
        wardrobeRepository.saveGarment(trousers, emptyList())
        assertEquals(2, wardrobeRepository.observeActiveGarmentCount().first())

        // Link into a matching suit set
        val suitSet = GarmentSet(
            id = "set-1",
            label = "Navy Lounge Suit",
            type = SetType.MATCHING_SUIT,
            standalonePolicy = SetStandalonePolicy.LINKED_ONLY,
            members = listOf(
                GarmentSetMember("set-1", "jacket-1", OutfitSlotRole.SUIT_JACKET),
                GarmentSetMember("set-1", "trousers-1", OutfitSlotRole.SUIT_TROUSERS)
            ),
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        setRepository.saveSet(suitSet)
        val loadedSet = setRepository.observeSet("set-1").first()
        assertNotNull(loadedSet)
        assertEquals(2, loadedSet?.members?.size)

        // Duplicate clears setId and resets availability to READY
        val dupId = wardrobeRepository.duplicateGarment("jacket-1")
        assertNotNull(dupId)
        val duplicated = wardrobeRepository.getGarmentWithPhotos(dupId!!)
        assertNotNull(duplicated)
        assertNull(duplicated?.garment?.setId)
        assertEquals(GarmentAvailability.READY, duplicated?.garment?.availability)

        // Archive and restore
        wardrobeRepository.archiveGarments(listOf(dupId))
        assertEquals(2, wardrobeRepository.observeActiveGarmentCount().first())
        assertEquals(1, wardrobeRepository.observeArchivedGarmentsWithPhotos().first().size)

        wardrobeRepository.restoreGarment(dupId)
        assertEquals(3, wardrobeRepository.observeActiveGarmentCount().first())

        // Dissolve set keeps garments intact
        setRepository.dissolveSet("set-1")
        assertNull(setRepository.observeSet("set-1").first())
        assertEquals(3, wardrobeRepository.observeActiveGarmentCount().first())

        // Permanent delete
        wardrobeRepository.deleteGarmentsPermanently(listOf(dupId))
        assertEquals(2, wardrobeRepository.observeActiveGarmentCount().first())
    }

    @Test
    fun migrationFromV1ToV2PreservesExistingGarments(): Unit = runBlocking {
        val dbName = "migration_test_v1_v2.db"
        context.deleteDatabase(dbName)

        // Create a real Phase 0 v1 SQLite database
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS garments (
                                id TEXT NOT NULL PRIMARY KEY,
                                categoryCode TEXT NOT NULL,
                                subtype TEXT,
                                displayName TEXT NOT NULL,
                                availabilityCode TEXT NOT NULL,
                                isFavourite INTEGER NOT NULL,
                                primaryColorCode TEXT NOT NULL,
                                primaryColorSourceCode TEXT NOT NULL,
                                primaryColorConfirmed INTEGER NOT NULL,
                                secondaryColorCode TEXT,
                                patternCode TEXT NOT NULL,
                                warmthCode TEXT NOT NULL,
                                notes TEXT,
                                setId TEXT,
                                createdAtEpochMs INTEGER NOT NULL,
                                updatedAtEpochMs INTEGER NOT NULL,
                                archivedAtEpochMs INTEGER
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_availabilityCode ON garments (availabilityCode)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_categoryCode ON garments (categoryCode)")
                        db.execSQL(
                            """
                            INSERT INTO garments VALUES (
                                'legacy-1', 'SHIRT', NULL, 'White Formal Shirt', 'READY', 1,
                                'WHITE', 'MANUAL', 1, NULL, 'SOLID', 'NORMAL', NULL, NULL,
                                1000, 1000, NULL
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        helper.writableDatabase.close()

        val migratedDb = Room.databaseBuilder(context, AttireDatabase::class.java, dbName)
            .addMigrations(
                AttireDatabase.MIGRATION_1_2,
                AttireDatabase.MIGRATION_2_3,
                AttireDatabase.MIGRATION_3_4,
                AttireDatabase.MIGRATION_4_5,
                AttireDatabase.MIGRATION_5_6,
                AttireDatabase.MIGRATION_6_7,
                AttireDatabase.MIGRATION_7_8,
                AttireDatabase.MIGRATION_8_9,
                AttireDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        val migratedGarment = migratedDb.garmentDao().getById("legacy-1")
        assertNotNull(migratedGarment)
        assertEquals("White Formal Shirt", migratedGarment?.displayName)
        assertTrue(migratedGarment?.isFavourite == true)

        // Verify v3 tables work after v1->v2->v3 migration
        val templateRepo = com.attire.wardrobe.data.repository.DressTemplateRepository(
            migratedDb,
            migratedDb.dressTemplateDao()
        )
        templateRepo.ensureBuiltInTemplatesSeeded()
        assertEquals(9, templateRepo.observeActiveTemplates().first().size)

        migratedDb.close()
        context.deleteDatabase(dbName)
    }
}
