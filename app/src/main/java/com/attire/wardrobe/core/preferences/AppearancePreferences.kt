package com.attire.wardrobe.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.attire.wardrobe.core.model.BackgroundWeatherInterval
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.LayerRuleMode
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.NotificationPrivacyMode
import com.attire.wardrobe.core.model.ReusabilityConfig
import com.attire.wardrobe.core.model.RotationPreferenceMode
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherLayerPreferences
import com.attire.wardrobe.core.model.WeatherRefreshInterval
import com.attire.wardrobe.domain.compatibility.RecommendationStyle
import com.attire.wardrobe.core.model.WidgetPrivacyMode
import com.attire.wardrobe.core.model.WorkingEnvironment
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
    val postWearPromptEnabled: Boolean = true,
    // Phase 4: Automation, Notifications, Widgets & Backup
    val autoPrepEnabled: Boolean = false,
    val autoPrepHour: Int = 5,
    val autoPrepMinute: Int = 30,
    val lastAutoPrepDateIso: String? = null,
    val lastAutoPrepStatus: String? = null,
    val morningReminderEnabled: Boolean = false,
    val morningReminderHour: Int = 6,
    val morningReminderMinute: Int = 30,
    val morningNotifyEvenIfNoOutfit: Boolean = false,
    val eveningPlanningReminderEnabled: Boolean = false,
    val eveningPlanningHour: Int = 21,
    val eveningPlanningMinute: Int = 0,
    val wearConfirmReminderEnabled: Boolean = false,
    val wearConfirmHour: Int = 20,
    val wearConfirmMinute: Int = 0,
    val laundryReminderEnabled: Boolean = false,
    val backupFailureNotificationEnabled: Boolean = true,
    val notificationPrivacyMode: NotificationPrivacyMode = NotificationPrivacyMode.SHOW_DETAILS,
    val reminderWeekdaysCsv: String = "1,2,3,4,5,6,7",
    val backgroundWeatherInterval: BackgroundWeatherInterval = BackgroundWeatherInterval.EVERY_6_HOURS,
    val lastBackgroundWeatherError: String? = null,
    val widgetPrivacyMode: WidgetPrivacyMode = WidgetPrivacyMode.SHOW_DETAILS,
    val autoBackupEnabled: Boolean = false,
    val autoBackupHour: Int = 23,
    val autoBackupMinute: Int = 0,
    val autoBackupRequireCharging: Boolean = false,
    val autoBackupTreeUri: String? = null,
    val autoBackupFolderLabel: String? = null,
    val lastAutoBackupContentHash: String? = null,
    val lastSuccessfulBackupEpochMs: Long? = null,
    val lastAutoBackupStatus: String? = null,
    // Phase 6: Onboarding & What's New
    val hasCompletedOnboarding: Boolean = false,
    val lastSeenWhatsNewVersion: String? = null,
    // Reusability & Layering Update
    val reusabilityEnabled: Boolean = true,
    val permapressCoveredLimit: Int = 3,
    val permapressExposedLimit: Int = 2,
    val regularCoveredLimit: Int = 2,
    val regularExposedLimit: Int = 1,
    val bareShirtLimit: Int = 1,
    val unknownCoveredLimit: Int = 2,
    val unknownExposedLimit: Int = 1,
    val trouserCleanIndoorLimit: Int = 3,
    val trouserNormalMixedLimit: Int = 2,
    val trouserDustyFieldLimit: Int = 1,
    val trouserCustomLimit: Int = 2,
    val defaultWorkingEnvironment: WorkingEnvironment = WorkingEnvironment.NORMAL_MIXED,
    val overcoatRemovedIndoors: Boolean = true,
    // Simplified Template-Based Redesign & Quick Outfit Check
    val askDailyOutfitQuestions: Boolean = false,
    val defaultLayeringPreference: LayeringPreference = LayeringPreference.REMOVABLE,
    val summerMinC: Double = 24.0,
    val lightSummerMinC: Double = 18.0,
    val lightWinterMinC: Double = 12.0,
    val sweaterRuleMode: LayerRuleMode = LayerRuleMode.RECOMMENDED,
    val upperThermalRuleMode: LayerRuleMode = LayerRuleMode.RECOMMENDED,
    val overcoatRuleMode: LayerRuleMode = LayerRuleMode.RECOMMENDED,
    val recommendationStyle: RecommendationStyle = RecommendationStyle.BALANCED
) {
    fun toWeatherLayerPreferences(): WeatherLayerPreferences = WeatherLayerPreferences(
        summerMinC = summerMinC,
        lightSummerMinC = lightSummerMinC,
        lightWinterMinC = lightWinterMinC,
        sweaterRule = sweaterRuleMode,
        upperThermalRule = upperThermalRuleMode,
        overcoatRule = overcoatRuleMode
    )
    fun toReusabilityConfig(): ReusabilityConfig = ReusabilityConfig(
        enabled = reusabilityEnabled,
        permapressCoveredLimit = permapressCoveredLimit,
        permapressExposedLimit = permapressExposedLimit,
        regularCoveredLimit = regularCoveredLimit,
        regularExposedLimit = regularExposedLimit,
        bareShirtLimit = bareShirtLimit,
        unknownCoveredLimit = unknownCoveredLimit,
        unknownExposedLimit = unknownExposedLimit,
        trouserCleanIndoorLimit = trouserCleanIndoorLimit,
        trouserNormalMixedLimit = trouserNormalMixedLimit,
        trouserDustyFieldLimit = trouserDustyFieldLimit,
        trouserCustomLimit = trouserCustomLimit,
        defaultWorkingEnvironment = defaultWorkingEnvironment,
        overcoatRemovedIndoors = overcoatRemovedIndoors
    )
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
        val AUTO_PREP_ENABLED = booleanPreferencesKey("auto_prep_enabled")
        val AUTO_PREP_HOUR = intPreferencesKey("auto_prep_hour")
        val AUTO_PREP_MINUTE = intPreferencesKey("auto_prep_minute")
        val LAST_AUTO_PREP_DATE = stringPreferencesKey("last_auto_prep_date")
        val LAST_AUTO_PREP_STATUS = stringPreferencesKey("last_auto_prep_status")
        val MORNING_REMINDER_ENABLED = booleanPreferencesKey("morning_reminder_enabled")
        val MORNING_REMINDER_HOUR = intPreferencesKey("morning_reminder_hour")
        val MORNING_REMINDER_MINUTE = intPreferencesKey("morning_reminder_minute")
        val MORNING_NOTIFY_EVEN_IF_NONE = booleanPreferencesKey("morning_notify_even_if_none")
        val EVENING_PLANNING_ENABLED = booleanPreferencesKey("evening_planning_enabled")
        val EVENING_PLANNING_HOUR = intPreferencesKey("evening_planning_hour")
        val EVENING_PLANNING_MINUTE = intPreferencesKey("evening_planning_minute")
        val WEAR_CONFIRM_ENABLED = booleanPreferencesKey("wear_confirm_enabled")
        val WEAR_CONFIRM_HOUR = intPreferencesKey("wear_confirm_hour")
        val WEAR_CONFIRM_MINUTE = intPreferencesKey("wear_confirm_minute")
        val LAUNDRY_REMINDER_ENABLED = booleanPreferencesKey("laundry_reminder_enabled")
        val BACKUP_FAILURE_NOTIFY_ENABLED = booleanPreferencesKey("backup_failure_notify_enabled")
        val NOTIFICATION_PRIVACY_MODE = stringPreferencesKey("notification_privacy_mode")
        val REMINDER_WEEKDAYS = stringPreferencesKey("reminder_weekdays")
        val BACKGROUND_WEATHER_INTERVAL = stringPreferencesKey("background_weather_interval")
        val LAST_BG_WEATHER_ERROR = stringPreferencesKey("last_bg_weather_error")
        val WIDGET_PRIVACY_MODE = stringPreferencesKey("widget_privacy_mode")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val AUTO_BACKUP_HOUR = intPreferencesKey("auto_backup_hour")
        val AUTO_BACKUP_MINUTE = intPreferencesKey("auto_backup_minute")
        val AUTO_BACKUP_CHARGING = booleanPreferencesKey("auto_backup_charging")
        val AUTO_BACKUP_TREE_URI = stringPreferencesKey("auto_backup_tree_uri")
        val AUTO_BACKUP_FOLDER_LABEL = stringPreferencesKey("auto_backup_folder_label")
        val LAST_AUTO_BACKUP_HASH = stringPreferencesKey("last_auto_backup_hash")
        val LAST_SUCCESSFUL_BACKUP_MS = longPreferencesKey("last_successful_backup_ms")
        val LAST_AUTO_BACKUP_STATUS = stringPreferencesKey("last_auto_backup_status")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val LAST_SEEN_WHATS_NEW_VERSION = stringPreferencesKey("last_seen_whats_new_version")
        val REUSABILITY_ENABLED = booleanPreferencesKey("reusability_enabled")
        val PERMAPRESS_COVERED_LIMIT = intPreferencesKey("permapress_covered_limit")
        val PERMAPRESS_EXPOSED_LIMIT = intPreferencesKey("permapress_exposed_limit")
        val REGULAR_COVERED_LIMIT = intPreferencesKey("regular_covered_limit")
        val REGULAR_EXPOSED_LIMIT = intPreferencesKey("regular_exposed_limit")
        val TROUSER_CLEAN_INDOOR_LIMIT = intPreferencesKey("trouser_clean_indoor_limit")
        val TROUSER_NORMAL_MIXED_LIMIT = intPreferencesKey("trouser_normal_mixed_limit")
        val TROUSER_DUSTY_FIELD_LIMIT = intPreferencesKey("trouser_dusty_field_limit")
        val TROUSER_CUSTOM_LIMIT = intPreferencesKey("trouser_custom_limit")
        val DEFAULT_WORKING_ENV = stringPreferencesKey("default_working_env")
        val OVERCOAT_REMOVED_INDOORS = booleanPreferencesKey("overcoat_removed_indoors")
        val ASK_DAILY_OUTFIT_QUESTIONS = booleanPreferencesKey("ask_daily_outfit_questions")
        val DEFAULT_LAYERING_PREF = stringPreferencesKey("default_layering_pref")
        val SUMMER_MIN_C = doublePreferencesKey("summer_min_c")
        val LIGHT_SUMMER_MIN_C = doublePreferencesKey("light_summer_min_c")
        val LIGHT_WINTER_MIN_C = doublePreferencesKey("light_winter_min_c")
        val SWEATER_RULE_MODE = stringPreferencesKey("sweater_rule_mode")
        val UPPER_THERMAL_RULE_MODE = stringPreferencesKey("upper_thermal_rule_mode")
        val OVERCOAT_RULE_MODE = stringPreferencesKey("overcoat_rule_mode")
        val RECOMMENDATION_STYLE = stringPreferencesKey("recommendation_style")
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
            postWearPromptEnabled = prefs[Keys.POST_WEAR_PROMPT_ENABLED] ?: true,
            autoPrepEnabled = prefs[Keys.AUTO_PREP_ENABLED] ?: false,
            autoPrepHour = prefs[Keys.AUTO_PREP_HOUR] ?: 5,
            autoPrepMinute = prefs[Keys.AUTO_PREP_MINUTE] ?: 30,
            lastAutoPrepDateIso = prefs[Keys.LAST_AUTO_PREP_DATE],
            lastAutoPrepStatus = prefs[Keys.LAST_AUTO_PREP_STATUS],
            morningReminderEnabled = prefs[Keys.MORNING_REMINDER_ENABLED] ?: false,
            morningReminderHour = prefs[Keys.MORNING_REMINDER_HOUR] ?: 6,
            morningReminderMinute = prefs[Keys.MORNING_REMINDER_MINUTE] ?: 30,
            morningNotifyEvenIfNoOutfit = prefs[Keys.MORNING_NOTIFY_EVEN_IF_NONE] ?: false,
            eveningPlanningReminderEnabled = prefs[Keys.EVENING_PLANNING_ENABLED] ?: false,
            eveningPlanningHour = prefs[Keys.EVENING_PLANNING_HOUR] ?: 21,
            eveningPlanningMinute = prefs[Keys.EVENING_PLANNING_MINUTE] ?: 0,
            wearConfirmReminderEnabled = prefs[Keys.WEAR_CONFIRM_ENABLED] ?: false,
            wearConfirmHour = prefs[Keys.WEAR_CONFIRM_HOUR] ?: 20,
            wearConfirmMinute = prefs[Keys.WEAR_CONFIRM_MINUTE] ?: 0,
            laundryReminderEnabled = prefs[Keys.LAUNDRY_REMINDER_ENABLED] ?: false,
            backupFailureNotificationEnabled = prefs[Keys.BACKUP_FAILURE_NOTIFY_ENABLED] ?: true,
            notificationPrivacyMode = NotificationPrivacyMode.fromCode(prefs[Keys.NOTIFICATION_PRIVACY_MODE]),
            reminderWeekdaysCsv = prefs[Keys.REMINDER_WEEKDAYS] ?: "1,2,3,4,5,6,7",
            backgroundWeatherInterval = BackgroundWeatherInterval.fromCode(prefs[Keys.BACKGROUND_WEATHER_INTERVAL]),
            lastBackgroundWeatherError = prefs[Keys.LAST_BG_WEATHER_ERROR],
            widgetPrivacyMode = WidgetPrivacyMode.fromCode(prefs[Keys.WIDGET_PRIVACY_MODE]),
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: false,
            autoBackupHour = prefs[Keys.AUTO_BACKUP_HOUR] ?: 23,
            autoBackupMinute = prefs[Keys.AUTO_BACKUP_MINUTE] ?: 0,
            autoBackupRequireCharging = prefs[Keys.AUTO_BACKUP_CHARGING] ?: false,
            autoBackupTreeUri = prefs[Keys.AUTO_BACKUP_TREE_URI],
            autoBackupFolderLabel = prefs[Keys.AUTO_BACKUP_FOLDER_LABEL],
            lastAutoBackupContentHash = prefs[Keys.LAST_AUTO_BACKUP_HASH],
            lastSuccessfulBackupEpochMs = prefs[Keys.LAST_SUCCESSFUL_BACKUP_MS],
            lastAutoBackupStatus = prefs[Keys.LAST_AUTO_BACKUP_STATUS],
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            lastSeenWhatsNewVersion = prefs[Keys.LAST_SEEN_WHATS_NEW_VERSION],
            reusabilityEnabled = prefs[Keys.REUSABILITY_ENABLED] ?: true,
            permapressCoveredLimit = prefs[Keys.PERMAPRESS_COVERED_LIMIT] ?: 3,
            permapressExposedLimit = prefs[Keys.PERMAPRESS_EXPOSED_LIMIT] ?: 2,
            regularCoveredLimit = prefs[Keys.REGULAR_COVERED_LIMIT] ?: 2,
            regularExposedLimit = prefs[Keys.REGULAR_EXPOSED_LIMIT] ?: 1,
            trouserCleanIndoorLimit = prefs[Keys.TROUSER_CLEAN_INDOOR_LIMIT] ?: 3,
            trouserNormalMixedLimit = prefs[Keys.TROUSER_NORMAL_MIXED_LIMIT] ?: 2,
            trouserDustyFieldLimit = prefs[Keys.TROUSER_DUSTY_FIELD_LIMIT] ?: 1,
            trouserCustomLimit = prefs[Keys.TROUSER_CUSTOM_LIMIT] ?: 2,
            defaultWorkingEnvironment = WorkingEnvironment.fromCode(prefs[Keys.DEFAULT_WORKING_ENV]),
            overcoatRemovedIndoors = prefs[Keys.OVERCOAT_REMOVED_INDOORS] ?: true,
            askDailyOutfitQuestions = prefs[Keys.ASK_DAILY_OUTFIT_QUESTIONS] ?: false,
            defaultLayeringPreference = LayeringPreference.fromCode(prefs[Keys.DEFAULT_LAYERING_PREF]),
            summerMinC = prefs[Keys.SUMMER_MIN_C] ?: 24.0,
            lightSummerMinC = prefs[Keys.LIGHT_SUMMER_MIN_C] ?: 18.0,
            lightWinterMinC = prefs[Keys.LIGHT_WINTER_MIN_C] ?: 12.0,
            sweaterRuleMode = LayerRuleMode.fromCode(prefs[Keys.SWEATER_RULE_MODE]),
            upperThermalRuleMode = LayerRuleMode.fromCode(prefs[Keys.UPPER_THERMAL_RULE_MODE]),
            overcoatRuleMode = LayerRuleMode.fromCode(prefs[Keys.OVERCOAT_RULE_MODE]),
            recommendationStyle = RecommendationStyle.fromCode(prefs[Keys.RECOMMENDATION_STYLE])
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

    suspend fun setAutoPrepSettings(enabled: Boolean, hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.AUTO_PREP_ENABLED] = enabled
            prefs[Keys.AUTO_PREP_HOUR] = hour
            prefs[Keys.AUTO_PREP_MINUTE] = minute
        }
    }

    suspend fun setLastAutoPrepResult(dateIso: String, status: String) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_AUTO_PREP_DATE] = dateIso
            prefs[Keys.LAST_AUTO_PREP_STATUS] = status
        }
    }

    suspend fun setNotificationSettings(
        morningEnabled: Boolean? = null,
        morningHour: Int? = null,
        morningMinute: Int? = null,
        morningNotifyEvenIfNone: Boolean? = null,
        eveningEnabled: Boolean? = null,
        eveningHour: Int? = null,
        eveningMinute: Int? = null,
        wearConfirmEnabled: Boolean? = null,
        wearConfirmHour: Int? = null,
        wearConfirmMinute: Int? = null,
        laundryEnabled: Boolean? = null,
        backupFailureEnabled: Boolean? = null,
        privacyMode: NotificationPrivacyMode? = null,
        weekdaysCsv: String? = null
    ) {
        dataStore.edit { prefs ->
            morningEnabled?.let { prefs[Keys.MORNING_REMINDER_ENABLED] = it }
            morningHour?.let { prefs[Keys.MORNING_REMINDER_HOUR] = it }
            morningMinute?.let { prefs[Keys.MORNING_REMINDER_MINUTE] = it }
            morningNotifyEvenIfNone?.let { prefs[Keys.MORNING_NOTIFY_EVEN_IF_NONE] = it }
            eveningEnabled?.let { prefs[Keys.EVENING_PLANNING_ENABLED] = it }
            eveningHour?.let { prefs[Keys.EVENING_PLANNING_HOUR] = it }
            eveningMinute?.let { prefs[Keys.EVENING_PLANNING_MINUTE] = it }
            wearConfirmEnabled?.let { prefs[Keys.WEAR_CONFIRM_ENABLED] = it }
            wearConfirmHour?.let { prefs[Keys.WEAR_CONFIRM_HOUR] = it }
            wearConfirmMinute?.let { prefs[Keys.WEAR_CONFIRM_MINUTE] = it }
            laundryEnabled?.let { prefs[Keys.LAUNDRY_REMINDER_ENABLED] = it }
            backupFailureEnabled?.let { prefs[Keys.BACKUP_FAILURE_NOTIFY_ENABLED] = it }
            privacyMode?.let { prefs[Keys.NOTIFICATION_PRIVACY_MODE] = it.code }
            weekdaysCsv?.let { prefs[Keys.REMINDER_WEEKDAYS] = it }
        }
    }

    suspend fun setBackgroundWeatherInterval(interval: BackgroundWeatherInterval) {
        dataStore.edit { prefs ->
            prefs[Keys.BACKGROUND_WEATHER_INTERVAL] = interval.code
        }
    }

    suspend fun setLastBackgroundWeatherError(error: String?) {
        dataStore.edit { prefs ->
            if (error == null) prefs.remove(Keys.LAST_BG_WEATHER_ERROR)
            else prefs[Keys.LAST_BG_WEATHER_ERROR] = error
        }
    }

    suspend fun setWidgetPrivacyMode(mode: WidgetPrivacyMode) {
        dataStore.edit { prefs ->
            prefs[Keys.WIDGET_PRIVACY_MODE] = mode.code
        }
    }

    suspend fun setAutoBackupSettings(
        enabled: Boolean? = null,
        hour: Int? = null,
        minute: Int? = null,
        requireCharging: Boolean? = null,
        treeUri: String? = null,
        folderLabel: String? = null
    ) {
        dataStore.edit { prefs ->
            enabled?.let { prefs[Keys.AUTO_BACKUP_ENABLED] = it }
            hour?.let { prefs[Keys.AUTO_BACKUP_HOUR] = it }
            minute?.let { prefs[Keys.AUTO_BACKUP_MINUTE] = it }
            requireCharging?.let { prefs[Keys.AUTO_BACKUP_CHARGING] = it }
            treeUri?.let { prefs[Keys.AUTO_BACKUP_TREE_URI] = it }
            folderLabel?.let { prefs[Keys.AUTO_BACKUP_FOLDER_LABEL] = it }
        }
    }

    suspend fun clearAutoBackupDestination() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.AUTO_BACKUP_TREE_URI)
            prefs.remove(Keys.AUTO_BACKUP_FOLDER_LABEL)
            prefs[Keys.AUTO_BACKUP_ENABLED] = false
        }
    }

    suspend fun recordBackupOutcome(
        contentHash: String?,
        successTimestampMs: Long?,
        statusMessage: String
    ) {
        dataStore.edit { prefs ->
            contentHash?.let { prefs[Keys.LAST_AUTO_BACKUP_HASH] = it }
            successTimestampMs?.let { prefs[Keys.LAST_SUCCESSFUL_BACKUP_MS] = it }
            prefs[Keys.LAST_AUTO_BACKUP_STATUS] = statusMessage
        }
    }

    suspend fun setHasCompletedOnboarding(completed: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    suspend fun setLastSeenWhatsNewVersion(version: String) {
        dataStore.edit { prefs ->
            prefs[Keys.LAST_SEEN_WHATS_NEW_VERSION] = version
        }
    }

    suspend fun updateReusabilityConfig(config: ReusabilityConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.REUSABILITY_ENABLED] = config.enabled
            prefs[Keys.PERMAPRESS_COVERED_LIMIT] = config.permapressCoveredLimit
            prefs[Keys.PERMAPRESS_EXPOSED_LIMIT] = config.permapressExposedLimit
            prefs[Keys.REGULAR_COVERED_LIMIT] = config.regularCoveredLimit
            prefs[Keys.REGULAR_EXPOSED_LIMIT] = config.regularExposedLimit
            prefs[Keys.TROUSER_CLEAN_INDOOR_LIMIT] = config.trouserCleanIndoorLimit
            prefs[Keys.TROUSER_NORMAL_MIXED_LIMIT] = config.trouserNormalMixedLimit
            prefs[Keys.TROUSER_DUSTY_FIELD_LIMIT] = config.trouserDustyFieldLimit
            prefs[Keys.TROUSER_CUSTOM_LIMIT] = config.trouserCustomLimit
            prefs[Keys.DEFAULT_WORKING_ENV] = config.defaultWorkingEnvironment.code
            prefs[Keys.OVERCOAT_REMOVED_INDOORS] = config.overcoatRemovedIndoors
        }
    }

    suspend fun setAskDailyOutfitQuestions(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[Keys.ASK_DAILY_OUTFIT_QUESTIONS] = enabled
        }
    }

    suspend fun setDefaultLayeringPreference(pref: LayeringPreference) {
        dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_LAYERING_PREF] = pref.code
        }
    }

    suspend fun updateWeatherLayerPreferences(prefsModel: WeatherLayerPreferences) {
        dataStore.edit { prefs ->
            prefs[Keys.SUMMER_MIN_C] = prefsModel.summerMinC
            prefs[Keys.LIGHT_SUMMER_MIN_C] = prefsModel.lightSummerMinC
            prefs[Keys.LIGHT_WINTER_MIN_C] = prefsModel.lightWinterMinC
            prefs[Keys.SWEATER_RULE_MODE] = prefsModel.sweaterRule.code
            prefs[Keys.UPPER_THERMAL_RULE_MODE] = prefsModel.upperThermalRule.code
            prefs[Keys.OVERCOAT_RULE_MODE] = prefsModel.overcoatRule.code
        }
    }

    suspend fun setRecommendationStyle(style: RecommendationStyle) {
        dataStore.edit { prefs ->
            prefs[Keys.RECOMMENDATION_STYLE] = style.code
        }
    }
}
