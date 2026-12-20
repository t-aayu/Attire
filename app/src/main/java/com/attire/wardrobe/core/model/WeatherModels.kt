package com.attire.wardrobe.core.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class WeatherLocation(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val region: String = "",
    val country: String = "",
    val latitude: Double,
    val longitude: Double,
    val zoneId: String = "Asia/Kolkata",
    val isDefault: Boolean = false
) {
    val displayLabel: String
        get() = listOf(name, region, country)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")

    val queryCoordinates: String
        get() = "$latitude,$longitude"
}

@Serializable
data class CurrentWeather(
    val tempC: Double,
    val feelsLikeC: Double? = null,
    val conditionText: String = "",
    val conditionCode: Int? = null,
    val windKph: Double? = null,
    val gustKph: Double? = null,
    val humidityPct: Int? = null,
    val precipMm: Double? = null,
    val observationEpochSec: Long
)

@Serializable
data class HourlyWeather(
    val timeEpochSec: Long,
    val tempC: Double? = null,
    val feelsLikeC: Double? = null,
    val windKph: Double? = null,
    val gustKph: Double? = null,
    val humidityPct: Int? = null,
    val precipMm: Double? = null,
    val chanceOfRainPct: Int? = null,
    val conditionText: String? = null,
    val conditionCode: Int? = null
)

@Serializable
data class DailyWeather(
    val dateIso: String,
    val minTempC: Double? = null,
    val maxTempC: Double? = null,
    val avgTempC: Double? = null,
    val chanceOfRainPct: Int? = null,
    val maxWindKph: Double? = null,
    val conditionText: String? = null,
    val conditionCode: Int? = null
)

@Serializable
data class WeatherForecast(
    val locationId: String,
    val locationName: String,
    val zoneId: String,
    val current: CurrentWeather,
    val daily: List<DailyWeather>,
    val hourly: List<HourlyWeather>,
    val fetchedAtEpochMs: Long,
    val providerId: String = "weatherapi.com"
)

enum class WeatherCacheFreshness(val code: String, val label: String) {
    FRESH("FRESH", "Fresh"),
    STALE_APPLICABLE("STALE_APPLICABLE", "Cached (stale)"),
    EXPIRED_OR_UNAVAILABLE("EXPIRED_OR_UNAVAILABLE", "Unavailable")
}

enum class WeatherConnectionStatus(val code: String, val displayName: String) {
    NOT_CONFIGURED("NOT_CONFIGURED", "Not configured"),
    NOT_TESTED("NOT_TESTED", "Not tested"),
    CONNECTED("CONNECTED", "Connected"),
    INVALID_API_KEY("INVALID_API_KEY", "Invalid API key"),
    QUOTA_EXCEEDED("QUOTA_EXCEEDED", "Quota exceeded"),
    NETWORK_UNAVAILABLE("NETWORK_UNAVAILABLE", "Network unavailable"),
    SERVICE_UNAVAILABLE("SERVICE_UNAVAILABLE", "Service temporarily unavailable");

    companion object {
        fun fromCode(code: String?): WeatherConnectionStatus =
            entries.firstOrNull { it.code == code } ?: NOT_CONFIGURED
    }
}

enum class WeatherRefreshInterval(val code: String, val hours: Int?, val displayName: String) {
    HOURS_2("HOURS_2", 2, "Every 2 hours"),
    HOURS_4("HOURS_4", 4, "Every 4 hours (Default)"),
    HOURS_6("HOURS_6", 6, "Every 6 hours"),
    HOURS_12("HOURS_12", 12, "Every 12 hours"),
    MANUAL_ONLY("MANUAL_ONLY", null, "Manual refresh only");

    companion object {
        val DEFAULT = HOURS_4

        fun fromCode(code: String?): WeatherRefreshInterval =
            entries.firstOrNull { it.code == code } ?: DEFAULT
    }
}

data class OutfitPeriodWindow(
    val startHour: Int,
    val endHour: Int
) {
    init {
        require(startHour in 0..23 && endHour in 1..24 && startHour < endHour)
    }

    companion object {
        fun forSegment(segment: TimeSegment): OutfitPeriodWindow = when (segment) {
            TimeSegment.MORNING -> OutfitPeriodWindow(6, 10)
            TimeSegment.ACADEMIC, TimeSegment.AFTERNOON -> OutfitPeriodWindow(10, 17)
            TimeSegment.EVENING, TimeSegment.FORMAL_DINNER -> OutfitPeriodWindow(17, 22)
            TimeSegment.ALL_DAY, TimeSegment.OFF_DUTY -> OutfitPeriodWindow(6, 22)
        }
    }
}
