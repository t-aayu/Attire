package com.attire.wardrobe.data.remote

import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherLocation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

class WeatherApiClientTest {

    private val mussoorie = WeatherLocation(
        id = "loc-mus",
        name = "Mussoorie",
        region = "Uttarakhand",
        country = "India",
        latitude = 30.4598,
        longitude = 78.0644,
        zoneId = "Asia/Kolkata",
        isDefault = true
    )

    @Test
    fun `parses valid 3-day forecast response including missing optional fields`() = runTest {
        val sampleJson = """
            {
              "location": { "name": "Mussoorie", "tz_id": "Asia/Kolkata" },
              "current": {
                "last_updated_epoch": 1766210000,
                "temp_c": 10.5,
                "feelslike_c": 8.2,
                "condition": { "text": "Partly cloudy", "code": 1003 },
                "wind_kph": 12.0,
                "humidity": 65
              },
              "forecast": {
                "forecastday": [
                  {
                    "date": "2026-12-20",
                    "day": { "maxtemp_c": 15.0, "mintemp_c": 5.0, "daily_chance_of_rain": 20 },
                    "hour": [
                      { "time_epoch": 1766208600, "temp_c": 6.0, "feelslike_c": 4.5, "chance_of_rain": 10 },
                      { "time_epoch": 1766219400, "temp_c": 13.0, "chance_of_rain": 20 }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()

        val client = WeatherApiClient(
            transport = object : WeatherHttpTransport {
                override suspend fun get(url: String) = HttpTransportResponse(200, sampleJson)
            },
            clockMillis = { 1766210500_000L }
        )

        val forecast = client.fetchForecast("dummy-test-key", mussoorie)
        assertEquals("Asia/Kolkata", forecast.zoneId)
        assertEquals(10.5, forecast.current.tempC, 1e-6)
        assertNull(forecast.current.gustKph)
        assertEquals(1, forecast.daily.size)
        assertEquals(2, forecast.hourly.size)
        assertNull(forecast.hourly[1].feelsLikeC)
    }

    @Test
    fun `parses location search response`() = runTest {
        val searchJson = """
            [
              { "id": 1, "name": "Mussoorie", "region": "Uttarakhand", "country": "India", "lat": 30.45, "lon": 78.06 }
            ]
        """.trimIndent()

        val client = WeatherApiClient(
            transport = object : WeatherHttpTransport {
                override suspend fun get(url: String) = HttpTransportResponse(200, searchJson)
            }
        )
        val results = client.searchLocations("dummy-key", "Mussoorie")
        assertEquals(1, results.size)
        assertEquals("Mussoorie, Uttarakhand, India", results[0].displayLabel)
    }

    @Test
    fun `maps invalid key, quota, rate limit, timeout, offline, and malformed json without leaking key`() = runTest {
        val secretKey = "SUPER_SECRET_TEST_KEY_999"

        suspend fun expectError(
            transport: WeatherHttpTransport,
            expectedStatus: WeatherConnectionStatus,
            expectedPermanent: Boolean
        ) {
            val client = WeatherApiClient(transport)
            try {
                client.fetchForecast(secretKey, mussoorie)
                throw AssertionError("Expected WeatherApiException")
            } catch (e: WeatherApiException) {
                assertEquals(expectedStatus, e.connectionStatus)
                assertEquals(expectedPermanent, e.isPermanent)
                assertFalse("Error message must never contain API key", e.message.contains(secretKey))
            }
        }

        // 1. Invalid key (2006)
        expectError(
            object : WeatherHttpTransport {
                override suspend fun get(url: String) =
                    HttpTransportResponse(401, """{"error":{"code":2006,"message":"API key provided is invalid."}}""")
            },
            WeatherConnectionStatus.INVALID_API_KEY,
            true
        )

        // 2. Quota exceeded (2007)
        expectError(
            object : WeatherHttpTransport {
                override suspend fun get(url: String) =
                    HttpTransportResponse(403, """{"error":{"code":2007,"message":"Quota exceeded"}}""")
            },
            WeatherConnectionStatus.QUOTA_EXCEEDED,
            true
        )

        // 3. Rate limit (429 with Retry-After)
        val rateClient = WeatherApiClient(
            object : WeatherHttpTransport {
                override suspend fun get(url: String) = HttpTransportResponse(429, "{}", retryAfterSeconds = 120L)
            }
        )
        try {
            rateClient.fetchForecast(secretKey, mussoorie)
            throw AssertionError("Expected 429 WeatherApiException")
        } catch (e: WeatherApiException) {
            assertEquals(120L, e.retryAfterSeconds)
            assertFalse(e.message.contains(secretKey))
        }

        // 4. Timeout & Offline
        expectError(
            object : WeatherHttpTransport {
                override suspend fun get(url: String): HttpTransportResponse = throw SocketTimeoutException("timeout")
            },
            WeatherConnectionStatus.SERVICE_UNAVAILABLE,
            false
        )
        expectError(
            object : WeatherHttpTransport {
                override suspend fun get(url: String): HttpTransportResponse = throw IOException("offline")
            },
            WeatherConnectionStatus.NETWORK_UNAVAILABLE,
            false
        )

        // 5. Malformed JSON
        expectError(
            object : WeatherHttpTransport {
                override suspend fun get(url: String) = HttpTransportResponse(200, "{not valid json")
            },
            WeatherConnectionStatus.SERVICE_UNAVAILABLE,
            false
        )
        assertTrue(true)
    }
}
