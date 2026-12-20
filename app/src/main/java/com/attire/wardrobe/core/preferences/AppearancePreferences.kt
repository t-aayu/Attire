package com.attire.wardrobe.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.attire.wardrobe.core.model.StyleProfile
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
    val wardrobeViewMode: WardrobeViewMode = WardrobeViewMode.GRID
)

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
    }

    val preferencesFlow: Flow<AppearancePreferences> = dataStore.data.map { prefs ->
        AppearancePreferences(
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            defaultStyleProfile = StyleProfile.fromCode(prefs[Keys.STYLE_PROFILE]),
            wardrobeViewMode = WardrobeViewMode.fromCode(prefs[Keys.WARDROBE_VIEW_MODE])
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
}
