package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupHistoryDao {
    @Query("SELECT * FROM backup_history ORDER BY timestampEpochMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<BackupHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: BackupHistoryEntity)

    @Query("DELETE FROM backup_history WHERE id NOT IN (SELECT id FROM backup_history ORDER BY timestampEpochMs DESC LIMIT :keepCount)")
    suspend fun pruneOldEntries(keepCount: Int = 50)
}
