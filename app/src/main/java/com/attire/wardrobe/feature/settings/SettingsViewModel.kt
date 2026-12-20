package com.attire.wardrobe.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.core.preferences.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: AppearancePreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<AppearancePreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppearancePreferences()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseDynamicColor(enabled)
        }
    }

    fun setDefaultStyleProfile(profile: StyleProfile) {
        viewModelScope.launch {
            preferencesRepository.setDefaultStyleProfile(profile)
        }
    }

    fun setColdTolerance(tolerance: ColdTolerance) {
        viewModelScope.launch {
            preferencesRepository.setColdTolerance(tolerance)
        }
    }

    class Factory(
        private val preferencesRepository: AppearancePreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SettingsViewModel::class.java))
            return SettingsViewModel(preferencesRepository) as T
        }
    }
}
