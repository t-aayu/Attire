package com.attire.wardrobe.feature.settings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.BuildConfig
import com.attire.wardrobe.core.common.AppVersionInfo
import com.attire.wardrobe.core.model.BackgroundWeatherInterval
import com.attire.wardrobe.core.model.NotificationPrivacyMode
import com.attire.wardrobe.core.model.WidgetPrivacyMode
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.notifications.AttireNotificationManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationAndNotificationsScreen(
    preferences: AppearancePreferences,
    onBack: () -> Unit,
    onSetAutoPrep: (Boolean, Int, Int) -> Unit,
    onRunPrepCatchUpNow: () -> Unit,
    onSetMorningReminder: (Boolean) -> Unit,
    onSetEveningReminder: (Boolean) -> Unit,
    onSetWearConfirmReminder: (Boolean) -> Unit,
    onSetLaundryReminder: (Boolean) -> Unit,
    onSetBackupFailureNotification: (Boolean) -> Unit,
    onSetNotificationPrivacy: (NotificationPrivacyMode) -> Unit,
    onToggleWeekday: (Int) -> Unit,
    onSetBackgroundWeatherInterval: (BackgroundWeatherInterval) -> Unit,
    onSetWidgetPrivacyMode: (WidgetPrivacyMode) -> Unit,
    onRefreshWidgetsNow: () -> Unit
) {
    val context = LocalContext.current
    val notifMgr = remember(context) { AttireNotificationManager(context) }
    var hasNotifPermission by remember { mutableStateOf(notifMgr.hasNotificationPermission()) }
    var pendingEnableAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showPermissionRationale by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || notifMgr.hasNotificationPermission()
        if (hasNotifPermission) {
            pendingEnableAction?.invoke()
        }
        pendingEnableAction = null
    }

    fun requestNotifPermissionThen(enable: () -> Unit) {
        if (notifMgr.hasNotificationPermission()) {
            enable()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingEnableAction = enable
            showPermissionRationale = true
        } else {
            enable()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Automation, Reminders & Widgets") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Daily Outfit Preparation", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Automatic daily preparation", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Prepares an outfit around ${"%02d:%02d".format(preferences.autoPrepHour, preferences.autoPrepMinute)} (WorkManager; never overwrites manual selections or plans)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.autoPrepEnabled,
                    onCheckedChange = { enabled ->
                        onSetAutoPrep(enabled, preferences.autoPrepHour, preferences.autoPrepMinute)
                    }
                )
            }
            preferences.lastAutoPrepStatus?.let { status ->
                Text(
                    text = "Last status (${preferences.lastAutoPrepDateIso ?: "—"}): $status",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onRunPrepCatchUpNow, modifier = Modifier.fillMaxWidth()) {
                Text("Run Outfit Preparation Now")
            }

            HorizontalDivider()

            Text("Notifications", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (!hasNotifPermission) {
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Notification permission is currently disabled.", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                OutlinedButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                    Text("Allow Notifications")
                                }
                            }
                            TextButton(onClick = {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            }) {
                                Text("System Settings")
                            }
                        }
                    }
                }
            }

            ToggleRow(
                title = "Morning outfit reminder",
                subtitle = "Preferred time ${"%02d:%02d".format(preferences.morningReminderHour, preferences.morningReminderMinute)}",
                checked = preferences.morningReminderEnabled,
                onCheckedChange = { on -> if (on) requestNotifPermissionThen { onSetMorningReminder(true) } else onSetMorningReminder(false) }
            )
            ToggleRow(
                title = "Evening planning reminder",
                subtitle = "Reminds at ${"%02d:%02d".format(preferences.eveningPlanningHour, preferences.eveningPlanningMinute)} if tomorrow is unplanned",
                checked = preferences.eveningPlanningReminderEnabled,
                onCheckedChange = { on -> if (on) requestNotifPermissionThen { onSetEveningReminder(true) } else onSetEveningReminder(false) }
            )
            ToggleRow(
                title = "Wear confirmation reminder",
                subtitle = "Optional prompt around ${"%02d:%02d".format(preferences.wearConfirmHour, preferences.wearConfirmMinute)} when unconfirmed",
                checked = preferences.wearConfirmReminderEnabled,
                onCheckedChange = { on -> if (on) requestNotifPermissionThen { onSetWearConfirmReminder(true) } else onSetWearConfirmReminder(false) }
            )
            ToggleRow(
                title = "Laundry return reminders",
                subtitle = "Grouped reminder for garments expected back today or overdue",
                checked = preferences.laundryReminderEnabled,
                onCheckedChange = { on -> if (on) requestNotifPermissionThen { onSetLaundryReminder(true) } else onSetLaundryReminder(false) }
            )
            ToggleRow(
                title = "Backup failure alerts",
                subtitle = "Notify if an automatic backup cannot complete",
                checked = preferences.backupFailureNotificationEnabled,
                onCheckedChange = onSetBackupFailureNotification
            )

            Text("Active reminder days", style = MaterialTheme.typography.labelLarge)
            val activeDays = preferences.reminderWeekdaysCsv.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
            val dayLabels = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                dayLabels.forEach { (num, label) ->
                    FilterChip(
                        selected = num in activeDays,
                        onClick = { onToggleWeekday(num) },
                        label = { Text(label) }
                    )
                }
            }

            Text("Notification privacy", style = MaterialTheme.typography.labelLarge)
            NotificationPrivacyMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetNotificationPrivacy(mode) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = preferences.notificationPrivacyMode == mode, onClick = { onSetNotificationPrivacy(mode) })
                    Text(mode.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
            }

            HorizontalDivider()

            Text("Scheduled Weather Refresh", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            BackgroundWeatherInterval.entries.forEach { interval ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetBackgroundWeatherInterval(interval) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = preferences.backgroundWeatherInterval == interval, onClick = { onSetBackgroundWeatherInterval(interval) })
                    Text(interval.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
            }
            preferences.lastBackgroundWeatherError?.let { err ->
                Text("Last weather warning: $err", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }

            HorizontalDivider()

            Text("Home Screen Widgets", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            WidgetPrivacyMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetWidgetPrivacyMode(mode) }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = preferences.widgetPrivacyMode == mode, onClick = { onSetWidgetPrivacyMode(mode) })
                    Text(mode.displayName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
            }
            OutlinedButton(onClick = onRefreshWidgetsNow, modifier = Modifier.fillMaxWidth()) {
                Text("Refresh Home Screen Widgets")
            }

            HorizontalDivider()

            Text("Diagnostics", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(
                text = buildString {
                    appendLine("App version: v${BuildConfig.VERSION_NAME}")
                    appendLine("Database schema: v6 • Rule pack: v${AppVersionInfo.RULEBOOK_VERSION}")
                    appendLine("Notification permission: ${if (hasNotifPermission) "Granted" else "Not granted"}")
                    appendLine("Auto preparation: ${if (preferences.autoPrepEnabled) "Enabled" else "Disabled"}")
                    appendLine("Auto backup destination: ${preferences.autoBackupFolderLabel ?: "Not configured"}")
                    append("Weather status: ${preferences.weatherConnectionStatus.displayName}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showPermissionRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AlertDialog(
            onDismissRequest = {
                showPermissionRationale = false
                pendingEnableAction = null
            },
            title = { Text("Enable Notifications?") },
            text = { Text("Attire uses notifications only for optional local outfit, planning, wear, laundry, and backup alerts.") },
            confirmButton = {
                Button(onClick = {
                    showPermissionRationale = false
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermissionRationale = false
                    pendingEnableAction = null
                }) { Text("Not now") }
            }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
