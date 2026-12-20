package com.attire.wardrobe.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.attire.wardrobe.AttireApplication
import com.attire.wardrobe.widgets.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == ACTION_REGENERATE_TODAY) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val container = (context.applicationContext as AttireApplication).container
                    val prefs = container.appearancePreferencesRepository.preferencesFlow.first()
                    val outcome = container.dailyPreparationCoordinator.prepareForDate(
                        forceRegenerateIfEngineRecommended = true
                    )
                    WidgetUpdater.refreshAll(context.applicationContext)
                    if (outcome.outfitSummary != null && prefs.morningReminderEnabled) {
                        AttireNotificationManager(context.applicationContext).postMorningOutfitNotification(
                            garmentSummary = outcome.outfitSummary,
                            weatherNote = outcome.weatherNote,
                            privacyMode = prefs.notificationPrivacyMode
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REGENERATE_TODAY = "com.attire.wardrobe.ACTION_REGENERATE_TODAY"
    }
}
