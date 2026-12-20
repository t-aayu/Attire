package com.attire.wardrobe

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FavouriteOutfitItem
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearItemSnapshot
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.FavouriteOutfitRepository
import com.attire.wardrobe.data.repository.FeedbackRepository
import com.attire.wardrobe.data.repository.LaundryRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.data.repository.WearHistoryRepository
import com.attire.wardrobe.domain.compatibility.DeterministicRecommendationEngine
import com.attire.wardrobe.domain.compatibility.RecommendationRequest
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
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
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class Phase3PersistenceAndE2ETest {

    private lateinit var context: Context
    private lateinit var db: AttireDatabase
    private lateinit var wardrobeRepo: WardrobeRepository
    private lateinit var wearHistoryRepo: WearHistoryRepository
    private lateinit var laundryRepo: LaundryRepository
    private lateinit var favouriteRepo: FavouriteOutfitRepository
    private lateinit var feedbackRepo: FeedbackRepository
    private lateinit var planRepo: OutfitPlanRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AttireDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        wardrobeRepo = WardrobeRepository(db, db.garmentDao(), db.garmentPhotoDao(), PhotoStorageManager(context))
        wearHistoryRepo = WearHistoryRepository(db, db.wearRecordDao())
        laundryRepo = LaundryRepository(db, db.garmentDao(), db.availabilityEventDao())
        favouriteRepo = FavouriteOutfitRepository(db, db.favouriteOutfitDao())
        feedbackRepo = FeedbackRepository(db.outfitFeedbackDao(), AppearancePreferencesRepository(context))
        planRepo = OutfitPlanRepository(db, db.outfitPlanDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun wearHistoryDuplicatePreventionEditDeleteAndDeletedGarmentSnapshots() = runBlocking {
        val now = System.currentTimeMillis()
        val shirt = Garment(
            id = "s-1",
            category = GarmentCategory.SHIRT,
            displayName = "White Shirt",
            primaryColor = ColorSpec(GarmentColor.WHITE, source = ColorSource.MANUAL, isConfirmed = true),
            pattern = GarmentPattern.SOLID,
            createdAtEpochMs = now,
            updatedAtEpochMs = now
        )
        wardrobeRepo.saveGarment(shirt, emptyList())

        val today = LocalDate.now().toString()
        val r1 = WearRecord(
            localDateIso = today,
            zoneId = "Asia/Kolkata",
            segment = TimeSegment.ACADEMIC,
            wornAtEpochMs = now,
            items = listOf(WearItemSnapshot("s-1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt"))
        )
        val saved1 = wearHistoryRepo.saveWearRecord(r1, deduplicateIdentical = true)
        // Duplicate confirmation for same date+segment+fingerprint returns existing record
        val savedDup = wearHistoryRepo.saveWearRecord(r1.copy(id = "different-id"), deduplicateIdentical = true)
        assertEquals(saved1.id, savedDup.id)
        assertEquals(1, wearHistoryRepo.observeAllRecords().first().size)

        // Second outfit on same date (different segment) is allowed
        val r2 = r1.copy(id = "evening-rec", segment = TimeSegment.EVENING)
        wearHistoryRepo.saveWearRecord(r2, deduplicateIdentical = true)
        assertEquals(2, wearHistoryRepo.observeAllRecords().first().size)

        // Permanently deleting garment preserves wear history snapshot
        wardrobeRepo.deleteGarmentsPermanently(listOf("s-1"))
        val remainingHistory = wearHistoryRepo.observeAllRecords().first()
        assertEquals(2, remainingHistory.size)
        assertEquals("White Shirt", remainingHistory.first().items.first().displayNameSnapshot)

        wearHistoryRepo.deleteWearRecord(saved1.id)
        assertEquals(1, wearHistoryRepo.observeAllRecords().first().size)
    }

    @Test
    fun laundryExcludesFromEngineAndReturnRestoresEligibility() = runBlocking {
        val now = System.currentTimeMillis()
        val shirt = Garment("s1", GarmentCategory.SHIRT, displayName = "White Shirt", primaryColor = ColorSpec(GarmentColor.WHITE), createdAtEpochMs = now, updatedAtEpochMs = now)
        val trousers = Garment("t1", GarmentCategory.TROUSERS, displayName = "Grey Trousers", primaryColor = ColorSpec(GarmentColor.DARK_GREY), createdAtEpochMs = now, updatedAtEpochMs = now)
        val shoes = Garment("sh1", GarmentCategory.SHOES, displayName = "Black Shoes", primaryColor = ColorSpec(GarmentColor.BLACK), createdAtEpochMs = now, updatedAtEpochMs = now)
        wardrobeRepo.saveGarment(shirt, emptyList())
        wardrobeRepo.saveGarment(trousers, emptyList())
        wardrobeRepo.saveGarment(shoes, emptyList())

        val engine = DeterministicRecommendationEngine()
        val template = BuiltInTemplates.formalSummer()
        val ctx = OutfitContext(LocalDate.now().toString(), "Asia/Kolkata", templateId = template.id)

        laundryRepo.updateGarmentAvailability(listOf("s1"), GarmentAvailability.LAUNDRY, expectedReturnDateIso = "2026-12-25")
        val whileInLaundry = wardrobeRepo.observeActiveGarmentsWithPhotos().first().map { it.garment }
        assertNull(engine.recommend(RecommendationRequest(whileInLaundry, emptyList(), template, ctx)).primaryOutfit)

        laundryRepo.updateGarmentAvailability(listOf("s1"), GarmentAvailability.READY)
        val afterReturn = wardrobeRepo.observeActiveGarmentsWithPhotos().first().map { it.garment }
        assertNotNull(engine.recommend(RecommendationRequest(afterReturn, emptyList(), template, ctx)).primaryOutfit)
        assertEquals(2, laundryRepo.observeEventsForGarment("s1").first().size)
    }

    @Test
    fun favouritesFeedbackResetAndPlansPersistCorrectly() = runBlocking {
        val now = System.currentTimeMillis()
        favouriteRepo.save(
            FavouriteOutfit(
                id = "fav-1",
                name = "Academy Classic",
                items = listOf(FavouriteOutfitItem("s1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt")),
                createdAtEpochMs = now
            )
        )
        assertEquals(1, favouriteRepo.observeAll().first().size)

        feedbackRepo.recordFeedback(OutfitFeedback(targetKey = "SHIRT:s1", type = FeedbackType.LIKE, createdAtEpochMs = now))
        feedbackRepo.blockPairing("s1", "t2")
        assertEquals(2, feedbackRepo.observeAll().first().size)

        // Resetting learned preferences preserves explicit pairing blocks and favourites
        feedbackRepo.resetLearnedPreferences()
        assertEquals(1, feedbackRepo.observeBlockedPairings().first().size)
        assertTrue(feedbackRepo.observePreferenceFeedback().first().isEmpty())
        assertEquals(1, favouriteRepo.observeAll().first().size)

        val plan = OutfitPlan(
            id = "plan-1",
            localDateIso = LocalDate.now().plusDays(1).toString(),
            zoneId = "Asia/Kolkata",
            segment = TimeSegment.ALL_DAY,
            templateId = BuiltInTemplates.formalSummer().id,
            items = listOf(OutfitPlanItem("s1", OutfitSlotRole.SHIRT, GarmentCategory.SHIRT, "White Shirt")),
            createdAtEpochMs = now
        )
        planRepo.savePlan(plan)
        assertEquals(1, planRepo.observeUpcoming().first().size)
        // Planning alone does not create wear records
        assertEquals(0, wearHistoryRepo.observeAllRecords().first().size)
    }
}
