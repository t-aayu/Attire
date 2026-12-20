package com.attire.wardrobe.core.model

import java.util.UUID

enum class NotificationPrivacyMode(val code: String, val displayName: String) {
    SHOW_DETAILS("SHOW_DETAILS", "Show outfit details"),
    GENERIC_ONLY("GENERIC_ONLY", "Show generic reminder only");

    companion object {
        fun fromCode(code: String?): NotificationPrivacyMode =
            entries.firstOrNull { it.code == code } ?: SHOW_DETAILS
    }
}

enum class WidgetPrivacyMode(val code: String, val displayName: String) {
    SHOW_DETAILS("SHOW_DETAILS", "Show garment details & photos"),
    HIDE_PHOTOS("HIDE_PHOTOS", "Show garment names without photos"),
    GENERIC_ONLY("GENERIC_ONLY", "Show status only");

    companion object {
        fun fromCode(code: String?): WidgetPrivacyMode =
            entries.firstOrNull { it.code == code } ?: SHOW_DETAILS
    }
}

enum class BackgroundWeatherInterval(val code: String, val displayName: String, val hours: Long?) {
    EVERY_4_HOURS("EVERY_4_HOURS", "Every 4 hours", 4L),
    EVERY_6_HOURS("EVERY_6_HOURS", "Every 6 hours", 6L),
    EVERY_12_HOURS("EVERY_12_HOURS", "Every 12 hours", 12L),
    FOREGROUND_ONLY("FOREGROUND_ONLY", "Foreground refresh only", null);

    companion object {
        fun fromCode(code: String?): BackgroundWeatherInterval =
            entries.firstOrNull { it.code == code } ?: EVERY_6_HOURS
    }
}

enum class BackupOperationType(val code: String, val displayName: String) {
    BACKUP("BACKUP", "Backup"),
    VERIFY("VERIFY", "Verify"),
    RESTORE("RESTORE", "Restore"),
    SAFETY_BACKUP("SAFETY_BACKUP", "Pre-Restore Safety Backup");

    companion object {
        fun fromCode(code: String?): BackupOperationType =
            entries.firstOrNull { it.code == code } ?: BACKUP
    }
}

enum class BackupOrigin(val code: String, val displayName: String) {
    MANUAL("MANUAL", "Manual"),
    AUTOMATIC("AUTOMATIC", "Automatic"),
    SAFETY("SAFETY", "Safety");

    companion object {
        fun fromCode(code: String?): BackupOrigin =
            entries.firstOrNull { it.code == code } ?: MANUAL
    }
}

enum class RestoreMode(val code: String, val displayName: String) {
    MERGE("MERGE", "Merge with existing data"),
    FULL_REPLACE("FULL_REPLACE", "Full replacement");

    companion object {
        fun fromCode(code: String?): RestoreMode =
            entries.firstOrNull { it.code == code } ?: MERGE
    }
}

data class BackupHistoryRecord(
    val id: String = UUID.randomUUID().toString(),
    val operationType: BackupOperationType,
    val origin: BackupOrigin,
    val timestampEpochMs: Long,
    val fileName: String? = null,
    val destinationLabel: String? = null,
    val sizeBytes: Long? = null,
    val verificationPassed: Boolean = false,
    val success: Boolean = false,
    val restoreMode: RestoreMode? = null,
    val summaryMessage: String? = null
)
