package com.attire.wardrobe.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [GarmentEntity::class],
    version = 1,
    exportSchema = true
)
abstract class AttireDatabase : RoomDatabase() {
    abstract fun garmentDao(): GarmentDao

    companion object {
        private const val DATABASE_NAME = "attire_wardrobe.db"

        fun build(context: Context): AttireDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AttireDatabase::class.java,
                DATABASE_NAME
            ).build()
    }
}
