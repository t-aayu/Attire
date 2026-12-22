package com.attire.wardrobe.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GarmentEntity::class,
        GarmentPhotoEntity::class,
        GarmentSetEntity::class,
        GarmentSetMemberEntity::class,
        DressTemplateEntity::class,
        DressTemplateSlotEntity::class,
        SelectedOutfitEntity::class,
        SelectedOutfitItemEntity::class,
        WeatherLocationEntity::class,
        WeatherCacheEntity::class,
        WearRecordEntity::class,
        WearRecordItemEntity::class,
        FavouriteOutfitEntity::class,
        FavouriteOutfitItemEntity::class,
        OutfitFeedbackEntity::class,
        AvailabilityEventEntity::class,
        OutfitPlanEntity::class,
        OutfitPlanItemEntity::class,
        BackupHistoryEntity::class,
        DressScheduleEntity::class,
        DressScheduleEntryEntity::class,
        TripEntity::class,
        TripActivityEntity::class,
        PackingItemEntity::class,
        RulePreferenceOverrideEntity::class,
        CompatibilityMatrixOverrideEntity::class,
        ImportedRulePackEntity::class,
        ImportSourceRecordEntity::class,
        GarmentMaintenanceEventEntity::class
    ],
    version = 10,
    exportSchema = true
)
abstract class AttireDatabase : RoomDatabase() {
    abstract fun garmentDao(): GarmentDao
    abstract fun garmentPhotoDao(): GarmentPhotoDao
    abstract fun garmentSetDao(): GarmentSetDao
    abstract fun dressTemplateDao(): DressTemplateDao
    abstract fun selectedOutfitDao(): SelectedOutfitDao
    abstract fun weatherDao(): WeatherDao
    abstract fun wearRecordDao(): WearRecordDao
    abstract fun favouriteOutfitDao(): FavouriteOutfitDao
    abstract fun outfitFeedbackDao(): OutfitFeedbackDao
    abstract fun availabilityEventDao(): AvailabilityEventDao
    abstract fun outfitPlanDao(): OutfitPlanDao
    abstract fun backupHistoryDao(): BackupHistoryDao
    abstract fun dressScheduleDao(): DressScheduleDao
    abstract fun tripDao(): TripDao
    abstract fun ruleCustomizationDao(): RuleCustomizationDao
    abstract fun importSourceDao(): ImportSourceDao
    abstract fun maintenanceEventDao(): GarmentMaintenanceEventDao

    companion object {
        private const val DATABASE_NAME = "attire_wardrobe.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE garments ADD COLUMN primaryColorSampledRgb INTEGER")
                db.execSQL("ALTER TABLE garments ADD COLUMN primaryColorDetectionVersion TEXT")
                db.execSQL("ALTER TABLE garments ADD COLUMN secondaryColorSourceCode TEXT")
                db.execSQL("ALTER TABLE garments ADD COLUMN secondaryColorConfirmed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE garments ADD COLUMN secondaryColorSampledRgb INTEGER")
                db.execSQL("ALTER TABLE garments ADD COLUMN formalityTagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE garments ADD COLUMN brand TEXT")
                db.execSQL("ALTER TABLE garments ADD COLUMN fabricOrTexture TEXT")
                db.execSQL("ALTER TABLE garments ADD COLUMN seasonTagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE garments ADD COLUMN fit TEXT")
                db.execSQL("ALTER TABLE garments ADD COLUMN isWaterproof INTEGER")
                db.execSQL("ALTER TABLE garments ADD COLUMN availabilityUpdatedAtEpochMs INTEGER")

                db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_primaryColorCode ON garments (primaryColorCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_archivedAtEpochMs ON garments (archivedAtEpochMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_setId ON garments (setId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS garment_photos (
                        id TEXT NOT NULL PRIMARY KEY,
                        garmentId TEXT NOT NULL,
                        relativePath TEXT NOT NULL,
                        thumbnailRelativePath TEXT,
                        mimeType TEXT NOT NULL,
                        widthPx INTEGER NOT NULL,
                        heightPx INTEGER NOT NULL,
                        sha256 TEXT NOT NULL,
                        isPrimary INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        FOREIGN KEY(garmentId) REFERENCES garments(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_photos_garmentId ON garment_photos (garmentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_photos_garmentId_isPrimary ON garment_photos (garmentId, isPrimary)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS garment_sets (
                        id TEXT NOT NULL PRIMARY KEY,
                        label TEXT NOT NULL,
                        typeCode TEXT NOT NULL,
                        standalonePolicyCode TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_sets_updatedAtEpochMs ON garment_sets (updatedAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS garment_set_members (
                        setId TEXT NOT NULL,
                        garmentId TEXT NOT NULL,
                        roleCode TEXT NOT NULL,
                        isRequired INTEGER NOT NULL,
                        PRIMARY KEY(setId, garmentId),
                        FOREIGN KEY(setId) REFERENCES garment_sets(id) ON DELETE CASCADE,
                        FOREIGN KEY(garmentId) REFERENCES garments(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_set_members_setId ON garment_set_members (setId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_set_members_garmentId ON garment_set_members (garmentId)")
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dress_templates (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        description TEXT,
                        version INTEGER NOT NULL,
                        prohibitedCategoriesCsv TEXT NOT NULL,
                        requiresMatchingSet INTEGER NOT NULL,
                        isBuiltIn INTEGER NOT NULL,
                        isDefault INTEGER NOT NULL,
                        isArchived INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dress_templates_isArchived_isDefault ON dress_templates (isArchived, isDefault)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dress_template_slots (
                        templateId TEXT NOT NULL,
                        roleCode TEXT NOT NULL,
                        allowedCategoriesCsv TEXT NOT NULL,
                        requirementCode TEXT NOT NULL,
                        requiresMatchingSet INTEGER NOT NULL,
                        PRIMARY KEY(templateId, roleCode),
                        FOREIGN KEY(templateId) REFERENCES dress_templates(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dress_template_slots_templateId ON dress_template_slots (templateId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS selected_outfits (
                        id TEXT NOT NULL PRIMARY KEY,
                        localDateIso TEXT NOT NULL,
                        zoneId TEXT NOT NULL,
                        segmentCode TEXT NOT NULL,
                        templateId TEXT NOT NULL,
                        templateVersion INTEGER NOT NULL,
                        styleProfileCode TEXT NOT NULL,
                        exposureCode TEXT NOT NULL,
                        coldToleranceCode TEXT NOT NULL,
                        weatherTempC REAL,
                        weatherIsRainy INTEGER NOT NULL,
                        weatherIsWindy INTEGER NOT NULL,
                        weatherSourceCode TEXT NOT NULL,
                        sourceCode TEXT NOT NULL,
                        rulePackVersion TEXT NOT NULL,
                        isCompliantWithTemplate INTEGER NOT NULL,
                        lockedGarmentIdsCsv TEXT NOT NULL,
                        excludedGarmentIdsCsv TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_selected_outfits_localDateIso_segmentCode ON selected_outfits (localDateIso, segmentCode)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS selected_outfit_items (
                        selectedOutfitId TEXT NOT NULL,
                        roleCode TEXT NOT NULL,
                        garmentId TEXT NOT NULL,
                        displayNameSnapshot TEXT NOT NULL,
                        primaryColorCodeSnapshot TEXT NOT NULL,
                        categoryCodeSnapshot TEXT NOT NULL,
                        PRIMARY KEY(selectedOutfitId, roleCode),
                        FOREIGN KEY(selectedOutfitId) REFERENCES selected_outfits(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_selected_outfit_items_selectedOutfitId ON selected_outfit_items (selectedOutfitId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_selected_outfit_items_garmentId ON selected_outfit_items (garmentId)")
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS weather_locations (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        region TEXT NOT NULL,
                        country TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        zoneId TEXT NOT NULL,
                        isDefault INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_weather_locations_isDefault ON weather_locations (isDefault)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS weather_cache (
                        locationId TEXT NOT NULL PRIMARY KEY,
                        forecastJson TEXT NOT NULL,
                        fetchedAtEpochMs INTEGER NOT NULL,
                        observationEpochSec INTEGER NOT NULL,
                        zoneId TEXT NOT NULL,
                        FOREIGN KEY(locationId) REFERENCES weather_locations(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_weather_cache_fetchedAtEpochMs ON weather_cache (fetchedAtEpochMs)")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE garments ADD COLUMN careNotes TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wear_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        localDateIso TEXT NOT NULL,
                        zoneId TEXT NOT NULL,
                        segmentCode TEXT NOT NULL,
                        wornAtEpochMs INTEGER NOT NULL,
                        outfitId TEXT,
                        templateId TEXT,
                        templateNameSnapshot TEXT,
                        styleProfileCode TEXT NOT NULL,
                        occasion TEXT,
                        notes TEXT,
                        overrideReason TEXT,
                        weatherTempC REAL,
                        weatherConditionText TEXT,
                        weatherPlaceName TEXT,
                        sourceCode TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wear_records_localDateIso ON wear_records (localDateIso)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wear_records_localDateIso_segmentCode ON wear_records (localDateIso, segmentCode)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS wear_record_items (
                        wearRecordId TEXT NOT NULL,
                        roleCode TEXT NOT NULL,
                        garmentId TEXT NOT NULL,
                        categoryCode TEXT NOT NULL,
                        displayNameSnapshot TEXT NOT NULL,
                        primaryColorCode TEXT NOT NULL,
                        secondaryColorCode TEXT,
                        setIdSnapshot TEXT,
                        PRIMARY KEY(wearRecordId, roleCode, garmentId),
                        FOREIGN KEY(wearRecordId) REFERENCES wear_records(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wear_record_items_wearRecordId ON wear_record_items (wearRecordId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wear_record_items_garmentId ON wear_record_items (garmentId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favourite_outfits (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        templateId TEXT,
                        notes TEXT,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_favourite_outfits_updatedAtEpochMs ON favourite_outfits (updatedAtEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS favourite_outfit_items (
                        favouriteOutfitId TEXT NOT NULL,
                        roleCode TEXT NOT NULL,
                        garmentId TEXT NOT NULL,
                        categoryCode TEXT NOT NULL,
                        displayNameSnapshot TEXT NOT NULL,
                        primaryColorCode TEXT NOT NULL,
                        PRIMARY KEY(favouriteOutfitId, roleCode, garmentId),
                        FOREIGN KEY(favouriteOutfitId) REFERENCES favourite_outfits(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_favourite_outfit_items_favouriteOutfitId ON favourite_outfit_items (favouriteOutfitId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_favourite_outfit_items_garmentId ON favourite_outfit_items (garmentId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS outfit_feedback (
                        id TEXT NOT NULL PRIMARY KEY,
                        targetKey TEXT NOT NULL,
                        typeCode TEXT NOT NULL,
                        reasonCode TEXT,
                        contextTemplateId TEXT,
                        styleProfileCode TEXT,
                        occasion TEXT,
                        garmentIdsCsv TEXT NOT NULL,
                        notes TEXT,
                        createdAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_outfit_feedback_typeCode ON outfit_feedback (typeCode)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_outfit_feedback_targetKey ON outfit_feedback (targetKey)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS availability_events (
                        id TEXT NOT NULL PRIMARY KEY,
                        garmentId TEXT NOT NULL,
                        previousAvailabilityCode TEXT NOT NULL,
                        newAvailabilityCode TEXT NOT NULL,
                        eventTimestampEpochMs INTEGER NOT NULL,
                        expectedReturnDateIso TEXT,
                        actualReturnTimestampEpochMs INTEGER,
                        notes TEXT,
                        FOREIGN KEY(garmentId) REFERENCES garments(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_availability_events_garmentId ON availability_events (garmentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_availability_events_eventTimestampEpochMs ON availability_events (eventTimestampEpochMs)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS outfit_plans (
                        id TEXT NOT NULL PRIMARY KEY,
                        localDateIso TEXT NOT NULL,
                        zoneId TEXT NOT NULL,
                        segmentCode TEXT NOT NULL,
                        templateId TEXT NOT NULL,
                        templateNameSnapshot TEXT,
                        occasion TEXT,
                        notes TEXT,
                        manualWeatherTempC REAL,
                        manualWeatherIsRainy INTEGER,
                        manualWeatherIsWindy INTEGER,
                        confirmedWearRecordId TEXT,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_outfit_plans_localDateIso ON outfit_plans (localDateIso)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS outfit_plan_items (
                        planId TEXT NOT NULL,
                        roleCode TEXT NOT NULL,
                        garmentId TEXT NOT NULL,
                        categoryCode TEXT NOT NULL,
                        displayNameSnapshot TEXT NOT NULL,
                        primaryColorCode TEXT NOT NULL,
                        PRIMARY KEY(planId, roleCode, garmentId),
                        FOREIGN KEY(planId) REFERENCES outfit_plans(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_outfit_plan_items_planId ON outfit_plan_items (planId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_outfit_plan_items_garmentId ON outfit_plan_items (garmentId)")
            }
        }

        val MIGRATION_5_6: Migration = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS backup_history (
                        id TEXT NOT NULL PRIMARY KEY,
                        operationTypeCode TEXT NOT NULL,
                        originCode TEXT NOT NULL,
                        timestampEpochMs INTEGER NOT NULL,
                        fileName TEXT,
                        destinationLabel TEXT,
                        sizeBytes INTEGER,
                        verificationPassed INTEGER NOT NULL,
                        success INTEGER NOT NULL,
                        restoreModeCode TEXT,
                        summaryMessage TEXT
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_backup_history_timestampEpochMs ON backup_history (timestampEpochMs)")
            }
        }

        val MIGRATION_6_7: Migration = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE outfit_plans ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE outfit_plans ADD COLUMN tripId TEXT")
                db.execSQL("ALTER TABLE outfit_plans ADD COLUMN weatherAssumptionCode TEXT")
                db.execSQL("ALTER TABLE outfit_plans ADD COLUMN needsWeatherReevaluation INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dress_schedules (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        description TEXT,
                        isArchived INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS dress_schedule_entries (
                        id TEXT NOT NULL PRIMARY KEY,
                        scheduleId TEXT NOT NULL,
                        dayOfWeek INTEGER NOT NULL,
                        segmentCode TEXT NOT NULL,
                        templateId TEXT NOT NULL,
                        occasion TEXT,
                        notes TEXT,
                        FOREIGN KEY(scheduleId) REFERENCES dress_schedules(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dress_schedule_entries_scheduleId ON dress_schedule_entries (scheduleId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_dress_schedule_entries_scheduleId_dayOfWeek ON dress_schedule_entries (scheduleId, dayOfWeek)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trips (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        destination TEXT NOT NULL,
                        weatherLocationId TEXT,
                        startDateIso TEXT NOT NULL,
                        endDateIso TEXT NOT NULL,
                        purpose TEXT,
                        notes TEXT,
                        expectedTempC REAL,
                        expectedIsRainy INTEGER NOT NULL,
                        laundryAssumptionCode TEXT NOT NULL,
                        packingStyleCode TEXT NOT NULL,
                        includeBackupClothing INTEGER NOT NULL,
                        includeWarmLayers INTEGER NOT NULL,
                        preferReusableOuterwear INTEGER NOT NULL,
                        maxShoes INTEGER,
                        excludedGarmentIdsCsv TEXT NOT NULL,
                        alwaysIncludeGarmentIdsCsv TEXT NOT NULL,
                        defaultTemplateId TEXT,
                        statusCode TEXT NOT NULL,
                        isActiveTripMode INTEGER NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trips_startDateIso ON trips (startDateIso)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trips_statusCode ON trips (statusCode)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS trip_activities (
                        id TEXT NOT NULL PRIMARY KEY,
                        tripId TEXT NOT NULL,
                        localDateIso TEXT NOT NULL,
                        segmentCode TEXT NOT NULL,
                        title TEXT NOT NULL,
                        templateId TEXT NOT NULL,
                        notes TEXT,
                        plannedOutfitId TEXT,
                        FOREIGN KEY(tripId) REFERENCES trips(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trip_activities_tripId ON trip_activities (tripId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_trip_activities_localDateIso ON trip_activities (localDateIso)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS packing_items (
                        id TEXT NOT NULL PRIMARY KEY,
                        tripId TEXT NOT NULL,
                        garmentId TEXT,
                        manualLabel TEXT,
                        categoryCode TEXT NOT NULL,
                        plannedUseCount INTEGER NOT NULL,
                        isPacked INTEGER NOT NULL,
                        isBackup INTEGER NOT NULL,
                        notes TEXT,
                        addedAfterInitialPacking INTEGER NOT NULL,
                        FOREIGN KEY(tripId) REFERENCES trips(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_packing_items_tripId ON packing_items (tripId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_packing_items_garmentId ON packing_items (garmentId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS rule_preference_overrides (
                        ruleId TEXT NOT NULL PRIMARY KEY,
                        isEnabled INTEGER NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS compatibility_matrix_overrides (
                        matrixTypeCode TEXT NOT NULL,
                        keyA TEXT NOT NULL,
                        keyB TEXT NOT NULL,
                        ratingCode TEXT NOT NULL,
                        updatedAtEpochMs INTEGER NOT NULL,
                        PRIMARY KEY(matrixTypeCode, keyA, keyB)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS imported_rule_packs (
                        packId TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        schemaVersion INTEGER NOT NULL,
                        version TEXT NOT NULL,
                        isActive INTEGER NOT NULL,
                        rawJson TEXT NOT NULL,
                        importedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS import_source_records (
                        id TEXT NOT NULL PRIMARY KEY,
                        sourceTypeCode TEXT NOT NULL,
                        sourceIdentifier TEXT,
                        sourceHash TEXT NOT NULL,
                        summary TEXT NOT NULL,
                        importedCount INTEGER NOT NULL,
                        importedAtEpochMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_import_source_records_sourceHash ON import_source_records (sourceHash)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_import_source_records_sourceIdentifier ON import_source_records (sourceIdentifier)")
            }
        }

        val MIGRATION_7_8: Migration = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE garments ADD COLUMN shirtIroningTypeCode TEXT")
                db.execSQL("ALTER TABLE garments ADD COLUMN customMaxWearsSinceCleaning INTEGER")
                db.execSQL("ALTER TABLE garments ADD COLUMN customMaxWearsSinceIroning INTEGER")
                db.execSQL("ALTER TABLE wear_records ADD COLUMN workingEnvironmentCode TEXT")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS garment_maintenance_events (
                        id TEXT NOT NULL PRIMARY KEY,
                        garmentId TEXT NOT NULL,
                        eventTypeCode TEXT NOT NULL,
                        timestampEpochMs INTEGER NOT NULL,
                        alsoMarkedPresentable INTEGER NOT NULL,
                        notes TEXT,
                        FOREIGN KEY(garmentId) REFERENCES garments(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_maintenance_events_garmentId ON garment_maintenance_events (garmentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garment_maintenance_events_timestampEpochMs ON garment_maintenance_events (timestampEpochMs)")
            }
        }

        val MIGRATION_8_9: Migration = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE garments ADD COLUMN conditionCode TEXT NOT NULL DEFAULT 'READY'")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_garments_conditionCode ON garments (conditionCode)")
            }
        }

        val MIGRATION_9_10: Migration = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN dressCodeKindCode TEXT NOT NULL DEFAULT 'GENERAL'")
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN associatedDressCodesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN suitableSeasonsCsv TEXT NOT NULL DEFAULT 'SUMMER,LIGHT_SUMMER,LIGHT_WINTER,WINTER'")
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN requiresFormalOuterLayer INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN isEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN isBandhgalaCeremonial INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE dress_templates ADD COLUMN approvedWeatherLayersCsv TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE selected_outfits ADD COLUMN dailyThermalPrefCode TEXT NOT NULL DEFAULT 'NORMAL'")
                db.execSQL("ALTER TABLE selected_outfits ADD COLUMN layeringPrefCode TEXT NOT NULL DEFAULT 'REMOVABLE'")
                db.execSQL("ALTER TABLE selected_outfits ADD COLUMN manualSeasonCode TEXT")
            }
        }

        fun build(context: Context): AttireDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AttireDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10
                )
                .build()
    }
}
