package com.attire.wardrobe.feature.today

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitContext
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.domain.outfit.OutfitInteractionEngine
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualOutfitBuilderScreen(
    todayState: TodayUiState,
    interactionEngine: OutfitInteractionEngine,
    onNavigateBack: () -> Unit,
    onSaveOutfit: (Outfit) -> Unit
) {
    val template = todayState.activeTemplate
    val allGarments = remember(todayState.wardrobeById) {
        todayState.wardrobeById.values.map { it.garment }
    }

    var assignments by remember {
        mutableStateOf<Map<OutfitSlotRole, Garment>>(
            todayState.displayedOutfit?.outfit?.items?.mapNotNull { item ->
                todayState.wardrobeById[item.garmentId]?.garment?.let { item.role to it }
            }?.toMap() ?: emptyMap()
        )
    }
    var pickingSlot by remember { mutableStateOf<DressCodeSlot?>(null) }
    var showOverrideDialog by remember { mutableStateOf(false) }

    val context = remember(todayState) {
        OutfitContext(
            localDateIso = todayState.selectedDateIso,
            zoneId = ZoneId.systemDefault().id,
            segment = todayState.segment,
            templateId = template.id,
            styleProfile = todayState.styleProfile,
            exposure = todayState.exposure,
            coldTolerance = todayState.coldTolerance,
            weather = todayState.weather
        )
    }

    val validation = remember(assignments, template, context, todayState.sets) {
        interactionEngine.validateManualOutfit(
            assignments = assignments,
            template = template,
            context = context,
            sets = todayState.sets
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manual Outfit Builder") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Template: ${template.name}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            template.slots
                .filter { it.requirement != SlotRequirement.PROHIBITED }
                .forEach { slot ->
                    val chosen = assignments[slot.role]
                    ElevatedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { pickingSlot = slot },
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${slot.role.displayName} (${slot.requirement.name.lowercase()})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = chosen?.displayName ?: "Tap to choose",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            if (chosen != null && slot.requirement == SlotRequirement.OPTIONAL) {
                                IconButton(
                                    onClick = {
                                        assignments = assignments - slot.role
                                    }
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove ${slot.role.displayName}")
                                }
                            }
                        }
                    }
                }

            if (validation.hardViolations.isNotEmpty()) {
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                            Text(
                                text = "Dress code / constraint issues",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        validation.hardViolations.forEach { v ->
                            Text(
                                text = "• ${v.reason}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            if (validation.evaluation.explanations.isNotEmpty() || validation.evaluation.warnings.isNotEmpty()) {
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Compatibility feedback", style = MaterialTheme.typography.titleMedium)
                        validation.evaluation.explanations.forEach {
                            Text("• $it", style = MaterialTheme.typography.bodyMedium)
                        }
                        validation.evaluation.warnings.forEach {
                            Text(
                                "Note: $it",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                enabled = assignments.isNotEmpty(),
                onClick = {
                    if (validation.isCompliant) {
                        val outfit = interactionEngine.buildOutfitFromAssignments(
                            assignments = assignments,
                            template = template,
                            source = OutfitSource.MANUAL,
                            isCompliant = true,
                            scoreSnapshot = validation.evaluation.totalScore
                        )
                        onSaveOutfit(outfit)
                        onNavigateBack()
                    } else {
                        showOverrideDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save outfit choice")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    pickingSlot?.let { slot ->
        ModalBottomSheet(onDismissRequest = { pickingSlot = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text("Choose ${slot.role.displayName}", style = MaterialTheme.typography.titleMedium)
                val candidates = allGarments.filter { it.category in slot.allowedCategories }
                if (candidates.isEmpty()) {
                    Text(
                        "No garments in your wardrobe match ${slot.role.displayName}.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    candidates.forEach { garment ->
                        ListItem(
                            headlineContent = { Text(garment.displayName) },
                            supportingContent = {
                                Text("${garment.primaryColor.color.displayName} • ${garment.availability.displayName}")
                            },
                            leadingContent = {
                                GarmentColorDot(color = garment.primaryColor.color, sizeDp = 16)
                            },
                            modifier = Modifier.clickable {
                                assignments = assignments + (slot.role to garment)
                                pickingSlot = null
                            }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showOverrideDialog) {
        AlertDialog(
            onDismissRequest = { showOverrideDialog = false },
            title = { Text("Save with dress code override?") },
            text = {
                Text("This manual outfit does not satisfy all ${template.name} requirements. Save it anyway as a non-compliant override?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showOverrideDialog = false
                        val outfit = interactionEngine.buildOutfitFromAssignments(
                            assignments = assignments,
                            template = template,
                            source = OutfitSource.MANUAL,
                            isCompliant = false,
                            scoreSnapshot = validation.evaluation.totalScore
                        )
                        onSaveOutfit(outfit)
                        onNavigateBack()
                    }
                ) {
                    Text("Save override")
                }
            },
            dismissButton = {
                TextButton(onClick = { showOverrideDialog = false }) { Text("Cancel") }
            }
        )
    }
}
