package com.attire.wardrobe.feature.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.model.RestoreMode
import com.attire.wardrobe.data.backup.BackupVerificationStatus
import com.attire.wardrobe.data.backup.MergeConflictPolicy
import java.text.DateFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    uiState: BackupRestoreUiState,
    viewModel: BackupRestoreViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCreatePasswordDialog by remember { mutableStateOf(false) }
    var pendingCreateUri by remember { mutableStateOf<android.net.Uri?>(null) }
    var pendingCreateName by remember { mutableStateOf("") }
    var showAutoPassDialog by remember { mutableStateOf(false) }
    var inspectPassword by remember { mutableStateOf("") }
    var restoreMode by remember { mutableStateOf(RestoreMode.MERGE) }
    var conflictPolicy by remember { mutableStateOf(MergeConflictPolicy.KEEP_LOCAL) }
    var confirmReplaceStep by remember { mutableStateOf(0) }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    val createBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            pendingCreateUri = uri
            pendingCreateName = uri.lastPathSegment ?: "Attire.attirebackup"
            showCreatePasswordDialog = true
        }
    }

    val verifyBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            inspectPassword = ""
            viewModel.setPendingInspection(uri, "VERIFY")
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            inspectPassword = ""
            restoreMode = RestoreMode.MERGE
            confirmReplaceStep = 0
            viewModel.setPendingInspection(uri, "RESTORE")
        }
    }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            viewModel.setAutoBackupFolder(uri, uri.lastPathSegment ?: "Selected Backup Folder")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // Status summary
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Backup Status", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    val lastSuccess = uiState.preferences.lastSuccessfulBackupEpochMs?.let {
                        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(it))
                    } ?: "No verified backup yet"
                    Text("Last verified backup: $lastSuccess", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Destination: ${uiState.preferences.autoBackupFolderLabel ?: "Not configured"}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    uiState.preferences.lastAutoBackupStatus?.let {
                        Text("Last status: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Main actions
            Button(
                onClick = {
                    val stamp = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")
                        .format(Instant.now().atZone(ZoneId.systemDefault()))
                    createBackupLauncher.launch("Attire_$stamp.attirebackup")
                },
                enabled = !uiState.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Create Backup (.attirebackup)") }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { restoreBackupLauncher.launch(arrayOf("*/*")) },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.weight(1f)
                ) { Text("Restore Backup") }
                OutlinedButton(
                    onClick = { verifyBackupLauncher.launch(arrayOf("*/*")) },
                    enabled = !uiState.isBusy,
                    modifier = Modifier.weight(1f)
                ) { Text("Verify Backup") }
            }

            HorizontalDivider()

            // Automatic backup settings
            Text("Automatic Local Backups", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily automatic backup", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Runs around ${"%02d:%02d".format(uiState.preferences.autoBackupHour, uiState.preferences.autoBackupMinute)} when data changed; retains 7 daily + 4 weekly backups.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = uiState.preferences.autoBackupEnabled,
                    onCheckedChange = viewModel::setAutoBackupEnabled
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Require charging", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = uiState.preferences.autoBackupRequireCharging,
                    onCheckedChange = viewModel::setAutoBackupRequireCharging
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { folderPickerLauncher.launch(null) }, modifier = Modifier.weight(1f)) {
                    Text("Select Folder")
                }
                OutlinedButton(onClick = { showAutoPassDialog = true }, modifier = Modifier.weight(1f)) {
                    Text(if (uiState.hasAutoBackupPassword) "Change Password" else "Set Password")
                }
            }
            Text(
                text = "FolderSync & Device Migration: Point FolderSync to your selected Attire/Backup folder to sync completed .attirebackup files independently. WeatherAPI keys are never exported and must be re-entered on a new device.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            // Storage Usage
            Text("Storage Usage (Estimates)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            uiState.storageUsage?.let { s ->
                Text(
                    text = "Garments: ${s.garmentCount} • Photos: ${s.photoBytes / 1024} KB • Thumbnails: ${s.thumbnailBytes / 1024} KB • DB: ${s.databaseBytes / 1024} KB • Safety backups: ${s.safetyBackupBytes / 1024} KB",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedButton(onClick = viewModel::clearReplaceableCaches, enabled = !uiState.isBusy) {
                Text("Clear Replaceable Caches")
            }

            HorizontalDivider()

            // History
            Text("Backup & Restore History", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (uiState.history.isEmpty()) {
                Text("No backup or restore events recorded yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                uiState.history.take(15).forEach { rec ->
                    val ts = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(rec.timestampEpochMs))
                    Text(
                        text = "$ts • ${rec.operationType.displayName} (${rec.origin.displayName}): ${if (rec.success) "OK" else "Failed"} — ${rec.summaryMessage.orEmpty()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (rec.success) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showCreatePasswordDialog && pendingCreateUri != null) {
        var password by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var encrypt by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showCreatePasswordDialog = false },
            title = { Text("Backup Encryption") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = encrypt, onCheckedChange = { encrypt = it })
                        Text("Encrypt with AES-256-GCM (Recommended)", style = MaterialTheme.typography.bodySmall)
                    }
                    if (encrypt) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Backup password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = confirm,
                            onValueChange = { confirm = it },
                            label = { Text("Confirm password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Remember this password: a forgotten password cannot be recovered.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text(
                            "Unencrypted archives store wardrobe records and photos in plain ZIP format.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.createManualBackup(pendingCreateUri!!, pendingCreateName, password.takeIf { encrypt }, encrypt)
                        showCreatePasswordDialog = false
                    },
                    enabled = !encrypt || (password.isNotEmpty() && password == confirm)
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showAutoPassDialog) {
        var pass by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAutoPassDialog = false },
            title = { Text("Automatic Backup Password") },
            text = {
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Password (stored in Android Keystore)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAutoBackupPassword(pass)
                        showAutoPassDialog = false
                    },
                    enabled = pass.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAutoPassDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (uiState.pendingInspectUri != null) {
        val preview = uiState.lastPreview
        AlertDialog(
            onDismissRequest = { viewModel.clearPendingInspection() },
            title = { Text(if (uiState.pendingInspectMode == "VERIFY") "Verify Backup" else "Restore Preview") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inspectPassword,
                        onValueChange = { inspectPassword = it },
                        label = { Text("Backup password (if encrypted)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { viewModel.inspectPendingBackup(inspectPassword) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Inspect & Verify") }

                    if (preview != null) {
                        Text(
                            text = "${preview.status.displayName}: ${preview.message}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (preview.status == BackupVerificationStatus.VALID) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        preview.manifest?.let { m ->
                            Text(
                                text = "App v${m.appVersion} • Format v${m.formatVersion}\nGarments: ${m.counts.garments} (New: ${preview.newGarments}, Identical: ${preview.identicalGarments}, Conflicts: ${preview.conflictingGarments})\nWear records: ${m.counts.wearRecords} • Plans: ${m.counts.outfitPlans} • Favourites: ${m.counts.favouriteOutfits}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }

                        if (preview.status == BackupVerificationStatus.VALID && uiState.pendingInspectMode == "RESTORE") {
                            HorizontalDivider()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = restoreMode == RestoreMode.MERGE,
                                    onClick = {
                                        restoreMode = RestoreMode.MERGE
                                        confirmReplaceStep = 0
                                    },
                                    label = { Text("Merge (Default)") }
                                )
                                FilterChip(
                                    selected = restoreMode == RestoreMode.FULL_REPLACE,
                                    onClick = { restoreMode = RestoreMode.FULL_REPLACE },
                                    label = { Text("Full Replace") }
                                )
                            }
                            if (restoreMode == RestoreMode.MERGE) {
                                MergeConflictPolicy.entries.forEach { policy ->
                                    FilterChip(
                                        selected = conflictPolicy == policy,
                                        onClick = { conflictPolicy = policy },
                                        label = { Text(policy.displayName) }
                                    )
                                }
                            } else {
                                Text(
                                    text = "Full Replacement deletes current wardrobe and history before restoring (after creating a pre-restore safety backup).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (preview?.status == BackupVerificationStatus.VALID && uiState.pendingInspectMode == "RESTORE") {
                    if (restoreMode == RestoreMode.FULL_REPLACE && confirmReplaceStep == 0) {
                        Button(onClick = { confirmReplaceStep = 1 }) { Text("Confirm Full Replace") }
                    } else {
                        Button(onClick = {
                            viewModel.performRestore(inspectPassword, restoreMode, conflictPolicy)
                        }) {
                            Text(if (restoreMode == RestoreMode.FULL_REPLACE) "Replace All Data" else "Merge Backup")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearPendingInspection() }) { Text("Close") }
            }
        )
    }
}
