package com.attire.wardrobe.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.RotationPreferenceMode
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherRefreshInterval
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val code: String, val displayName: String) {
    SYSTEM("SYSTEM", "System Default"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark"),
    AMOLED("AMOLED", "AMOLED Black");

    companion object {
        fun fromCode(code: String?): ThemeMode =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class WardrobeViewMode(val code: String) {
    GRID("GRID"),
    LIST("LIST");

    companion object {
        fun fromCode(code: String?): WardrobeViewMode =
            entries.firstOrNull { it.code == code } ?: GRID
    }
}

data class AppearancePreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val defaultStyleProfile: StyleProfile = StyleProfile.DEFAULT,
    val wardrobeViewMode: WardrobeViewMode = WardrobeViewMode.GRID,
    val coldTolerance: ColdTolerance = ColdTolerance.NORMAL,
    val lastTemplateId: String? = null,
    val lastExposure: ExposureLevel = ExposureLevel.MIXED,
    val lastSegment: TimeSegment = TimeSegment.ALL_DAY,
    val autoWeatherEnabled: Boolean = true,
    val weatherRefreshInterval: WeatherRefreshInterval = WeatherRefreshInterval.DEFAULT,
    val weatherConnectionStatus: WeatherConnectionStatus = WeatherConnectionStatus.NOT_CONFIGURED,
    val rotationMode: RotationPreferenceMode = RotationPreferenceMode.NORMAL,
    val customRotationIntervalsCsv: String = "",
    val preferenceLearningEnabled: Boolean = true,
    val defaultWearSegment: TimeSegment = TimeSegment.ALL_DAY,
    val postWearPromptEnabled: Boolean = true
) {
    fun customRotationIntervals(): Map<GarmentCategory, Int> {
        if (customRotationIntervalsCsv.isBlank()) return emptyMap()
        return customRotationIntervalsCsv.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val cat = GarmentCategory.fromCode(parts[0])
                val days = parts[1].toIntOrNull()
                if (days != null && days > 0) cat to days else null
            } else {
                null
            }
        }.toMap()
    }
}

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "attire_appearance_prefs"
)

class AppearancePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.appearanceDataStore)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val STYLE_PROFILE = stringPreferencesKey("default_style_profile")
        val WARDROBE_VIEW_MODE = stringPreferencesKey("wardrobe_view_mode")
        val COLD_TOLERANCE = stringPreferencesKey("cold_tolerance")
        val LAST_TEMPLATE_ID = stringPreferencesKey("last_template_id")
        val LAST_EXPOSURE = stringPreferencesKey("last_exposure")
        val LAST_SEGMENT = stringPreferencesKey("last_segment")
        val AUTO_WEATHER_ENABLED = booleanPreferencesKey("auto_weather_enabled")
        val WEATHER_REFRESH_INTERVAL = stringPreferencesKey("weather_refresh_interval")
        val WEATHER_CONNECTION_STATUS = stringPreferencesKey("weather_connection_status")
        val ROTATION_MODE = stringPreferencesKey("rotation_mode")
        val CUSTOM_ROTATION_INTERVALS = stringPreferencesKey("custom_rotation_intervals")
        val PREFERENCE_LEARNING_ENABLED = booleanPreferencesKey("preference_learning_enabled")
        val DEFAULT_WEAR_SEGMENT = stringPreferencesKey("default_wear_segment")
        val POST_WEAR_PROMPT_ENABLED = booleanPreferencesKey("post_wear_prompt_enabled")
    }

    val preferencesFlow: Flow<AppearancePreferences> = dataStore.data.map { prefs ->
        AppearancePreferences(
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            defaultStyleProfile = StyleProfile.fromCode(prefs[Keys.STYLE_PROFILE]),
            wardrobeViewMode = WardrobeViewMode.fromCode(prefs[Keys.WARDROBE_VIEW_MODE]),
            coldTolerance = ColdTolerance.fromCode(prefs[Keys.COLD_TOLERANCE]),
            lastTemplateId = prefs[Keys.LAST_TEMPLATE_ID],
            lastExposure = ExposureLevel.fromCode(prefs[Keys.LAST_EXPOSURE]),
            lastSegment = TimeSegment.fromCode(prefs[Keys.LAST_SEGMENT]),
            autoWeatherEnabled = prefs[Keys.AUTO_WEATHER_ENABLED] ?: true,
            weatherRefreshInterval = WeatherRefreshInterval.fromCode(prefs[Keys.WEATHER_REFRESH_INTERVAL]),
            weatherConnectionStatus = WeatherConnectionStatus.fromCode(prefs[Keys.WEATHER_CONNECTION_STATUS]),
            rotationMode = RotationPreferenceMode.fromCode(prefs[Keys.ROTATION_MODE]),
            customRotationIntervalsCsv = prefs[Keys.CUSTOM_ROTATION_INTERVALS].orEmpty(),
            preferenceLearningEnabled = prefs[Keys.PREFERENCE_LEARNING_ENABLED] ?: true,
            defaultWearSegment = TimeSegment.fromCode(prefs[Keys.DEFAULT_WEAR_SEGMENT]),
            postWearPromptEnabled = prefs[Keys.POST_WEAR_PROMPT_ENABLED] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.code
        }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.USE_DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setDefaultStyleProfile(profile: StyleProfile) {
        dataStore.edit { prefs ->
            prefs[Keys.STYLE_PROFILE] = profile.code
        }
    }

    suspend fun setWardrobeViewMode(mode: WardrobeViewMode) {
        dataStore.edit { prefs ->
            prefs[Keys.WARDROBE_VIEW_MODE] = mode.code
        }
    }

    suspend fun setColdTolerance(tolerance: ColdTolerance) {
        dataStore.edit { prefs ->
            prefs[Keys.COLD_TOLERANCE] = tolerance.code
        }
    }

    suspend fun setLastContext(
        templateId: String,
        exposure: ExposureLevel,
        segment: TimeSegment
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_TEMPLATE_ID] = templateId
            prefs[Keys.LAST_EXPOSURE] = exposure.code
            prefs[Keys.LAST_SEGMENT] = segment.code
        }
    }

    suspend fun setAutoWeatherEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_WEATHER_ENABLED] = enabled
        }
    }

    suspend fun setWeatherRefreshInterval(interval: WeatherRefreshInterval) {
        dataStore.edit { prefs ->
            prefs[Keys.WEATHER_REFRESH_INTERVAL] = interval.code
        }
    }

    suspend fun setWeatherConnectionStatus(status: WeatherConnectionStatus) {
        dataStore.edit { prefs ->
            prefs[Keys.WEATHER_CONNECTION_STATUS] = status.code
        }
    }

    suspend fun setRotationMode(mode: RotationPreferenceMode) {
        dataStore.edit { prefs ->
            prefs[Keys.ROTATION_MODE] = mode.code
        }
    }

    suspend fun setCustomRotationInterval(category: GarmentCategory, days: Int?) {
        dataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_ROTATION_INTERVALS].orEmpty()
                .split(",")
                .mapNotNull { entry ->
                    val parts = entry.split(":")
                    if (parts.size == 2) parts[0] to parts[1] else null
                }
                .toMap()
                .toMutableMap()
            if (days == null || days <= 0) {
                current.remove(category.code)
            } else {
                current[category.code] = days.toString()
            }
            prefs[Keys.CUSTOM_ROTATION_INTERVALS] = current.entries.joinToString(",") { "${it.key}:${it.value}" }
        }
    }

    suspend fun setPreferenceLearningEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.PREFERENCE_LEARNING_ENABLED] = enabled
        }
    }

    suspend fun setDefaultWearSegment(segment: TimeSegment) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_WEAR_SEGMENT] = segment.code
        }
    }

    suspend fun setPostWearPromptEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.POST_WEAR_PROMPT_ENABLED] = enabled
        }
    }
}
