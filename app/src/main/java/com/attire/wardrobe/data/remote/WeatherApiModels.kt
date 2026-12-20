package com.attire.wardrobe.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WeatherApiErrorEnvelope(
    val error: WeatherApiErrorBody? = null
)

@Serializable
data class WeatherApiErrorBody(
    val code: Int? = null,
    val message: String? = null
)

@Serializable
data class ForecastResponseDto(
    val location: LocationDto? = null,
    val current: CurrentDto? = null,
    val forecast: ForecastContainerDto? = null
)

@Serializable
data class LocationDto(
    val name: String? = null,
    val region: String? = null,
    val country: String? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    @SerialName("tz_id") val tzId: String? = null
)

@Serializable
data class ConditionDto(
    val text: String? = null,
    val code: Int? = null
)

@Serializable
data class CurrentDto(
    @SerialName("last_updated_epoch") val lastUpdatedEpoch: Long? = null,
    @SerialName("temp_c") val tempC: Double? = null,
    @SerialName("feelslike_c") val feelsLikeC: Double? = null,
    val condition: ConditionDto? = null,
    @SerialName("wind_kph") val windKph: Double? = null,
    @SerialName("gust_kph") val gustKph: Double? = null,
    val humidity: Int? = null,
    @SerialName("precip_mm") val precipMm: Double? = null
)

@Serializable
data class ForecastContainerDto(
    val forecastday: List<ForecastDayDto> = emptyList()
)

@Serializable
data class ForecastDayDto(
    val date: String? = null,
    val day: DaySummaryDto? = null,
    val hour: List<HourDto> = emptyList()
)

@Serializable
data class DaySummaryDto(
    @SerialName("maxtemp_c") val maxTempC: Double? = null,
    @SerialName("mintemp_c") val minTempC: Double? = null,
    @SerialName("avgtemp_c") val avgTempC: Double? = null,
    @SerialName("maxwind_kph") val maxWindKph: Double? = null,
    @SerialName("daily_chance_of_rain") val dailyChanceOfRain: Int? = null,
    val condition: ConditionDto? = null
)

@Serializable
data class HourDto(
    @SerialName("time_epoch") val timeEpoch: Long? = null,
    @SerialName("temp_c") val tempC: Double? = null,
    @SerialName("feelslike_c") val feelsLikeC: Double? = null,
    @SerialName("wind_kph") val windKph: Double? = null,
    @SerialName("gust_kph") val gustKph: Double? = null,
    val humidity: Int? = null,
    @SerialName("precip_mm") val precipMm: Double? = null,
    @SerialName("chance_of_rain") val chanceOfRain: Int? = null,
    val condition: ConditionDto? = null
)

@Serializable
data class SearchLocationDto(
    val id: Long? = null,
    val name: String? = null,
    val region: String? = null,
    val country: String? = null,
    val lat: Double? = null,
    val lon: Double? = null
)
