package com.attire.wardrobe.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DressTemplateDao {
    @Transaction
    @Query("SELECT * FROM dress_templates WHERE isArchived = 0 ORDER BY isDefault DESC, isBuiltIn DESC, name ASC")
    fun observeActiveTemplates(): Flow<List<DressTemplateWithSlots>>

    @Transaction
    @Query("SELECT * FROM dress_templates ORDER BY isArchived ASC, isDefault DESC, name ASC")
    fun observeAllTemplates(): Flow<List<DressTemplateWithSlots>>

    @Transaction
    @Query("SELECT * FROM dress_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateById(id: String): DressTemplateWithSlots?

    @Query("SELECT COUNT(*) FROM dress_templates")
    suspend fun getTemplateCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(template: DressTemplateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlots(slots: List<DressTemplateSlotEntity>)

    @Query("DELETE FROM dress_template_slots WHERE templateId = :templateId")
    suspend fun deleteSlotsForTemplate(templateId: String)

    @Query("UPDATE dress_templates SET isDefault = (id = :defaultId)")
    suspend fun setDefaultTemplate(defaultId: String)

    @Query("UPDATE dress_templates SET isArchived = :archived, updatedAtEpochMs = :updatedAt WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean, updatedAt: Long)

    @Query("DELETE FROM dress_templates WHERE isBuiltIn = 1")
    suspend fun deleteBuiltInTemplates()
}
