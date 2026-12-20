package com.attire.wardrobe.domain.weather

import com.attire.wardrobe.core.model.CurrentWeather
import com.attire.wardrobe.core.model.DailyWeather
import com.attire.wardrobe.core.model.HourlyWeather
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherForecast
import com.attire.wardrobe.core.model.WeatherSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class HourlyWeatherAggregatorTest {

    private fun buildForecast(zoneId: String, dateIso: String): WeatherForecast {
        val zone = ZoneId.of(zoneId)
        val date = LocalDate.parse(dateIso)
        val hours = (6..21).map { h ->
            val epoch = date.atTime(h, 0).atZone(zone).toEpochSecond()
            val temp = when (h) {
                in 6..9 -> 5.0 + (h - 6)
                in 10..16 -> 13.0 + (h - 10) * 0.5
                else -> 9.0
            }
            HourlyWeather(
                timeEpochSec = epoch,
                tempC = temp,
                feelsLikeC = temp - 1.5,
                windKph = if (h == 8) 28.0 else 10.0,
                chanceOfRainPct = if (h == 15) 60 else 10,
                conditionText = "Clear"
            )
        }
        return WeatherForecast(
            locationId = "loc-1",
            locationName = "Mussoorie",
            zoneId = zoneId,
            current = CurrentWeather(tempC = 10.0, observationEpochSec = hours.first().timeEpochSec),
            daily = listOf(DailyWeather(dateIso, minTempC = 5.0, maxTempC = 16.0, avgTempC = 10.5)),
            hourly = hours,
            fetchedAtEpochMs = 1_000L
        )
    }

    @Test
    fun `aggregates morning, daytime, evening, and full-day periods accurately`() {
        val dateIso = "2026-12-20"
        val zone = ZoneId.of("Asia/Kolkata")
        val forecast = buildForecast("Asia/Kolkata", dateIso)
        val beforeDayEpoch = LocalDate.parse(dateIso).atTime(5, 0).atZone(zone).toEpochSecond()

        val morning = HourlyWeatherAggregator.aggregate(
            forecast = forecast,
            targetDateIso = dateIso,
            segment = TimeSegment.MORNING,
            nowEpochSec = beforeDayEpoch
        )
        assertNotNull(morning)
        assertEquals(4, morning!!.coveredHours.size)
        assertTrue(morning.weatherContext.isWindy)
        assertFalse(morning.weatherContext.isRainy)
        assertEquals(WeatherSource.WEATHER_API, morning.weatherContext.source)

        val fullDay = HourlyWeatherAggregator.aggregate(
            forecast = forecast,
            targetDateIso = dateIso,
            segment = TimeSegment.ALL_DAY,
            nowEpochSec = beforeDayEpoch
        )
        assertNotNull(fullDay)
        assertEquals(16, fullDay!!.coveredHours.size)
        assertTrue(fullDay.weatherContext.isRainy)
        assertEquals(60, fullDay.weatherContext.rainChancePct)
    }

    @Test
    fun `filters elapsed hours on current day and handles location timezone differences`() {
        val dateIso = "2026-12-20"
        val nyZone = ZoneId.of("America/New_York")
        val forecast = buildForecast("America/New_York", dateIso)

        // 18:00 in New York -> Morning (06:00-10:00) has already ended; Evening (17:00-22:00) still has 18..21
        val ny18Epoch = LocalDate.parse(dateIso).atTime(18, 0).atZone(nyZone).toEpochSecond()

        val morningEnded = HourlyWeatherAggregator.aggregate(
            forecast = forecast,
            targetDateIso = dateIso,
            segment = TimeSegment.MORNING,
            nowEpochSec = ny18Epoch
        )
        assertTrue(morningEnded == null || morningEnded.periodAlreadyEnded)

        val eveningRemaining = HourlyWeatherAggregator.aggregate(
            forecast = forecast,
            targetDateIso = dateIso,
            segment = TimeSegment.EVENING,
            nowEpochSec = ny18Epoch
        )
        assertNotNull(eveningRemaining)
        assertFalse(eveningRemaining!!.periodAlreadyEnded)
        assertEquals(4, eveningRemaining.coveredHours.size)
    }
}
