package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.WeatherCacheEntity
import com.attire.wardrobe.core.database.WeatherDao
import com.attire.wardrobe.core.database.WeatherLocationEntity
import com.attire.wardrobe.core.model.WeatherCacheFreshness
import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherForecast
import com.attire.wardrobe.core.model.WeatherLocation
import com.attire.wardrobe.core.model.WeatherRefreshInterval
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.local.ApiKeyStore
import com.attire.wardrobe.data.remote.WeatherApiClient
import com.attire.wardrobe.data.remote.WeatherApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface WeatherFetchResult {
    data class Success(val forecast: WeatherForecast) : WeatherFetchResult
    data class Failure(
        val status: WeatherConnectionStatus,
        val message: String,
        val retainedCache: WeatherForecast?
    ) : WeatherFetchResult
}

class WeatherRepository(
    private val database: AttireDatabase,
    private val weatherDao: WeatherDao,
    private val apiKeyStore: ApiKeyStore,
    private val apiClient: WeatherApiClient,
    private val preferencesRepository: AppearancePreferencesRepository,
    private val clockMillis: () -> Long = System::currentTimeMillis
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val fetchMutex = Mutex()
    private val inFlightByLocation = mutableMapOf<String, Deferred<WeatherFetchResult>>()
    private var rateLimitUntilEpochMs: Long = 0L

    fun observeSavedLocations(): Flow<List<WeatherLocation>> =
        weatherDao.observeLocations().map { list -> list.map { it.toDomain() } }

    fun observeCachedForecast(locationId: String): Flow<WeatherForecast?> =
        weatherDao.observeCacheForLocation(locationId).map { entity ->
            entity?.let { decodeForecast(it.forecastJson) }
        }

    suspend fun getCachedForecast(locationId: String): WeatherForecast? {
        val entity = weatherDao.getCacheForLocation(locationId) ?: return null
        return decodeForecast(entity.forecastJson)
    }

    fun evaluateFreshness(
        forecast: WeatherForecast?,
        interval: WeatherRefreshInterval,
        targetDateIso: String
    ): WeatherCacheFreshness {
        if (forecast == null) return WeatherCacheFreshness.EXPIRED_OR_UNAVAILABLE
        val coversDate = forecast.daily.any { it.dateIso == targetDateIso } ||
            forecast.hourly.isNotEmpty()
        if (!coversDate) return WeatherCacheFreshness.EXPIRED_OR_UNAVAILABLE

        val hours = interval.hours ?: return WeatherCacheFreshness.FRESH
        val ageMs = (clockMillis() - forecast.fetchedAtEpochMs).coerceAtLeast(0L)
        val maxAgeMs = hours * 3_600_000L
        return if (ageMs <= maxAgeMs) {
            WeatherCacheFreshness.FRESH
        } else {
            WeatherCacheFreshness.STALE_APPLICABLE
        }
    }

    suspend fun saveLocation(location: WeatherLocation, makeDefault: Boolean = false) {
        val existing = weatherDao.getLocations()
        val shouldBeDefault = makeDefault || existing.isEmpty() || location.isDefault
        database.withTransaction {
            if (shouldBeDefault) {
                existing.forEach { old ->
                    if (old.isDefault && old.id != location.id) {
                        weatherDao.upsertLocation(old.copy(isDefault = false))
                    }
                }
            }
            weatherDao.upsertLocation(
                WeatherLocationEntity(
                    id = location.id,
                    name = location.name,
                    region = location.region,
                    country = location.country,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    zoneId = location.zoneId,
                    isDefault = shouldBeDefault,
                    createdAtEpochMs = clockMillis()
                )
            )
        }
    }

    suspend fun setDefaultLocation(locationId: String) {
        weatherDao.setDefaultLocation(locationId)
    }

    suspend fun renameLocation(locationId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            weatherDao.renameLocation(locationId, trimmed)
        }
    }

    suspend fun removeLocation(locationId: String) {
        weatherDao.deleteLocation(locationId)
    }

    suspend fun searchLocations(query: String): Result<List<WeatherLocation>> {
        val key = apiKeyStore.getKey() ?: return Result.failure(
            WeatherApiException(
                connectionStatus = WeatherConnectionStatus.NOT_CONFIGURED,
                isPermanent = true,
                message = "WeatherAPI key is not configured."
            )
        )
        return try {
            Result.success(apiClient.searchLocations(key, query))
        } catch (e: CancellationException) {
            throw e
        } catch (e: WeatherApiException) {
            preferencesRepository.setWeatherConnectionStatus(e.connectionStatus)
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun testConnection(apiKeyToTest: String? = null): Result<WeatherConnectionStatus> {
        val key = (apiKeyToTest ?: apiKeyStore.getKey()).orEmpty().trim()
        if (key.isEmpty()) {
            preferencesRepository.setWeatherConnectionStatus(WeatherConnectionStatus.NOT_CONFIGURED)
            return Result.failure(
                WeatherApiException(
                    connectionStatus = WeatherConnectionStatus.NOT_CONFIGURED,
                    isPermanent = true,
                    message = "Enter a WeatherAPI key first."
                )
            )
        }
        return try {
            val status = apiClient.validateApiKey(key)
            preferencesRepository.setWeatherConnectionStatus(status)
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: WeatherApiException) {
            preferencesRepository.setWeatherConnectionStatus(e.connectionStatus)
            Result.failure(e)
        }
    }

    suspend fun saveApiKey(key: String) {
        cancelAllInFlight()
        apiKeyStore.saveKey(key)
        preferencesRepository.setWeatherConnectionStatus(
            if (key.isBlank()) WeatherConnectionStatus.NOT_CONFIGURED else WeatherConnectionStatus.NOT_TESTED
        )
    }

    suspend fun clearApiKey() {
        cancelAllInFlight()
        apiKeyStore.clearKey()
        preferencesRepository.setWeatherConnectionStatus(WeatherConnectionStatus.NOT_CONFIGURED)
    }

    fun hasApiKey(): Boolean = apiKeyStore.hasKey()

    fun getMaskedApiKeyHint(): String? {
        val key = apiKeyStore.getKey() ?: return null
        return if (key.length <= 4) "••••" else "••••${key.takeLast(4)}"
    }

    suspend fun refreshForecastIfNeeded(
        location: WeatherLocation,
        targetDateIso: String,
        forceRefresh: Boolean
    ): WeatherFetchResult {
        val prefs = preferencesRepository.preferencesFlow.first()
        val cached = getCachedForecast(location.id)

        if (!forceRefresh) {
            if (!prefs.autoWeatherEnabled || prefs.weatherRefreshInterval == WeatherRefreshInterval.MANUAL_ONLY) {
                return if (cached != null) {
                    WeatherFetchResult.Success(cached)
                } else {
                    WeatherFetchResult.Failure(
                        status = prefs.weatherConnectionStatus,
                        message = "Automatic weather refresh is disabled.",
                        retainedCache = null
                    )
                }
            }
            val freshness = evaluateFreshness(cached, prefs.weatherRefreshInterval, targetDateIso)
            if (freshness == WeatherCacheFreshness.FRESH && cached != null) {
                return WeatherFetchResult.Success(cached)
            }
        }

        val key = apiKeyStore.getKey()
        if (key.isNullOrBlank()) {
            preferencesRepository.setWeatherConnectionStatus(WeatherConnectionStatus.NOT_CONFIGURED)
            return WeatherFetchResult.Failure(
                status = WeatherConnectionStatus.NOT_CONFIGURED,
                message = "WeatherAPI key is not configured.",
                retainedCache = cached
            )
        }

        val now = clockMillis()
        if (now < rateLimitUntilEpochMs) {
            return WeatherFetchResult.Failure(
                status = WeatherConnectionStatus.QUOTA_EXCEEDED,
                message = "Rate limit active; using cached weather if available.",
                retainedCache = cached
            )
        }

        // Deduplicate concurrent fetches for the same location
        return coroutineScope {
            val deferred = fetchMutex.withLock {
                inFlightByLocation[location.id]?.takeIf { it.isActive } ?: async {
                    executeFetch(key, location, cached)
                }.also { created ->
                    inFlightByLocation[location.id] = created
                }
            }
            try {
                deferred.await()
            } finally {
                fetchMutex.withLock {
                    if (inFlightByLocation[location.id] === deferred) {
                        inFlightByLocation.remove(location.id)
                    }
                }
            }
        }
    }

    private suspend fun executeFetch(
        apiKey: String,
        location: WeatherLocation,
        cached: WeatherForecast?
    ): WeatherFetchResult {
        return try {
            val fresh = apiClient.fetchForecast(apiKey, location, days = 3)
            weatherDao.upsertCache(
                WeatherCacheEntity(
                    locationId = location.id,
                    forecastJson = json.encodeToString(fresh),
                    fetchedAtEpochMs = fresh.fetchedAtEpochMs,
                    observationEpochSec = fresh.current.observationEpochSec,
                    zoneId = fresh.zoneId
                )
            )
            preferencesRepository.setWeatherConnectionStatus(WeatherConnectionStatus.CONNECTED)
            WeatherFetchResult.Success(fresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: WeatherApiException) {
            if (e.retryAfterSeconds != null) {
                rateLimitUntilEpochMs = clockMillis() + e.retryAfterSeconds * 1000L
            }
            preferencesRepository.setWeatherConnectionStatus(e.connectionStatus)
            // Never delete valid cached forecast on failed refresh
            WeatherFetchResult.Failure(
                status = e.connectionStatus,
                message = e.message,
                retainedCache = cached
            )
        }
    }

    private suspend fun cancelAllInFlight() {
        fetchMutex.withLock {
            inFlightByLocation.values.forEach { it.cancel() }
            inFlightByLocation.clear()
        }
    }

    private fun decodeForecast(raw: String): WeatherForecast? =
        runCatching { json.decodeFromString<WeatherForecast>(raw) }.getOrNull()

    private fun WeatherLocationEntity.toDomain() = WeatherLocation(
        id = id,
        name = name,
        region = region,
        country = country,
        latitude = latitude,
        longitude = longitude,
        zoneId = zoneId,
        isDefault = isDefault
    )

    companion object {
        fun suggestedMussoorieLocation() = WeatherLocation(
            id = "suggested-mussoorie",
            name = "Mussoorie",
            region = "Uttarakhand",
            country = "India",
            latitude = 30.4598,
            longitude = 78.0644,
            zoneId = "Asia/Kolkata",
            isDefault = true
        )
    }
}
