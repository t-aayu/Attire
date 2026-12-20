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
        GarmentSetMemberEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class AttireDatabase : RoomDatabase() {
    abstract fun garmentDao(): GarmentDao
    abstract fun garmentPhotoDao(): GarmentPhotoDao
    abstract fun garmentSetDao(): GarmentSetDao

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

        fun build(context: Context): AttireDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AttireDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
