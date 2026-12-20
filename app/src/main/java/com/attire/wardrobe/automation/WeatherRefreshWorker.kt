package com.attire.wardrobe.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.attire.wardrobe.AttireApplication
import com.attire.wardrobe.data.repository.WeatherFetchResult
import com.attire.wardrobe.widgets.WidgetUpdater
import kotlinx.coroutines.flow.first
import java.time.LocalDate

class WeatherRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as AttireApplication).container
        val prefs = container.appearancePreferencesRepository.preferencesFlow.first()

        if (!prefs.autoWeatherEnabled || prefs.backgroundWeatherInterval.hours == null) {
            return Result.success()
        }
        if (!container.weatherRepository.hasApiKey()) {
            return Result.success()
        }

        val locations = container.weatherRepository.observeSavedLocations().first()
        val target = locations.firstOrNull { it.isDefault } ?: locations.firstOrNull()
            ?: return Result.success()

        return when (
            val fetchResult = container.weatherRepository.refreshForecastIfNeeded(
                location = target,
                targetDateIso = LocalDate.now().toString(),
                forceRefresh = false
            )
        ) {
            is WeatherFetchResult.Success -> {
                container.appearancePreferencesRepository.setLastBackgroundWeatherError(null)
                WidgetUpdater.refreshAll(applicationContext)
                Result.success()
            }
            is WeatherFetchResult.Failure -> {
                container.appearancePreferencesRepository.setLastBackgroundWeatherError(fetchResult.message)
                if (runAttemptCount < 2) Result.retry() else Result.success()
            }
        }
    }
}
