package com.attire.wardrobe.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.BackgroundWeatherInterval
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.NotificationPrivacyMode
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.RotationPreferenceMode
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WidgetPrivacyMode
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.core.preferences.ThemeMode
import com.attire.wardrobe.data.repository.FeedbackRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: AppearancePreferencesRepository,
    private val feedbackRepository: FeedbackRepository? = null
) : ViewModel() {

    val preferences: StateFlow<AppearancePreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppearancePreferences()
        )

    val preferenceFeedback: StateFlow<List<OutfitFeedback>> =
        (feedbackRepository?.observePreferenceFeedback() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedPairings: StateFlow<List<OutfitFeedback>> =
        (feedbackRepository?.observeBlockedPairings() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    fun setRotationMode(mode: RotationPreferenceMode) {
        viewModelScope.launch {
            preferencesRepository.setRotationMode(mode)
        }
    }

    fun setCustomRotationInterval(category: GarmentCategory, days: Int?) {
        viewModelScope.launch {
            preferencesRepository.setCustomRotationInterval(category, days)
        }
    }

    fun setPreferenceLearningEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPreferenceLearningEnabled(enabled)
        }
    }

    fun setDefaultWearSegment(segment: TimeSegment) {
        viewModelScope.launch {
            preferencesRepository.setDefaultWearSegment(segment)
        }
    }

    fun updateReusabilityConfig(config: com.attire.wardrobe.core.model.ReusabilityConfig) {
        viewModelScope.launch {
            preferencesRepository.updateReusabilityConfig(config)
        }
    }

    fun setAskDailyOutfitQuestions(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAskDailyOutfitQuestions(enabled)
        }
    }

    fun setDefaultLayeringPreference(pref: com.attire.wardrobe.core.model.LayeringPreference) {
        viewModelScope.launch {
            preferencesRepository.setDefaultLayeringPreference(pref)
        }
    }

    fun updateWeatherLayerPreferences(prefsModel: com.attire.wardrobe.core.model.WeatherLayerPreferences) {
        viewModelScope.launch {
            preferencesRepository.updateWeatherLayerPreferences(prefsModel)
        }
    }

    fun setRecommendationStyle(style: com.attire.wardrobe.domain.compatibility.RecommendationStyle) {
        viewModelScope.launch {
            preferencesRepository.setRecommendationStyle(style)
        }
    }

    fun setPostWearPromptEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPostWearPromptEnabled(enabled)
        }
    }

    fun deleteFeedback(id: String) {
        viewModelScope.launch {
            feedbackRepository?.deleteFeedback(id)
        }
    }

    fun resetLearnedPreferences() {
        viewModelScope.launch {
            feedbackRepository?.resetLearnedPreferences()
        }
    }

    fun setAutoPrep(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            preferencesRepository.setAutoPrepSettings(enabled, hour, minute)
        }
    }

    fun setMorningReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(morningEnabled = enabled)
        }
    }

    fun setEveningReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(eveningEnabled = enabled)
        }
    }

    fun setWearConfirmReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(wearConfirmEnabled = enabled)
        }
    }

    fun setLaundryReminder(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(laundryEnabled = enabled)
        }
    }

    fun setBackupFailureNotification(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(backupFailureEnabled = enabled)
        }
    }

    fun setNotificationPrivacy(mode: NotificationPrivacyMode) {
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(privacyMode = mode)
        }
    }

    fun toggleReminderWeekday(dayNumber: Int) {
        val current = preferences.value.reminderWeekdaysCsv
            .split(',').mapNotNull { it.trim().toIntOrNull() }.toMutableSet()
        if (dayNumber in current) current.remove(dayNumber) else current.add(dayNumber)
        viewModelScope.launch {
            preferencesRepository.setNotificationSettings(weekdaysCsv = current.sorted().joinToString(","))
        }
    }

    fun setBackgroundWeatherInterval(interval: BackgroundWeatherInterval) {
        viewModelScope.launch {
            preferencesRepository.setBackgroundWeatherInterval(interval)
        }
    }

    fun setWidgetPrivacyMode(mode: WidgetPrivacyMode) {
        viewModelScope.launch {
            preferencesRepository.setWidgetPrivacyMode(mode)
        }
    }

    class Factory(
        private val preferencesRepository: AppearancePreferencesRepository,
        private val feedbackRepository: FeedbackRepository? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SettingsViewModel::class.java))
            return SettingsViewModel(preferencesRepository, feedbackRepository) as T
        }
    }
}
