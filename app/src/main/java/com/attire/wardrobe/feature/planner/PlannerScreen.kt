package com.attire.wardrobe.feature.planner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.TimeSegment
import java.time.LocalDate

@Composable
fun PlannerScreen(
    uiState: PlannerUiState,
    onCreateOrUpdatePlan: (String?, String, TimeSegment, DressCodeTemplate, String?, String?, Double?, Boolean, List<String>?) -> Unit,
    onConfirmPlanAsWorn: (OutfitPlan) -> Unit,
    onDeletePlan: (String) -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearStatus()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Plan outfit")
            }
        }
    ) { innerPadding ->
        if (uiState.upcomingPlans.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.CalendarMonth,
                title = "No planned outfits yet",
                description = "Plan outfits for upcoming dates, dinners, or events. Planning does not affect wear history until confirmed as worn.",
                footnote = "Confirm plans as worn on the date",
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.upcomingPlans, key = { it.plan.id }) { entry ->
                    val plan = entry.plan
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${plan.localDateIso} • ${plan.segment.displayName}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = listOfNotNull(plan.templateNameSnapshot ?: plan.templateId, plan.occasion).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeletePlan(plan.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete plan")
                                }
                            }

                            plan.items.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GarmentColorDot(item.primaryColor)
                                    Text(
                                        text = "${item.role.displayName}: ${item.displayNameSnapshot}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }

                            plan.manualWeatherTempC?.let { temp ->
                                Text(
                                    text = "Planned weather: ${temp.toInt()}°C" + if (plan.manualWeatherIsRainy == true) " • Rainy" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (entry.conflicts.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = entry.conflicts.joinToString(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }

                            if (plan.confirmedWearRecordId != null) {
                                Text(
                                    text = "Confirmed as worn",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                OutlinedButton(
                                    onClick = { onConfirmPlanAsWorn(plan) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Confirm as Worn")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && uiState.templates.isNotEmpty()) {
        CreatePlanDialog(
            uiState = uiState,
            onDismiss = { showCreateDialog = false },
            onSave = { dateIso, seg, tpl, occ, notes, temp, rainy, manualIds ->
                onCreateOrUpdatePlan(null, dateIso, seg, tpl, occ, notes, temp, rainy, manualIds)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreatePlanDialog(
    uiState: PlannerUiState,
    onDismiss: () -> Unit,
    onSave: (String, TimeSegment, DressCodeTemplate, String?, String?, Double?, Boolean, List<String>?) -> Unit
) {
    var dateIso by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var segment by remember { mutableStateOf(TimeSegment.ALL_DAY) }
    var selectedTemplate by remember { mutableStateOf(uiState.templates.first()) }
    var occasion by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var tempText by remember { mutableStateOf("") }
    var isRainy by remember { mutableStateOf(false) }
    var pickManually by remember { mutableStateOf(false) }
    var selectedGarmentIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Plan Outfit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.templates.forEach { tpl ->
                        FilterChip(
                            selected = selectedTemplate.id == tpl.id,
                            onClick = { selectedTemplate = tpl },
                            label = { Text(tpl.name) }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it },
                        label = { Text("Temp °C (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = isRainy,
                        onClick = { isRainy = !isRainy },
                        label = { Text("Rainy") }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !pickManually,
                        onClick = { pickManually = false },
                        label = { Text("Auto-generate") }
                    )
                    FilterChip(
                        selected = pickManually,
                        onClick = { pickManually = true },
                        label = { Text("Pick manually") }
                    )
                }
                if (pickManually) {
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.height(140.dp)) {
                        items(uiState.activeGarments, key = { it.garment.id }) { item ->
                            val g = item.garment
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedGarmentIds = if (g.id in selectedGarmentIds) {
                                            selectedGarmentIds - g.id
                                        } else {
                                            selectedGarmentIds + g.id
                                        }
                                    }
                                    .padding(vertical = 2.dp)
                            ) {
                                Checkbox(
                                    checked = g.id in selectedGarmentIds,
                                    onCheckedChange = null
                                )
                                Text(g.displayName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        dateIso.trim(),
                        segment,
                        selectedTemplate,
                        occasion,
                        notes,
                        tempText.trim().toDoubleOrNull(),
                        isRainy,
                        if (pickManually) selectedGarmentIds.toList() else null
                    )
                },
                enabled = !pickManually || selectedGarmentIds.isNotEmpty()
            ) { Text("Save Plan") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
