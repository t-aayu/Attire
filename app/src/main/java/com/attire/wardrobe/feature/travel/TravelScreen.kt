package com.attire.wardrobe.feature.travel

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.PackingStyle
import com.attire.wardrobe.core.model.TripLaundryAssumption
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelScreen(
    viewModel: TravelViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var showNewTripDialog by remember { mutableStateOf(false) }
    var showAddManualItemDialog by remember { mutableStateOf(false) }
    var showEndTripSummary by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Travel & Packing Companion",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Button(onClick = { showNewTripDialog = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Text(" New Trip")
                }
            }
        }

        state.statusMessage?.let { msg ->
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = viewModel::clearStatus) { Text("Dismiss") }
                    }
                }
            }
        }

        if (state.trips.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.FlightTakeoff,
                    title = "No trips planned yet",
                    description = "Create a trip for Bharat Darshan, district tours, or official visits to generate a deduplicated packing checklist.",
                    footnote = "Offline-first travel packing"
                )
            }
        } else {
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.trips.forEach { trip ->
                        FilterChip(
                            selected = trip.id == state.selectedTripId,
                            onClick = { viewModel.selectTrip(trip.id) },
                            label = {
                                Text(
                                    if (trip.isActiveTripMode) "${trip.name} (Active)" else trip.name
                                )
                            }
                        )
                    }
                }
            }

            state.selectedTrip?.let { trip ->
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(trip.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${trip.destination} · ${trip.startDateIso} to ${trip.endDateIso}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        "Style: ${trip.packingStyle.displayName} · Laundry: ${trip.laundryAssumption.displayName}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteTrip(trip.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Delete trip")
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.generatePackingList(trip.id) },
                                    enabled = !state.isGenerating
                                ) {
                                    Text(if (state.isGenerating) "Generating..." else "Generate Packing List")
                                }
                                if (trip.isActiveTripMode) {
                                    OutlinedButton(onClick = { showEndTripSummary = true }) {
                                        Text("End Trip")
                                    }
                                } else {
                                    OutlinedButton(onClick = { viewModel.startTripMode(trip.id) }) {
                                        Text("Start Trip Mode")
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.diagnostics.isNotEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Packing Diagnostics", fontWeight = FontWeight.SemiBold)
                                state.diagnostics.forEach { d ->
                                    Text("• $d", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                if (state.packingItems.isNotEmpty()) {
                    val packedCount = state.packingItems.count { it.isPacked }
                    val totalCount = state.packingItems.size
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Packing Checklist ($packedCount / $totalCount packed)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row {
                                    IconButton(onClick = { showAddManualItemDialog = true }) {
                                        Icon(Icons.Outlined.Add, contentDescription = "Add manual item")
                                    }
                                    IconButton(onClick = {
                                        val text = viewModel.buildShareText(markdown = false) ?: return@IconButton
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Packing Checklist"))
                                    }) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share checklist")
                                    }
                                }
                            }
                            LinearProgressIndicator(
                                progress = { packedCount.toFloat() / totalCount.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            TextButton(onClick = { viewModel.resetPackingStatus(trip.id) }) {
                                Text("Reset packing checkboxes")
                            }
                        }
                    }

                    items(state.packingItems, key = { it.id }) { item ->
                        val label = item.garmentId?.let { state.garmentsById[it]?.displayName }
                            ?: item.manualLabel
                            ?: "Item"
                        val catName = GarmentCategory.fromCode(item.categoryCode).displayName
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.isPacked,
                                    onCheckedChange = { viewModel.togglePacked(item) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, fontWeight = FontWeight.Medium)
                                    val detail = buildString {
                                        append(catName)
                                        if (item.plannedUseCount > 0) append(" · used in ${item.plannedUseCount} outfit(s)")
                                        if (item.isBackup) append(" · Backup")
                                    }
                                    Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { viewModel.deletePackingItem(item.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove item")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showNewTripDialog) {
        var name by remember { mutableStateOf("") }
        var destination by remember { mutableStateOf("") }
        var startDate by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
        var endDate by remember { mutableStateOf(LocalDate.now().plusDays(5).toString()) }
        var tempInput by remember { mutableStateOf("18") }
        var isRainy by remember { mutableStateOf(false) }
        var packingStyle by remember { mutableStateOf(PackingStyle.BALANCED) }
        var laundry by remember { mutableStateOf(TripLaundryAssumption.NO_LAUNDRY) }
        var includeBackup by remember { mutableStateOf(true) }
        var includeWarm by remember { mutableStateOf(true) }
        var selectedTemplateId by remember { mutableStateOf(state.templates.firstOrNull { it.isDefault }?.id ?: state.templates.firstOrNull()?.id) }

        AlertDialog(
            onDismissRequest = { showNewTripDialog = false },
            title = { Text("Create New Trip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Trip Name") }, singleLine = true)
                    OutlinedTextField(value = destination, onValueChange = { destination = it }, label = { Text("Destination") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start (YYYY-MM-DD)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endDate, onValueChange = { endDate = it }, label = { Text("End (YYYY-MM-DD)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = tempInput, onValueChange = { tempInput = it }, label = { Text("Expected Temp (°C)") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PackingStyle.entries.forEach { style ->
                            FilterChip(
                                selected = packingStyle == style,
                                onClick = { packingStyle = style },
                                label = { Text(style.displayName) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isRainy, onCheckedChange = { isRainy = it })
                        Text("Rain expected")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = includeBackup, onCheckedChange = { includeBackup = it })
                        Text("Include backup shirt")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createTrip(
                        name = name,
                        destination = destination,
                        startDateIso = startDate,
                        endDateIso = endDate,
                        purpose = null,
                        expectedTempC = tempInput.toDoubleOrNull(),
                        expectedIsRainy = isRainy,
                        packingStyle = packingStyle,
                        laundryAssumption = laundry,
                        defaultTemplateId = selectedTemplateId,
                        includeBackupClothing = includeBackup,
                        includeWarmLayers = includeWarm
                    )
                    showNewTripDialog = false
                }) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTripDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAddManualItemDialog && state.selectedTrip != null) {
        var label by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddManualItemDialog = false },
            title = { Text("Add Manual Packing Item") },
            text = {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Item (e.g. Laundry bag, Umbrella)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addManualPackingItem(state.selectedTrip!!.id, label, GarmentCategory.OTHER)
                    showAddManualItemDialog = false
                }) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddManualItemDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showEndTripSummary && state.selectedTrip != null) {
        AlertDialog(
            onDismissRequest = { showEndTripSummary = false },
            title = { Text("End Trip Mode?") },
            text = {
                Text("Restores your ordinary full-wardrobe recommendation scope. Review any garments needing laundry in the Laundry screen.")
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.endTripMode(state.selectedTrip!!.id)
                    showEndTripSummary = false
                }) { Text("End Trip") }
            },
            dismissButton = {
                TextButton(onClick = { showEndTripSummary = false }) { Text("Cancel") }
            }
        )
    }
}
