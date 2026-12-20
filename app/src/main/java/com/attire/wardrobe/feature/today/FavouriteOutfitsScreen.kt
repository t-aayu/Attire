package com.attire.wardrobe.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.Outfit
import com.attire.wardrobe.core.model.OutfitItem
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import com.attire.wardrobe.domain.compatibility.HardConstraintEvaluator
import com.attire.wardrobe.core.model.OutfitContext
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavouriteOutfitsScreen(
    favourites: List<FavouriteOutfit>,
    wardrobeById: Map<String, GarmentWithPhotos>,
    sets: List<GarmentSet>,
    activeTemplate: DressCodeTemplate,
    onBack: () -> Unit,
    onUseFavourite: (Outfit) -> Unit,
    onRenameFavourite: (String, String) -> Unit,
    onDuplicateFavourite: (String) -> Unit,
    onDeleteFavourite: (String) -> Unit
) {
    var renamingTarget by remember { mutableStateOf<FavouriteOutfit?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favourite Outfits") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (favourites.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.FavoriteBorder,
                title = "No favourite outfits yet",
                description = "Save combinations from Today or Wear History to reuse them later.",
                footnote = "Validated against current availability",
                modifier = Modifier
                    .padding(innerPadding)
                    .padding(16.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(favourites, key = { it.id }) { fav ->
                    val validationIssues = remember(fav, wardrobeById, sets, activeTemplate) {
                        validateFavourite(fav, wardrobeById.mapValues { it.value.garment }, sets, activeTemplate)
                    }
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
                                Text(fav.name, style = MaterialTheme.typography.titleMedium)
                                Row {
                                    IconButton(onClick = { renamingTarget = fav }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Rename")
                                    }
                                    IconButton(onClick = { onDuplicateFavourite(fav.id) }) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate")
                                    }
                                    IconButton(onClick = { onDeleteFavourite(fav.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                                    }
                                }
                            }
                            fav.items.forEach { item ->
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
                            if (validationIssues.isNotEmpty()) {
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
                                        text = validationIssues.joinToString(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            fav.notes?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            OutlinedButton(
                                onClick = {
                                    val outfit = Outfit(
                                        name = fav.name,
                                        templateId = fav.templateId ?: activeTemplate.id,
                                        source = OutfitSource.FAVOURITE,
                                        items = fav.items.map { item ->
                                            OutfitItem(
                                                garmentId = item.garmentId,
                                                role = item.role,
                                                displayNameSnapshot = item.displayNameSnapshot,
                                                primaryColorSnapshot = item.primaryColor
                                            )
                                        },
                                        isCompliantWithTemplate = validationIssues.isEmpty(),
                                        createdAtEpochMs = System.currentTimeMillis()
                                    )
                                    onUseFavourite(outfit)
                                    onBack()
                                },
                                enabled = validationIssues.none { it.contains("archived") || it.contains("removed") || it.contains("unavailable") || it.contains("laundry") || it.contains("dry cleaning") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Use This Outfit")
                            }
                        }
                    }
                }
            }
        }
    }

    renamingTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingTarget = null },
            title = { Text("Rename Favourite Outfit") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            onRenameFavourite(target.id, newName)
                            renamingTarget = null
                        }
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingTarget = null }) { Text("Cancel") }
            }
        )
    }
}

private fun validateFavourite(
    fav: FavouriteOutfit,
    garmentsById: Map<String, Garment>,
    sets: List<GarmentSet>,
    activeTemplate: DressCodeTemplate
): List<String> {
    val issues = mutableListOf<String>()
    val assignments = LinkedHashMap<com.attire.wardrobe.core.model.OutfitSlotRole, Garment>()
    for (item in fav.items) {
        val g = garmentsById[item.garmentId]
        if (g == null) {
            issues += "${item.displayNameSnapshot} was removed from wardrobe."
            continue
        }
        if (g.archivedAtEpochMs != null) {
            issues += "${g.displayName} is archived."
        } else if (!g.availability.isWearableCandidate) {
            issues += "${g.displayName} is ${g.availability.displayName.lowercase()}."
        }
        assignments[item.role] = g
    }
    if (issues.isEmpty() && assignments.isNotEmpty()) {
        val ctx = OutfitContext(
            localDateIso = LocalDate.now().toString(),
            zoneId = ZoneId.systemDefault().id,
            templateId = activeTemplate.id
        )
        val failures = HardConstraintEvaluator.validateAssignment(
            assignments = assignments,
            template = activeTemplate,
            context = ctx,
            setById = sets.associateBy { it.id },
            blockedPairs = emptySet()
        )
        issues += failures.map { it.reason }
    }
    return issues.distinct()
}
