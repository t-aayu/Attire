package com.attire.wardrobe.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.attire.wardrobe.MainActivity
import com.attire.wardrobe.R
import com.attire.wardrobe.core.model.NotificationPrivacyMode

object AttireNotificationChannels {
    const val DAILY_OUTFIT = "attire_daily_outfit"
    const val OUTFIT_PLANNING = "attire_outfit_planning"
    const val WEAR_REMINDERS = "attire_wear_reminders"
    const val LAUNDRY = "attire_laundry"
    const val BACKUP_STATUS = "attire_backup_status"
}

object AttireNotificationIds {
    const val MORNING_OUTFIT = 4001
    const val EVENING_PLANNING = 4002
    const val WEAR_CONFIRM = 4003
    const val LAUNDRY_RETURN = 4004
    const val BACKUP_FAILURE = 4005
}

class AttireNotificationManager(private val context: Context) {

    fun ensureChannels() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channels = listOf(
            NotificationChannel(
                AttireNotificationChannels.DAILY_OUTFIT,
                "Daily outfit recommendations",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Morning outfit preparation and reminders" },
            NotificationChannel(
                AttireNotificationChannels.OUTFIT_PLANNING,
                "Outfit planning",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Evening reminders to plan tomorrow's outfit" },
            NotificationChannel(
                AttireNotificationChannels.WEAR_REMINDERS,
                "Wear reminders",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Optional reminders to confirm worn outfits" },
            NotificationChannel(
                AttireNotificationChannels.LAUNDRY,
                "Laundry & dry cleaning",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Expected return and overdue laundry reminders" },
            NotificationChannel(
                AttireNotificationChannels.BACKUP_STATUS,
                "Backup and restore",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Automatic backup failure alerts" }
        )
        nm.createNotificationChannels(channels)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun postMorningOutfitNotification(
        garmentSummary: String,
        weatherNote: String?,
        privacyMode: NotificationPrivacyMode
    ) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val viewIntent = MainActivity.launchIntent(context, MainActivity.EXTRA_TARGET_TODAY)
        val viewPending = PendingIntent.getActivity(
            context, 101, viewIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val regenIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_REGENERATE_TODAY
        }
        val regenPending = PendingIntent.getBroadcast(
            context, 102, regenIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isGeneric = privacyMode == NotificationPrivacyMode.GENERIC_ONLY
        val title = if (isGeneric) "Attire" else "Today's outfit is ready"
        val body = if (isGeneric) {
            "Your outfit recommendation is ready."
        } else {
            listOfNotNull(garmentSummary, weatherNote).joinToString("\n")
        }

        val builder = NotificationCompat.Builder(context, AttireNotificationChannels.DAILY_OUTFIT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setVisibility(
                if (isGeneric) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC
            )
            .setContentIntent(viewPending)
            .setAutoCancel(true)
            .addAction(0, "View outfit", viewPending)

        if (!isGeneric) {
            builder.addAction(0, "Regenerate", regenPending)
        }

        safeNotify(AttireNotificationIds.MORNING_OUTFIT, builder.build())
    }

    fun postEveningPlanningReminder(privacyMode: NotificationPrivacyMode) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val intent = MainActivity.launchIntent(context, MainActivity.EXTRA_TARGET_PLANNER)
        val pending = PendingIntent.getActivity(
            context, 103, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (privacyMode == NotificationPrivacyMode.GENERIC_ONLY) {
            "Open Attire to review tomorrow's schedule."
        } else {
            "Tap to plan tomorrow's outfit in Attire."
        }
        val notif = NotificationCompat.Builder(context, AttireNotificationChannels.OUTFIT_PLANNING)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Plan tomorrow's outfit")
            .setContentText(body)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        safeNotify(AttireNotificationIds.EVENING_PLANNING, notif)
    }

    fun postWearConfirmationReminder(privacyMode: NotificationPrivacyMode, summary: String?) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val intent = MainActivity.launchIntent(context, MainActivity.EXTRA_TARGET_TODAY)
        val pending = PendingIntent.getActivity(
            context, 104, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = if (privacyMode == NotificationPrivacyMode.GENERIC_ONLY || summary.isNullOrBlank()) {
            "Confirm today's worn outfit when convenient."
        } else {
            "Did you wear: $summary?"
        }
        val notif = NotificationCompat.Builder(context, AttireNotificationChannels.WEAR_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Confirm today's outfit")
            .setContentText(body)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        safeNotify(AttireNotificationIds.WEAR_CONFIRM, notif)
    }

    fun postLaundryReminder(expectedTodayCount: Int, overdueCount: Int) {
        if (!hasNotificationPermission() || (expectedTodayCount == 0 && overdueCount == 0)) return
        ensureChannels()
        val intent = MainActivity.launchIntent(context, MainActivity.EXTRA_TARGET_LAUNDRY)
        val pending = PendingIntent.getActivity(
            context, 105, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val message = buildString {
            if (expectedTodayCount > 0) append("$expectedTodayCount garment(s) expected back today")
            if (expectedTodayCount > 0 && overdueCount > 0) append(" • ")
            if (overdueCount > 0) append("$overdueCount overdue")
        }
        val notif = NotificationCompat.Builder(context, AttireNotificationChannels.LAUNDRY)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Laundry & dry cleaning")
            .setContentText(message)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        safeNotify(AttireNotificationIds.LAUNDRY_RETURN, notif)
    }

    fun postBackupFailureNotification(reason: String) {
        if (!hasNotificationPermission()) return
        ensureChannels()
        val intent = MainActivity.launchIntent(context, MainActivity.EXTRA_TARGET_BACKUP)
        val pending = PendingIntent.getActivity(
            context, 106, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, AttireNotificationChannels.BACKUP_STATUS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Automatic backup needs attention")
            .setContentText(reason)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        safeNotify(AttireNotificationIds.BACKUP_FAILURE, notif)
    }

    private fun safeNotify(id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun cancelWearConfirmationReminder() {
        NotificationManagerCompat.from(context).cancel(AttireNotificationIds.WEAR_CONFIRM)
    }
}
