package com.attire.wardrobe.feature.wardrobe

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaundryScreen(
    uiState: LaundryUiState,
    onBack: () -> Unit,
    onOpenGarment: (String) -> Unit,
    onToggleSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    onSendGarments: (List<String>, GarmentAvailability, String?, String?) -> Unit,
    onReturnGarments: (List<String>, GarmentAvailability) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onClearStatus: () -> Unit,
    onMarkCondition: (List<String>, com.attire.wardrobe.core.model.GarmentCondition) -> Unit = { _, _ -> },
    onMarkIroned: (List<String>) -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSendDialog by remember { mutableStateOf(false) }
    var returnTargetIds by remember { mutableStateOf<List<String>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearStatus()
        }
    }

    val activeItems = when (selectedTab) {
        0 -> uiState.laundryItems
        1 -> uiState.dryCleaningItems
        else -> emptyList()
    }
    val activeIds = activeItems.map { it.garmentWithPhotos.garment.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Laundry & Dry Cleaning") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showSendDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Send garments to laundry")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            androidx.compose.material3.ScrollableTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Laundry (${uiState.laundryItems.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Dry Clean (${uiState.dryCleaningItems.size})") }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("History") }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("Dirty (${uiState.dirtyItems.size})") }
                )
                Tab(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    text = { Text("Ironing (${uiState.needsIroningItems.size})") }
                )
            }

            if (selectedTab < 2) {
                if (activeItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val selectedInTab = uiState.selectedIds.intersect(activeIds.toSet())
                        if (selectedInTab.isNotEmpty()) {
                            Button(onClick = { returnTargetIds = selectedInTab.toList() }) {
                                Text("Return Selected (${selectedInTab.size})")
                            }
                            TextButton(onClick = onClearSelection) {
                                Text("Clear")
                            }
                        } else {
                            OutlinedButton(onClick = { returnTargetIds = activeIds }) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Return All (${activeItems.size})")
                            }
                        }
                    }
                }

                if (activeItems.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.LocalLaundryService,
                        title = if (selectedTab == 0) "No garments in laundry" else "No garments in dry cleaning",
                        description = "Garments sent here are excluded from outfit recommendations until you confirm their return.",
                        footnote = "Manual return confirmation required",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(activeItems, key = { it.garmentWithPhotos.garment.id }) { entry ->
                            val garment = entry.garmentWithPhotos.garment
                            val checked = garment.id in uiState.selectedIds
                            val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM") }
                            val sentDate = entry.openEvent?.let {
                                Instant.ofEpochMilli(it.eventTimestampEpochMs)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                                    .format(dateFormatter)
                            } ?: garment.availabilityUpdatedAtEpochMs?.let {
                                Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFormatter)
                            }

                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenGarment(garment.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { onToggleSelection(garment.id) }
                                    )
                                    GarmentColorDot(garment.primaryColor.color)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(garment.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = buildString {
                                                append(garment.category.displayName)
                                                if (sentDate != null) append(" • Sent $sentDate")
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        entry.openEvent?.expectedReturnDateIso?.let { expected ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (entry.isOverdue) {
                                                    Icon(
                                                        Icons.Outlined.WarningAmber,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = if (entry.isOverdue) "Expected $expected (Overdue)" else "Expected $expected",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (entry.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        entry.openEvent?.notes?.let { note ->
                                            Text(
                                                text = note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        garment.careNotes?.takeIf { it.isNotBlank() }?.let { care ->
                                            Text(
                                                text = "Care: $care",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    TextButton(onClick = { returnTargetIds = listOf(garment.id) }) {
                                        Text("Returned")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 2) {
                if (uiState.recentEvents.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.LocalLaundryService,
                        title = "No laundry events yet",
                        description = "Sending or returning garments records availability events here.",
                        footnote = "Availability event history",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(uiState.recentEvents, key = { it.id }) { event ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                tonalElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${event.previousAvailability.displayName} → ${event.newAvailability.displayName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        val dateStr = Instant.ofEpochMilli(event.eventTimestampEpochMs)
                                            .atZone(ZoneId.systemDefault())
                                            .toLocalDate()
                                            .toString()
                                        Text(
                                            text = buildString {
                                                append(dateStr)
                                                event.expectedReturnDateIso?.let { append(" • Expected $it") }
                                                event.notes?.let { append(" • $it") }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDeleteEvent(event.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove event")
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (selectedTab == 3) {
                val dirtyList = uiState.dirtyItems
                if (dirtyList.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ids = dirtyList.map { it.garment.id }
                        Button(onClick = { onSendGarments(ids, GarmentAvailability.LAUNDRY, null, "From Dirty List") }) {
                            Text("Send All to Laundry (${dirtyList.size})")
                        }
                    }
                }
                if (dirtyList.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.LocalLaundryService,
                        title = "No dirty garments",
                        description = "Garments marked Dirty / Needs washing appear here and are excluded from recommendations until cleaned.",
                        footnote = "Does not record laundry-sent until sent",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(dirtyList, key = { it.garment.id }) { item ->
                            val g = item.garment
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenGarment(g.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GarmentColorDot(g.primaryColor.color)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(g.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(g.category.displayName, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { onMarkCondition(listOf(g.id), com.attire.wardrobe.core.model.GarmentCondition.READY) }) {
                                        Text("Mark Ready")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val ironList = uiState.needsIroningItems
                if (ironList.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val ids = ironList.map { it.garment.id }
                        Button(onClick = {
                            onMarkIroned(ids)
                            onMarkCondition(ids, com.attire.wardrobe.core.model.GarmentCondition.READY)
                        }) {
                            Text("Mark All Ironed (${ironList.size})")
                        }
                    }
                }
                if (ironList.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.CheckCircle,
                        title = "No garments needing ironing",
                        description = "Garments marked Needs ironing appear here. Marking as Ironed resets wrinkle wear counts.",
                        footnote = "Does not reset cleaning history",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(ironList, key = { it.garment.id }) { item ->
                            val g = item.garment
                            ElevatedCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenGarment(g.id) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GarmentColorDot(g.primaryColor.color)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(g.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(g.category.displayName, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = {
                                        onMarkIroned(listOf(g.id))
                                        onMarkCondition(listOf(g.id), com.attire.wardrobe.core.model.GarmentCondition.READY)
                                    }) {
                                        Text("Ironed")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSendDialog) {
        SendToLaundryDialog(
            availableGarments = uiState.availableGarments,
            initialStatus = if (selectedTab == 1) GarmentAvailability.DRY_CLEANING else GarmentAvailability.LAUNDRY,
            onDismiss = { showSendDialog = false },
            onConfirm = { ids, status, expectedDate, notes ->
                onSendGarments(ids, status, expectedDate, notes)
                showSendDialog = false
            }
        )
    }

    returnTargetIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { returnTargetIds = null },
            title = { Text("Return ${ids.size} garment(s)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose the returned availability status:")
                    Button(
                        onClick = {
                            onReturnGarments(ids, GarmentAvailability.READY)
                            returnTargetIds = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mark as Available")
                    }
                    OutlinedButton(
                        onClick = {
                            onReturnGarments(ids, GarmentAvailability.WORN_REWEARABLE)
                            returnTargetIds = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Mark as Worn but Reusable")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { returnTargetIds = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SendToLaundryDialog(
    availableGarments: List<GarmentWithPhotos>,
    initialStatus: GarmentAvailability,
    onDismiss: () -> Unit,
    onConfirm: (List<String>, GarmentAvailability, String?, String?) -> Unit
) {
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var targetStatus by remember { mutableStateOf(initialStatus) }
    var expectedReturn by remember { mutableStateOf(LocalDate.now().plusDays(2).toString()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send Garments") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = targetStatus == GarmentAvailability.LAUNDRY,
                        onClick = { targetStatus = GarmentAvailability.LAUNDRY },
                        label = { Text("Laundry") }
                    )
                    FilterChip(
                        selected = targetStatus == GarmentAvailability.DRY_CLEANING,
                        onClick = { targetStatus = GarmentAvailability.DRY_CLEANING },
                        label = { Text("Dry Cleaning") }
                    )
                }
                OutlinedTextField(
                    value = expectedReturn,
                    onValueChange = { expectedReturn = it },
                    label = { Text("Expected return (YYYY-MM-DD, optional)") },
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
                HorizontalDivider()
                Text("Select garments (${selected.size})", style = MaterialTheme.typography.labelMedium)
                LazyColumn(modifier = Modifier.height(180.dp)) {
                    items(availableGarments, key = { it.garment.id }) { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (item.garment.id in selected) {
                                        selected - item.garment.id
                                    } else {
                                        selected + item.garment.id
                                    }
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = item.garment.id in selected,
                                onCheckedChange = {
                                    selected = if (item.garment.id in selected) {
                                        selected - item.garment.id
                                    } else {
                                        selected + item.garment.id
                                    }
                                }
                            )
                            Text(item.garment.displayName, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected.toList(), targetStatus, expectedReturn, notes) },
                enabled = selected.isNotEmpty()
            ) {
                Text("Send (${selected.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
