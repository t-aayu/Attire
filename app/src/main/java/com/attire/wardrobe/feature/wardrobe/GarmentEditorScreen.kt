package com.attire.wardrobe.feature.wardrobe

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.attire.wardrobe.core.design.AttireBrandColors
import com.attire.wardrobe.core.design.ColorSwatchOption
import com.attire.wardrobe.core.design.GarmentColorDot
import com.attire.wardrobe.core.design.LocalPhotoImage
import com.attire.wardrobe.core.model.FormalityLevel
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentPhoto
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.domain.wardrobe.ColorConfidence

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GarmentEditorScreen(
    uiState: GarmentEditorUiState,
    photoStorageManager: PhotoStorageManager,
    viewModel: GarmentEditorViewModel,
    onNavigateBack: () -> Unit
) {
    var showUnsavedDialog by remember { mutableStateOf(false) }
    var showOptionalSection by remember { mutableStateOf(false) }
    var showSecondaryColorPicker by remember { mutableStateOf(uiState.secondaryColor != null) }
    var inspectingPhoto by remember { mutableStateOf<GarmentPhoto?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var replacingPhotoId by rememberSaveable { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetReplace = replacingPhotoId
        replacingPhotoId = null
        if (uri != null) {
            viewModel.addPhotoFromUri(uri, replacePhotoId = targetReplace)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        val targetReplace = replacingPhotoId
        pendingCameraUri = null
        replacingPhotoId = null
        if (success && uri != null) {
            viewModel.addPhotoFromUri(uri, replacePhotoId = targetReplace)
        }
    }

    val handleBack: () -> Unit = {
        if (uiState.hasUnsavedChanges) {
            showUnsavedDialog = true
        } else {
            viewModel.discardUnsavedPhotos()
            onNavigateBack()
        }
    }

    BackHandler(onBack = handleBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (uiState.isEditMode) "Edit garment" else "Add garment")
                },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    TextButton(
                        modifier = Modifier.testTag("editor_save_button"),
                        enabled = !uiState.isSaving && !uiState.isLoading,
                        onClick = { viewModel.save(addAnother = false, onSaved = onNavigateBack) }
                    ) {
                        Text(if (uiState.isSaving) "Saving…" else "Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            uiState.errorMessage?.let { msg ->
                ElevatedCard(
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = viewModel::dismissError) {
                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss")
                        }
                    }
                }
            }

            // 1. Category (Mandatory)
            SectionHeader(title = "Category")
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val categoriesToShow = if (uiState.category == GarmentCategory.WAISTCOAT) {
                    GarmentCategory.activeEntries + GarmentCategory.WAISTCOAT
                } else {
                    GarmentCategory.activeEntries
                }
                categoriesToShow.forEach { category ->
                    FilterChip(
                        selected = uiState.category == category,
                        onClick = { viewModel.selectCategory(category) },
                        label = { Text(category.displayName) }
                    )
                }
            }

            // 2. Photographs (Optional, up to 5)
            SectionHeader(title = "Photographs (${uiState.photos.size}/${PhotoStorageManager.MAX_PHOTOS_PER_GARMENT})")
            if (uiState.isProcessingPhoto) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    enabled = uiState.photos.size < PhotoStorageManager.MAX_PHOTOS_PER_GARMENT,
                    onClick = {
                        val uri = viewModel.createCameraUri()
                        pendingCameraUri = uri
                        replacingPhotoId = null
                        cameraLauncher.launch(uri)
                    }
                ) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
                OutlinedButton(
                    enabled = uiState.photos.size < PhotoStorageManager.MAX_PHOTOS_PER_GARMENT,
                    onClick = {
                        replacingPhotoId = null
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
            }

            if (uiState.photos.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(uiState.photos, key = { it.id }) { photo ->
                        val thumbPath = photoStorageManager
                            .resolveFile(photo.thumbnailRelativePath ?: photo.relativePath)
                            .absolutePath
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (photo.isPrimary) 2.dp else 1.dp,
                                    color = if (photo.isPrimary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { inspectingPhoto = photo }
                        ) {
                            LocalPhotoImage(
                                filePath = thumbPath,
                                contentDescription = "Garment photo",
                                contentScale = ContentScale.Crop,
                                maxEdgePx = 320,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (photo.isPrimary) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(6.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "Primary",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.removePhoto(photo.id) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(28.dp)
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Remove photo",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Icon(
                                    Icons.Outlined.Colorize,
                                    contentDescription = "Tap to sample or zoom",
                                    modifier = Modifier
                                        .padding(4.dp)
                                        .size(14.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Tap any photo to zoom, sample a colour directly, or set as primary.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3. Colour Detection Suggestion Banner
            uiState.detectionResult?.let { result ->
                result.primaryCandidate?.let { candidate ->
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Suggested colour: ${candidate.color.displayName}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                GarmentColorDot(color = candidate.color, sizeDp = 16)
                            }
                            if (result.confidence == ColorConfidence.CHECK_COLOR) {
                                Text(
                                    text = "Check colour — lighting or background may affect detection. Tap the photo to sample or choose below.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (uiState.primaryColor.color != candidate.color || !uiState.primaryColor.isConfirmed) {
                                    AssistChip(
                                        onClick = viewModel::acceptDetectedPrimaryColor,
                                        label = { Text("Accept ${candidate.color.displayName}") }
                                    )
                                }
                                val primaryPhoto = uiState.photos.firstOrNull { it.isPrimary } ?: uiState.photos.firstOrNull()
                                if (primaryPhoto != null) {
                                    AssistChip(
                                        onClick = { inspectingPhoto = primaryPhoto },
                                        label = { Text("Tap photo to sample") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (uiState.category == GarmentCategory.SHIRT) {
                SectionHeader(title = "Shirt Ironing Type")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.attire.wardrobe.core.model.ShirtIroningType.entries.forEach { ironingType ->
                        FilterChip(
                            selected = uiState.shirtIroningType == ironingType,
                            onClick = { viewModel.selectShirtIroningType(ironingType) },
                            label = { Text(ironingType.displayName) }
                        )
                    }
                }
            }

            // 4. Primary Colour Palette
            SectionHeader(title = "Primary colour: ${uiState.primaryColor.color.displayName}")
            ColorPaletteGrid(
                selectedColor = uiState.primaryColor.color,
                onSelectColor = viewModel::selectPrimaryColor
            )

            // Optional Secondary Colour
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Secondary colour: ${uiState.secondaryColor?.color?.displayName ?: "None"}",
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(
                    onClick = {
                        showSecondaryColorPicker = !showSecondaryColorPicker
                        if (!showSecondaryColorPicker) {
                            viewModel.selectSecondaryColor(null)
                        }
                    }
                ) {
                    Text(if (showSecondaryColorPicker) "Remove" else "Add secondary")
                }
            }
            if (showSecondaryColorPicker) {
                ColorPaletteGrid(
                    selectedColor = uiState.secondaryColor?.color ?: GarmentColor.UNKNOWN,
                    onSelectColor = { color ->
                        viewModel.selectSecondaryColor(
                            if (color == GarmentColor.UNKNOWN) null else color
                        )
                    }
                )
            }

            // 5. Brand (easily accessible in Add/Edit workflow) & Name
            SectionHeader(title = "Brand (optional)")
            OutlinedTextField(
                value = uiState.brand,
                onValueChange = viewModel::updateBrand,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Brand (e.g. Louis Philippe, Raymond)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = if (uiState.brand.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.updateBrand("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear brand")
                        }
                    }
                } else {
                    null
                }
            )
            if (uiState.brandSuggestions.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    uiState.brandSuggestions.forEach { suggested ->
                        AssistChip(
                            onClick = { viewModel.selectSuggestedBrand(suggested) },
                            label = { Text(suggested) }
                        )
                    }
                }
            }

            SectionHeader(title = "Name")
            OutlinedTextField(
                value = uiState.displayName,
                onValueChange = viewModel::updateDisplayName,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Garment name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = {
                    TextButton(onClick = viewModel::regenerateName) {
                        Text("Regenerate")
                    }
                }
            )

            // 6. Pattern
            SectionHeader(title = "Pattern")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GarmentPattern.entries.forEach { pattern ->
                    FilterChip(
                        selected = uiState.pattern == pattern,
                        onClick = { viewModel.selectPattern(pattern) },
                        label = { Text(pattern.displayName) }
                    )
                }
            }

            // 7. Warmth
            SectionHeader(title = "Warmth")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GarmentWarmth.entries.forEach { warmth ->
                    FilterChip(
                        selected = uiState.warmth == warmth,
                        onClick = { viewModel.selectWarmth(warmth) },
                        label = { Text(warmth.displayName) }
                    )
                }
            }
            Text(
                text = warmthDescription(uiState.warmth),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 8. Availability
            SectionHeader(title = "Availability")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GarmentAvailability.entries
                    .filter { it != GarmentAvailability.ARCHIVED }
                    .forEach { availability ->
                        FilterChip(
                            selected = uiState.availability == availability,
                            onClick = { viewModel.selectAvailability(availability) },
                            label = { Text(availability.displayName) }
                        )
                    }
            }

            // 9. Collapsible Optional Information
            HorizontalDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showOptionalSection = !showOptionalSection }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Optional details",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (showOptionalSection) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (showOptionalSection) "Collapse" else "Expand"
                )
            }

            if (showOptionalSection) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    val subtypes = GarmentCategory.suggestedSubtypes(uiState.category)
                    if (subtypes.isNotEmpty()) {
                        Text("Subtype", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            subtypes.forEach { sub ->
                                FilterChip(
                                    selected = uiState.subtype.equals(sub, ignoreCase = true),
                                    onClick = {
                                        viewModel.updateSubtype(
                                            if (uiState.subtype.equals(sub, ignoreCase = true)) "" else sub
                                        )
                                    },
                                    label = { Text(sub) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = uiState.subtype,
                        onValueChange = viewModel::updateSubtype,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Custom subtype (optional)") },
                        singleLine = true
                    )

                    Text("Formality", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormalityLevel.entries
                            .filter { it != FormalityLevel.UNKNOWN }
                            .forEach { level ->
                                FilterChip(
                                    selected = level in uiState.formalityTags,
                                    onClick = { viewModel.toggleFormality(level) },
                                    label = { Text(level.displayName) }
                                )
                            }
                    }

                    OutlinedTextField(
                        value = uiState.fabricOrTexture,
                        onValueChange = viewModel::updateFabricOrTexture,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Fabric or texture notes (optional)") },
                        singleLine = true
                    )

                    Text("Season suitability", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Summer", "Winter", "Monsoon", "All-season").forEach { season ->
                            FilterChip(
                                selected = season in uiState.seasonTags,
                                onClick = { viewModel.toggleSeason(season) },
                                label = { Text(season) }
                            )
                        }
                    }

                    Text("Care instructions (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Machine washable", "Dry clean only", "Hand wash", "Requires ironing").forEach { preset ->
                            FilterChip(
                                selected = uiState.careNotes == preset,
                                onClick = {
                                    viewModel.updateCareNotes(if (uiState.careNotes == preset) "" else preset)
                                },
                                label = { Text(preset) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = uiState.careNotes,
                        onValueChange = viewModel::updateCareNotes,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Care notes (optional)") },
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = uiState.notes,
                        onValueChange = viewModel::updateNotes,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Personal notes (optional)") },
                        minLines = 2
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.toggleFavourite() }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.isFavourite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = null,
                                tint = if (uiState.isFavourite) AttireBrandColors.ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Mark as favourite", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(
                            checked = uiState.isFavourite,
                            onCheckedChange = { viewModel.toggleFavourite() }
                        )
                    }

                    if (uiState.availableSets.isNotEmpty()) {
                        Text("Associated garment set", style = MaterialTheme.typography.labelMedium)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = uiState.setId == null,
                                onClick = { viewModel.selectSet(null) },
                                label = { Text("None") }
                            )
                            uiState.availableSets.forEach { set ->
                                FilterChip(
                                    selected = uiState.setId == set.id,
                                    onClick = { viewModel.selectSet(set.id) },
                                    label = { Text(set.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Save Actions
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!uiState.isEditMode) {
                    OutlinedButton(
                        enabled = !uiState.isSaving,
                        onClick = { viewModel.save(addAnother = true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save & add another")
                    }
                }
                Button(
                    enabled = !uiState.isSaving,
                    onClick = { viewModel.save(addAnother = false, onSaved = onNavigateBack) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (uiState.isSaving) "Saving…" else "Save")
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Unsaved changes") },
            text = { Text("You have unsaved changes to this garment.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnsavedDialog = false
                        viewModel.save(addAnother = false, onSaved = onNavigateBack)
                    }
                ) {
                    Text("Save changes")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showUnsavedDialog = false
                            viewModel.discardUnsavedPhotos()
                            onNavigateBack()
                        }
                    ) {
                        Text("Discard", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { showUnsavedDialog = false }) {
                        Text("Continue editing")
                    }
                }
            }
        )
    }

    inspectingPhoto?.let { photo ->
        PhotoInspectAndSampleDialog(
            photo = photo,
            photoStorageManager = photoStorageManager,
            onDismiss = { inspectingPhoto = null },
            onSetPrimary = {
                viewModel.setPrimaryPhoto(photo.id)
                inspectingPhoto = null
            },
            onReplace = {
                replacingPhotoId = photo.id
                inspectingPhoto = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemove = {
                viewModel.removePhoto(photo.id)
                inspectingPhoto = null
            },
            onSampleAtPoint = { normX, normY ->
                viewModel.sampleColorAtPoint(photo, normX, normY)
                inspectingPhoto = null
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ColorPaletteGrid(
    selectedColor: GarmentColor,
    onSelectColor: (GarmentColor) -> Unit
) {
    val allColors = GarmentColor.entries
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        allColors.chunked(2).forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowColors.forEach { color ->
                    ColorSwatchOption(
                        color = color,
                        selected = selectedColor == color,
                        onClick = { onSelectColor(color) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowColors.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun warmthDescription(warmth: GarmentWarmth): String = when (warmth) {
    GarmentWarmth.LIGHT -> "Light: Suitable for relatively warm conditions or minimal layering."
    GarmentWarmth.NORMAL -> "Normal: Ordinary everyday garment."
    GarmentWarmth.WARM -> "Warm: Provides additional insulation."
    GarmentWarmth.HEAVY -> "Heavy: Intended for colder conditions."
    GarmentWarmth.UNKNOWN -> "Unknown: Warmth level not specified."
}

@Composable
private fun PhotoInspectAndSampleDialog(
    photo: GarmentPhoto,
    photoStorageManager: PhotoStorageManager,
    onDismiss: () -> Unit,
    onSetPrimary: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onSampleAtPoint: (Float, Float) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
        scale = nextScale
        offset = if (nextScale == 1f) Offset.Zero else offset + panChange
    }

    val fullPath = photoStorageManager.resolveFile(photo.relativePath).absolutePath

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White)
                    }
                    Text(
                        text = "Tap garment to sample colour • Pinch to zoom",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    IconButton(onClick = { scale = 1f; offset = Offset.Zero }) {
                        Icon(Icons.Outlined.ZoomIn, contentDescription = "Reset zoom", tint = Color.White)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onSizeChanged { boxSize = it }
                        .transformable(state = transformState)
                        .pointerInput(boxSize, scale, offset) {
                            detectTapGestures { tap ->
                                if (boxSize.width > 0 && boxSize.height > 0) {
                                    // Map screen tap back to normalized [0..1] coordinates
                                    val cx = boxSize.width / 2f
                                    val cy = boxSize.height / 2f
                                    val unscaledX = (tap.x - cx - offset.x) / scale + cx
                                    val unscaledY = (tap.y - cy - offset.y) / scale + cy
                                    val normX = (unscaledX / boxSize.width.toFloat()).coerceIn(0f, 1f)
                                    val normY = (unscaledY / boxSize.height.toFloat()).coerceIn(0f, 1f)
                                    onSampleAtPoint(normX, normY)
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LocalPhotoImage(
                        filePath = fullPath,
                        contentDescription = "Full garment photograph",
                        contentScale = ContentScale.Fit,
                        maxEdgePx = 1600,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    if (!photo.isPrimary) {
                        TextButton(onClick = onSetPrimary) {
                            Text("Set primary", color = Color.White)
                        }
                    }
                    TextButton(onClick = onReplace) {
                        Text("Replace", color = Color.White)
                    }
                    TextButton(onClick = onRemove) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}
