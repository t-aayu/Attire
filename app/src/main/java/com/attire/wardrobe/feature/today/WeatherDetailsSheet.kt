package com.attire.wardrobe.feature.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.model.HourlyWeather
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherForecast
import com.attire.wardrobe.core.model.WeatherLocation
import com.attire.wardrobe.core.model.WeatherSource
import java.text.DateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date

fun weatherConditionIcon(code: Int?): ImageVector = when (code) {
    1000 -> Icons.Outlined.WbSunny
    1003, 1006, 1009, 1030, 1135, 1147 -> Icons.Outlined.Cloud
    1087, 1273, 1276, 1279, 1282 -> Icons.Outlined.Thunderstorm
    1066, 1069, 1072, 1114, 1117, 1204, 1207, 1210, 1213, 1216, 1219, 1222, 1225, 1237, 1249, 1252, 1255, 1258, 1261, 1264 -> Icons.Outlined.AcUnit
    1063, 1150, 1153, 1168, 1171, 1180, 1183, 1186, 1189, 1192, 1195, 1198, 1201, 1240, 1243, 1246 -> Icons.Outlined.WaterDrop
    else -> Icons.Outlined.Grain
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WeatherDetailsSheet(
    uiState: TodayUiState,
    onDismiss: () -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectLocation: (WeatherLocation) -> Unit,
    onSelectSegment: (TimeSegment) -> Unit,
    onOpenManualWeather: () -> Unit,
    onUseAutomaticWeather: () -> Unit,
    onIgnoreWeather: () -> Unit,
    onOpenWeatherSettings: () -> Unit
) {
    val forecast: WeatherForecast? = uiState.cachedForecast
    val weather = uiState.weather
    val formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiState.activeLocation?.displayLabel ?: "No location selected",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Date: ${uiState.selectedDateIso} • ${uiState.segment.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onRefreshWeather, enabled = !uiState.isRefreshingWeather) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather")
                    }
                    IconButton(onClick = {
                        onDismiss()
                        onOpenWeatherSettings()
                    }) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Weather settings")
                    }
                }
            }

            // Location switcher
            if (uiState.savedLocations.size > 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.savedLocations.forEach { loc ->
                        FilterChip(
                            selected = loc.id == uiState.activeLocation?.id,
                            onClick = { onSelectLocation(loc) },
                            label = { Text(loc.name) }
                        )
                    }
                }
            }

            // Outfit Period Selector
            Text("Outfit period", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    TimeSegment.MORNING,
                    TimeSegment.ACADEMIC,
                    TimeSegment.EVENING,
                    TimeSegment.ALL_DAY
                ).forEach { seg ->
                    FilterChip(
                        selected = uiState.segment == seg,
                        onClick = { onSelectSegment(seg) },
                        label = { Text(seg.displayName) }
                    )
                }
            }

            HorizontalDivider()

            // Current vs Outfit-Period Summary
            if (!uiState.isTomorrow && forecast != null) {
                Text(
                    text = "Current: ${forecast.current.tempC.toInt()}°C (feels like ${(forecast.current.feelsLikeC ?: forecast.current.tempC).toInt()}°C) • ${forecast.current.conditionText}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (weather != null && weather.isKnown) {
                val rangeText = if (weather.minTempC != null && weather.maxTempC != null) {
                    "${weather.minTempC.toInt()}–${weather.maxTempC.toInt()}°C"
                } else {
                    "${weather.effectiveTempC?.toInt()}°C"
                }
                Text(
                    text = "Expected for ${uiState.segment.displayName.lowercase()}: $rangeText",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                if (weather.feelsLikeMinC != null && weather.feelsLikeMaxC != null) {
                    Text(
                        text = "Feels-like range: ${weather.feelsLikeMinC.toInt()}–${weather.feelsLikeMaxC.toInt()}°C",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                val details = listOfNotNull(
                    weather.rainChancePct?.let { "Rain chance up to $it%" },
                    weather.windSpeedKph?.let { "Wind up to ${it.toInt()} km/h" },
                    "Source: ${weather.source.code}"
                )
                Text(
                    text = details.joinToString(" • "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "No weather active for this outfit context.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            forecast?.let { fc ->
                Text(
                    text = "Last updated: ${formatter.format(Date(fc.fetchedAtEpochMs))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Hourly forecast horizontal strip
            if (uiState.coveredHours.isNotEmpty()) {
                val zone = runCatching { ZoneId.of(forecast?.zoneId ?: "Asia/Kolkata") }.getOrElse { ZoneId.systemDefault() }
                val timeFmt = DateTimeFormatter.ofPattern("HH:mm")
                Text("Hourly forecast", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(uiState.coveredHours, key = { it.timeEpochSec }) { hour ->
                        HourlyWeatherChip(hour, zone, timeFmt)
                    }
                }
            }

            HorizontalDivider()

            // Manual Override / Automatic / Ignore Actions
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.isManualOverride || uiState.isWeatherIgnored) {
                    Button(onClick = onUseAutomaticWeather) {
                        Text("Use Automatic Weather")
                    }
                }
                OutlinedButton(onClick = {
                    onDismiss()
                    onOpenManualWeather()
                }) {
                    Text("Enter Manual Weather")
                }
                if (!uiState.isWeatherIgnored) {
                    TextButton(onClick = onIgnoreWeather) {
                        Text("Ignore Weather")
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HourlyWeatherChip(
    hour: HourlyWeather,
    zone: ZoneId,
    timeFmt: DateTimeFormatter
) {
    val label = Instant.ofEpochSecond(hour.timeEpochSec).atZone(zone).format(timeFmt)
    ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Icon(
                imageVector = weatherConditionIcon(hour.conditionCode),
                contentDescription = hour.conditionText ?: "Weather",
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text("${hour.tempC?.toInt() ?: "--"}°C", style = MaterialTheme.typography.bodyMedium)
            hour.chanceOfRainPct?.let {
                Text("$it%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
