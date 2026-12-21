package com.attire.wardrobe.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import com.attire.wardrobe.core.model.CompatibilityMatrixType
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.domain.compatibility.MatrixRating
import com.attire.wardrobe.domain.compatibility.RuleCustomizationHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RuleManagementScreen(
    viewModel: RuleManagementViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var selectedJacketColor by remember { mutableStateOf(GarmentColor.NAVY) }
    var selectedTrouserColor by remember { mutableStateOf(GarmentColor.DARK_GREY) }

    val importPackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val raw = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            viewModel.importRulePackJson(raw)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Fashion Rulebook v${state.packVersion}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Mandatory structural rules (R01–R07) are always enforced. Optional soft preferences can be tuned below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        state.statusMessage?.let { msg ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = viewModel::clearStatus) { Text("Dismiss") }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { importPackLauncher.launch(arrayOf("application/json", "text/*")) }) {
                    Text("Import Rule Pack")
                }
                OutlinedButton(onClick = viewModel::resetDefaults) {
                    Text("Reset Defaults")
                }
                if (state.importedPacks.any { it.isActive }) {
                    TextButton(onClick = viewModel::rollbackRulePack) {
                        Text("Rollback Pack")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Jacket & Trousers Matrix Override", fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(GarmentColor.NAVY, GarmentColor.DARK_GREY, GarmentColor.BLACK, GarmentColor.LIGHT_BROWN).forEach { c ->
                            FilterChip(
                                selected = selectedJacketColor == c,
                                onClick = { selectedJacketColor = c },
                                label = { Text("Jacket: ${c.displayName}") }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(GarmentColor.DARK_GREY, GarmentColor.LIGHT_GREY, GarmentColor.BEIGE, GarmentColor.NAVY).forEach { c ->
                            FilterChip(
                                selected = selectedTrouserColor == c,
                                onClick = { selectedTrouserColor = c },
                                label = { Text("Trouser: ${c.displayName}") }
                            )
                        }
                    }
                    val currentRating = state.customization.jacketAndTrousers(selectedJacketColor, selectedTrouserColor)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MatrixRating.entries.forEach { rating ->
                            FilterChip(
                                selected = currentRating == rating,
                                onClick = {
                                    viewModel.setMatrixRating(
                                        CompatibilityMatrixType.JACKET_TROUSERS,
                                        selectedJacketColor,
                                        selectedTrouserColor,
                                        rating
                                    )
                                },
                                label = { Text(rating.name.replace('_', ' ')) }
                            )
                        }
                    }
                }
            }
        }

        items(state.rules, key = { it.id }) { rule ->
            val isMandatory = RuleCustomizationHelper.isMandatoryRule(rule.id)
            val isEnabled = state.customization.isRuleEnabled(rule.id)
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${rule.id} · ${if (isMandatory) "Mandatory" else "Optional"}",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(rule.summary, style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(
                        checked = isEnabled,
                        enabled = !isMandatory,
                        onCheckedChange = { checked -> viewModel.toggleSoftRule(rule.id, checked) }
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
