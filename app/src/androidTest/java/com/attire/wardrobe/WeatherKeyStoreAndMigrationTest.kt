package com.attire.wardrobe

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.model.WeatherCacheFreshness
import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherLocation
import com.attire.wardrobe.core.model.WeatherRefreshInterval
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.AndroidKeystoreApiKeyStore
import com.attire.wardrobe.data.remote.HttpTransportResponse
import com.attire.wardrobe.data.remote.WeatherApiClient
import com.attire.wardrobe.data.remote.WeatherHttpTransport
import com.attire.wardrobe.data.repository.WeatherFetchResult
import com.attire.wardrobe.data.repository.WeatherRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class WeatherKeyStoreAndMigrationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun keystoreEncryptsReplacesAndClearsApiKeyWithoutPlaintext(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val keyStore = AndroidKeystoreApiKeyStore(context)
        val secret = "test_weather_api_key_12345"

        keyStore.saveKey(secret)
        assertTrue(keyStore.hasKey())
        assertEquals(secret, keyStore.getKey())

        // Verify stored file does NOT contain plaintext
        val encFile = File(context.filesDir, "weather_key.enc")
        assertTrue(encFile.exists())
        val rawText = encFile.readBytes().toString(Charsets.UTF_8)
        assertFalse(rawText.contains(secret))

        val replacement = "replaced_weather_key_67890"
        keyStore.saveKey(replacement)
        assertEquals(replacement, keyStore.getKey())

        keyStore.clearKey()
        assertFalse(keyStore.hasKey())
        assertNull(keyStore.getKey())
    }

    @Test
    fun migrationV3ToV4AndWeatherCacheRetentionWork(): Unit = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v3_v4.db"
        context.deleteDatabase(dbName)

        // Create minimal v3 database
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE IF NOT EXISTS garments (id TEXT NOT NULL PRIMARY KEY, categoryCode TEXT NOT NULL, subtype TEXT, displayName TEXT NOT NULL, availabilityCode TEXT NOT NULL, isFavourite INTEGER NOT NULL, primaryColorCode TEXT NOT NULL, primaryColorSourceCode TEXT NOT NULL, primaryColorConfirmed INTEGER NOT NULL, primaryColorSampledRgb INTEGER, primaryColorDetectionVersion TEXT, secondaryColorCode TEXT, secondaryColorSourceCode TEXT, secondaryColorConfirmed INTEGER NOT NULL DEFAULT 0, secondaryColorSampledRgb INTEGER, patternCode TEXT NOT NULL, warmthCode TEXT NOT NULL, formalityTagsCsv TEXT NOT NULL DEFAULT '', brand TEXT, fabricOrTexture TEXT, seasonTagsCsv TEXT NOT NULL DEFAULT '', fit TEXT, isWaterproof INTEGER, notes TEXT, setId TEXT, availabilityUpdatedAtEpochMs INTEGER, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL, archivedAtEpochMs INTEGER)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_availabilityCode ON garments (availabilityCode)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_categoryCode ON garments (categoryCode)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_primaryColorCode ON garments (primaryColorCode)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_archivedAtEpochMs ON garments (archivedAtEpochMs)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_setId ON garments (setId)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS garment_photos (id TEXT NOT NULL PRIMARY KEY, garmentId TEXT NOT NULL, relativePath TEXT NOT NULL, thumbnailRelativePath TEXT, mimeType TEXT NOT NULL, widthPx INTEGER NOT NULL, heightPx INTEGER NOT NULL, sha256 TEXT NOT NULL, isPrimary INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL, FOREIGN KEY(garmentId) REFERENCES garments(id) ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_photos_garmentId ON garment_photos (garmentId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_photos_garmentId_isPrimary ON garment_photos (garmentId, isPrimary)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS garment_sets (id TEXT NOT NULL PRIMARY KEY, label TEXT NOT NULL, typeCode TEXT NOT NULL, standalonePolicyCode TEXT NOT NULL, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_sets_updatedAtEpochMs ON garment_sets (updatedAtEpochMs)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS garment_set_members (setId TEXT NOT NULL, garmentId TEXT NOT NULL, roleCode TEXT NOT NULL, isRequired INTEGER NOT NULL, PRIMARY KEY(setId, garmentId), FOREIGN KEY(setId) REFERENCES garment_sets(id) ON DELETE CASCADE, FOREIGN KEY(garmentId) REFERENCES garments(id) ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_set_members_setId ON garment_set_members (setId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_set_members_garmentId ON garment_set_members (garmentId)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS dress_templates (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, description TEXT, version INTEGER NOT NULL, prohibitedCategoriesCsv TEXT NOT NULL, requiresMatchingSet INTEGER NOT NULL, isBuiltIn INTEGER NOT NULL, isDefault INTEGER NOT NULL, isArchived INTEGER NOT NULL, createdAtEpochMs INTEGER NOT NULL, updatedAtEpochMs INTEGER NOT NULL)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_dress_templates_isArchived_isDefault ON dress_templates (isArchived, isDefault)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS dress_template_slots (templateId TEXT NOT NULL, roleCode TEXT NOT NULL, allowedCategoriesCsv TEXT NOT NULL, requirementCode TEXT NOT NULL, requiresMatchingSet INTEGER NOT NULL, PRIMARY KEY(templateId, roleCode), FOREIGN KEY(templateId) REFERENCES dress_templates(id) ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_dress_template_slots_templateId ON dress_template_slots (templateId)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS selected_outfits (id TEXT NOT NULL PRIMARY KEY, localDateIso TEXT NOT NULL, zoneId TEXT NOT NULL, segmentCode TEXT NOT NULL, templateId TEXT NOT NULL, templateVersion INTEGER NOT NULL, styleProfileCode TEXT NOT NULL, exposureCode TEXT NOT NULL, coldToleranceCode TEXT NOT NULL, weatherTempC REAL, weatherIsRainy INTEGER NOT NULL, weatherIsWindy INTEGER NOT NULL, weatherSourceCode TEXT NOT NULL, sourceCode TEXT NOT NULL, rulePackVersion TEXT NOT NULL, isCompliantWithTemplate INTEGER NOT NULL, lockedGarmentIdsCsv TEXT NOT NULL, excludedGarmentIdsCsv TEXT NOT NULL, updatedAtEpochMs INTEGER NOT NULL)")
                        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_selected_outfits_localDateIso_segmentCode ON selected_outfits (localDateIso, segmentCode)")
                        db.execSQL("CREATE TABLE IF NOT EXISTS selected_outfit_items (selectedOutfitId TEXT NOT NULL, roleCode TEXT NOT NULL, garmentId TEXT NOT NULL, displayNameSnapshot TEXT NOT NULL, primaryColorCodeSnapshot TEXT NOT NULL, categoryCodeSnapshot TEXT NOT NULL, PRIMARY KEY(selectedOutfitId, roleCode), FOREIGN KEY(selectedOutfitId) REFERENCES selected_outfits(id) ON DELETE CASCADE)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_selected_outfit_items_selectedOutfitId ON selected_outfit_items (selectedOutfitId)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_selected_outfit_items_garmentId ON selected_outfit_items (garmentId)")
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        helper.writableDatabase.close()

        val db = Room.databaseBuilder(context, AttireDatabase::class.java, dbName)
            .addMigrations(
                AttireDatabase.MIGRATION_1_2,
                AttireDatabase.MIGRATION_2_3,
                AttireDatabase.MIGRATION_3_4,
                AttireDatabase.MIGRATION_4_5,
                AttireDatabase.MIGRATION_5_6,
                AttireDatabase.MIGRATION_6_7,
                AttireDatabase.MIGRATION_7_8,
                AttireDatabase.MIGRATION_8_9
            )
            .allowMainThreadQueries()
            .build()

        var nowMs = 1_000_000_000L
        var shouldFail = false
        val sampleJson = """
            {"location":{"name":"Mussoorie","tz_id":"Asia/Kolkata"},"current":{"last_updated_epoch":1000000,"temp_c":9.0,"feelslike_c":7.5,"condition":{"text":"Clear","code":1000}},"forecast":{"forecastday":[{"date":"2026-12-20","day":{"mintemp_c":5.0,"maxtemp_c":14.0},"hour":[{"time_epoch":1000000,"temp_c":9.0,"feelslike_c":7.5}]}]}}
        """.trimIndent()

        val prefsFile = tempFolder.newFile("weather_repo_prefs.preferences_pb")
        val prefsRepo = AppearancePreferencesRepository(
            PreferenceDataStoreFactory.create { prefsFile }
        )
        val fakeKeyStore = AndroidKeystoreApiKeyStore(context).apply { saveKey("fake-test-key") }
        val client = WeatherApiClient(
            transport = object : WeatherHttpTransport {
                override suspend fun get(url: String): HttpTransportResponse {
                    if (shouldFail) throw IOException("offline")
                    return HttpTransportResponse(200, sampleJson)
                }
            },
            clockMillis = { nowMs }
        )

        val repo = WeatherRepository(
            database = db,
            weatherDao = db.weatherDao(),
            apiKeyStore = fakeKeyStore,
            apiClient = client,
            preferencesRepository = prefsRepo,
            clockMillis = { nowMs }
        )

        val mussoorie = WeatherRepository.suggestedMussoorieLocation()
        repo.saveLocation(mussoorie, makeDefault = true)

        // Fresh fetch
        val res1 = repo.refreshForecastIfNeeded(mussoorie, "2026-12-20", forceRefresh = false)
        assertTrue(res1 is WeatherFetchResult.Success)
        assertEquals(WeatherCacheFreshness.FRESH, repo.evaluateFreshness((res1 as WeatherFetchResult.Success).forecast, WeatherRefreshInterval.HOURS_4, "2026-12-20"))

        // Advance 5 hours -> stale, and fail network -> retains valid cached forecast!
        nowMs += 5 * 3_600_000L
        shouldFail = true
        val res2 = repo.refreshForecastIfNeeded(mussoorie, "2026-12-20", forceRefresh = false)
        assertTrue(res2 is WeatherFetchResult.Failure)
        val failure = res2 as WeatherFetchResult.Failure
        assertEquals(WeatherConnectionStatus.NETWORK_UNAVAILABLE, failure.status)
        assertNotNull("Failed refresh must retain cached forecast", failure.retainedCache)

        // Removing location deletes its cache too
        repo.removeLocation(mussoorie.id)
        assertNull(repo.getCachedForecast(mussoorie.id))
        assertEquals(0, repo.observeSavedLocations().first().size)

        fakeKeyStore.clearKey()
        db.close()
        context.deleteDatabase(dbName)
    }
}
