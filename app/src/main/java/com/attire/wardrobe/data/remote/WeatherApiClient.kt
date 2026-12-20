package com.attire.wardrobe.data.remote

import com.attire.wardrobe.core.model.CurrentWeather
import com.attire.wardrobe.core.model.DailyWeather
import com.attire.wardrobe.core.model.HourlyWeather
import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherForecast
import com.attire.wardrobe.core.model.WeatherLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import javax.net.ssl.HttpsURLConnection

data class HttpTransportResponse(
    val statusCode: Int,
    val body: String,
    val retryAfterSeconds: Long? = null
)

interface WeatherHttpTransport {
    suspend fun get(url: String): HttpTransportResponse
}

class HttpsWeatherTransport : WeatherHttpTransport {
    override suspend fun get(url: String): HttpTransportResponse = withContext(Dispatchers.IO) {
        val parsedUrl = URL(url)
        require(parsedUrl.protocol.equals("https", ignoreCase = true)) {
            "WeatherAPI requests must use HTTPS exclusively."
        }
        val conn = (parsedUrl.openConnection() as HttpsURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val retryAfter = conn.getHeaderField("Retry-After")?.trim()?.toLongOrNull()
            HttpTransportResponse(
                statusCode = code,
                body = body,
                retryAfterSeconds = retryAfter
            )
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 15_000
    }
}

class WeatherApiException(
    val connectionStatus: WeatherConnectionStatus,
    val isPermanent: Boolean,
    val retryAfterSeconds: Long? = null,
    override val message: String
) : Exception(message)

/**
 * WeatherAPI.com client (HTTPS only, never logs or leaks API keys).
 */
class WeatherApiClient(
    private val transport: WeatherHttpTransport = HttpsWeatherTransport(),
    private val clockMillis: () -> Long = System::currentTimeMillis
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    suspend fun fetchForecast(
        apiKey: String,
        location: WeatherLocation,
        days: Int = 3
    ): WeatherForecast {
        val cleanKey = validateKeyNotBlank(apiKey)
        val url = buildUrl(
            endpoint = "forecast.json",
            params = mapOf(
                "key" to cleanKey,
                "q" to location.queryCoordinates,
                "days" to days.coerceIn(1, 3).toString(),
                "aqi" to "no",
                "alerts" to "no"
            )
        )
        val response = executeGet(url)
        val dto = try {
            json.decodeFromString<ForecastResponseDto>(response.body)
        } catch (_: SerializationException) {
            throw WeatherApiException(
                connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                isPermanent = false,
                message = "Weather service returned an unexpected response."
            )
        }

        val currentDto = dto.current ?: throw WeatherApiException(
            connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
            isPermanent = false,
            message = "Weather response did not include current conditions."
        )
        val tempC = currentDto.tempC ?: throw WeatherApiException(
            connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
            isPermanent = false,
            message = "Weather response did not include temperature."
        )

        val nowEpochMs = clockMillis()
        val zoneId = dto.location?.tzId?.takeIf { it.isNotBlank() } ?: location.zoneId

        val current = CurrentWeather(
            tempC = tempC,
            feelsLikeC = currentDto.feelsLikeC,
            conditionText = currentDto.condition?.text.orEmpty(),
            conditionCode = currentDto.condition?.code,
            windKph = currentDto.windKph,
            gustKph = currentDto.gustKph,
            humidityPct = currentDto.humidity,
            precipMm = currentDto.precipMm,
            observationEpochSec = currentDto.lastUpdatedEpoch ?: (nowEpochMs / 1000L)
        )

        val daysList = dto.forecast?.forecastday.orEmpty().mapNotNull { dayDto ->
            val date = dayDto.date ?: return@mapNotNull null
            DailyWeather(
                dateIso = date,
                minTempC = dayDto.day?.minTempC,
                maxTempC = dayDto.day?.maxTempC,
                avgTempC = dayDto.day?.avgTempC,
                chanceOfRainPct = dayDto.day?.dailyChanceOfRain,
                maxWindKph = dayDto.day?.maxWindKph,
                conditionText = dayDto.day?.condition?.text,
                conditionCode = dayDto.day?.condition?.code
            )
        }

        val hoursList = dto.forecast?.forecastday.orEmpty()
            .flatMap { it.hour }
            .mapNotNull { h ->
                val epoch = h.timeEpoch ?: return@mapNotNull null
                HourlyWeather(
                    timeEpochSec = epoch,
                    tempC = h.tempC,
                    feelsLikeC = h.feelsLikeC,
                    windKph = h.windKph,
                    gustKph = h.gustKph,
                    humidityPct = h.humidity,
                    precipMm = h.precipMm,
                    chanceOfRainPct = h.chanceOfRain,
                    conditionText = h.condition?.text,
                    conditionCode = h.condition?.code
                )
            }
            .sortedBy { it.timeEpochSec }

        return WeatherForecast(
            locationId = location.id,
            locationName = location.displayLabel.ifBlank { dto.location?.name ?: location.name },
            zoneId = zoneId,
            current = current,
            daily = daysList,
            hourly = hoursList,
            fetchedAtEpochMs = nowEpochMs
        )
    }

    suspend fun searchLocations(apiKey: String, query: String): List<WeatherLocation> {
        val cleanKey = validateKeyNotBlank(apiKey)
        val trimmed = query.trim()
        if (trimmed.length < 2) return emptyList()

        val url = buildUrl(
            endpoint = "search.json",
            params = mapOf(
                "key" to cleanKey,
                "q" to trimmed
            )
        )
        val response = executeGet(url)
        val list = try {
            json.decodeFromString<List<SearchLocationDto>>(response.body)
        } catch (_: SerializationException) {
            throw WeatherApiException(
                connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                isPermanent = false,
                message = "Could not parse location search results."
            )
        }

        return list.mapNotNull { item ->
            val name = item.name?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val lat = item.lat ?: return@mapNotNull null
            val lon = item.lon ?: return@mapNotNull null
            WeatherLocation(
                name = name,
                region = item.region.orEmpty(),
                country = item.country.orEmpty(),
                latitude = lat,
                longitude = lon
            )
        }
    }

    suspend fun validateApiKey(apiKey: String, testQuery: String = "Mussoorie,India"): WeatherConnectionStatus {
        val cleanKey = validateKeyNotBlank(apiKey)
        val url = buildUrl(
            endpoint = "current.json",
            params = mapOf(
                "key" to cleanKey,
                "q" to testQuery,
                "aqi" to "no"
            )
        )
        executeGet(url)
        return WeatherConnectionStatus.CONNECTED
    }

    private suspend fun executeGet(url: String): HttpTransportResponse {
        val response = try {
            transport.get(url)
        } catch (_: SocketTimeoutException) {
            throw WeatherApiException(
                connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                isPermanent = false,
                message = "Weather request timed out. Please try again."
            )
        } catch (_: IOException) {
            throw WeatherApiException(
                connectionStatus = WeatherConnectionStatus.NETWORK_UNAVAILABLE,
                isPermanent = false,
                message = "Network unavailable. Check your internet connection."
            )
        }

        if (response.statusCode in 200..299) {
            return response
        }

        val errorCode = runCatching {
            json.decodeFromString<WeatherApiErrorEnvelope>(response.body).error?.code
        }.getOrNull()

        throw mapError(response.statusCode, errorCode, response.retryAfterSeconds)
    }

    private fun mapError(
        httpStatus: Int,
        providerCode: Int?,
        retryAfterSeconds: Long?
    ): WeatherApiException {
        return when (providerCode) {
            1002, 2006, 2008 -> WeatherApiException(
                connectionStatus = WeatherConnectionStatus.INVALID_API_KEY,
                isPermanent = true,
                message = "Your WeatherAPI key is invalid or disabled. Update it in Weather Settings."
            )
            2007 -> WeatherApiException(
                connectionStatus = WeatherConnectionStatus.QUOTA_EXCEEDED,
                isPermanent = true,
                message = "WeatherAPI monthly quota exceeded."
            )
            1006 -> WeatherApiException(
                connectionStatus = WeatherConnectionStatus.CONNECTED,
                isPermanent = true,
                message = "Configured weather location was not found."
            )
            2009 -> WeatherApiException(
                connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                isPermanent = true,
                message = "Requested forecast feature is restricted by the WeatherAPI plan."
            )
            1003, 1005 -> WeatherApiException(
                connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                isPermanent = true,
                message = "Invalid weather request parameters."
            )
            else -> when {
                httpStatus == 401 || httpStatus == 403 -> WeatherApiException(
                    connectionStatus = WeatherConnectionStatus.INVALID_API_KEY,
                    isPermanent = true,
                    message = "Your WeatherAPI key was rejected. Update it in Weather Settings."
                )
                httpStatus == 429 -> WeatherApiException(
                    connectionStatus = WeatherConnectionStatus.QUOTA_EXCEEDED,
                    isPermanent = false,
                    retryAfterSeconds = retryAfterSeconds ?: 60L,
                    message = "WeatherAPI rate limit reached. Please wait before retrying."
                )
                httpStatus >= 500 -> WeatherApiException(
                    connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                    isPermanent = false,
                    message = "WeatherAPI service is temporarily unavailable."
                )
                else -> WeatherApiException(
                    connectionStatus = WeatherConnectionStatus.SERVICE_UNAVAILABLE,
                    isPermanent = false,
                    message = "Weather request failed (HTTP $httpStatus)."
                )
            }
        }
    }

    private fun validateKeyNotBlank(apiKey: String): String {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            throw WeatherApiException(
                connectionStatus = WeatherConnectionStatus.NOT_CONFIGURED,
                isPermanent = true,
                message = "WeatherAPI key is not configured."
            )
        }
        return trimmed
    }

    private fun buildUrl(endpoint: String, params: Map<String, String>): String {
        val encoded = params.entries.joinToString("&") { (k, v) ->
            "${URLEncoder.encode(k, "UTF-8")}=${URLEncoder.encode(v, "UTF-8")}"
        }
        return "$BASE_URL/$endpoint?$encoded"
    }

    companion object {
        private const val BASE_URL = "https://api.weatherapi.com/v1"
    }
}
