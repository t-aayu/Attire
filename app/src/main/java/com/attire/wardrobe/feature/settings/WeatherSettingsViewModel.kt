package com.attire.wardrobe.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.WeatherConnectionStatus
import com.attire.wardrobe.core.model.WeatherLocation
import com.attire.wardrobe.core.model.WeatherRefreshInterval
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.repository.WeatherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WeatherSettingsUiState(
    val autoWeatherEnabled: Boolean = true,
    val refreshInterval: WeatherRefreshInterval = WeatherRefreshInterval.DEFAULT,
    val connectionStatus: WeatherConnectionStatus = WeatherConnectionStatus.NOT_CONFIGURED,
    val hasApiKey: Boolean = false,
    val maskedKeyHint: String? = null,
    val savedLocations: List<WeatherLocation> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<WeatherLocation> = emptyList(),
    val isSearching: Boolean = false,
    val isTestingConnection: Boolean = false,
    val feedbackMessage: String? = null
)

class WeatherSettingsViewModel(
    private val weatherRepository: WeatherRepository,
    private val preferencesRepository: AppearancePreferencesRepository
) : ViewModel() {

    private val localTransient = MutableStateFlow(TransientState())
    private var searchJob: Job? = null

    private data class TransientState(
        val searchQuery: String = "",
        val searchResults: List<WeatherLocation> = emptyList(),
        val isSearching: Boolean = false,
        val isTestingConnection: Boolean = false,
        val feedbackMessage: String? = null,
        val keyVersion: Int = 0
    )

    val uiState: StateFlow<WeatherSettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        weatherRepository.observeSavedLocations(),
        localTransient
    ) { prefs, locations, transient ->
        WeatherSettingsUiState(
            autoWeatherEnabled = prefs.autoWeatherEnabled,
            refreshInterval = prefs.weatherRefreshInterval,
            connectionStatus = prefs.weatherConnectionStatus,
            hasApiKey = weatherRepository.hasApiKey(),
            maskedKeyHint = weatherRepository.getMaskedApiKeyHint(),
            savedLocations = locations,
            searchQuery = transient.searchQuery,
            searchResults = transient.searchResults,
            isSearching = transient.isSearching,
            isTestingConnection = transient.isTestingConnection,
            feedbackMessage = transient.feedbackMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WeatherSettingsUiState(
            hasApiKey = weatherRepository.hasApiKey(),
            maskedKeyHint = weatherRepository.getMaskedApiKeyHint()
        )
    )

    fun setAutoWeatherEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoWeatherEnabled(enabled)
        }
    }

    fun setRefreshInterval(interval: WeatherRefreshInterval) {
        viewModelScope.launch {
            preferencesRepository.setWeatherRefreshInterval(interval)
        }
    }

    fun saveApiKey(rawKey: String) {
        viewModelScope.launch {
            weatherRepository.saveApiKey(rawKey)
            localTransient.value = localTransient.value.copy(
                keyVersion = localTransient.value.keyVersion + 1,
                feedbackMessage = "API key saved securely. Tap Test Connection to verify."
            )
        }
    }

    fun clearApiKey() {
        viewModelScope.launch {
            weatherRepository.clearApiKey()
            localTransient.value = localTransient.value.copy(
                keyVersion = localTransient.value.keyVersion + 1,
                searchResults = emptyList(),
                feedbackMessage = "API key removed."
            )
        }
    }

    fun testConnection(pendingKeyInput: String? = null) {
        viewModelScope.launch {
            localTransient.value = localTransient.value.copy(isTestingConnection = true, feedbackMessage = null)
            val keyToUse = pendingKeyInput?.trim()?.takeIf { it.isNotEmpty() }
            if (keyToUse != null) {
                weatherRepository.saveApiKey(keyToUse)
            }
            val result = weatherRepository.testConnection(keyToUse)
            val msg = result.fold(
                onSuccess = { "Connected to WeatherAPI successfully." },
                onFailure = { it.message ?: "Connection failed." }
            )
            localTransient.value = localTransient.value.copy(
                isTestingConnection = false,
                keyVersion = localTransient.value.keyVersion + 1,
                feedbackMessage = msg
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        localTransient.value = localTransient.value.copy(searchQuery = query)
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            localTransient.value = localTransient.value.copy(searchResults = emptyList(), isSearching = false)
            return
        }
        searchJob = viewModelScope.launch {
            delay(500L) // Debounce 500ms
            localTransient.value = localTransient.value.copy(isSearching = true, feedbackMessage = null)
            val result = weatherRepository.searchLocations(trimmed)
            result.fold(
                onSuccess = { list ->
                    localTransient.value = localTransient.value.copy(
                        searchResults = list,
                        isSearching = false
                    )
                },
                onFailure = { err ->
                    localTransient.value = localTransient.value.copy(
                        searchResults = emptyList(),
                        isSearching = false,
                        feedbackMessage = err.message ?: "Location search failed."
                    )
                }
            )
        }
    }

    fun addSuggestedMussoorie() {
        viewModelScope.launch {
            weatherRepository.saveLocation(WeatherRepository.suggestedMussoorieLocation(), makeDefault = true)
            localTransient.value = localTransient.value.copy(
                feedbackMessage = "Added Mussoorie, Uttarakhand, India as default location."
            )
        }
    }

    fun addLocation(location: WeatherLocation) {
        viewModelScope.launch {
            weatherRepository.saveLocation(location, makeDefault = uiState.value.savedLocations.isEmpty())
            localTransient.value = localTransient.value.copy(
                searchQuery = "",
                searchResults = emptyList(),
                feedbackMessage = "Saved ${location.displayLabel}."
            )
        }
    }

    fun addManualCoordinates(name: String, lat: Double, lon: Double) {
        viewModelScope.launch {
            val location = WeatherLocation(
                name = name.trim().ifEmpty { "Custom Location" },
                latitude = lat,
                longitude = lon,
                isDefault = uiState.value.savedLocations.isEmpty()
            )
            weatherRepository.saveLocation(location, makeDefault = uiState.value.savedLocations.isEmpty())
            localTransient.value = localTransient.value.copy(
                feedbackMessage = "Saved ${location.displayLabel}."
            )
        }
    }

    fun setDefaultLocation(locationId: String) {
        viewModelScope.launch { weatherRepository.setDefaultLocation(locationId) }
    }

    fun renameLocation(locationId: String, newName: String) {
        viewModelScope.launch { weatherRepository.renameLocation(locationId, newName) }
    }

    fun removeLocation(locationId: String) {
        viewModelScope.launch { weatherRepository.removeLocation(locationId) }
    }

    class Factory(
        private val weatherRepository: WeatherRepository,
        private val preferencesRepository: AppearancePreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(WeatherSettingsViewModel::class.java))
            return WeatherSettingsViewModel(weatherRepository, preferencesRepository) as T
        }
    }
}
