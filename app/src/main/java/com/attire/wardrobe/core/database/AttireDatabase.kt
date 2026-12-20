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
        WeatherCacheEntity::class
    ],
    version = 4,
    exportSchema = true
)
abstract class AttireDatabase : RoomDatabase() {
    abstract fun garmentDao(): GarmentDao
    abstract fun garmentPhotoDao(): GarmentPhotoDao
    abstract fun garmentSetDao(): GarmentSetDao
    abstract fun dressTemplateDao(): DressTemplateDao
    abstract fun selectedOutfitDao(): SelectedOutfitDao
    abstract fun weatherDao(): WeatherDao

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

        fun build(context: Context): AttireDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AttireDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
