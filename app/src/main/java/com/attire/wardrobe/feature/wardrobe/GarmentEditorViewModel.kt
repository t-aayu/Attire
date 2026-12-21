package com.attire.wardrobe.feature.wardrobe

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.ColorSpec
import com.attire.wardrobe.core.model.FormalityLevel
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import com.attire.wardrobe.core.model.GarmentPhoto
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentWarmth
import com.attire.wardrobe.core.model.ShirtIroningType
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.domain.wardrobe.ColorConfidence
import com.attire.wardrobe.domain.wardrobe.ColorDetectionDefaults
import com.attire.wardrobe.domain.wardrobe.ColorDetectionInput
import com.attire.wardrobe.domain.wardrobe.ColorDetectionResult
import com.attire.wardrobe.domain.wardrobe.ColorDetector
import com.attire.wardrobe.domain.wardrobe.GarmentNameGenerator
import com.attire.wardrobe.domain.wardrobe.NormalizedCropRect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

data class GarmentEditorUiState(
    val garmentId: String = UUID.randomUUID().toString(),
    val isEditMode: Boolean = false,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isProcessingPhoto: Boolean = false,
    val category: GarmentCategory = GarmentCategory.SHIRT,
    val subtype: String = "",
    val displayName: String = "",
    val isNameManuallyEdited: Boolean = false,
    val primaryColor: ColorSpec = ColorSpec(),
    val secondaryColor: ColorSpec? = null,
    val detectionResult: ColorDetectionResult? = null,
    val pattern: GarmentPattern = GarmentPattern.UNKNOWN,
    val warmth: GarmentWarmth = GarmentCategory.SHIRT.defaultWarmth,
    val availability: GarmentAvailability = GarmentAvailability.READY,
    val isFavourite: Boolean = false,
    val formalityTags: Set<FormalityLevel> = emptySet(),
    val brand: String = "",
    val fabricOrTexture: String = "",
    val seasonTags: Set<String> = emptySet(),
    val careNotes: String = "",
    val notes: String = "",
    val setId: String? = null,
    val shirtIroningType: ShirtIroningType = ShirtIroningType.UNKNOWN,
    val photos: List<GarmentPhoto> = emptyList(),
    val availableSets: List<GarmentSet> = emptyList(),
    val existingNames: List<String> = emptyList(),
    val hasUnsavedChanges: Boolean = false,
    val errorMessage: String? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

class GarmentEditorViewModel(
    private val editingGarmentId: String?,
    private val wardrobeRepository: WardrobeRepository,
    private val garmentSetRepository: GarmentSetRepository,
    val photoStorageManager: PhotoStorageManager,
    private val colorDetector: ColorDetector
) : ViewModel() {

    private val _uiState = MutableStateFlow(GarmentEditorUiState())
    val uiState: StateFlow<GarmentEditorUiState> = _uiState.asStateFlow()

    private val newlyImportedPhotos = mutableListOf<GarmentPhoto>()
    private var initialSnapshot: GarmentEditorUiState? = null

    init {
        loadInitialState()
    }

    private fun loadInitialState() {
        viewModelScope.launch {
            val allActive = wardrobeRepository.observeActiveGarments().first()
            val sets = garmentSetRepository.observeAllSets().first()
            val existingNames = allActive
                .filter { it.id != editingGarmentId }
                .map { it.displayName }

            if (editingGarmentId != null) {
                val existing = wardrobeRepository.getGarmentWithPhotos(editingGarmentId)
                if (existing != null) {
                    val g = existing.garment
                    val loaded = GarmentEditorUiState(
                        garmentId = g.id,
                        isEditMode = true,
                        isLoading = false,
                        category = g.category,
                        subtype = g.subtype.orEmpty(),
                        displayName = g.displayName,
                        isNameManuallyEdited = true,
                        primaryColor = g.primaryColor,
                        secondaryColor = g.secondaryColor,
                        pattern = g.pattern,
                        warmth = g.warmth,
                        availability = g.availability,
                        isFavourite = g.isFavourite,
                        formalityTags = g.formalityTags,
                        brand = g.brand.orEmpty(),
                        fabricOrTexture = g.fabricOrTexture.orEmpty(),
                        seasonTags = g.seasonTags,
                        careNotes = g.careNotes.orEmpty(),
                        notes = g.notes.orEmpty(),
                        setId = g.setId,
                        shirtIroningType = g.shirtIroningType ?: ShirtIroningType.UNKNOWN,
                        photos = existing.photos,
                        availableSets = sets,
                        existingNames = existingNames,
                        createdAtEpochMs = g.createdAtEpochMs
                    )
                    initialSnapshot = loaded
                    _uiState.value = loaded
                    return@launch
                }
            }

            val defaultCategory = GarmentCategory.SHIRT
            val autoName = GarmentNameGenerator.generateName(
                category = defaultCategory,
                primaryColor = GarmentColor.UNKNOWN,
                pattern = GarmentPattern.UNKNOWN,
                existingNames = existingNames
            )
            val fresh = GarmentEditorUiState(
                isEditMode = false,
                isLoading = false,
                category = defaultCategory,
                displayName = autoName,
                warmth = defaultCategory.defaultWarmth,
                availableSets = sets,
                existingNames = existingNames
            )
            initialSnapshot = fresh
            _uiState.value = fresh
        }
    }

    fun selectCategory(category: GarmentCategory) {
        updateAndRefreshName { state ->
            state.copy(
                category = category,
                warmth = if (!state.isEditMode) category.defaultWarmth else state.warmth
            )
        }
    }

    fun updateDisplayName(name: String) {
        updateState { state ->
            state.copy(
                displayName = name,
                isNameManuallyEdited = name.isNotBlank()
            )
        }
    }

    fun selectPrimaryColor(color: GarmentColor) {
        updateAndRefreshName { state ->
            state.copy(
                primaryColor = ColorSpec(
                    color = color,
                    sampledRgb = state.primaryColor.sampledRgb,
                    source = ColorSource.MANUAL,
                    isConfirmed = true
                )
            )
        }
    }

    fun acceptDetectedPrimaryColor() {
        val candidate = _uiState.value.detectionResult?.primaryCandidate ?: return
        updateAndRefreshName { state ->
            state.copy(
                primaryColor = ColorSpec(
                    color = candidate.color,
                    sampledRgb = candidate.representativeRgb,
                    source = ColorSource.AUTOMATIC,
                    isConfirmed = true,
                    detectionVersion = ColorDetectionDefaults.DETECTION_VERSION
                )
            )
        }
    }

    fun selectSecondaryColor(color: GarmentColor?) {
        updateState { state ->
            state.copy(
                secondaryColor = color?.let {
                    ColorSpec(
                        color = it,
                        source = ColorSource.MANUAL,
                        isConfirmed = true
                    )
                }
            )
        }
    }

    fun selectPattern(pattern: GarmentPattern) {
        updateAndRefreshName { state ->
            state.copy(pattern = pattern)
        }
    }

    fun selectWarmth(warmth: GarmentWarmth) {
        updateState { it.copy(warmth = warmth) }
    }

    fun selectAvailability(availability: GarmentAvailability) {
        updateState { it.copy(availability = availability) }
    }

    fun updateSubtype(subtype: String) {
        updateState { it.copy(subtype = subtype) }
    }

    fun toggleFormality(level: FormalityLevel) {
        updateState { state ->
            val next = if (level in state.formalityTags) {
                state.formalityTags - level
            } else {
                state.formalityTags + level
            }
            state.copy(formalityTags = next)
        }
    }

    fun updateBrand(brand: String) {
        updateState { it.copy(brand = brand) }
    }

    fun updateFabricOrTexture(fabric: String) {
        updateState { it.copy(fabricOrTexture = fabric) }
    }

    fun toggleSeason(season: String) {
        updateState { state ->
            val next = if (season in state.seasonTags) {
                state.seasonTags - season
            } else {
                state.seasonTags + season
            }
            state.copy(seasonTags = next)
        }
    }

    fun updateCareNotes(care: String) {
        updateState { it.copy(careNotes = care) }
    }

    fun updateNotes(notes: String) {
        updateState { it.copy(notes = notes) }
    }

    fun toggleFavourite() {
        updateState { it.copy(isFavourite = !it.isFavourite) }
    }

    fun selectSet(setId: String?) {
        updateState { it.copy(setId = setId) }
    }

    fun createCameraUri(): Uri = photoStorageManager.createTempCameraUri()

    fun addPhotoFromUri(uri: Uri, replacePhotoId: String? = null) {
        val current = _uiState.value
        if (replacePhotoId == null && current.photos.size >= PhotoStorageManager.MAX_PHOTOS_PER_GARMENT) {
            _uiState.value = current.copy(
                errorMessage = "Maximum ${PhotoStorageManager.MAX_PHOTOS_PER_GARMENT} photos per garment."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isProcessingPhoto = true, errorMessage = null)
            val isPrimary = if (replacePhotoId != null) {
                _uiState.value.photos.firstOrNull { it.id == replacePhotoId }?.isPrimary ?: false
            } else {
                _uiState.value.photos.isEmpty()
            }

            val imported = photoStorageManager.importFromUri(
                garmentId = _uiState.value.garmentId,
                sourceUri = uri,
                isPrimary = isPrimary
            )

            if (imported == null) {
                _uiState.value = _uiState.value.copy(
                    isProcessingPhoto = false,
                    errorMessage = "Could not load selected image."
                )
                return@launch
            }

            newlyImportedPhotos += imported
            val updatedPhotos = if (replacePhotoId != null) {
                _uiState.value.photos.map { if (it.id == replacePhotoId) imported else it }
            } else {
                _uiState.value.photos + imported
            }

            updateState { it.copy(photos = updatedPhotos, isProcessingPhoto = false) }

            // Auto-detect only if primary colour was NOT already manually confirmed
            val shouldAutoDetect = isPrimary && !_uiState.value.primaryColor.isConfirmed
            if (shouldAutoDetect) {
                runColorDetection(imported, applySuggestionIfUnconfirmed = true)
            }
        }
    }

    fun setPrimaryPhoto(photoId: String) {
        val updated = _uiState.value.photos.map { it.copy(isPrimary = it.id == photoId) }
        updateState { it.copy(photos = updated) }
    }

    fun removePhoto(photoId: String) {
        val remaining = _uiState.value.photos.filterNot { it.id == photoId }
        val normalized = if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
            remaining.mapIndexed { idx, p -> p.copy(isPrimary = idx == 0) }
        } else {
            remaining
        }
        updateState { it.copy(photos = normalized) }
    }

    fun redetectFromPrimaryPhoto(cropRect: NormalizedCropRect? = null) {
        val primary = _uiState.value.photos.firstOrNull { it.isPrimary }
            ?: _uiState.value.photos.firstOrNull()
            ?: return
        viewModelScope.launch {
            runColorDetection(primary, applySuggestionIfUnconfirmed = true, cropRect = cropRect, forceApply = true)
        }
    }

    fun sampleColorAtPoint(photo: GarmentPhoto, normalizedX: Float, normalizedY: Float) {
        viewModelScope.launch {
            val filePath = photoStorageManager.resolveFile(photo.relativePath).absolutePath
            val candidate = colorDetector.sampleAtPoint(filePath, normalizedX, normalizedY)
                ?: return@launch
            updateAndRefreshName { state ->
                state.copy(
                    primaryColor = ColorSpec(
                        color = candidate.color,
                        sampledRgb = candidate.representativeRgb,
                        source = ColorSource.SAMPLED,
                        isConfirmed = true,
                        detectionVersion = ColorDetectionDefaults.DETECTION_VERSION
                    ),
                    detectionResult = ColorDetectionResult(
                        primaryCandidate = candidate,
                        secondaryCandidate = state.detectionResult?.secondaryCandidate,
                        confidence = ColorConfidence.HIGH,
                        source = ColorSource.SAMPLED
                    )
                )
            }
        }
    }

    private suspend fun runColorDetection(
        photo: GarmentPhoto,
        applySuggestionIfUnconfirmed: Boolean,
        cropRect: NormalizedCropRect? = null,
        forceApply: Boolean = false
    ) {
        val filePath = photoStorageManager.resolveFile(photo.relativePath).absolutePath
        val result = colorDetector.detectColors(
            ColorDetectionInput(imagePath = filePath, cropRect = cropRect)
        )
        val primaryCandidate = result.primaryCandidate
        val secondaryCandidate = result.secondaryCandidate

        updateAndRefreshName { state ->
            val shouldUpdatePrimary = forceApply ||
                (applySuggestionIfUnconfirmed && !state.primaryColor.isConfirmed)
            val newPrimary = if (shouldUpdatePrimary && primaryCandidate != null) {
                ColorSpec(
                    color = primaryCandidate.color,
                    sampledRgb = primaryCandidate.representativeRgb,
                    source = ColorSource.AUTOMATIC,
                    isConfirmed = result.confidence == ColorConfidence.HIGH,
                    detectionVersion = result.detectionVersion
                )
            } else {
                state.primaryColor
            }

            val newSecondary = if (shouldUpdatePrimary && secondaryCandidate != null && state.secondaryColor == null) {
                ColorSpec(
                    color = secondaryCandidate.color,
                    sampledRgb = secondaryCandidate.representativeRgb,
                    source = ColorSource.AUTOMATIC,
                    isConfirmed = false,
                    detectionVersion = result.detectionVersion
                )
            } else {
                state.secondaryColor
            }

            state.copy(
                primaryColor = newPrimary,
                secondaryColor = newSecondary,
                detectionResult = result
            )
        }
    }

    fun save(addAnother: Boolean = false, onSaved: () -> Unit = {}) {
        val current = _uiState.value
        if (current.isSaving) return

        viewModelScope.launch {
            _uiState.value = current.copy(isSaving = true, errorMessage = null)
            val now = System.currentTimeMillis()
            val finalName = current.displayName.trim().ifEmpty {
                GarmentNameGenerator.generateName(
                    category = current.category,
                    primaryColor = current.primaryColor.color,
                    pattern = current.pattern,
                    existingNames = current.existingNames
                )
            }

            val garment = Garment(
                id = current.garmentId,
                category = current.category,
                subtype = current.subtype.trim().ifEmpty { null },
                displayName = finalName,
                availability = current.availability,
                isFavourite = current.isFavourite,
                primaryColor = current.primaryColor,
                secondaryColor = current.secondaryColor,
                pattern = current.pattern,
                warmth = current.warmth,
                formalityTags = current.formalityTags,
                brand = current.brand.trim().ifEmpty { null },
                fabricOrTexture = current.fabricOrTexture.trim().ifEmpty { null },
                seasonTags = current.seasonTags,
                careNotes = current.careNotes.trim().ifEmpty { null },
                notes = current.notes.trim().ifEmpty { null },
                setId = current.setId,
                shirtIroningType = if (current.category == GarmentCategory.SHIRT) current.shirtIroningType else null,
                availabilityUpdatedAtEpochMs = now,
                createdAtEpochMs = current.createdAtEpochMs,
                updatedAtEpochMs = now,
                archivedAtEpochMs = null
            )

            wardrobeRepository.saveGarment(garment, current.photos)
            newlyImportedPhotos.clear()

            if (addAnother) {
                val updatedNames = current.existingNames + finalName
                val retainedCategory = current.category
                val nextAutoName = GarmentNameGenerator.generateName(
                    category = retainedCategory,
                    primaryColor = GarmentColor.UNKNOWN,
                    pattern = GarmentPattern.UNKNOWN,
                    existingNames = updatedNames
                )
                val nextState = GarmentEditorUiState(
                    garmentId = UUID.randomUUID().toString(),
                    isEditMode = false,
                    isLoading = false,
                    isSaving = false,
                    category = retainedCategory,
                    displayName = nextAutoName,
                    isNameManuallyEdited = false,
                    primaryColor = ColorSpec(),
                    secondaryColor = null,
                    detectionResult = null,
                    pattern = GarmentPattern.UNKNOWN,
                    warmth = retainedCategory.defaultWarmth,
                    availability = GarmentAvailability.READY,
                    availableSets = current.availableSets,
                    existingNames = updatedNames
                )
                initialSnapshot = nextState
                _uiState.value = nextState
            } else {
                _uiState.value = _uiState.value.copy(isSaving = false, hasUnsavedChanges = false)
                onSaved()
            }
        }
    }

    fun discardUnsavedPhotos() {
        val toDelete = newlyImportedPhotos.toList()
        newlyImportedPhotos.clear()
        viewModelScope.launch {
            toDelete.forEach { photoStorageManager.deletePhotoFiles(it) }
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun selectShirtIroningType(type: ShirtIroningType) {
        updateState { it.copy(shirtIroningType = type) }
    }

    private fun updateAndRefreshName(transform: (GarmentEditorUiState) -> GarmentEditorUiState) {
        val transformed = transform(_uiState.value)
        val withName = if (!transformed.isNameManuallyEdited) {
            transformed.copy(
                displayName = GarmentNameGenerator.generateName(
                    category = transformed.category,
                    primaryColor = transformed.primaryColor.color,
                    pattern = transformed.pattern,
                    existingNames = transformed.existingNames
                )
            )
        } else {
            transformed
        }
        val dirty = computeDirty(withName)
        _uiState.value = withName.copy(hasUnsavedChanges = dirty)
    }

    private fun updateState(transform: (GarmentEditorUiState) -> GarmentEditorUiState) {
        val updated = transform(_uiState.value)
        val dirty = computeDirty(updated)
        _uiState.value = updated.copy(hasUnsavedChanges = dirty)
    }

    private fun computeDirty(state: GarmentEditorUiState): Boolean {
        val base = initialSnapshot ?: return false
        return state.category != base.category ||
            state.subtype != base.subtype ||
            state.displayName != base.displayName ||
            state.primaryColor.color != base.primaryColor.color ||
            state.secondaryColor?.color != base.secondaryColor?.color ||
            state.pattern != base.pattern ||
            state.warmth != base.warmth ||
            state.availability != base.availability ||
            state.isFavourite != base.isFavourite ||
            state.formalityTags != base.formalityTags ||
            state.brand != base.brand ||
            state.fabricOrTexture != base.fabricOrTexture ||
            state.seasonTags != base.seasonTags ||
            state.notes != base.notes ||
            state.setId != base.setId ||
            state.photos.map { it.id } != base.photos.map { it.id } ||
            state.photos.firstOrNull { it.isPrimary }?.id != base.photos.firstOrNull { it.isPrimary }?.id
    }

    class Factory(
        private val garmentId: String?,
        private val wardrobeRepository: WardrobeRepository,
        private val garmentSetRepository: GarmentSetRepository,
        private val photoStorageManager: PhotoStorageManager,
        private val colorDetector: ColorDetector
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(GarmentEditorViewModel::class.java))
            return GarmentEditorViewModel(
                editingGarmentId = garmentId,
                wardrobeRepository = wardrobeRepository,
                garmentSetRepository = garmentSetRepository,
                photoStorageManager = photoStorageManager,
                colorDetector = colorDetector
            ) as T
        }
    }
}
