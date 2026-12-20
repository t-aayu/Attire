package com.attire.wardrobe.feature.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.BackupHistoryRecord
import com.attire.wardrobe.core.model.BackupOrigin
import com.attire.wardrobe.core.model.RestoreMode
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.core.preferences.AppearancePreferencesRepository
import com.attire.wardrobe.data.backup.BackupArchiveManager
import com.attire.wardrobe.data.backup.BackupCredentialStore
import com.attire.wardrobe.data.backup.BackupPreview
import com.attire.wardrobe.data.backup.MergeConflictPolicy
import com.attire.wardrobe.data.backup.StorageUsageSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BackupRestoreUiState(
    val preferences: AppearancePreferences = AppearancePreferences(),
    val history: List<BackupHistoryRecord> = emptyList(),
    val storageUsage: StorageUsageSummary? = null,
    val hasAutoBackupPassword: Boolean = false,
    val isBusy: Boolean = false,
    val lastPreview: BackupPreview? = null,
    val pendingInspectUri: Uri? = null,
    val pendingInspectMode: String? = null, // "VERIFY" or "RESTORE"
    val statusMessage: String? = null
)

class BackupRestoreViewModel(
    private val backupArchiveManager: BackupArchiveManager,
    private val credentialStore: BackupCredentialStore,
    private val preferencesRepository: AppearancePreferencesRepository,
    private val onAfterRestore: () -> Unit
) : ViewModel() {

    private val storageUsage = MutableStateFlow<StorageUsageSummary?>(null)
    private val isBusy = MutableStateFlow(false)
    private val lastPreview = MutableStateFlow<BackupPreview?>(null)
    private val pendingInspectUri = MutableStateFlow<Uri?>(null)
    private val pendingInspectMode = MutableStateFlow<String?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)
    private val hasAutoPass = MutableStateFlow(credentialStore.hasAutoBackupPassword())

    val uiState: StateFlow<BackupRestoreUiState> = combine(
        preferencesRepository.preferencesFlow,
        backupArchiveManager.observeBackupHistory(50),
        storageUsage,
        isBusy,
        lastPreview,
        pendingInspectUri,
        pendingInspectMode,
        statusMessage,
        hasAutoPass
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        BackupRestoreUiState(
            preferences = values[0] as AppearancePreferences,
            history = values[1] as List<BackupHistoryRecord>,
            storageUsage = values[2] as StorageUsageSummary?,
            isBusy = values[3] as Boolean,
            lastPreview = values[4] as BackupPreview?,
            pendingInspectUri = values[5] as Uri?,
            pendingInspectMode = values[6] as String?,
            statusMessage = values[7] as String?,
            hasAutoBackupPassword = values[8] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupRestoreUiState())

    init {
        refreshStorageUsage()
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            storageUsage.value = backupArchiveManager.estimateStorageUsage()
        }
    }

    fun createManualBackup(
        destinationUri: Uri,
        fileName: String,
        password: String?,
        encrypt: Boolean
    ) {
        viewModelScope.launch {
            isBusy.value = true
            val res = backupArchiveManager.createBackupToUri(
                destinationUri = destinationUri,
                fileName = fileName,
                destinationLabel = "Manual SAF Export",
                password = password?.toCharArray(),
                encrypt = encrypt,
                origin = BackupOrigin.MANUAL
            )
            if (res.success) {
                preferencesRepository.recordBackupOutcome(
                    contentHash = null,
                    successTimestampMs = System.currentTimeMillis(),
                    statusMessage = "Manual backup saved (${res.fileName})"
                )
                statusMessage.value = "Backup created and verified (${res.sizeBytes / 1024} KB)."
            } else {
                statusMessage.value = res.errorMessage ?: "Backup failed."
            }
            isBusy.value = false
            refreshStorageUsage()
        }
    }

    fun setPendingInspection(uri: Uri, mode: String) {
        pendingInspectUri.value = uri
        pendingInspectMode.value = mode
        lastPreview.value = null
    }

    fun clearPendingInspection() {
        pendingInspectUri.value = null
        pendingInspectMode.value = null
        lastPreview.value = null
    }

    fun inspectPendingBackup(password: String?) {
        val uri = pendingInspectUri.value ?: return
        viewModelScope.launch {
            isBusy.value = true
            val preview = backupArchiveManager.verifyBackupFromUri(uri, password?.toCharArray())
            lastPreview.value = preview
            if (pendingInspectMode.value == "VERIFY") {
                statusMessage.value = preview.message
            }
            isBusy.value = false
        }
    }

    fun performRestore(
        password: String?,
        mode: RestoreMode,
        conflictPolicy: MergeConflictPolicy
    ) {
        val uri = pendingInspectUri.value ?: return
        viewModelScope.launch {
            isBusy.value = true
            val res = backupArchiveManager.restoreFromUri(
                uri = uri,
                password = password?.toCharArray(),
                mode = mode,
                conflictPolicy = conflictPolicy,
                safetyPassword = credentialStore.getAutoBackupPassword()?.toCharArray()
            )
            statusMessage.value = res.message
            if (res.success) {
                clearPendingInspection()
                onAfterRestore()
                refreshStorageUsage()
            }
            isBusy.value = false
        }
    }

    fun setAutoBackupFolder(treeUri: Uri, label: String) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupSettings(
                treeUri = treeUri.toString(),
                folderLabel = label
            )
            statusMessage.value = "Backup folder selected: $label"
        }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupSettings(enabled = enabled)
        }
    }

    fun setAutoBackupRequireCharging(requireCharging: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupSettings(requireCharging = requireCharging)
        }
    }

    fun saveAutoBackupPassword(password: String) {
        credentialStore.saveAutoBackupPassword(password)
        hasAutoPass.value = credentialStore.hasAutoBackupPassword()
        statusMessage.value = "Automatic backup password updated in Android Keystore."
    }

    fun clearReplaceableCaches() {
        viewModelScope.launch {
            isBusy.value = true
            val freed = backupArchiveManager.clearReplaceableCaches()
            refreshStorageUsage()
            statusMessage.value = "Cleared replaceable caches (${freed / 1024} KB freed)."
            isBusy.value = false
        }
    }

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    class Factory(
        private val backupArchiveManager: BackupArchiveManager,
        private val credentialStore: BackupCredentialStore,
        private val preferencesRepository: AppearancePreferencesRepository,
        private val onAfterRestore: () -> Unit
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(BackupRestoreViewModel::class.java))
            return BackupRestoreViewModel(
                backupArchiveManager,
                credentialStore,
                preferencesRepository,
                onAfterRestore
            ) as T
        }
    }
}
