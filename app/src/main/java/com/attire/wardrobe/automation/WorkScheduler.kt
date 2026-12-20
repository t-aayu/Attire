package com.attire.wardrobe.automation

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.attire.wardrobe.core.preferences.AppearancePreferences
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

object WorkScheduler {

    const val WORK_DAILY_PREP = "attire_daily_prep_work"
    const val WORK_WEATHER_REFRESH = "attire_weather_refresh_work"
    const val WORK_AUTO_BACKUP = "attire_auto_backup_work"

    fun syncSchedules(context: Context, prefs: AppearancePreferences) {
        val wm = WorkManager.getInstance(context)

        // 1. Daily preparation & reminder worker
        val anyDailyEnabled = prefs.autoPrepEnabled ||
            prefs.morningReminderEnabled ||
            prefs.eveningPlanningReminderEnabled ||
            prefs.wearConfirmReminderEnabled ||
            prefs.laundryReminderEnabled

        if (anyDailyEnabled) {
            val targetHour = when {
                prefs.autoPrepEnabled -> prefs.autoPrepHour
                prefs.morningReminderEnabled -> prefs.morningReminderHour
                prefs.wearConfirmReminderEnabled -> prefs.wearConfirmHour
                prefs.eveningPlanningReminderEnabled -> prefs.eveningPlanningHour
                else -> 8
            }
            val targetMinute = when {
                prefs.autoPrepEnabled -> prefs.autoPrepMinute
                prefs.morningReminderEnabled -> prefs.morningReminderMinute
                prefs.wearConfirmReminderEnabled -> prefs.wearConfirmMinute
                prefs.eveningPlanningReminderEnabled -> prefs.eveningPlanningMinute
                else -> 0
            }
            val initialDelayMin = computeInitialDelayMinutes(targetHour, targetMinute)
            val dailyReq = PeriodicWorkRequestBuilder<DailyPrepWorker>(12, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMin, TimeUnit.MINUTES)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_DAILY_PREP,
                ExistingPeriodicWorkPolicy.UPDATE,
                dailyReq
            )
        } else {
            wm.cancelUniqueWork(WORK_DAILY_PREP)
        }

        // 2. Background weather refresh worker
        val weatherHours = prefs.backgroundWeatherInterval.hours
        if (prefs.autoWeatherEnabled && weatherHours != null) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val weatherReq = PeriodicWorkRequestBuilder<WeatherRefreshWorker>(weatherHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_WEATHER_REFRESH,
                ExistingPeriodicWorkPolicy.UPDATE,
                weatherReq
            )
        } else {
            wm.cancelUniqueWork(WORK_WEATHER_REFRESH)
        }

        // 3. Automatic local backup worker
        if (prefs.autoBackupEnabled && !prefs.autoBackupTreeUri.isNullOrBlank()) {
            val constraints = Constraints.Builder()
                .setRequiresCharging(prefs.autoBackupRequireCharging)
                .setRequiresStorageNotLow(true)
                .build()
            val initialDelayMin = computeInitialDelayMinutes(prefs.autoBackupHour, prefs.autoBackupMinute)
            val backupReq = PeriodicWorkRequestBuilder<AutoBackupWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(initialDelayMin, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_AUTO_BACKUP,
                ExistingPeriodicWorkPolicy.UPDATE,
                backupReq
            )
        } else {
            wm.cancelUniqueWork(WORK_AUTO_BACKUP)
        }
    }

    fun computeInitialDelayMinutes(targetHour: Int, targetMinute: Int): Long {
        val now = LocalDateTime.now()
        var next = now.with(LocalTime.of(targetHour.coerceIn(0, 23), targetMinute.coerceIn(0, 59)))
        if (!next.isAfter(now)) {
            next = next.plusDays(1)
        }
        return Duration.between(now, next).toMinutes().coerceAtLeast(1L)
    }
}
