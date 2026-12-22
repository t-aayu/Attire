package com.attire.wardrobe.feature.today

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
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
import com.attire.wardrobe.core.design.AttireBrandColors
import com.attire.wardrobe.core.model.DressCodeKind
import com.attire.wardrobe.core.model.DressCodeSlot
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.SeasonalClassification
import com.attire.wardrobe.core.model.SlotRequirement
import com.attire.wardrobe.data.repository.DressTemplateRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class TemplatesViewModel(
    private val repository: DressTemplateRepository
) : ViewModel() {

    val templates: StateFlow<List<DressCodeTemplate>> = repository.observeAllTemplates()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun saveTemplate(template: DressCodeTemplate) {
        viewModelScope.launch { repository.saveTemplate(template) }
    }

    fun duplicateTemplate(source: DressCodeTemplate) {
        viewModelScope.launch {
            repository.saveTemplate(
                source.copy(
                    id = UUID.randomUUID().toString(),
                    name = "${source.name} (Copy)",
                    isBuiltIn = false,
                    isDefault = false,
                    isArchived = false
                )
            )
        }
    }

    fun setDefault(id: String) {
        viewModelScope.launch { repository.setDefaultTemplate(id) }
    }

    fun setArchived(id: String, archived: Boolean) {
        viewModelScope.launch { repository.setArchived(id, archived) }
    }

    fun restoreDefaults() {
        viewModelScope.launch { repository.restoreBuiltInDefaults() }
    }

    class Factory(private val repository: DressTemplateRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(TemplatesViewModel::class.java))
            return TemplatesViewModel(repository) as T
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    templates: List<DressCodeTemplate>,
    onNavigateBack: () -> Unit,
    onSaveTemplate: (DressCodeTemplate) -> Unit,
    onDuplicateTemplate: (DressCodeTemplate) -> Unit,
    onSetDefault: (String) -> Unit,
    onSetArchived: (String, Boolean) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    var editingTemplate by remember { mutableStateOf<DressCodeTemplate?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Dress Code Templates") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onRestoreDefaults) {
                        Icon(Icons.Outlined.Restore, contentDescription = null)
                        Text("Defaults")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTemplate = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Create template")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(templates, key = { it.id }) { template ->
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(template.name, style = MaterialTheme.typography.titleMedium)
                                template.description?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onSetDefault(template.id) }) {
                                    Icon(
                                        imageVector = if (template.isDefault) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "Set default",
                                        tint = if (template.isDefault) AttireBrandColors.ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = {
                                    editingTemplate = template
                                    showEditor = true
                                }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit template")
                                }
                                IconButton(onClick = { onDuplicateTemplate(template) }) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate template")
                                }
                                IconButton(onClick = { onSetArchived(template.id, !template.isArchived) }) {
                                    Icon(
                                        imageVector = if (template.isArchived) Icons.Outlined.Restore else Icons.Outlined.Archive,
                                        contentDescription = if (template.isArchived) "Unarchive" else "Archive"
                                    )
                                }
                            }
                        }
                        val mandatorySummary = template.slots
                            .filter { it.requirement == SlotRequirement.MANDATORY }
                            .joinToString(", ") { it.role.displayName }
                        Text(
                            text = "Required: ${mandatorySummary.ifEmpty { "None" }}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Seasons: ${template.suitableSeasons.joinToString(", ") { it.displayName }} • ${if (template.isEnabled) "Enabled" else "Disabled"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        TemplateEditorDialog(
            existing = editingTemplate,
            onDismiss = { showEditor = false },
            onSave = { updated ->
                onSaveTemplate(updated)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateEditorDialog(
    existing: DressCodeTemplate?,
    onDismiss: () -> Unit,
    onSave: (DressCodeTemplate) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var requiresMatchingSet by remember { mutableStateOf(existing?.requiresMatchingSet ?: false) }
    var isEnabled by remember { mutableStateOf(existing?.isEnabled ?: true) }
    var requiresFormalOuterLayer by remember { mutableStateOf(existing?.requiresFormalOuterLayer ?: true) }
    var dressCodeKind by remember { mutableStateOf(existing?.dressCodeKind ?: DressCodeKind.GENERAL) }
    var suitableSeasons by remember {
        mutableStateOf(existing?.suitableSeasons ?: SeasonalClassification.entries.toSet())
    }

    val editableRoles = listOf(
        OutfitSlotRole.SHIRT to setOf(GarmentCategory.SHIRT, GarmentCategory.CASUAL),
        OutfitSlotRole.TROUSERS to setOf(GarmentCategory.TROUSERS),
        OutfitSlotRole.BLAZER to setOf(GarmentCategory.BLAZER, GarmentCategory.SUIT),
        OutfitSlotRole.NEHRU_JACKET to setOf(GarmentCategory.NEHRU_JACKET, GarmentCategory.WAISTCOAT),
        OutfitSlotRole.TIE to setOf(GarmentCategory.TIE),
        OutfitSlotRole.SWEATER to setOf(GarmentCategory.SWEATER),
        OutfitSlotRole.OVERCOAT to setOf(GarmentCategory.OVERCOAT),
        OutfitSlotRole.THERMAL_TOP to setOf(GarmentCategory.THERMAL_INNERWEAR),
        OutfitSlotRole.THERMAL_BOTTOM to setOf(GarmentCategory.THERMAL_INNERWEAR),
        OutfitSlotRole.SHOES to setOf(GarmentCategory.SHOES),
        OutfitSlotRole.BELT to setOf(GarmentCategory.BELT),
        OutfitSlotRole.SOCKS to setOf(GarmentCategory.SOCKS)
    )

    var slotRequirements by remember {
        mutableStateOf(
            editableRoles.associate { (role, _) ->
                val existingReq = existing?.slots?.firstOrNull { it.role == role }?.requirement
                    ?: if (role in setOf(OutfitSlotRole.SHIRT, OutfitSlotRole.TROUSERS, OutfitSlotRole.SHOES)) {
                        SlotRequirement.MANDATORY
                    } else {
                        SlotRequirement.OPTIONAL
                    }
                role to existingReq
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New dress template" else "Edit template") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Template name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = requiresMatchingSet,
                        onCheckedChange = { requiresMatchingSet = it }
                    )
                    Text("Require matching suit set")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = requiresFormalOuterLayer,
                        onCheckedChange = { requiresFormalOuterLayer = it }
                    )
                    Text("Require formal upper layer (no shirt-only)")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = isEnabled,
                        onCheckedChange = { isEnabled = it }
                    )
                    Text("Enabled for recommendations")
                }
                Text("Dress code profile", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DressCodeKind.entries.forEach { kind ->
                        FilterChip(
                            selected = dressCodeKind == kind,
                            onClick = { dressCodeKind = kind },
                            label = { Text(kind.displayName) }
                        )
                    }
                }
                Text("Suitable seasons", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SeasonalClassification.entries.forEach { season ->
                        val selected = season in suitableSeasons
                        FilterChip(
                            selected = selected,
                            onClick = {
                                suitableSeasons = if (selected && suitableSeasons.size > 1) {
                                    suitableSeasons - season
                                } else {
                                    suitableSeasons + season
                                }
                            },
                            label = { Text(season.displayName) }
                        )
                    }
                }

                editableRoles.forEach { (role, _) ->
                    Text(role.displayName, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SlotRequirement.entries.forEach { req ->
                            FilterChip(
                                selected = slotRequirements[role] == req,
                                onClick = {
                                    slotRequirements = slotRequirements.toMutableMap().apply { put(role, req) }
                                },
                                label = { Text(req.name.lowercase().replaceFirstChar { it.uppercase() }) }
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
                    val slots = if (requiresMatchingSet) {
                        listOf(
                            DressCodeSlot(OutfitSlotRole.SUIT_JACKET, setOf(GarmentCategory.SUIT, GarmentCategory.BLAZER), SlotRequirement.MANDATORY, true),
                            DressCodeSlot(OutfitSlotRole.SUIT_TROUSERS, setOf(GarmentCategory.TROUSERS), SlotRequirement.MANDATORY, true)
                        ) + editableRoles
                            .filter { it.first !in setOf(OutfitSlotRole.BLAZER, OutfitSlotRole.TROUSERS) }
                            .map { (role, cats) ->
                                DressCodeSlot(role, cats, slotRequirements[role] ?: SlotRequirement.OPTIONAL)
                            }
                    } else {
                        editableRoles.map { (role, cats) ->
                            DressCodeSlot(role, cats, slotRequirements[role] ?: SlotRequirement.OPTIONAL)
                        }
                    }
                    onSave(
                        DressCodeTemplate(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            name = name.trim().ifEmpty { "Custom Template" },
                            description = description.trim().ifEmpty { null },
                            version = (existing?.version ?: 0) + 1,
                            slots = slots,
                            requiresMatchingSet = requiresMatchingSet,
                            isBuiltIn = existing?.isBuiltIn ?: false,
                            isDefault = existing?.isDefault ?: false,
                            isArchived = existing?.isArchived ?: false,
                            dressCodeKind = dressCodeKind,
                            suitableSeasons = suitableSeasons,
                            requiresFormalOuterLayer = requiresFormalOuterLayer,
                            isEnabled = isEnabled
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
