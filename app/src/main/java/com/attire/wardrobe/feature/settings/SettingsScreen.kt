package com.attire.wardrobe.feature.settings

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.BuildConfig
import com.attire.wardrobe.core.common.AppVersionInfo
import com.attire.wardrobe.core.model.ColdTolerance
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.RotationPreferenceMode
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.core.preferences.ThemeMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppearancePreferences,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onSelectStyleProfile: (StyleProfile) -> Unit,
    onSelectColdTolerance: (ColdTolerance) -> Unit,
    onOpenWeatherSettings: () -> Unit,
    preferenceFeedback: List<OutfitFeedback> = emptyList(),
    blockedPairings: List<OutfitFeedback> = emptyList(),
    onSelectRotationMode: (RotationPreferenceMode) -> Unit = {},
    onTogglePreferenceLearning: (Boolean) -> Unit = {},
    onTogglePostWearPrompt: (Boolean) -> Unit = {},
    onDeleteFeedback: (String) -> Unit = {},
    onResetLearnedPreferences: () -> Unit = {},
    onOpenAutomationSettings: () -> Unit = {},
    onOpenBackupRestore: () -> Unit = {},
    onOpenInsights: () -> Unit = {},
    onOpenRuleManagement: () -> Unit = {},
    onOpenTravel: () -> Unit = {},
    onOpenAppHealth: () -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onUpdateReusabilityConfig: (com.attire.wardrobe.core.model.ReusabilityConfig) -> Unit = {},
    onConvertLegacyWaistcoats: () -> Unit = {},
    onSetAskDailyOutfitQuestions: (Boolean) -> Unit = {},
    onSetDefaultLayeringPreference: (com.attire.wardrobe.core.model.LayeringPreference) -> Unit = {},
    onUpdateWeatherLayerPreferences: (com.attire.wardrobe.core.model.WeatherLayerPreferences) -> Unit = {},
    onSelectRecommendationStyle: (com.attire.wardrobe.domain.compatibility.RecommendationStyle) -> Unit = {},
    onOpenRulebook: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showBlocksDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Column {
            ThemeMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectThemeMode(mode) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = preferences.themeMode == mode,
                        onClick = { onSelectThemeMode(mode) }
                    )
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDynamicColor(!preferences.useDynamicColor) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
                    Text(
                        text = "Material Dynamic Colour",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Adapt palette from system wallpaper",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.useDynamicColor,
                    onCheckedChange = onToggleDynamicColor
                )
            }
        }

        HorizontalDivider()

        Text(
            text = "Default Style Profile",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Column {
            StyleProfile.entries.forEach { profile ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectStyleProfile(profile) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = preferences.defaultStyleProfile == profile,
                        onClick = { onSelectStyleProfile(profile) }
                    )
                    Column(modifier = Modifier.padding(start = 8.dp)) {
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = profile.description,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        HorizontalDivider()

        Text(
            text = "Cold Tolerance",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Column {
            ColdTolerance.entries.forEach { tolerance ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectColdTolerance(tolerance) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = preferences.coldTolerance == tolerance,
                        onClick = { onSelectColdTolerance(tolerance) }
                    )
                    Text(
                        text = tolerance.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenWeatherSettings)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Weather Settings (WeatherAPI.com)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "API key, saved locations, refresh interval • ${preferences.weatherConnectionStatus.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAutomationSettings)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Automation, Reminders & Widgets",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Daily prep, notifications, background weather, widget privacy & diagnostics",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenBackupRestore)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Backup & Restore",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Encrypted .attirebackup export, automatic backups, merge & replace restore",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenInsights)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Wardrobe Insights & Coverage",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Utilisation, most/underused garments, colour distribution & gap analysis",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenTravel)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Travel & Packing Companion",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Trip itineraries, packing checklists & active trip wardrobe scope",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenRuleManagement)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Fashion Rulebook & Preferences",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Inspect Rulebook v1.0 (R01–R40), soft rule toggles & matrix overrides",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAppHealth)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Application Health & Maintenance",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Storage, photo integrity, schedules & sanitised diagnostic report",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenAbout)
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "About Attire & Migration Guide",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Privacy, WeatherAPI attribution, licences & device migration steps",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider()

        Text(
            text = "Garment Reusability & Layering",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        val reuseConfig = preferences.toReusabilityConfig()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Enable wear-limit evaluation", style = MaterialTheme.typography.bodyMedium)
            androidx.compose.material3.Switch(
                checked = reuseConfig.enabled,
                onCheckedChange = { onUpdateReusabilityConfig(reuseConfig.copy(enabled = it)) }
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Overcoat removed indoors", style = MaterialTheme.typography.bodyMedium)
            androidx.compose.material3.Switch(
                checked = reuseConfig.overcoatRemovedIndoors,
                onCheckedChange = { onUpdateReusabilityConfig(reuseConfig.copy(overcoatRemovedIndoors = it)) }
            )
        }
        androidx.compose.material3.OutlinedButton(
            onClick = onConvertLegacyWaistcoats,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Convert Legacy Waistcoats to Nehru Jacket")
        }

        HorizontalDivider()

        Text(
            text = "Weather & Layering Preferences",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Ask daily outfit questions before generation",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            androidx.compose.material3.Switch(
                checked = preferences.askDailyOutfitQuestions,
                onCheckedChange = onSetAskDailyOutfitQuestions
            )
        }
        Text("Default layering preference", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.attire.wardrobe.core.model.LayeringPreference.entries.forEach { lp ->
                FilterChip(
                    selected = preferences.defaultLayeringPreference == lp,
                    onClick = { onSetDefaultLayeringPreference(lp) },
                    label = { Text(lp.displayName) }
                )
            }
        }
        Text("Recommendation Style", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.attire.wardrobe.domain.compatibility.RecommendationStyle.entries.forEach { style ->
                FilterChip(
                    selected = preferences.recommendationStyle == style,
                    onClick = { onSelectRecommendationStyle(style) },
                    label = { Text(style.displayName) }
                )
            }
        }
        Text(
            text = preferences.recommendationStyle.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = { onOpenRulebook(null) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Attire Rulebook (Fashion & Outfit Rules)")
        }
        val wlPrefs = preferences.toWeatherLayerPreferences()
        Text("Sweater (< 12°C)", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.attire.wardrobe.core.model.LayerRuleMode.entries.forEach { mode ->
                FilterChip(
                    selected = wlPrefs.sweaterRule == mode,
                    onClick = { onUpdateWeatherLayerPreferences(wlPrefs.copy(sweaterRule = mode)) },
                    label = { Text(mode.displayName) }
                )
            }
        }
        Text("Upper Thermal (< 8°C)", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.attire.wardrobe.core.model.LayerRuleMode.entries.forEach { mode ->
                FilterChip(
                    selected = wlPrefs.upperThermalRule == mode,
                    onClick = { onUpdateWeatherLayerPreferences(wlPrefs.copy(upperThermalRule = mode)) },
                    label = { Text(mode.displayName) }
                )
            }
        }
        Text("Overcoat (< 5°C outdoors)", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            com.attire.wardrobe.core.model.LayerRuleMode.entries.forEach { mode ->
                FilterChip(
                    selected = wlPrefs.overcoatRule == mode,
                    onClick = { onUpdateWeatherLayerPreferences(wlPrefs.copy(overcoatRule = mode)) },
                    label = { Text(mode.displayName) }
                )
            }
        }

        HorizontalDivider()

        Text(
            text = "Wardrobe Rotation",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Column {
            RotationPreferenceMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectRotationMode(mode) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = preferences.rotationMode == mode,
                        onClick = { onSelectRotationMode(mode) }
                    )
                    Text(
                        text = mode.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
        }

        HorizontalDivider()

        Text(
            text = "Personalisation & Daily Workflow",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Preference Learning", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Adjust recommendations from likes and dislikes",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.preferenceLearningEnabled,
                onCheckedChange = onTogglePreferenceLearning
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Post-wear Availability Prompt", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Ask whether worn garments should go to laundry",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.postWearPromptEnabled,
                onCheckedChange = onTogglePostWearPrompt
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = { showFeedbackDialog = true }, modifier = Modifier.weight(1f)) {
                Text("Feedback (${preferenceFeedback.size})")
            }
            OutlinedButton(onClick = { showBlocksDialog = true }, modifier = Modifier.weight(1f)) {
                Text("Blocked (${blockedPairings.size})")
            }
        }
        OutlinedButton(onClick = { showResetConfirm = true }, modifier = Modifier.fillMaxWidth()) {
            Text("Reset Learned Preferences")
        }

        HorizontalDivider()

        Text(
            text = "Application Info",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Attire v${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = AppVersionInfo.PHASE_STATUS,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Rulebook baseline: v${AppVersionInfo.RULEBOOK_VERSION}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Offline-first: core wardrobe, rotation, and recommendations run on-device; optional internet access is limited to WeatherAPI.com.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showFeedbackDialog) {
        AlertDialog(
            onDismissRequest = { showFeedbackDialog = false },
            title = { Text("Recorded Outfit Feedback") },
            text = {
                if (preferenceFeedback.isEmpty()) {
                    Text("No feedback recorded yet.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        preferenceFeedback.take(15).forEach { fb ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${fb.type.code}${fb.reason?.let { " • ${it.displayName}" }.orEmpty()}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onDeleteFeedback(fb.id) }) { Text("Remove") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFeedbackDialog = false }) { Text("Close") }
            }
        )
    }

    if (showBlocksDialog) {
        AlertDialog(
            onDismissRequest = { showBlocksDialog = false },
            title = { Text("Blocked Garment Pairings") },
            text = {
                if (blockedPairings.isEmpty()) {
                    Text("No blocked pairings.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        blockedPairings.forEach { fb ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = fb.targetKey,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onDeleteFeedback(fb.id) }) { Text("Unblock") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBlocksDialog = false }) { Text("Close") }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Learned Preferences?") },
            text = {
                Text("This clears liked/disliked outfit feedback. Your wardrobe, wear history, favourite outfits, and explicitly blocked pairings will NOT be deleted.")
            },
            confirmButton = {
                Button(onClick = {
                    onResetLearnedPreferences()
                    showResetConfirm = false
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
