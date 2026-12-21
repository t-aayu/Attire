package com.attire.wardrobe.feature.settings

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.attire.wardrobe.BuildConfig
import com.attire.wardrobe.automation.WorkScheduler
import com.attire.wardrobe.core.common.AppVersionInfo
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.preferences.AppearancePreferences
import com.attire.wardrobe.data.local.PhotoStorageManager
import com.attire.wardrobe.data.repository.WardrobeRepository
import com.attire.wardrobe.widgets.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant

data class AppHealthSnapshot(
    val activeGarments: Int = 0,
    val archivedGarments: Int = 0,
    val photoCount: Int = 0,
    val missingPhotoFiles: Int = 0,
    val dbSizeBytes: Long = 0L,
    val photoBytes: Long = 0L,
    val thumbBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val notificationPermissionGranted: Boolean = true
)

@Composable
fun AppHealthScreen(
    preferences: AppearancePreferences,
    database: AttireDatabase,
    wardrobeRepository: WardrobeRepository,
    photoStorageManager: PhotoStorageManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var snapshot by remember { mutableStateOf(AppHealthSnapshot()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    suspend fun loadSnapshot() {
        val loaded = withContext(Dispatchers.IO) {
            val active = wardrobeRepository.observeActiveGarmentsWithPhotos().first()
            val archived = wardrobeRepository.observeArchivedGarmentsWithPhotos().first()
            val allPhotos = (active + archived).flatMap { it.photos }
            val missingCount = allPhotos.count { !photoStorageManager.resolveFile(it.relativePath).exists() }
            val storage = photoStorageManager.computeStorageUsage()
            val dbFile = context.getDatabasePath("attire_wardrobe.db")
            val notifGranted = if (Build.VERSION.SDK_INT >= 33) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
            AppHealthSnapshot(
                activeGarments = active.size,
                archivedGarments = archived.size,
                photoCount = allPhotos.size,
                missingPhotoFiles = missingCount,
                dbSizeBytes = if (dbFile.exists()) dbFile.length() else 0L,
                photoBytes = storage.photoBytes,
                thumbBytes = storage.thumbBytes,
                cacheBytes = storage.cacheBytes,
                notificationPermissionGranted = notifGranted
            )
        }
        snapshot = loaded
    }

    LaunchedEffect(Unit) {
        loadSnapshot()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("Application Health", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        }

        statusMessage?.let { msg ->
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(msg, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { statusMessage = null }) { Text("Dismiss") }
                    }
                }
            }
        }

        item {
            HealthCard("Application") {
                Text("Version: ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE})")
                Text("Database schema: v7 · Rulebook: v${AppVersionInfo.RULEBOOK_VERSION}")
            }
        }

        item {
            HealthCard("Wardrobe & Photographs") {
                Text("Active garments: ${snapshot.activeGarments} · Archived: ${snapshot.archivedGarments}")
                Text("Managed photos: ${snapshot.photoCount} · Missing files: ${snapshot.missingPhotoFiles}")
            }
        }

        item {
            HealthCard("Weather & Automation") {
                Text("Weather status: ${preferences.weatherConnectionStatus.displayName}")
                preferences.lastBackgroundWeatherError?.let {
                    Text("Last weather error: $it", color = MaterialTheme.colorScheme.error)
                }
                Text("Auto daily prep: ${if (preferences.autoPrepEnabled) "Enabled" else "Off"} (${preferences.lastAutoPrepStatus ?: "Not run yet"})")
                Text("Notifications permission: ${if (snapshot.notificationPermissionGranted) "Granted" else "Not granted"}")
            }
        }

        item {
            HealthCard("Backup & Storage") {
                val lastBackup = preferences.lastSuccessfulBackupEpochMs?.let { Instant.ofEpochMilli(it).toString() } ?: "Never"
                Text("Last successful backup: $lastBackup")
                Text("Auto backup: ${if (preferences.autoBackupEnabled) "Enabled (${preferences.autoBackupFolderLabel ?: "Folder set"})" else "Off"}")
                Text("Database: ${formatKb(snapshot.dbSizeBytes)} · Photos: ${formatKb(snapshot.photoBytes)} · Thumbs: ${formatKb(snapshot.thumbBytes)} · Cache: ${formatKb(snapshot.cacheBytes)}")
            }
        }

        item {
            HealthCard("Maintenance Utilities") {
                OutlinedButton(
                    onClick = {
                        WidgetUpdater.refreshAll(context)
                        statusMessage = "Widgets refreshed."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Refresh Home Widgets") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val active = wardrobeRepository.observeActiveGarmentsWithPhotos().first()
                            val archived = wardrobeRepository.observeArchivedGarmentsWithPhotos().first()
                            val photos = (active + archived).flatMap { it.photos }
                            val regen = photoStorageManager.regenerateMissingThumbnails(photos)
                            loadSnapshot()
                            statusMessage = "Regenerated $regen missing thumbnail(s)."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Regenerate Missing Thumbnails") }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val active = wardrobeRepository.observeActiveGarmentsWithPhotos().first()
                            val archived = wardrobeRepository.observeArchivedGarmentsWithPhotos().first()
                            val refs = (active + archived).flatMap { it.photos }.flatMap {
                                listOfNotNull(it.relativePath, it.thumbnailRelativePath)
                            }.toSet()
                            val cleaned = photoStorageManager.cleanupOrphanFiles(refs)
                            loadSnapshot()
                            statusMessage = "Cleaned $cleaned verified orphan/temp file(s)."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clean Verified Orphan Temp Files") }

                OutlinedButton(
                    onClick = {
                        WorkScheduler.syncSchedules(context, preferences)
                        statusMessage = "Background WorkManager schedules reconfigured."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Reconfigure Background Schedules") }

                Button(
                    onClick = {
                        val report = buildSanitisedDiagnosticReport(context, preferences, snapshot)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, report)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Sanitised Diagnostic Report"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Share Sanitised Diagnostic Report") }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun AboutAttireScreen(
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text("About Attire", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        item {
            HealthCard("Overview & Privacy") {
                Text("Attire is a private, offline-first personal wardrobe and outfit recommendation utility. No accounts, analytics, telemetry, or external AI services are used.")
                Text("All wardrobe data and photographs stay in app-private storage. Optional WeatherAPI.com HTTPS requests send only your API key and manually selected location.")
            }
        }
        item {
            HealthCard("Weather Data Attribution") {
                Text("Optional weather forecasts are powered by WeatherAPI.com (https://www.weatherapi.com/).")
            }
        }
        item {
            HealthCard("Backup & Device Migration Guide") {
                Text("1. Open Settings → Backup & Restore and create an encrypted .attirebackup.")
                Text("2. Run Verify Backup before transferring or uninstalling.")
                Text("3. Copy the .attirebackup file (or sync via FolderSync) to your new device.")
                Text("4. Install Attire, open Backup & Restore, and restore via the file picker.")
                Text("5. Re-enter your WeatherAPI key, re-select auto-backup folder, and re-enable notifications/widgets.")
            }
        }
        item {
            HealthCard("Open-Source Libraries") {
                Text("Kotlin, Jetpack Compose, Material 3, AndroidX Room, DataStore, WorkManager, DocumentFile, and kotlinx.serialization.")
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun HealthCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

private fun formatKb(bytes: Long): String =
    if (bytes >= 1024 * 1024) "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
    else "${bytes / 1024} KB"

fun buildSanitisedDiagnosticReport(
    context: Context,
    preferences: AppearancePreferences,
    snapshot: AppHealthSnapshot
): String = buildString {
    appendLine("Attire Sanitised Diagnostic Report")
    appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    appendLine("Android SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
    appendLine("DB Schema: v7 | Rulebook: v${AppVersionInfo.RULEBOOK_VERSION}")
    appendLine("Garments: ${snapshot.activeGarments} active, ${snapshot.archivedGarments} archived")
    appendLine("Photos: ${snapshot.photoCount} managed, ${snapshot.missingPhotoFiles} missing")
    appendLine("Storage: DB=${formatKb(snapshot.dbSizeBytes)}, Photos=${formatKb(snapshot.photoBytes)}, Cache=${formatKb(snapshot.cacheBytes)}")
    appendLine("Weather Status: ${preferences.weatherConnectionStatus.code}")
    appendLine("Auto Prep: ${preferences.autoPrepEnabled} | Auto Backup: ${preferences.autoBackupEnabled}")
    appendLine("Notification Permission: ${snapshot.notificationPermissionGranted}")
    appendLine("Note: API keys, passwords, photos, notes, and wardrobe contents are excluded.")
}
