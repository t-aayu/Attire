package com.attire.wardrobe.domain.weather

import com.attire.wardrobe.core.model.HourlyWeather
import com.attire.wardrobe.core.model.OutfitPeriodWindow
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherContext
import com.attire.wardrobe.core.model.WeatherForecast
import com.attire.wardrobe.core.model.WeatherSource
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class AggregatedPeriodWeather(
    val weatherContext: WeatherContext,
    val coveredHours: List<HourlyWeather>,
    val expectedHoursCount: Int,
    val periodAlreadyEnded: Boolean
) {
    val isCompleteCoverage: Boolean
        get() = coveredHours.isNotEmpty() && coveredHours.size >= expectedHoursCount
}

/**
 * Pure Kotlin hourly weather aggregator (Phase 2.1).
 * Uses location timezone via [HourlyWeather.timeEpochSec] and filters out
 * already-elapsed hours for today unless explicitly requested.
 */
object HourlyWeatherAggregator {

    fun aggregate(
        forecast: WeatherForecast,
        targetDateIso: String,
        segment: TimeSegment,
        customWindow: OutfitPeriodWindow? = null,
        isStale: Boolean = false,
        nowEpochSec: Long = Instant.now().epochSecond,
        includeElapsedToday: Boolean = false
    ): AggregatedPeriodWeather? {
        val zone = runCatching { ZoneId.of(forecast.zoneId) }.getOrElse { ZoneId.systemDefault() }
        val targetDate = runCatching { LocalDate.parse(targetDateIso) }.getOrNull() ?: return null
        val window = customWindow ?: OutfitPeriodWindow.forSegment(segment)

        val nowInLocation = Instant.ofEpochSecond(nowEpochSec).atZone(zone)
        val isTodayInLocation = targetDate == nowInLocation.toLocalDate()

        val periodStartEpoch = targetDate.atTime(window.startHour, 0).atZone(zone).toEpochSecond()
        val periodEndEpoch = if (window.endHour == 24) {
            targetDate.plusDays(1).atStartOfDay(zone).toEpochSecond()
        } else {
            targetDate.atTime(window.endHour, 0).atZone(zone).toEpochSecond()
        }

        val periodAlreadyEnded = isTodayInLocation && !includeElapsedToday && nowEpochSec >= periodEndEpoch
        val effectiveStartEpoch = if (isTodayInLocation && !includeElapsedToday) {
            maxOf(periodStartEpoch, nowEpochSec - 1800L) // include current hour
        } else {
            periodStartEpoch
        }

        val expectedHoursCount = ((periodEndEpoch - effectiveStartEpoch).coerceAtLeast(0L) / 3600L).toInt().coerceAtLeast(1)

        val coveredHours = forecast.hourly.filter { hour ->
            hour.timeEpochSec in effectiveStartEpoch until periodEndEpoch
        }.sortedBy { it.timeEpochSec }

        if (coveredHours.isEmpty()) {
            // Fall back to daily summary if date matches a DailyWeather entry and period hasn't ended
            val daily = forecast.daily.firstOrNull { it.dateIso == targetDateIso } ?: return null
            if (periodAlreadyEnded) return null
            val repTemp = daily.avgTempC ?: listOfNotNull(daily.minTempC, daily.maxTempC).takeIf { it.isNotEmpty() }?.average()
                ?: return null
            val rainPct = daily.chanceOfRainPct
            val wind = daily.maxWindKph
            return AggregatedPeriodWeather(
                weatherContext = WeatherContext(
                    effectiveTempC = repTemp,
                    ambientTempC = repTemp,
                    minTempC = daily.minTempC,
                    maxTempC = daily.maxTempC,
                    rainChancePct = rainPct,
                    windSpeedKph = wind,
                    conditionText = daily.conditionText,
                    conditionCode = daily.conditionCode,
                    isRainy = (rainPct ?: 0) >= 40,
                    isWindy = (wind ?: 0.0) >= 25.0,
                    source = WeatherSource.WEATHER_API,
                    locationId = forecast.locationId,
                    placeName = forecast.locationName,
                    fetchedAtEpochMs = forecast.fetchedAtEpochMs,
                    isStale = isStale,
                    associatedDateIso = targetDateIso,
                    coverageNote = "Based on daily forecast summary"
                ),
                coveredHours = emptyList(),
                expectedHoursCount = expectedHoursCount,
                periodAlreadyEnded = false
            )
        }

        val temps = coveredHours.mapNotNull { it.tempC }
        val feelsLikes = coveredHours.mapNotNull { it.feelsLikeC ?: it.tempC }
        val representativeFeelsLike = median(feelsLikes) ?: median(temps) ?: return null
        val representativeAmbient = median(temps) ?: representativeFeelsLike

        val minTemp = temps.minOrNull()
        val maxTemp = temps.maxOrNull()
        val feelsMin = feelsLikes.minOrNull()
        val feelsMax = feelsLikes.maxOrNull()

        val maxRainPct = coveredHours.mapNotNull { it.chanceOfRainPct }.maxOrNull()
        val maxPrecipMm = coveredHours.mapNotNull { it.precipMm }.maxOrNull() ?: 0.0
        val maxWind = coveredHours.mapNotNull { it.windKph }.maxOrNull()

        val representativeHour = coveredHours[coveredHours.size / 2]
        val isRainy = (maxRainPct ?: 0) >= 40 || maxPrecipMm >= 0.5
        val isWindy = (maxWind ?: 0.0) >= 25.0

        val coverageNote = when {
            periodAlreadyEnded -> "This time period has already ended today."
            coveredHours.size < expectedHoursCount -> "Partial forecast (${coveredHours.size}/$expectedHoursCount hours covered)"
            else -> null
        }

        return AggregatedPeriodWeather(
            weatherContext = WeatherContext(
                effectiveTempC = representativeFeelsLike,
                ambientTempC = representativeAmbient,
                minTempC = minTemp,
                maxTempC = maxTemp,
                feelsLikeMinC = feelsMin,
                feelsLikeMaxC = feelsMax,
                rainChancePct = maxRainPct,
                windSpeedKph = maxWind,
                conditionText = representativeHour.conditionText ?: forecast.current.conditionText,
                conditionCode = representativeHour.conditionCode ?: forecast.current.conditionCode,
                isRainy = isRainy,
                isWindy = isWindy,
                source = WeatherSource.WEATHER_API,
                locationId = forecast.locationId,
                placeName = forecast.locationName,
                fetchedAtEpochMs = forecast.fetchedAtEpochMs,
                isStale = isStale,
                associatedDateIso = targetDateIso,
                coverageNote = coverageNote
            ),
            coveredHours = coveredHours,
            expectedHoursCount = expectedHoursCount,
            periodAlreadyEnded = periodAlreadyEnded
        )
    }

    private fun median(values: List<Double>): Double? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[mid]
        } else {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        }
    }
}
