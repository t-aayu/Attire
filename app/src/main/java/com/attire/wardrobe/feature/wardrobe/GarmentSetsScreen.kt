package com.attire.wardrobe.feature.wardrobe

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentSet
import com.attire.wardrobe.core.model.GarmentSetMember
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SetStandalonePolicy
import com.attire.wardrobe.core.model.SetType
import com.attire.wardrobe.data.repository.GarmentSetRepository
import com.attire.wardrobe.data.repository.WardrobeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class GarmentSetsUiState(
    val sets: List<GarmentSet> = emptyList(),
    val garments: List<Garment> = emptyList()
)

class GarmentSetsViewModel(
    private val garmentSetRepository: GarmentSetRepository,
    wardrobeRepository: WardrobeRepository
) : ViewModel() {

    val uiState: StateFlow<GarmentSetsUiState> = combine(
        garmentSetRepository.observeAllSets(),
        wardrobeRepository.observeActiveGarments()
    ) { sets, garments ->
        GarmentSetsUiState(sets = sets, garments = garments)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GarmentSetsUiState()
    )

    fun saveSet(
        existingId: String?,
        label: String,
        type: SetType,
        standalonePolicy: SetStandalonePolicy,
        memberGarments: List<Garment>
    ) {
        val setId = existingId ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val members = memberGarments.map { g ->
            GarmentSetMember(
                setId = setId,
                garmentId = g.id,
                role = defaultRoleForCategory(g.category),
                isRequired = true
            )
        }
        viewModelScope.launch {
            garmentSetRepository.saveSet(
                GarmentSet(
                    id = setId,
                    label = label.trim().ifEmpty { "Matching Set" },
                    type = type,
                    standalonePolicy = standalonePolicy,
                    members = members,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now
                )
            )
        }
    }

    fun dissolveSet(setId: String) {
        viewModelScope.launch {
            garmentSetRepository.dissolveSet(setId)
        }
    }

    private fun defaultRoleForCategory(category: GarmentCategory): OutfitSlotRole = when (category) {
        GarmentCategory.SUIT, GarmentCategory.BLAZER -> OutfitSlotRole.SUIT_JACKET
        GarmentCategory.TROUSERS -> OutfitSlotRole.SUIT_TROUSERS
        GarmentCategory.WAISTCOAT -> OutfitSlotRole.WAISTCOAT
        GarmentCategory.TRADITIONAL_WEAR -> OutfitSlotRole.TRADITIONAL_TOP
        else -> OutfitSlotRole.OTHER
    }

    class Factory(
        private val garmentSetRepository: GarmentSetRepository,
        private val wardrobeRepository: WardrobeRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(GarmentSetsViewModel::class.java))
            return GarmentSetsViewModel(garmentSetRepository, wardrobeRepository) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GarmentSetsScreen(
    uiState: GarmentSetsUiState,
    onNavigateBack: () -> Unit,
    onSaveSet: (String?, String, SetType, SetStandalonePolicy, List<Garment>) -> Unit,
    onDissolveSet: (String) -> Unit
) {
    var editingSet by remember { mutableStateOf<GarmentSet?>(null) }
    var showEditorDialog by remember { mutableStateOf(false) }

    val garmentsById = remember(uiState.garments) {
        uiState.garments.associateBy { it.id }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Matching suits & sets") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingSet = null
                    showEditorDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create garment set")
            }
        }
    ) { innerPadding ->
        if (uiState.sets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyStateCard(
                    icon = Icons.Outlined.Style,
                    title = "No matching suits or sets",
                    description = "Link a suit jacket, matching trousers, waistcoat, or traditional ensemble so Attire preserves set integrity.",
                    footnote = "Tap + to create a set from existing garments"
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                items(uiState.sets, key = { it.id }) { set ->
                    ElevatedCard(
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(set.label, style = MaterialTheme.typography.titleMedium)
                                Row {
                                    IconButton(
                                        onClick = {
                                            editingSet = set
                                            showEditorDialog = true
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit set")
                                    }
                                    IconButton(onClick = { onDissolveSet(set.id) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Dissolve set",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }

                            Text(
                                text = when (set.standalonePolicy) {
                                    SetStandalonePolicy.LINKED_ONLY -> "Wear only together as a set"
                                    SetStandalonePolicy.ALLOW_SEPARATE_USE -> "Components may also be worn separately"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val memberNames = set.members.mapNotNull { garmentsById[it.garmentId]?.displayName }
                            Text(
                                text = if (memberNames.isEmpty()) {
                                    "Incomplete set (no linked garments)"
                                } else {
                                    memberNames.joinToString(" • ")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditorDialog) {
        GarmentSetEditorDialog(
            existing = editingSet,
            allGarments = uiState.garments,
            onDismiss = { showEditorDialog = false },
            onSave = { label, type, policy, members ->
                onSaveSet(editingSet?.id, label, type, policy, members)
                showEditorDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GarmentSetEditorDialog(
    existing: GarmentSet?,
    allGarments: List<Garment>,
    onDismiss: () -> Unit,
    onSave: (String, SetType, SetStandalonePolicy, List<Garment>) -> Unit
) {
    var label by remember { mutableStateOf(existing?.label ?: "") }
    var type by remember { mutableStateOf(existing?.type ?: SetType.MATCHING_SUIT) }
    var policy by remember {
        mutableStateOf(existing?.standalonePolicy ?: SetStandalonePolicy.LINKED_ONLY)
    }
    var selectedIds by remember {
        mutableStateOf(existing?.members?.map { it.garmentId }?.toSet() ?: emptySet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create garment set" else "Edit garment set") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Set name (e.g. Navy Lounge Suit)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Set type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        SetType.MATCHING_SUIT to "Matching suit",
                        SetType.TRADITIONAL_ENSEMBLE to "Traditional",
                        SetType.COORDINATED_SET to "Coordinated"
                    ).forEach { (item, title) ->
                        FilterChip(
                            selected = type == item,
                            onClick = { type = item },
                            label = { Text(title) }
                        )
                    }
                }

                Text("Standalone wear policy", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = policy == SetStandalonePolicy.LINKED_ONLY,
                        onClick = { policy = SetStandalonePolicy.LINKED_ONLY },
                        label = { Text("Linked only") }
                    )
                    FilterChip(
                        selected = policy == SetStandalonePolicy.ALLOW_SEPARATE_USE,
                        onClick = { policy = SetStandalonePolicy.ALLOW_SEPARATE_USE },
                        label = { Text("Allow separate wear") }
                    )
                }

                Text("Select garments", style = MaterialTheme.typography.labelMedium)
                if (allGarments.isEmpty()) {
                    Text(
                        "Add garments to your wardrobe first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    allGarments.forEach { garment ->
                        val checked = garment.id in selectedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedIds = if (isChecked) {
                                        selectedIds + garment.id
                                    } else {
                                        selectedIds - garment.id
                                    }
                                }
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = garment.displayName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedGarments = allGarments.filter { it.id in selectedIds }
                    onSave(label, type, policy, selectedGarments)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
