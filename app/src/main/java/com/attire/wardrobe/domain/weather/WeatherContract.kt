package com.attire.wardrobe.domain.weather

import com.attire.wardrobe.core.model.WeatherContext

/**
 * Contract for Phase 4 optional weather caching and manual override.
 * Manual weather input always takes precedence over fetched forecasts.
 */
interface WeatherContract {
    suspend fun getEffectiveWeather(placeName: String?): WeatherContext
    suspend fun setManualWeather(weather: WeatherContext)
    suspend fun clearManualOverride()
}
