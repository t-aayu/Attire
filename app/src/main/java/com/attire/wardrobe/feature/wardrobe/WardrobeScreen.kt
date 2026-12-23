package com.attire.wardrobe.feature.wardrobe

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.AttireBrandColors
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.design.LocalPhotoImage
import com.attire.wardrobe.core.design.categoryIcon
import com.attire.wardrobe.core.model.FormalityLevel
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.preferences.WardrobeViewMode
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.GarmentWithPhotos

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WardrobeScreen(
    uiState: WardrobeUiState,
    photoStorageManager: PhotoStorageManager,
    onSearchQueryChange: (String) -> Unit,
    onCategoryFilterChange: (GarmentCategory?) -> Unit,
    onUpdateFilter: ((WardrobeFilterState) -> WardrobeFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onToggleViewMode: () -> Unit,
    onToggleSelection: (String) -> Unit,
    onClearSelection: () -> Unit,
    onAddGarment: () -> Unit,
    onOpenGarment: (String) -> Unit,
    onEditGarment: (String) -> Unit,
    onDuplicateGarment: (String) -> Unit,
    onToggleFavourite: (String, Boolean) -> Unit,
    onUpdateAvailability: (List<String>, GarmentAvailability) -> Unit,
    onArchiveGarments: (List<String>) -> Unit,
    onRestoreGarment: (String) -> Unit,
    onDeleteGarments: (List<String>) -> Unit,
    onOpenSets: () -> Unit,
    onOpenLaundry: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSearchBar by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var longPressedItem by remember { mutableStateOf<GarmentWithPhotos?>(null) }
    var availabilityTargetIds by remember { mutableStateOf<List<String>?>(null) }
    var deleteConfirmIds by remember { mutableStateOf<List<String>?>(null) }

    val inSelectionMode = uiState.selectedIds.isNotEmpty()

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            if (!inSelectionMode && !uiState.filter.showArchived) {
                FloatingActionButton(
                    onClick = onAddGarment,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add garment"
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (inSelectionMode) {
                SelectionActionBar(
                    selectedCount = uiState.selectedIds.size,
                    onClearSelection = onClearSelection,
                    onChangeAvailability = { availabilityTargetIds = uiState.selectedIds.toList() },
                    onArchive = { onArchiveGarments(uiState.selectedIds.toList()) },
                    onDelete = { deleteConfirmIds = uiState.selectedIds.toList() }
                )
            } else {
                WardrobeHeaderControls(
                    totalActiveCount = uiState.totalActiveCount,
                    filter = uiState.filter,
                    viewMode = uiState.viewMode,
                    showSearchBar = showSearchBar,
                    onToggleSearch = {
                        showSearchBar = !showSearchBar
                        if (!showSearchBar && uiState.filter.searchQuery.isNotEmpty()) {
                            onSearchQueryChange("")
                        }
                    },
                    onToggleViewMode = onToggleViewMode,
                    onOpenFilterSheet = { showFilterSheet = true },
                    onOpenSets = onOpenSets,
                    onOpenLaundry = onOpenLaundry
                )
            }

            if (showSearchBar && !inSelectionMode) {
                OutlinedTextField(
                    value = uiState.filter.searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    placeholder = { Text("Search name, colour, brand, notes, or set") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.filter.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            CategoryFilterChipRow(
                selectedCategory = uiState.filter.category,
                onSelectCategory = onCategoryFilterChange
            )

            if (uiState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val hasFilters = uiState.filter.activeFilterCount > 0 ||
                        uiState.filter.searchQuery.isNotBlank()
                    if (hasFilters) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            EmptyStateCard(
                                icon = Icons.Outlined.Search,
                                title = "No matching garments",
                                description = "No garments match your current search or filter criteria.",
                                footnote = "${uiState.totalActiveCount} active garments in wardrobe"
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(onClick = onClearFilters) {
                                Text("Clear filters")
                            }
                        }
                    } else {
                        EmptyStateCard(
                            icon = Icons.Outlined.Checkroom,
                            title = if (uiState.filter.showArchived) {
                                "No archived garments"
                            } else {
                                "Your wardrobe is empty"
                            },
                            description = if (uiState.filter.showArchived) {
                                "Archived garments remain stored safely with their photographs and can be restored anytime."
                            } else {
                                "Tap + to add your first shirt, trousers, blazer, or suit. On-device colour detection will suggest broad colours automatically."
                            },
                            footnote = "Offline-first • Photos stored privately on device"
                        )
                    }
                }
            } else if (uiState.viewMode == WardrobeViewMode.GRID) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.garment.id }) { item ->
                        GarmentGridCard(
                            item = item,
                            photoStorageManager = photoStorageManager,
                            selected = item.garment.id in uiState.selectedIds,
                            onClick = {
                                if (inSelectionMode) {
                                    onToggleSelection(item.garment.id)
                                } else {
                                    onOpenGarment(item.garment.id)
                                }
                            },
                            onLongClick = {
                                if (inSelectionMode) {
                                    onToggleSelection(item.garment.id)
                                } else {
                                    longPressedItem = item
                                }
                            }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.garment.id }) { item ->
                        GarmentListCard(
                            item = item,
                            photoStorageManager = photoStorageManager,
                            selected = item.garment.id in uiState.selectedIds,
                            onClick = {
                                if (inSelectionMode) {
                                    onToggleSelection(item.garment.id)
                                } else {
                                    onOpenGarment(item.garment.id)
                                }
                            },
                            onLongClick = {
                                if (inSelectionMode) {
                                    onToggleSelection(item.garment.id)
                                } else {
                                    longPressedItem = item
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    longPressedItem?.let { target ->
        ModalBottomSheet(onDismissRequest = { longPressedItem = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = target.garment.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text("Select multiple") },
                    leadingContent = { Icon(Icons.Outlined.CheckCircle, contentDescription = null) },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            onToggleSelection(target.garment.id)
                            longPressedItem = null
                        }
                    )
                )
                ListItem(
                    headlineContent = { Text("Edit") },
                    leadingContent = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            longPressedItem = null
                            onEditGarment(target.garment.id)
                        }
                    )
                )
                ListItem(
                    headlineContent = { Text("Duplicate") },
                    leadingContent = { Icon(Icons.Outlined.ContentCopy, contentDescription = null) },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            onDuplicateGarment(target.garment.id)
                            longPressedItem = null
                        }
                    )
                )
                ListItem(
                    headlineContent = {
                        Text(if (target.garment.isFavourite) "Remove favourite" else "Mark favourite")
                    },
                    leadingContent = {
                        Icon(
                            if (target.garment.isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = null,
                            tint = if (target.garment.isFavourite) AttireBrandColors.ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            onToggleFavourite(target.garment.id, target.garment.isFavourite)
                            longPressedItem = null
                        }
                    )
                )
                ListItem(
                    headlineContent = { Text("Change availability") },
                    leadingContent = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            availabilityTargetIds = listOf(target.garment.id)
                            longPressedItem = null
                        }
                    )
                )
                if (target.garment.archivedAtEpochMs == null) {
                    ListItem(
                        headlineContent = { Text("Archive") },
                        leadingContent = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                onArchiveGarments(listOf(target.garment.id))
                                longPressedItem = null
                            }
                        )
                    )
                } else {
                    ListItem(
                        headlineContent = { Text("Restore to wardrobe") },
                        leadingContent = { Icon(Icons.Outlined.Unarchive, contentDescription = null) },
                        modifier = Modifier.combinedClickable(
                            onClick = {
                                onRestoreGarment(target.garment.id)
                                longPressedItem = null
                            }
                        )
                    )
                }
                ListItem(
                    headlineContent = {
                        Text("Delete permanently", color = MaterialTheme.colorScheme.error)
                    },
                    leadingContent = {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    modifier = Modifier.combinedClickable(
                        onClick = {
                            deleteConfirmIds = listOf(target.garment.id)
                            longPressedItem = null
                        }
                    )
                )
            }
        }
    }

    availabilityTargetIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { availabilityTargetIds = null },
            title = { Text("Update availability") },
            text = {
                Column {
                    GarmentAvailability.entries
                        .filter { it != GarmentAvailability.ARCHIVED }
                        .forEach { status ->
                            TextButton(
                                onClick = {
                                    onUpdateAvailability(ids, status)
                                    availabilityTargetIds = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(status.displayName, modifier = Modifier.fillMaxWidth())
                            }
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { availabilityTargetIds = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    deleteConfirmIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { deleteConfirmIds = null },
            title = { Text("Delete permanently?") },
            text = {
                Text(
                    if (ids.size == 1) {
                        "This garment and its exclusively owned photographs will be permanently removed. Consider archiving instead if you only want to hide it."
                    } else {
                        "${ids.size} garments and their exclusively owned photographs will be permanently removed."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteGarments(ids)
                        deleteConfirmIds = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmIds = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showFilterSheet) {
        FilterAndSortBottomSheet(
            filter = uiState.filter,
            sets = uiState.sets,
            availableBrands = uiState.availableBrands,
            onUpdateFilter = onUpdateFilter,
            onClearFilters = onClearFilters,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@Composable
private fun WardrobeHeaderControls(
    totalActiveCount: Int,
    filter: WardrobeFilterState,
    viewMode: WardrobeViewMode,
    showSearchBar: Boolean,
    onToggleSearch: () -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onOpenSets: () -> Unit,
    onOpenLaundry: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = if (filter.showArchived) "Archived" else "$totalActiveCount active garments",
                style = MaterialTheme.typography.titleMedium
            )
            if (filter.activeFilterCount > 0) {
                Text(
                    text = "${filter.activeFilterCount} filter(s) • ${filter.sortOrder.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = "Sorted by ${filter.sortOrder.label.lowercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AssistChip(
                onClick = onOpenLaundry,
                label = { Text("Laundry") },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.LocalLaundryService,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            Spacer(modifier = Modifier.width(6.dp))
            AssistChip(
                onClick = onOpenSets,
                label = { Text("Sets") },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.Style,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            IconButton(onClick = onToggleSearch) {
                Icon(
                    imageVector = if (showSearchBar) Icons.Outlined.Close else Icons.Outlined.Search,
                    contentDescription = "Search wardrobe"
                )
            }
            IconButton(onClick = onOpenFilterSheet) {
                BadgedBox(
                    badge = {
                        if (filter.activeFilterCount > 0) {
                            Badge { Text("${filter.activeFilterCount}") }
                        }
                    }
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = "Filter and sort")
                }
            }
            IconButton(onClick = onToggleViewMode) {
                Icon(
                    imageVector = if (viewMode == WardrobeViewMode.GRID) {
                        Icons.AutoMirrored.Outlined.ViewList
                    } else {
                        Icons.Outlined.GridView
                    },
                    contentDescription = "Switch view mode"
                )
            }
        }
    }
}

@Composable
private fun SelectionActionBar(
    selectedCount: Int,
    onClearSelection: () -> Unit,
    onChangeAvailability: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClearSelection) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancel selection")
                }
                Text(
                    text = "$selectedCount selected",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Row {
                IconButton(onClick = onChangeAvailability) {
                    Icon(Icons.Outlined.Inventory2, contentDescription = "Change availability")
                }
                IconButton(onClick = onArchive) {
                    Icon(Icons.Outlined.Archive, contentDescription = "Archive selected")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Delete selected",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChipRow(
    selectedCategory: GarmentCategory?,
    onSelectCategory: (GarmentCategory?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onSelectCategory(null) },
                label = { Text("All") }
            )
        }
        items(GarmentCategory.activeEntries, key = { it.code }) { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = {
                    onSelectCategory(if (selectedCategory == category) null else category)
                },
                label = { Text(category.displayName) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GarmentGridCard(
    item: GarmentWithPhotos,
    photoStorageManager: PhotoStorageManager,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val g = item.garment
    val thumbPath = item.primaryPhoto?.let {
        photoStorageManager.resolveFile(it.thumbnailRelativePath ?: it.relativePath).absolutePath
    }
    val unavailable = !g.availability.isWearableCandidate

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.9f)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .alpha(if (unavailable) 0.65f else 1f),
                contentAlignment = Alignment.Center
            ) {
                LocalPhotoImage(
                    filePath = thumbPath,
                    contentDescription = g.displayName,
                    contentScale = ContentScale.Crop,
                    maxEdgePx = 420,
                    modifier = Modifier.fillMaxSize(),
                    fallback = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(g.category),
                                contentDescription = g.category.displayName,
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            GarmentColorDot(color = g.primaryColor.color, sizeDp = 18)
                        }
                    }
                )

                if (g.isFavourite) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                            .padding(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Favourite",
                            modifier = Modifier.size(16.dp),
                            tint = AttireBrandColors.ChampagneGold
                        )
                    }
                }

                if (g.availability != GarmentAvailability.READY) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = g.availability.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = g.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GarmentColorDot(color = g.primaryColor.color, sizeDp = 12)
                    Text(
                        text = buildString {
                            append(g.subtype ?: g.category.displayName)
                            append(" • ")
                            append(g.primaryColor.color.displayName)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GarmentListCard(
    item: GarmentWithPhotos,
    photoStorageManager: PhotoStorageManager,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val g = item.garment
    val thumbPath = item.primaryPhoto?.let {
        photoStorageManager.resolveFile(it.thumbnailRelativePath ?: it.relativePath).absolutePath
    }

    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                LocalPhotoImage(
                    filePath = thumbPath,
                    contentDescription = g.displayName,
                    contentScale = ContentScale.Crop,
                    maxEdgePx = 200,
                    modifier = Modifier.fillMaxSize(),
                    fallback = {
                        Icon(
                            imageVector = categoryIcon(g.category),
                            contentDescription = g.category.displayName,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = g.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GarmentColorDot(color = g.primaryColor.color, sizeDp = 12)
                    Text(
                        text = "${g.subtype ?: g.category.displayName} • ${g.primaryColor.color.displayName} • ${g.availability.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (g.isFavourite) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Favourite",
                    tint = AttireBrandColors.ChampagneGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterAndSortBottomSheet(
    filter: WardrobeFilterState,
    sets: List<com.attire.wardrobe.core.model.GarmentSet>,
    availableBrands: List<String>,
    onUpdateFilter: ((WardrobeFilterState) -> WardrobeFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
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
                Text("Filter & Sort", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onClearFilters) {
                    Text("Clear all")
                }
            }

            Text("Sort by", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WardrobeSortOrder.entries.forEach { order ->
                    FilterChip(
                        selected = filter.sortOrder == order,
                        onClick = { onUpdateFilter { it.copy(sortOrder = order) } },
                        label = { Text(order.label) }
                    )
                }
            }

            Text("Quick toggles", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.favouritesOnly,
                    onClick = { onUpdateFilter { it.copy(favouritesOnly = !it.favouritesOnly) } },
                    label = { Text("Favourites") }
                )
                FilterChip(
                    selected = filter.showArchived,
                    onClick = { onUpdateFilter { it.copy(showArchived = !it.showArchived) } },
                    label = { Text("Archived") }
                )
            }

            Text("Availability", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GarmentAvailability.entries
                    .filter { it != GarmentAvailability.ARCHIVED }
                    .forEach { availability ->
                        FilterChip(
                            selected = filter.availability == availability,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(availability = if (it.availability == availability) null else availability)
                                }
                            },
                            label = { Text(availability.displayName) }
                        )
                    }
            }

            Text("Primary colour", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GarmentColor.entries.forEach { color ->
                    FilterChip(
                        selected = filter.primaryColor == color,
                        onClick = {
                            onUpdateFilter {
                                it.copy(primaryColor = if (it.primaryColor == color) null else color)
                            }
                        },
                        leadingIcon = { GarmentColorDot(color = color, sizeDp = 12) },
                        label = { Text(color.displayName) }
                    )
                }
            }

            Text("Pattern", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GarmentPattern.entries.forEach { pattern ->
                    FilterChip(
                        selected = filter.pattern == pattern,
                        onClick = {
                            onUpdateFilter {
                                it.copy(pattern = if (it.pattern == pattern) null else pattern)
                            }
                        },
                        label = { Text(pattern.displayName) }
                    )
                }
            }

            Text("Warmth", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GarmentWarmth.entries.forEach { warmth ->
                    FilterChip(
                        selected = filter.warmth == warmth,
                        onClick = {
                            onUpdateFilter {
                                it.copy(warmth = if (it.warmth == warmth) null else warmth)
                            }
                        },
                        label = { Text(warmth.displayName) }
                    )
                }
            }

            Text("Formality", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FormalityLevel.entries.forEach { formality ->
                    FilterChip(
                        selected = filter.formality == formality,
                        onClick = {
                            onUpdateFilter {
                                it.copy(formality = if (it.formality == formality) null else formality)
                            }
                        },
                        label = { Text(formality.displayName) }
                    )
                }
            }

            if (availableBrands.isNotEmpty()) {
                Text("Brand", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableBrands.forEach { brandName ->
                        FilterChip(
                            selected = filter.brand.equals(brandName, ignoreCase = true),
                            onClick = {
                                onUpdateFilter {
                                    it.copy(brand = if (it.brand.equals(brandName, ignoreCase = true)) null else brandName)
                                }
                            },
                            label = { Text(brandName) }
                        )
                    }
                }
            }

            if (sets.isNotEmpty()) {
                Text("Garment set", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sets.forEach { set ->
                        FilterChip(
                            selected = filter.setId == set.id,
                            onClick = {
                                onUpdateFilter {
                                    it.copy(setId = if (it.setId == set.id) null else set.id)
                                }
                            },
                            label = { Text(set.label) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
