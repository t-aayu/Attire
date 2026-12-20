package com.attire.wardrobe.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "weather_locations",
    indices = [Index(value = ["isDefault"])]
)
data class WeatherLocationEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String,
    val isDefault: Boolean,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "weather_cache",
    foreignKeys = [
        ForeignKey(
            entity = WeatherLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["fetchedAtEpochMs"])]
)
data class WeatherCacheEntity(
    @PrimaryKey
    val locationId: String,
    val forecastJson: String,
    val fetchedAtEpochMs: Long,
    val observationEpochSec: Long,
    val zoneId: String
)
