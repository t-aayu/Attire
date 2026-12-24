package com.attire.wardrobe.feature.wardrobe

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.attire.wardrobe.core.design.AttireBrandColors
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.design.LocalPhotoImage
import com.attire.wardrobe.core.design.categoryIcon
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentPhoto
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.GarmentWearStats
import com.attire.wardrobe.data.repository.GarmentWithPhotos
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GarmentDetailsScreen(
    garmentWithPhotos: GarmentWithPhotos?,
    associatedSet: GarmentSet?,
    wearStats: GarmentWearStats? = null,
    photoStorageManager: PhotoStorageManager,
    onNavigateBack: () -> Unit,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onToggleFavourite: (Boolean) -> Unit,
    onChangeAvailability: (GarmentAvailability) -> Unit,
    onArchive: () -> Unit,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    onOpenSets: () -> Unit,
    wearCounters: com.attire.wardrobe.core.model.GarmentWearCounters? = null,
    reusabilityConfig: com.attire.wardrobe.core.model.ReusabilityConfig = com.attire.wardrobe.core.model.ReusabilityConfig(),
    onMarkIroned: () -> Unit = {},
    onMarkClean: () -> Unit = {},
    onMarkReusable: () -> Unit = {},
    compatibilitySummary: com.attire.wardrobe.core.model.GarmentCompatibilitySummary? = null,
    onBuildOutfitWithGarment: (String) -> Unit = {}
) {
    var zoomPhoto by remember { mutableStateOf<GarmentPhoto?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(garmentWithPhotos?.garment?.displayName ?: "Garment") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (garmentWithPhotos != null) {
                        IconButton(onClick = { onToggleFavourite(garmentWithPhotos.garment.isFavourite) }) {
                            Icon(
                                imageVector = if (garmentWithPhotos.garment.isFavourite) {
                                    Icons.Filled.Star
                                } else {
                                    Icons.Outlined.StarBorder
                                },
                                contentDescription = "Toggle favourite",
                                tint = if (garmentWithPhotos.garment.isFavourite) {
                                    AttireBrandColors.ChampagneGold
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit garment")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (garmentWithPhotos == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("Garment not found", style = MaterialTheme.typography.bodyMedium)
            }
            return@Scaffold
        }

        val g = garmentWithPhotos.garment
        val primary = garmentWithPhotos.primaryPhoto

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Primary Photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable(enabled = primary != null) { zoomPhoto = primary },
                contentAlignment = Alignment.Center
            ) {
                val path = primary?.let { photoStorageManager.resolveFile(it.relativePath).absolutePath }
                LocalPhotoImage(
                    filePath = path,
                    contentDescription = g.displayName,
                    contentScale = ContentScale.Crop,
                    maxEdgePx = 1000,
                    modifier = Modifier.fillMaxSize(),
                    fallback = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(g.category),
                                contentDescription = g.category.displayName,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "No photograph",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                )
            }

            if (garmentWithPhotos.photos.size > 1) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(garmentWithPhotos.photos, key = { it.id }) { photo ->
                        val thumbPath = photoStorageManager
                            .resolveFile(photo.thumbnailRelativePath ?: photo.relativePath)
                            .absolutePath
                        LocalPhotoImage(
                            filePath = thumbPath,
                            contentDescription = "Additional garment photograph",
                            contentScale = ContentScale.Crop,
                            maxEdgePx = 240,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { zoomPhoto = photo }
                        )
                    }
                }
            }

            // Core attributes card
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(g.displayName, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = listOfNotNull(g.category.displayName, g.subtype).joinToString(" • "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GarmentColorDot(color = g.primaryColor.color, sizeDp = 16)
                        Text(
                            text = "Primary: ${g.primaryColor.color.displayName}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        g.secondaryColor?.let { sec ->
                            Spacer(Modifier.width(8.dp))
                            GarmentColorDot(color = sec.color, sizeDp = 16)
                            Text(
                                text = "Secondary: ${sec.color.displayName}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Text(
                        text = "Pattern: ${g.pattern.displayName} • Warmth: ${g.warmth.displayName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Availability quick change
            Text("Availability", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (g.archivedAtEpochMs != null) {
                Text(
                    text = "This garment is archived.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GarmentAvailability.entries
                        .filter { it != GarmentAvailability.ARCHIVED }
                        .forEach { status ->
                            FilterChip(
                                selected = g.availability == status,
                                onClick = { onChangeAvailability(status) },
                                label = { Text(status.displayName) }
                            )
                        }
                }
            }

            // Reusability & Maintenance (Shirts, Trousers, and general cleaning)
            if (wearCounters != null) {
                HorizontalDivider()
                Text("Reusability & Maintenance", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailRow("Condition", g.condition.displayName)
                        DetailRow("Worn since cleaning", "${wearCounters.wearsSinceCleaning}")
                        if (g.category == com.attire.wardrobe.core.model.GarmentCategory.SHIRT) {
                            DetailRow("Ironing type", (g.shirtIroningType ?: com.attire.wardrobe.core.model.ShirtIroningType.UNKNOWN).displayName)
                            DetailRow("Worn since ironing", "${wearCounters.wearsSinceIroning}")
                            val nehruEval = com.attire.wardrobe.domain.compatibility.ReusabilityEvaluator.evaluateShirtForCombination(
                                shirt = g,
                                counters = wearCounters,
                                sleevesCovered = false,
                                hasNehruLayer = true,
                                config = reusabilityConfig
                            )
                            val blazerEval = com.attire.wardrobe.domain.compatibility.ReusabilityEvaluator.evaluateShirtForCombination(
                                shirt = g,
                                counters = wearCounters,
                                sleevesCovered = true,
                                hasNehruLayer = false,
                                config = reusabilityConfig
                            )
                            DetailRow(
                                "With Nehru Jacket",
                                if (nehruEval.remainingWears > 0) "${nehruEval.remainingWears} wear(s) remaining" else "Needs ironing"
                            )
                            DetailRow(
                                "With Blazer / Suit",
                                if (blazerEval.remainingWears > 0) "${blazerEval.remainingWears} wear(s) remaining" else "Needs ironing"
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (g.category == com.attire.wardrobe.core.model.GarmentCategory.SHIRT) {
                                OutlinedButton(onClick = onMarkIroned) { Text("Mark as Ironed") }
                            }
                            OutlinedButton(onClick = onMarkClean) { Text("Mark as Clean") }
                            OutlinedButton(onClick = onMarkReusable) { Text("Mark Reusable") }
                        }
                    }
                }
            }

            // Wear history & statistics
            HorizontalDivider()
            Text("Wear History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            ElevatedCard(
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (wearStats == null || wearStats.wearSessionCount == 0) {
                        Text(
                            text = "No recorded wear history",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val lastWornText = when (val days = wearStats.daysSinceLastWear) {
                            0 -> "Today (${wearStats.lastWornDateIso})"
                            1 -> "1 day ago (${wearStats.lastWornDateIso})"
                            null -> wearStats.lastWornDateIso ?: "Unknown"
                            else -> "$days days ago (${wearStats.lastWornDateIso})"
                        }
                        DetailRow("Last worn", lastWornText)
                        DetailRow("Distinct wear days", "${wearStats.distinctWearDays}")
                        DetailRow("Recorded sessions", "${wearStats.wearSessionCount}")
                        if (wearStats.recentRecords.isNotEmpty()) {
                            Text(
                                text = "Recent: " + wearStats.recentRecords.take(3).joinToString(" • ") {
                                    "${it.localDateIso} (${it.segment.displayName})"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Compatible Combinations & Recommendation Diagnostics (§8, §15)
            if (compatibilitySummary != null) {
                HorizontalDivider()
                Text(
                    "Compatible Combinations",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                compatibilitySummary.supportingDescription?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Status: ${compatibilitySummary.statusSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (compatibilitySummary.isCurrentlyEligible) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    }
                )
                if (compatibilitySummary.compatibleTemplates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        compatibilitySummary.compatibleTemplates.forEach { tpl ->
                            Text("• ${tpl.name}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (compatibilitySummary.isCurrentlyEligible) {
                    OutlinedButton(
                        onClick = { onBuildOutfitWithGarment(g.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Build outfit with this item")
                    }
                }
            }

            // Optional metadata (only non-empty)
            val hasOptional = g.formalityTags.isNotEmpty() ||
                !g.brand.isNullOrBlank() ||
                !g.fabricOrTexture.isNullOrBlank() ||
                g.seasonTags.isNotEmpty() ||
                !g.careNotes.isNullOrBlank() ||
                !g.notes.isNullOrBlank() ||
                associatedSet != null

            if (hasOptional) {
                HorizontalDivider()
                Text("Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (g.formalityTags.isNotEmpty()) {
                        DetailRow("Formality", g.formalityTags.joinToString(", ") { it.displayName })
                    }
                    g.brand?.let { DetailRow("Brand", it) }
                    g.fabricOrTexture?.let { DetailRow("Fabric / texture", it) }
                    if (g.seasonTags.isNotEmpty()) {
                        DetailRow("Seasons", g.seasonTags.joinToString(", "))
                    }
                    associatedSet?.let { set ->
                        val policyLabel = if (set.standalonePolicy == SetStandalonePolicy.ALLOW_SEPARATE_USE) {
                            "May be worn separately"
                        } else {
                            "Worn only as a matching set"
                        }
                        DetailRow("Garment set", "${set.label} ($policyLabel)")
                        TextButton(onClick = onOpenSets) {
                            Text("Manage garment sets")
                        }
                    }
                    g.careNotes?.let { DetailRow("Care", it) }
                    g.notes?.let { DetailRow("Notes", it) }
                }
            }

            HorizontalDivider()
            val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }
            Text(
                text = "Added: ${formatter.format(Date(g.createdAtEpochMs))}\nUpdated: ${formatter.format(Date(g.updatedAtEpochMs))}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDuplicate,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Duplicate")
                }
                if (g.archivedAtEpochMs == null) {
                    OutlinedButton(
                        onClick = onArchive,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Archive")
                    }
                } else {
                    OutlinedButton(
                        onClick = onRestore,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }

            TextButton(
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Delete permanently", color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(16.dp))
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete permanently?") },
            text = {
                Text("This will permanently remove this garment and its exclusively owned photographs.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeletePermanently()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    zoomPhoto?.let { photo ->
        SimpleZoomPhotoDialog(
            filePath = photoStorageManager.resolveFile(photo.relativePath).absolutePath,
            onDismiss = { zoomPhoto = null }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun SimpleZoomPhotoDialog(
    filePath: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (scale * zoomChange).coerceIn(1f, 4f)
        scale = next
        offset = if (next == 1f) Offset.Zero else offset + panChange
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
            Box(modifier = Modifier.fillMaxSize()) {
                LocalPhotoImage(
                    filePath = filePath,
                    contentDescription = "Full-size garment photograph",
                    contentScale = ContentScale.Fit,
                    maxEdgePx = 1600,
                    modifier = Modifier
                        .fillMaxSize()
                        .transformable(transformState)
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}
