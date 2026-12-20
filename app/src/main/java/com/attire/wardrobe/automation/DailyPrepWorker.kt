package com.attire.wardrobe.automation

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.attire.wardrobe.AttireApplication
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.notifications.AttireNotificationManager
import com.attire.wardrobe.widgets.WidgetUpdater
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime

class DailyPrepWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as AttireApplication).container
        val prefs = container.appearancePreferencesRepository.preferencesFlow.first()
        val today = LocalDate.now()
        val todayIso = today.toString()
        val dayOfWeekStr = today.dayOfWeek.value.toString()
        val allowedWeekdays = prefs.reminderWeekdaysCsv.split(',').map { it.trim() }.toSet()
        val notifManager = AttireNotificationManager(applicationContext)

        if (prefs.autoPrepEnabled) {
            val outcome = container.dailyPreparationCoordinator.prepareForDate(todayIso)
            WidgetUpdater.refreshAll(applicationContext)
            if (prefs.morningReminderEnabled && dayOfWeekStr in allowedWeekdays) {
                if (outcome.outfitSummary != null) {
                    notifManager.postMorningOutfitNotification(
                        garmentSummary = outcome.outfitSummary,
                        weatherNote = outcome.weatherNote,
                        privacyMode = prefs.notificationPrivacyMode
                    )
                } else if (prefs.morningNotifyEvenIfNoOutfit && outcome.diagnostic != null) {
                    notifManager.postMorningOutfitNotification(
                        garmentSummary = outcome.diagnostic,
                        weatherNote = null,
                        privacyMode = prefs.notificationPrivacyMode
                    )
                }
            }
        } else if (prefs.morningReminderEnabled && dayOfWeekStr in allowedWeekdays) {
            val selected = container.selectedOutfitRepository.getForDateAndSegment(todayIso, prefs.lastSegment)
            if (selected != null) {
                notifManager.postMorningOutfitNotification(
                    garmentSummary = selected.outfit.items.joinToString(" · ") { it.displayNameSnapshot },
                    weatherNote = null,
                    privacyMode = prefs.notificationPrivacyMode
                )
            } else if (prefs.morningNotifyEvenIfNoOutfit) {
                notifManager.postMorningOutfitNotification(
                    garmentSummary = "Open Attire to generate today's outfit.",
                    weatherNote = null,
                    privacyMode = prefs.notificationPrivacyMode
                )
            }
        }

        val nowTime = LocalTime.now()

        // Evening planning reminder for tomorrow (suppress if tomorrow already has a plan)
        if (prefs.eveningPlanningReminderEnabled &&
            dayOfWeekStr in allowedWeekdays &&
            nowTime.hour >= prefs.eveningPlanningHour
        ) {
            val tomorrowIso = today.plusDays(1).toString()
            val tomorrowPlans = container.outfitPlanRepository.observeUpcoming(tomorrowIso).first()
                .filter { it.localDateIso == tomorrowIso }
            if (tomorrowPlans.isEmpty()) {
                notifManager.postEveningPlanningReminder(prefs.notificationPrivacyMode)
            }
        }

        // Optional wear confirmation reminder (only if unconfirmed selection exists)
        if (prefs.wearConfirmReminderEnabled &&
            dayOfWeekStr in allowedWeekdays &&
            nowTime.hour >= prefs.wearConfirmHour
        ) {
            val wornToday = container.wearHistoryRepository.observeRecordsForDate(todayIso).first()
            if (wornToday.isEmpty()) {
                val sel = container.selectedOutfitRepository.getForDateAndSegment(todayIso, prefs.lastSegment)
                if (sel != null) {
                    notifManager.postWearConfirmationReminder(
                        privacyMode = prefs.notificationPrivacyMode,
                        summary = sel.outfit.items.joinToString(" · ") { it.displayNameSnapshot }
                    )
                }
            }
        }

        // Optional laundry return reminder (grouped summary, never auto-marks Available)
        if (prefs.laundryReminderEnabled) {
            val activeGarments = container.wardrobeRepository.observeActiveGarmentsWithPhotos().first()
            val laundryIds = activeGarments
                .filter {
                    it.garment.availability == GarmentAvailability.LAUNDRY ||
                        it.garment.availability == GarmentAvailability.DRY_CLEANING
                }
                .map { it.garment.id }
                .toSet()

            val openEvents = container.laundryRepository.observeAllEvents().first()
                .filter { it.garmentId in laundryIds && it.actualReturnTimestampEpochMs == null }
                .distinctBy { it.garmentId }

            var expectedToday = 0
            var overdue = 0
            for (ev in openEvents) {
                val expectedDate = ev.expectedReturnDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: continue
                when {
                    expectedDate.isEqual(today) -> expectedToday++
                    expectedDate.isBefore(today) -> overdue++
                }
            }
            if (expectedToday > 0 || overdue > 0) {
                notifManager.postLaundryReminder(expectedToday, overdue)
            }
        }

        return Result.success()
    }
}
