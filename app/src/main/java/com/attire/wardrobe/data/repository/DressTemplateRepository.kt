package com.attire.wardrobe.data.repository

import androidx.room.withTransaction
import com.attire.wardrobe.core.database.AttireDatabase
import com.attire.wardrobe.core.database.DressTemplateDao
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.data.local.toDomain
import com.attire.wardrobe.data.local.toEntity
import com.attire.wardrobe.domain.outfit.BuiltInTemplates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DressTemplateRepository(
    private val database: AttireDatabase,
    private val dao: DressTemplateDao
) {
    fun observeActiveTemplates(): Flow<List<DressCodeTemplate>> =
        dao.observeActiveTemplates().map { list -> list.map { it.toDomain() } }

    fun observeAllTemplates(): Flow<List<DressCodeTemplate>> =
        dao.observeAllTemplates().map { list -> list.map { it.toDomain() } }

    suspend fun ensureBuiltInTemplatesSeeded() {
        if (dao.getTemplateCount() > 0) return
        val now = System.currentTimeMillis()
        database.withTransaction {
            if (dao.getTemplateCount() == 0) {
                BuiltInTemplates.all().forEach { template ->
                    dao.upsertTemplate(template.toEntity(now))
                    dao.upsertSlots(template.slots.map { it.toEntity(template.id) })
                }
            }
        }
    }

    suspend fun getTemplateById(id: String): DressCodeTemplate? =
        dao.getTemplateById(id)?.toDomain()

    suspend fun saveTemplate(template: DressCodeTemplate) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            dao.upsertTemplate(template.toEntity(now))
            dao.deleteSlotsForTemplate(template.id)
            dao.upsertSlots(template.slots.map { it.toEntity(template.id) })
            if (template.isDefault) {
                dao.setDefaultTemplate(template.id)
            }
        }
    }

    suspend fun setDefaultTemplate(id: String) {
        dao.setDefaultTemplate(id)
    }

    suspend fun setArchived(id: String, archived: Boolean) {
        dao.setArchived(id, archived, System.currentTimeMillis())
    }

    suspend fun restoreBuiltInDefaults() {
        val now = System.currentTimeMillis()
        database.withTransaction {
            dao.deleteBuiltInTemplates()
            BuiltInTemplates.all().forEach { template ->
                dao.upsertTemplate(template.toEntity(now))
                dao.upsertSlots(template.slots.map { it.toEntity(template.id) })
            }
        }
    }
}
