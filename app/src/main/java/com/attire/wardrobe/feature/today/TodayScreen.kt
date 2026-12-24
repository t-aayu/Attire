package com.attire.wardrobe.feature.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.AttireBrandColors
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.design.LocalPhotoImage
import com.attire.wardrobe.core.design.categoryIcon
import com.attire.wardrobe.core.model.DailyThermalPreference
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ExposureLevel
import com.attire.wardrobe.core.model.FeedbackReason
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.LayeringPreference
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.StyleProfile
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WeatherCacheFreshness
import com.attire.wardrobe.core.model.WeatherLocation
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.domain.compatibility.RankedOutfit
import com.attire.wardrobe.domain.compatibility.RulebookCatalog
import com.attire.wardrobe.domain.outfit.SwapOption

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: TodayUiState,
    photoStorageManager: PhotoStorageManager,
    onSelectDate: (Boolean) -> Unit,
    onSelectSegment: (TimeSegment) -> Unit,
    onSelectLocation: (WeatherLocation) -> Unit,
    onRefreshWeather: () -> Unit,
    onSelectTemplate: (DressCodeTemplate) -> Unit,
    onSelectStyleProfile: (StyleProfile) -> Unit,
    onSetWeather: (Double?, Boolean, Boolean, ExposureLevel) -> Unit,
    onUseAutomaticWeather: () -> Unit,
    onIgnoreWeather: () -> Unit,
    onGenerateOutfit: (Boolean) -> Unit,
    onSelectAlternative: (RankedOutfit) -> Unit,
    onToggleLock: (String) -> Unit,
    onClearLocksAndExclusions: () -> Unit,
    onOpenSwap: (OutfitSlotRole) -> Unit,
    onCloseSwap: () -> Unit,
    onApplySwap: (OutfitSlotRole, Garment) -> Unit,
    onUseThisOutfit: () -> Unit,
    onOpenGarmentDetails: (String) -> Unit,
    onAddGarment: () -> Unit,
    onOpenWardrobe: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenManualBuilder: () -> Unit,
    onOpenWeatherSettings: () -> Unit,
    onConfirmAsWorn: (Outfit, String, TimeSegment, String?, String?) -> Unit = { _, _, _, _, _ -> },
    onUndoWearConfirmation: () -> Unit = {},
    onApplyPostWearAvailability: (List<String>, GarmentAvailability) -> Unit = { _, _ -> },
    onDismissPostWear: () -> Unit = {},
    onSaveFavouriteOutfit: (String, String?) -> Unit = { _, _ -> },
    onRecordFeedback: (FeedbackType, FeedbackReason?, String?) -> Unit = { _, _, _ -> },
    onBlockPairing: (String, String) -> Unit = { _, _ -> },
    onOpenHistory: () -> Unit = {},
    onOpenFavouriteOutfits: () -> Unit = {},
    onOpenQuickOutfitCheck: () -> Unit = {},
    onDismissQuickOutfitCheck: () -> Unit = {},
    onApplyQuickOutfitCheck: (DailyThermalPreference, ExposureLevel, TimeSegment, LayeringPreference, SeasonalClassification?, Boolean) -> Unit = { _, _, _, _, _, _ -> },
    onGenerateActionTapped: () -> Unit = { onGenerateOutfit(false) },
    onApplyProposedAdjustment: () -> Unit = {},
    onKeepOriginalFromProposal: () -> Unit = {},
    onRegenerateFromProposal: () -> Unit = {},
    onShowLessPreferredCombinations: () -> Unit = {},
    onOpenRulebook: (String?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showTemplateSheet by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showWeatherDetailsSheet by remember { mutableStateOf(false) }
    var pendingLinkedSwap by remember { mutableStateOf<Pair<OutfitSlotRole, SwapOption>?>(null) }
    var showConfirmWearDialog by remember { mutableStateOf(false) }
    var showSaveFavDialog by remember { mutableStateOf(false) }
    var showDislikeDialog by remember { mutableStateOf(false) }
    var showBlockPairDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Compact Date, Dress Code & Weather Context Strip
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = !uiState.isTomorrow,
                onClick = { onSelectDate(false) },
                label = { Text("Today") }
            )
            FilterChip(
                selected = uiState.isTomorrow,
                onClick = { onSelectDate(true) },
                label = { Text("Tomorrow") }
            )
            AssistChip(
                onClick = { showTemplateSheet = true },
                label = { Text(uiState.activeTemplate.name) },
                leadingIcon = { Icon(Icons.Outlined.Style, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            AssistChip(
                onClick = { showWeatherDetailsSheet = true },
                label = {
                    val temp = uiState.weather?.effectiveTempC
                    Text(if (temp != null) "${temp.toInt()}°C" else "Weather: Set")
                },
                leadingIcon = {
                    Icon(
                        weatherConditionIcon(uiState.weather?.conditionCode),
                        contentDescription = "Weather details",
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }

        // Compact Weather Summary Card
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showWeatherDetailsSheet = true },
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = weatherConditionIcon(uiState.weather?.conditionCode),
                            contentDescription = uiState.weather?.conditionText ?: "Weather",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        val locLabel = uiState.activeLocation?.name ?: "Weather not configured"
                        val summary = when {
                            uiState.isWeatherIgnored -> "$locLabel • Weather ignored"
                            uiState.weather?.isKnown == true -> {
                                val w = uiState.weather
                                val range = if (w.minTempC != null && w.maxTempC != null) {
                                    "${w.minTempC.toInt()}–${w.maxTempC.toInt()}°C"
                                } else {
                                    "${w.effectiveTempC?.toInt()}°C"
                                }
                                "$locLabel • $range (${uiState.segment.displayName})"
                            }
                            !uiState.hasApiKey -> "Automatic weather not configured"
                            else -> "$locLabel • Tap to enter weather"
                        }
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!uiState.hasApiKey && uiState.weather == null) {
                        TextButton(onClick = onOpenWeatherSettings) {
                            Text("Set up")
                        }
                    } else {
                        IconButton(onClick = onRefreshWeather, enabled = !uiState.isRefreshingWeather) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather", modifier = Modifier.size(18.dp))
                        }
                    }
                }
                if (uiState.isRefreshingWeather) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (uiState.weatherChangedSinceSelection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Forecast changed since this outfit was selected.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(onClick = { onGenerateOutfit(false) }) {
                            Text("Re-evaluate")
                        }
                    }
                }
                uiState.weatherErrorMessage?.let { err ->
                    Text(
                        text = if (uiState.weather != null) "Using cached forecast ($err)" else err,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (uiState.isGenerating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (uiState.activeGarmentCount == 0) {
            EmptyStateCard(
                icon = Icons.Outlined.Today,
                title = "Your wardrobe is empty",
                description = "Add shirts, trousers, blazers, suits, and shoes to generate your daily outfit.",
                footnote = "100% offline • Deterministic rulebook engine"
            )
            Button(onClick = onAddGarment, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add garment")
            }
            return@Column
        }

        // Saved outfit invalidation banner
        if (uiState.savedInvalidationReasons.isNotEmpty()) {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Your previously selected outfit needs attention",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    uiState.savedInvalidationReasons.forEach { reason ->
                        Text(
                            text = "• $reason",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    TextButton(onClick = { onGenerateOutfit(false) }) {
                        Text("Regenerate outfit")
                    }
                }
            }
        }

        uiState.statusMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    if (uiState.lastConfirmedWearRecordId != null && msg.startsWith("Marked as worn")) {
                        TextButton(onClick = onUndoWearConfirmation) {
                            Text("Undo")
                        }
                    }
                }
            }
        }

        if (uiState.confirmedWearRecordsForDate.isNotEmpty()) {
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Outfit worn (${uiState.confirmedWearRecordsForDate.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    uiState.confirmedWearRecordsForDate.forEach { rec ->
                        Text(
                            text = "${rec.segment.displayName}: ${rec.items.joinToString(", ") { it.displayNameSnapshot }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onOpenHistory) {
                        Text("View / Edit in History")
                    }
                }
            }
        }

        if (uiState.upcomingPlansForDate.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Planned for ${uiState.selectedDateIso}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    uiState.upcomingPlansForDate.forEach { plan ->
                        Text(
                            text = "${plan.segment.displayName} • ${plan.templateNameSnapshot ?: plan.templateId}: ${plan.items.joinToString(", ") { it.displayNameSnapshot }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Compact Today's Preferences row (Addendum §11)
        OutlinedCard(
            onClick = onOpenQuickOutfitCheck,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Today's Preferences",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "${uiState.dailyThermalPreference.displayName} · ${uiState.exposure.displayName} · ${uiState.segment.displayName} · ${uiState.layeringPreference.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onOpenQuickOutfitCheck) {
                    Text("Adjust")
                }
            }
        }

        val outfit = uiState.displayedOutfit
        if (outfit == null && uiState.diagnostics.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.AutoAwesome,
                title = "Ready to recommend for ${uiState.activeTemplate.name}",
                description = "Tap Quick Generate to use defaults, or Customise & Generate to answer 4 quick context questions.",
                footnote = "Profile: ${uiState.styleProfile.displayName}"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGenerateActionTapped,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Quick Generate")
                }
                OutlinedButton(
                    onClick = onOpenQuickOutfitCheck,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Customise & Generate")
                }
            }
            OutlinedButton(
                onClick = onOpenManualBuilder,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Build, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Build Manually")
            }
        } else if (outfit == null) {
            // No valid outfit diagnostics
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = "No valid outfit available",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    uiState.diagnostics.forEach { diag ->
                        val hr = RulebookCatalog.humanReadableDiagnostic(diag)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "• ${hr.title}: ${hr.message}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (hr.ruleId.isNotBlank() && hr.hasRuleEntry) {
                                Text(
                                    text = "Rule ${hr.ruleId} · View explanation",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 10.dp)
                                        .clickable { onOpenRulebook(hr.ruleId) }
                                )
                            }
                        }
                    }
                    if (uiState.hasOnlyLowConfidenceOutfits) {
                        OutlinedButton(
                            onClick = onShowLessPreferredCombinations,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Show less preferred combinations")
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(onClick = onOpenWardrobe, label = { Text("Open Wardrobe") })
                        AssistChip(onClick = { showTemplateSheet = true }, label = { Text("Change Dress Code") })
                        if (uiState.lockedGarmentIds.isNotEmpty() || uiState.excludedGarmentIds.isNotEmpty()) {
                            AssistChip(onClick = onClearLocksAndExclusions, label = { Text("Clear Locks") })
                        }
                        AssistChip(onClick = onOpenManualBuilder, label = { Text("Build Manually") })
                    }
                }
            }
        } else {
            // Primary Outfit Card
            val qualityLabel = when {
                !outfit.outfit.isCompliantWithTemplate -> "Manual override (check dress code)"
                else -> outfit.qualityBand.displayLabel
            }

            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = qualityLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${uiState.activeTemplate.name} • ${uiState.styleProfile.displayName}" +
                                    (uiState.resolvedSeason?.let { " • ${it.displayName}" } ?: ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (uiState.recommendedLayers.isNotEmpty() || uiState.requiredLayers.isNotEmpty()) {
                                val layerNames = (uiState.requiredLayers + uiState.recommendedLayers)
                                    .joinToString(", ") { it.displayName }
                                Text(
                                    text = "Suggested layers: $layerNames",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (uiState.appearanceReminders.isNotEmpty()) {
                                Text(
                                    text = "Reminders: ${uiState.appearanceReminders.joinToString(" · ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (uiState.isSavedSelection) {
                            Surface(
                                color = AttireBrandColors.ChampagneGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text("Selected", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    val orderedItems = outfit.outfit.items.sortedBy { slotDisplayOrder(it.role) }
                    orderedItems.forEach { item ->
                        OutfitItemRow(
                            item = item,
                            garmentWithPhotos = uiState.wardrobeById[item.garmentId],
                            photoStorageManager = photoStorageManager,
                            isLocked = item.garmentId in uiState.lockedGarmentIds,
                            onTapGarment = { onOpenGarmentDetails(item.garmentId) },
                            onToggleLock = { onToggleLock(item.garmentId) },
                            onSwap = { onOpenSwap(item.role) }
                        )
                    }

                    if (outfit.explanations.isNotEmpty()) {
                        HorizontalDivider()
                        var showScoreDetails by remember(outfit.outfit.fingerprint()) { mutableStateOf(false) }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Why this outfit?",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            outfit.explanations.forEach { reason ->
                                Text(
                                    text = "• $reason",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = if (showScoreDetails) "Hide recommendation details" else "View recommendation details",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clickable { showScoreDetails = !showScoreDetails }
                            )
                            if (showScoreDetails) {
                                val bd = outfit.componentScores
                                val weatherPart = bd.weather?.let { " · Weather ${it.toInt()}" } ?: ""
                                Text(
                                    text = "Overall match: ${outfit.totalScore.toInt()}/100 (${outfit.qualityBand.displayLabel}) · " +
                                        "Colour ${bd.colour.toInt()} · Pattern ${bd.patternAndStyle.toInt()}$weatherPart · " +
                                        "Rotation ${bd.rotation.toInt()} · Preference ${bd.preference.toInt()}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (outfit.warnings.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            outfit.warnings.forEach { warning ->
                                Text(
                                    text = "Note: $warning",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Primary actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showConfirmWearDialog = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Wore this today")
                }
                OutlinedButton(
                    onClick = onUseThisOutfit,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (uiState.isSavedSelection) "Selected" else "Use This Outfit")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onGenerateOutfit(true) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Regenerate")
                }
                OutlinedButton(
                    onClick = onOpenManualBuilder,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Build Manually")
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { onRecordFeedback(FeedbackType.LIKE, null, null) },
                    label = { Text("Like") },
                    leadingIcon = { Icon(Icons.Outlined.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { showDislikeDialog = true },
                    label = { Text("Dislike") },
                    leadingIcon = { Icon(Icons.Outlined.ThumbDown, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { showSaveFavDialog = true },
                    label = { Text("Save Favourite") },
                    leadingIcon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = onOpenFavouriteOutfits,
                    label = { Text("Favourites") }
                )
                if (outfit.outfit.items.size >= 2) {
                    AssistChip(
                        onClick = { showBlockPairDialog = true },
                        label = { Text("Block Pair") },
                        leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (uiState.lockedGarmentIds.isNotEmpty() || uiState.excludedGarmentIds.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearLocksAndExclusions,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Clear Locks")
                    }
                }
            }

            // Alternative outfits
            if (uiState.alternatives.isNotEmpty()) {
                Text(
                    text = "Alternatives (${uiState.alternatives.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(uiState.alternatives, key = { it.outfit.fingerprint() }) { alt ->
                        ElevatedCard(
                            modifier = Modifier
                                .width(220.dp)
                                .clickable { onSelectAlternative(alt) },
                            colors = CardDefaults.elevatedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = alt.qualityBand.displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                alt.outfit.items.take(4).forEach { item ->
                                    Text(
                                        text = "${item.role.displayName}: ${item.displayNameSnapshot}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Quick Outfit Check Bottom Sheet (Addendum §2-3)
    if (uiState.showQuickOutfitCheckSheet) {
        var qThermal by remember(uiState.dailyThermalPreference) { mutableStateOf(uiState.dailyThermalPreference) }
        var qExposure by remember(uiState.exposure) { mutableStateOf(uiState.exposure) }
        var qSegment by remember(uiState.segment) { mutableStateOf(uiState.segment) }
        var qLayering by remember(uiState.layeringPreference) { mutableStateOf(uiState.layeringPreference) }
        var qSeason by remember(uiState.manualSeasonOverride) { mutableStateOf(uiState.manualSeasonOverride) }

        ModalBottomSheet(onDismissRequest = onDismissQuickOutfitCheck) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Quick Outfit Check", style = MaterialTheme.typography.titleLarge)

                Text("1. How are you feeling today?", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DailyThermalPreference.entries.forEach { pref ->
                        FilterChip(
                            selected = qThermal == pref,
                            onClick = { qThermal = pref },
                            label = { Text(pref.displayName) }
                        )
                    }
                }

                Text("2. Where will you spend most of your time?", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExposureLevel.entries.forEach { exp ->
                        FilterChip(
                            selected = qExposure == exp,
                            onClick = { qExposure = exp },
                            label = { Text(exp.displayName) }
                        )
                    }
                }

                Text("3. How long will you wear this outfit?", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TimeSegment.MORNING, TimeSegment.ACADEMIC, TimeSegment.EVENING, TimeSegment.ALL_DAY).forEach { seg ->
                        FilterChip(
                            selected = qSegment == seg,
                            onClick = { qSegment = seg },
                            label = { Text(seg.displayName) }
                        )
                    }
                }

                Text("4. Layering preference today", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayeringPreference.entries.forEach { lp ->
                        FilterChip(
                            selected = qLayering == lp,
                            onClick = { qLayering = lp },
                            label = { Text(lp.displayName) }
                        )
                    }
                }

                Text("Season override (optional)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = qSeason == null,
                        onClick = { qSeason = null },
                        label = { Text("Auto") }
                    )
                    SeasonalClassification.entries.forEach { season ->
                        FilterChip(
                            selected = qSeason == season,
                            onClick = { qSeason = season },
                            label = { Text(season.displayName) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(onClick = onDismissQuickOutfitCheck) {
                        Text("Skip")
                    }
                    OutlinedButton(
                        onClick = {
                            onApplyQuickOutfitCheck(
                                DailyThermalPreference.NORMAL,
                                ExposureLevel.MIXED,
                                TimeSegment.ALL_DAY,
                                LayeringPreference.REMOVABLE,
                                null,
                                false
                            )
                        }
                    ) {
                        Text("Use Defaults")
                    }
                    Button(
                        onClick = {
                            onApplyQuickOutfitCheck(qThermal, qExposure, qSegment, qLayering, qSeason, false)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (uiState.displayedOutfit != null) "Check Changes" else "Generate Outfit")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Adjustment Preview Dialog (Addendum §8)
    val proposal = uiState.pendingAdjustmentProposal
    if (proposal != null) {
        AlertDialog(
            onDismissRequest = onKeepOriginalFromProposal,
            title = { Text("Suggested Outfit Adjustments") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    proposal.reasons.forEach { reason ->
                        Text(reason, style = MaterialTheme.typography.bodyMedium)
                    }
                    if (proposal.retainedItems.isNotEmpty()) {
                        Text(
                            "Retained: ${proposal.retainedItems.joinToString(", ") { it.displayNameSnapshot }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (proposal.addedItems.isNotEmpty()) {
                        Text(
                            "Add: ${proposal.addedItems.joinToString(", ") { "${it.role.displayName} (${it.displayNameSnapshot})" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (proposal.removedItems.isNotEmpty()) {
                        Text(
                            "Remove: ${proposal.removedItems.joinToString(", ") { "${it.role.displayName} (${it.displayNameSnapshot})" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    if (proposal.replacedItems.isNotEmpty()) {
                        Text(
                            "Replace: ${proposal.replacedItems.joinToString(", ") { "${it.first.displayNameSnapshot} → ${it.second.displayNameSnapshot}" }}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onApplyProposedAdjustment,
                    enabled = proposal.suggestedOutfit != null
                ) {
                    Text("Apply Changes")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = onKeepOriginalFromProposal) {
                        Text("Keep Original")
                    }
                    TextButton(onClick = onRegenerateFromProposal) {
                        Text("Regenerate")
                    }
                }
            }
        )
    }

    // Template & Profile Sheet
    if (showTemplateSheet) {
        ModalBottomSheet(onDismissRequest = { showTemplateSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dress Code & Style", style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        onClick = {
                            showTemplateSheet = false
                            onOpenTemplates()
                        }
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Manage")
                    }
                }
                Text("Style profile", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StyleProfile.entries.forEach { profile ->
                        FilterChip(
                            selected = uiState.styleProfile == profile,
                            onClick = { onSelectStyleProfile(profile) },
                            label = { Text(profile.displayName) }
                        )
                    }
                }
                HorizontalDivider()
                uiState.templates.forEach { template ->
                    ListItem(
                        headlineContent = { Text(template.name) },
                        supportingContent = template.description?.let { { Text(it) } },
                        trailingContent = if (template.id == uiState.activeTemplate.id) {
                            { Icon(Icons.Outlined.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary) }
                        } else {
                            null
                        },
                        modifier = Modifier.clickable {
                            showTemplateSheet = false
                            onSelectTemplate(template)
                        }
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Weather Details Sheet
    if (showWeatherDetailsSheet) {
        WeatherDetailsSheet(
            uiState = uiState,
            onDismiss = { showWeatherDetailsSheet = false },
            onRefreshWeather = onRefreshWeather,
            onSelectLocation = onSelectLocation,
            onSelectSegment = onSelectSegment,
            onOpenManualWeather = { showWeatherDialog = true },
            onUseAutomaticWeather = onUseAutomaticWeather,
            onIgnoreWeather = onIgnoreWeather,
            onOpenWeatherSettings = onOpenWeatherSettings
        )
    }

    // Manual Weather Dialog
    if (showWeatherDialog) {
        ManualWeatherDialog(
            initialTempC = uiState.weather?.effectiveTempC,
            initialRainy = uiState.weather?.isRainy ?: false,
            initialWindy = uiState.weather?.isWindy ?: false,
            initialExposure = uiState.exposure,
            onDismiss = { showWeatherDialog = false },
            onApply = { temp, rainy, windy, exposure ->
                showWeatherDialog = false
                onSetWeather(temp, rainy, windy, exposure)
            }
        )
    }

    // Swap Component Sheet
    uiState.swapSheetRole?.let { role ->
        ModalBottomSheet(onDismissRequest = onCloseSwap) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Swap ${role.displayName}",
                    style = MaterialTheme.typography.titleMedium
                )
                if (uiState.swapOptions.isEmpty()) {
                    Text(
                        text = "No other eligible ${role.displayName.lowercase()} is available while keeping the rest of this outfit.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            onCloseSwap()
                            onGenerateOutfit(true)
                        }
                    ) {
                        Text("Regenerate full outfit instead")
                    }
                } else {
                    uiState.swapOptions.forEach { option ->
                        val g = option.garment
                        val thumbPath = uiState.wardrobeById[g.id]?.primaryPhoto?.let {
                            photoStorageManager.resolveFile(it.thumbnailRelativePath ?: it.relativePath).absolutePath
                        }
                        ListItem(
                            headlineContent = { Text(g.displayName) },
                            supportingContent = { Text(option.explanation) },
                            leadingContent = {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LocalPhotoImage(
                                        filePath = thumbPath,
                                        contentDescription = g.displayName,
                                        contentScale = ContentScale.Crop,
                                        maxEdgePx = 160,
                                        modifier = Modifier.fillMaxSize(),
                                        fallback = {
                                            Icon(categoryIcon(g.category), contentDescription = null)
                                        }
                                    )
                                }
                            },
                            modifier = Modifier.clickable {
                                if (option.requiresLinkedSetChange) {
                                    pendingLinkedSwap = role to option
                                } else {
                                    onApplySwap(role, g)
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    pendingLinkedSwap?.let { (role, option) ->
        AlertDialog(
            onDismissRequest = { pendingLinkedSwap = null },
            title = { Text("Linked set change required") },
            text = { Text("${option.garment.displayName} belongs to a linked set. Apply swap or regenerate the outfit?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingLinkedSwap = null
                        onApplySwap(role, option.garment)
                    }
                ) {
                    Text("Apply anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingLinkedSwap = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showConfirmWearDialog && uiState.displayedOutfit != null) {
        ConfirmWearDialog(
            outfit = uiState.displayedOutfit.outfit,
            initialDateIso = uiState.selectedDateIso,
            initialSegment = uiState.segment,
            onDismiss = { showConfirmWearDialog = false },
            onConfirm = { dateIso, seg, occasion, notes ->
                onConfirmAsWorn(uiState.displayedOutfit.outfit, dateIso, seg, occasion, notes)
                showConfirmWearDialog = false
            }
        )
    }

    uiState.showPostWearForRecord?.let { record ->
        PostWearAvailabilityDialog(
            record = record,
            onDismiss = onDismissPostWear,
            onApply = onApplyPostWearAvailability
        )
    }

    if (showSaveFavDialog) {
        SaveFavouriteOutfitDialog(
            defaultName = "${uiState.activeTemplate.name} Outfit",
            onDismiss = { showSaveFavDialog = false },
            onSave = { name, notes ->
                onSaveFavouriteOutfit(name, notes)
                showSaveFavDialog = false
            }
        )
    }

    if (showDislikeDialog) {
        DislikeFeedbackDialog(
            onDismiss = { showDislikeDialog = false },
            onConfirm = { reason, notes ->
                onRecordFeedback(FeedbackType.DISLIKE, reason, notes)
                showDislikeDialog = false
            }
        )
    }

    if (showBlockPairDialog && uiState.displayedOutfit != null) {
        BlockPairingDialog(
            items = uiState.displayedOutfit.outfit.items,
            onDismiss = { showBlockPairDialog = false },
            onBlock = { a, b ->
                onBlockPairing(a, b)
                showBlockPairDialog = false
            }
        )
    }
}

@Composable
private fun ConfirmWearDialog(
    outfit: Outfit,
    initialDateIso: String,
    initialSegment: TimeSegment,
    onDismiss: () -> Unit,
    onConfirm: (String, TimeSegment, String?, String?) -> Unit
) {
    var segment by remember { mutableStateOf(initialSegment) }
    var occasion by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Worn Outfit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Date: $initialDateIso • ${outfit.items.size} items",
                    style = MaterialTheme.typography.labelLarge
                )
                Text(
                    text = outfit.items.joinToString(", ") { it.displayNameSnapshot },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TimeSegment.entries.forEach { seg ->
                        FilterChip(
                            selected = segment == seg,
                            onClick = { segment = seg },
                            label = { Text(seg.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = occasion,
                    onValueChange = { occasion = it },
                    label = { Text("Occasion (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(initialDateIso, segment, occasion, notes) }) {
                Text("Mark as Worn")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun PostWearAvailabilityDialog(
    record: WearRecord,
    onDismiss: () -> Unit,
    onApply: (List<String>, GarmentAvailability) -> Unit
) {
    var selected by remember { mutableStateOf(record.items.map { it.garmentId }.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Post-wear availability") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "What would you like to do with these garments?",
                    style = MaterialTheme.typography.bodySmall
                )
                record.items.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = if (item.garmentId in selected) selected - item.garmentId else selected + item.garmentId
                            }
                    ) {
                        Checkbox(
                            checked = item.garmentId in selected,
                            onCheckedChange = {
                                selected = if (item.garmentId in selected) selected - item.garmentId else selected + item.garmentId
                            }
                        )
                        Text(item.displayNameSnapshot, style = MaterialTheme.typography.bodySmall)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { onApply(selected.toList(), GarmentAvailability.WORN_REWEARABLE) },
                        enabled = selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Mark as worn but reusable") }
                    OutlinedButton(
                        onClick = { onApply(selected.toList(), GarmentAvailability.LAUNDRY) },
                        enabled = selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send selected to laundry") }
                    OutlinedButton(
                        onClick = { onApply(selected.toList(), GarmentAvailability.DRY_CLEANING) },
                        enabled = selected.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Send selected to dry cleaning") }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Keep available") }
        }
    )
}

@Composable
private fun SaveFavouriteOutfitDialog(
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Favourite Outfit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Outfit name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, notes) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DislikeFeedbackDialog(
    onDismiss: () -> Unit,
    onConfirm: (FeedbackReason?, String?) -> Unit
) {
    var selectedReason by remember { mutableStateOf<FeedbackReason?>(null) }
    var notes by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dislike Combination") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Optional reason:", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FeedbackReason.entries.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = if (selectedReason == reason) null else reason },
                            label = { Text(reason.displayName) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedReason, notes) }) { Text("Submit") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun BlockPairingDialog(
    items: List<OutfitItem>,
    onDismiss: () -> Unit,
    onBlock: (String, String) -> Unit
) {
    var first by remember { mutableStateOf(items.firstOrNull()) }
    var second by remember { mutableStateOf(items.getOrNull(1)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Do not recommend together") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select two garments to never pair together:", style = MaterialTheme.typography.bodySmall)
                items.forEach { item ->
                    val isFirst = first?.garmentId == item.garmentId
                    val isSecond = second?.garmentId == item.garmentId
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when {
                                    isFirst -> first = null
                                    isSecond -> second = null
                                    first == null -> first = item
                                    else -> second = item
                                }
                            }
                            .padding(vertical = 4.dp)
                    ) {
                        Checkbox(checked = isFirst || isSecond, onCheckedChange = null)
                        Text("${item.role.displayName}: ${item.displayNameSnapshot}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            val a = first
            val b = second
            Button(
                onClick = { if (a != null && b != null) onBlock(a.garmentId, b.garmentId) },
                enabled = a != null && b != null && a.garmentId != b.garmentId
            ) {
                Text("Block Pair")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun OutfitItemRow(
    item: OutfitItem,
    garmentWithPhotos: GarmentWithPhotos?,
    photoStorageManager: PhotoStorageManager,
    isLocked: Boolean,
    onTapGarment: () -> Unit,
    onToggleLock: () -> Unit,
    onSwap: () -> Unit
) {
    val thumbPath = garmentWithPhotos?.primaryPhoto?.let {
        photoStorageManager.resolveFile(it.thumbnailRelativePath ?: it.relativePath).absolutePath
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTapGarment)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
            contentAlignment = Alignment.Center
        ) {
            LocalPhotoImage(
                filePath = thumbPath,
                contentDescription = item.displayNameSnapshot,
                contentScale = ContentScale.Crop,
                maxEdgePx = 200,
                modifier = Modifier.fillMaxSize(),
                fallback = {
                    GarmentColorDot(color = item.primaryColorSnapshot, sizeDp = 18)
                }
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.displayNameSnapshot,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GarmentColorDot(color = item.primaryColorSnapshot, sizeDp = 10)
                Text(
                    text = "${item.role.displayName} • ${item.primaryColorSnapshot.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(onClick = onToggleLock) {
            Icon(
                imageVector = if (isLocked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                contentDescription = if (isLocked) "Unlock ${item.displayNameSnapshot}" else "Lock ${item.displayNameSnapshot}",
                tint = if (isLocked) AttireBrandColors.ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onSwap) {
            Icon(
                imageVector = Icons.Outlined.SwapHoriz,
                contentDescription = "Swap ${item.role.displayName}"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ManualWeatherDialog(
    initialTempC: Double?,
    initialRainy: Boolean,
    initialWindy: Boolean,
    initialExposure: ExposureLevel,
    onDismiss: () -> Unit,
    onApply: (Double?, Boolean, Boolean, ExposureLevel) -> Unit
) {
    var tempText by remember { mutableStateOf(initialTempC?.toInt()?.toString() ?: "") }
    var isRainy by remember { mutableStateOf(initialRainy) }
    var isWindy by remember { mutableStateOf(initialWindy) }
    var exposure by remember { mutableStateOf(initialExposure) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manual Weather") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = tempText,
                    onValueChange = { tempText = it },
                    label = { Text("Expected temperature (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isRainy, onCheckedChange = { isRainy = it })
                    Text("Rainy")
                    Spacer(Modifier.width(12.dp))
                    Checkbox(checked = isWindy, onCheckedChange = { isWindy = it })
                    Text("Windy")
                }
                Text("Exposure", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExposureLevel.entries.forEach { level ->
                        FilterChip(
                            selected = exposure == level,
                            onClick = { exposure = level },
                            label = { Text(level.displayName) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed = tempText.trim().toDoubleOrNull()
                    onApply(parsed, isRainy, isWindy, exposure)
                }
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            Row {
                TextButton(
                    onClick = { onApply(null, false, false, ExposureLevel.MIXED) }
                ) {
                    Text("Clear")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}

private fun slotDisplayOrder(role: OutfitSlotRole): Int = when (role) {
    OutfitSlotRole.SUIT_JACKET, OutfitSlotRole.BLAZER, OutfitSlotRole.TRADITIONAL_JACKET -> 1
    OutfitSlotRole.OVERCOAT -> 2
    OutfitSlotRole.SWEATER, OutfitSlotRole.WAISTCOAT -> 3
    OutfitSlotRole.SHIRT, OutfitSlotRole.TRADITIONAL_TOP -> 4
    OutfitSlotRole.TIE -> 5
    OutfitSlotRole.SUIT_TROUSERS, OutfitSlotRole.TROUSERS, OutfitSlotRole.TRADITIONAL_BOTTOM -> 6
    OutfitSlotRole.BELT -> 7
    OutfitSlotRole.SHOES -> 8
    OutfitSlotRole.SOCKS -> 9
    else -> 10
}
