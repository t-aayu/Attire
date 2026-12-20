package com.attire.wardrobe.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "backup_history",
    indices = [Index(value = ["timestampEpochMs"])]
)
data class BackupHistoryEntity(
    @PrimaryKey
    val id: String,
    val operationTypeCode: String,
    val originCode: String,
    val timestampEpochMs: Long,
    val fileName: String?,
    val destinationLabel: String?,
    val sizeBytes: Long?,
    val verificationPassed: Boolean,
    val success: Boolean,
    val restoreModeCode: String?,
    val summaryMessage: String?
)
