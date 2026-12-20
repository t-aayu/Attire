package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherDao {
    @Query("SELECT * FROM weather_locations ORDER BY isDefault DESC, createdAtEpochMs ASC")
    fun observeLocations(): Flow<List<WeatherLocationEntity>>

    @Query("SELECT * FROM weather_locations ORDER BY isDefault DESC, createdAtEpochMs ASC")
    suspend fun getLocations(): List<WeatherLocationEntity>

    @Query("SELECT * FROM weather_locations WHERE id = :id LIMIT 1")
    suspend fun getLocationById(id: String): WeatherLocationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocation(location: WeatherLocationEntity)

    @Query("UPDATE weather_locations SET isDefault = (id = :defaultId)")
    suspend fun setDefaultLocation(defaultId: String)

    @Query("UPDATE weather_locations SET name = :newName WHERE id = :id")
    suspend fun renameLocation(id: String, newName: String)

    @Query("DELETE FROM weather_locations WHERE id = :id")
    suspend fun deleteLocation(id: String)

    @Query("SELECT * FROM weather_cache WHERE locationId = :locationId LIMIT 1")
    fun observeCacheForLocation(locationId: String): Flow<WeatherCacheEntity?>

    @Query("SELECT * FROM weather_cache WHERE locationId = :locationId LIMIT 1")
    suspend fun getCacheForLocation(locationId: String): WeatherCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCache(cache: WeatherCacheEntity)

    @Query("DELETE FROM weather_cache WHERE locationId = :locationId")
    suspend fun deleteCacheForLocation(locationId: String)

    @Query("DELETE FROM weather_cache")
    suspend fun clearAllCache()
}
