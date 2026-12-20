package com.attire.wardrobe.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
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
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.design.LocalPhotoImage
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.TimeSegment
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.data.local.PhotoStorageManager
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    photoStorageManager: PhotoStorageManager,
    onUpdateFilter: ((HistoryFilterState) -> HistoryFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectCalendarDate: (String) -> Unit,
    onLogWearRecord: (String?, String, TimeSegment, List<String>, String?, String?, String?, String?) -> Unit,
    onCopyRecordToDate: (WearRecord, String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onSaveAsFavourite: (WearRecord, String) -> Unit,
    onOpenGarmentDetails: (String) -> Unit,
    onOpenFavouriteOutfits: () -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var calendarMode by remember { mutableStateOf(false) }
    var showLogDialogForDate by remember { mutableStateOf<String?>(null) }
    var editingRecord by remember { mutableStateOf<WearRecord?>(null) }
    var inspectingRecord by remember { mutableStateOf<WearRecord?>(null) }
    var confirmDeleteRecord by remember { mutableStateOf<WearRecord?>(null) }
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
                onClick = { showLogDialogForDate = LocalDate.now().toString() },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Log worn outfit")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Quick actions & view toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = !calendarMode,
                    onClick = { calendarMode = false },
                    label = { Text("Timeline") },
                    leadingIcon = { Icon(Icons.Outlined.ViewAgenda, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = calendarMode,
                    onClick = { calendarMode = true },
                    label = { Text("Calendar") },
                    leadingIcon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                AssistChip(
                    onClick = { showLogDialogForDate = LocalDate.now().minusDays(1).toString() },
                    label = { Text("Log Yesterday") }
                )
                AssistChip(
                    onClick = onOpenFavouriteOutfits,
                    label = { Text("Favourites") },
                    leadingIcon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
            }

            // Search & category filter
            OutlinedTextField(
                value = uiState.filter.query,
                onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                placeholder = { Text("Filter by garment, occasion, dress code, notes") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.filter.query.isNotEmpty() || uiState.filter.category != null) {
                        IconButton(onClick = onClearFilters) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear filters")
                        }
                    }
                }
            )

            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = uiState.filter.category == null,
                    onClick = { onUpdateFilter { it.copy(category = null) } },
                    label = { Text("All") }
                )
                listOf(
                    GarmentCategory.SHIRT,
                    GarmentCategory.TROUSERS,
                    GarmentCategory.BLAZER,
                    GarmentCategory.SUIT,
                    GarmentCategory.TIE,
                    GarmentCategory.TRADITIONAL_WEAR
                ).forEach { cat ->
                    FilterChip(
                        selected = uiState.filter.category == cat,
                        onClick = {
                            onUpdateFilter { it.copy(category = if (it.category == cat) null else cat) }
                        },
                        label = { Text(cat.displayName) }
                    )
                }
            }

            if (calendarMode) {
                HistoryCalendarSection(
                    month = uiState.selectedMonth,
                    selectedDateIso = uiState.selectedCalendarDate,
                    datesWithRecords = uiState.allDatesWithRecords,
                    onSelectMonth = onSelectMonth,
                    onSelectDate = onSelectCalendarDate
                )
                val dayRecords = uiState.groupedByDate[uiState.selectedCalendarDate].orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${uiState.selectedCalendarDate} (${dayRecords.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    TextButton(onClick = { showLogDialogForDate = uiState.selectedCalendarDate }) {
                        Text("Add record")
                    }
                }
                if (dayRecords.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No recorded outfits on ${uiState.selectedCalendarDate}",
                        description = "Tap Add record to log what was worn on this date.",
                        footnote = "Wear history calendar",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(dayRecords, key = { it.id }) { rec ->
                            WearRecordCard(
                                record = rec,
                                garmentsById = uiState.allGarmentsById,
                                photoStorageManager = photoStorageManager,
                                onClick = { inspectingRecord = rec }
                            )
                        }
                    }
                }
            } else {
                if (uiState.records.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.History,
                        title = "No wear history recorded yet",
                        description = "Confirm an outfit with \"Wore this today\" on Today or tap + to log a past outfit.",
                        footnote = "100% offline • Stored locally",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        uiState.groupedByDate.forEach { (dateIso, dayRecords) ->
                            item(key = "header-$dateIso") {
                                Text(
                                    text = dateIso,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(dayRecords, key = { it.id }) { rec ->
                                WearRecordCard(
                                    record = rec,
                                    garmentsById = uiState.allGarmentsById,
                                    photoStorageManager = photoStorageManager,
                                    onClick = { inspectingRecord = rec }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingRecord?.let { rec ->
        ModalBottomSheet(onDismissRequest = { inspectingRecord = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${rec.localDateIso} • ${rec.segment.displayName}",
                    style = MaterialTheme.typography.titleMedium
                )
                rec.occasion?.let { Text("Occasion: $it", style = MaterialTheme.typography.bodyMedium) }
                rec.templateNameSnapshot?.let { Text("Dress code: $it", style = MaterialTheme.typography.bodySmall) }
                rec.weatherTempC?.let { temp ->
                    Text(
                        text = buildString {
                            append("Weather: ${temp.toInt()}°C")
                            rec.weatherConditionText?.let { append(" • $it") }
                            rec.weatherPlaceName?.let { append(" ($it)") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                rec.notes?.let { Text("Notes: $it", style = MaterialTheme.typography.bodySmall) }
                HorizontalDivider()
                rec.items.forEach { item ->
                    val existsInWardrobe = item.garmentId in uiState.allGarmentsById
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = existsInWardrobe) {
                                inspectingRecord = null
                                onOpenGarmentDetails(item.garmentId)
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GarmentColorDot(item.primaryColor)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.displayNameSnapshot, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "${item.role.displayName} • ${item.category.displayName}" +
                                    if (!existsInWardrobe) " (Removed from wardrobe)" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = {
                        editingRecord = rec
                        inspectingRecord = null
                    }) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    OutlinedButton(onClick = {
                        onCopyRecordToDate(rec, LocalDate.now().toString())
                        inspectingRecord = null
                    }) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Wear Today")
                    }
                    OutlinedButton(onClick = {
                        onSaveAsFavourite(rec, rec.occasion ?: rec.templateNameSnapshot ?: "History Outfit")
                        inspectingRecord = null
                    }) {
                        Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save Favourite")
                    }
                    OutlinedButton(onClick = {
                        confirmDeleteRecord = rec
                        inspectingRecord = null
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    confirmDeleteRecord?.let { rec ->
        AlertDialog(
            onDismissRequest = { confirmDeleteRecord = null },
            title = { Text("Delete wear record?") },
            text = { Text("Remove the ${rec.localDateIso} (${rec.segment.displayName}) record? Garment wear statistics and rotation will recalculate.") },
            confirmButton = {
                Button(onClick = {
                    onDeleteRecord(rec.id)
                    confirmDeleteRecord = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteRecord = null }) { Text("Cancel") }
            }
        )
    }

    val dialogDate = showLogDialogForDate ?: editingRecord?.localDateIso
    if (dialogDate != null) {
        ManualWearLogDialog(
            initialRecord = editingRecord,
            initialDateIso = dialogDate,
            uiState = uiState,
            onDismiss = {
                showLogDialogForDate = null
                editingRecord = null
            },
            onSave = { existingId, dateIso, segment, garmentIds, templateId, templateName, occasion, notes ->
                onLogWearRecord(existingId, dateIso, segment, garmentIds, templateId, templateName, occasion, notes)
                showLogDialogForDate = null
                editingRecord = null
            }
        )
    }
}

@Composable
private fun WearRecordCard(
    record: WearRecord,
    garmentsById: Map<String, com.attire.wardrobe.data.repository.GarmentWithPhotos>,
    photoStorageManager: PhotoStorageManager,
    onClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = listOfNotNull(
                        record.segment.displayName,
                        record.occasion ?: record.templateNameSnapshot
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.titleSmall
                )
                record.weatherTempC?.let {
                    Text(
                        text = "${it.toInt()}°C",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                record.items.forEach { item ->
                    val photo = garmentsById[item.garmentId]?.primaryPhoto
                    if (photo != null) {
                        val path = photoStorageManager.resolveFile(photo.thumbnailRelativePath ?: photo.relativePath).absolutePath
                        LocalPhotoImage(
                            filePath = path,
                            contentDescription = item.displayNameSnapshot,
                            contentScale = ContentScale.Crop,
                            maxEdgePx = 120,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            GarmentColorDot(item.primaryColor, sizeDp = 16)
                        }
                    }
                }
            }
            Text(
                text = record.items.joinToString(" • ") { it.displayNameSnapshot },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HistoryCalendarSection(
    month: YearMonth,
    selectedDateIso: String,
    datesWithRecords: Set<String>,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectDate: (String) -> Unit
) {
    val formatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy") }
    val firstDay = month.atDay(1)
    val leadingBlanks = (firstDay.dayOfWeek.value - 1)
    val daysInMonth = month.lengthOfMonth()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { onSelectMonth(month.minusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(month.format(formatter), style = MaterialTheme.typography.titleSmall)
            IconButton(onClick = { onSelectMonth(month.plusMonths(1)) }) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month")
            }
        }
        val totalCells = leadingBlanks + daysInMonth
        val rows = (totalCells + 6) / 7
        for (r in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val idx = r * 7 + c - leadingBlanks + 1
                    if (idx in 1..daysInMonth) {
                        val dateIso = month.atDay(idx).toString()
                        val isSelected = dateIso == selectedDateIso
                        val hasRecords = dateIso in datesWithRecords
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable { onSelectDate(dateIso) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = idx.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                                if (hasRecords) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ManualWearLogDialog(
    initialRecord: WearRecord?,
    initialDateIso: String,
    uiState: HistoryUiState,
    onDismiss: () -> Unit,
    onSave: (String?, String, TimeSegment, List<String>, String?, String?, String?, String?) -> Unit
) {
    var dateIso by remember { mutableStateOf(initialRecord?.localDateIso ?: initialDateIso) }
    var segment by remember { mutableStateOf(initialRecord?.segment ?: TimeSegment.ALL_DAY) }
    var selectedGarmentIds by remember {
        mutableStateOf(initialRecord?.items?.map { it.garmentId }?.toSet() ?: emptySet())
    }
    var occasion by remember { mutableStateOf(initialRecord?.occasion.orEmpty()) }
    var notes by remember { mutableStateOf(initialRecord?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialRecord == null) "Log Worn Outfit" else "Edit Wear Record") },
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
                HorizontalDivider()
                Text("Select garments (${selectedGarmentIds.size})", style = MaterialTheme.typography.labelMedium)
                LazyColumn(modifier = Modifier.height(180.dp)) {
                    items(uiState.allGarmentsList, key = { it.garment.id }) { item ->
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
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = g.id in selectedGarmentIds,
                                onCheckedChange = {
                                    selectedGarmentIds = if (g.id in selectedGarmentIds) {
                                        selectedGarmentIds - g.id
                                    } else {
                                        selectedGarmentIds + g.id
                                    }
                                }
                            )
                            Text(
                                text = g.displayName + if (g.archivedAtEpochMs != null) " (Archived)" else "",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialRecord?.id,
                        dateIso.trim(),
                        segment,
                        selectedGarmentIds.toList(),
                        initialRecord?.templateId,
                        initialRecord?.templateNameSnapshot,
                        occasion,
                        notes
                    )
                },
                enabled = selectedGarmentIds.isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
