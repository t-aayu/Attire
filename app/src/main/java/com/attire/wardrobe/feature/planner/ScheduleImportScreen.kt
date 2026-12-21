package com.attire.wardrobe.feature.planner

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.attire.wardrobe.core.model.ImportConflictResolution

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleImportScreen(
    viewModel: ScheduleImportViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            val isJson = content.trimStart().startsWith("[") || content.trimStart().startsWith("{")
            viewModel.parseFileContent(content, isJson = isJson)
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
                text = "Import Dress Schedule",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Paste shared schedule text (e.g. \"Monday: Formal Winter Attire\") or import a structured JSON/CSV file.",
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
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(msg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = viewModel::clearStatus) { Text("Dismiss") }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = state.rawInput,
                onValueChange = viewModel::updateRawInput,
                label = { Text("Shared schedule text") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.parseText() }) {
                    Text("Preview Text")
                }
                OutlinedButton(onClick = { fileLauncher.launch(arrayOf("application/json", "text/csv", "text/*")) }) {
                    Text("Import JSON / CSV")
                }
            }
        }

        state.preview?.let { preview ->
            if (preview.isDuplicateImport) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            "Warning: This source matches a previously imported schedule.",
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            if (preview.errors.isNotEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            preview.errors.forEach { err ->
                                Text("• $err", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            itemsIndexed(preview.candidates) { index, candidate ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "${candidate.localDateIso} · ${candidate.segment.displayName}",
                            fontWeight = FontWeight.SemiBold
                        )
                        Text("Instruction: ${candidate.rawDressDescription}", style = MaterialTheme.typography.bodySmall)
                        if (candidate.hasConflict) {
                            Text(
                                "Existing plan: ${candidate.existingPlanSummary}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.templates.take(5).forEach { tpl ->
                                FilterChip(
                                    selected = candidate.mappedTemplateId == tpl.id,
                                    onClick = { viewModel.updateCandidateTemplate(index, tpl.id) },
                                    label = { Text(tpl.name) }
                                )
                            }
                        }
                        if (candidate.hasConflict) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ImportConflictResolution.entries.forEach { res ->
                                    FilterChip(
                                        selected = candidate.resolution == res,
                                        onClick = { viewModel.updateCandidateResolution(index, res) },
                                        label = { Text(res.displayName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::applyImport) {
                        Text("Confirm & Apply Import")
                    }
                    OutlinedButton(onClick = viewModel::cancelPreview) {
                        Text("Cancel")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
