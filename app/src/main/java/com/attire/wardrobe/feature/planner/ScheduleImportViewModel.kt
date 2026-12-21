package com.attire.wardrobe.feature.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ImportConflictResolution
import com.attire.wardrobe.core.model.ImportSourceRecord
import com.attire.wardrobe.core.model.ImportSourceType
import com.attire.wardrobe.core.model.ImportedScheduleCandidate
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.data.repository.DressTemplateRepository
import com.attire.wardrobe.data.repository.OutfitPlanRepository
import com.attire.wardrobe.data.repository.ScheduleImportRepository
import com.attire.wardrobe.domain.outfit.ScheduleImportParser
import com.attire.wardrobe.domain.outfit.ScheduleImportPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.util.UUID

data class ScheduleImportUiState(
    val rawInput: String = "",
    val preview: ScheduleImportPreview? = null,
    val templates: List<DressCodeTemplate> = emptyList(),
    val statusMessage: String? = null
)

class ScheduleImportViewModel(
    private val dressTemplateRepository: DressTemplateRepository,
    private val outfitPlanRepository: OutfitPlanRepository,
    private val scheduleImportRepository: ScheduleImportRepository
) : ViewModel() {

    private val rawInput = MutableStateFlow("")
    private val preview = MutableStateFlow<ScheduleImportPreview?>(null)
    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ScheduleImportUiState> = combine(
        rawInput,
        preview,
        dressTemplateRepository.observeActiveTemplates(),
        statusMessage
    ) { raw, prev, templates, msg ->
        ScheduleImportUiState(
            rawInput = raw,
            preview = prev,
            templates = templates,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ScheduleImportUiState()
    )

    fun setInitialSharedText(text: String) {
        if (text.isBlank()) return
        rawInput.value = text
        parseText(text)
    }

    fun updateRawInput(text: String) {
        rawInput.value = text
    }

    fun parseText(text: String = rawInput.value) {
        viewModelScope.launch {
            val templates = dressTemplateRepository.observeActiveTemplates().first()
            val plans = outfitPlanRepository.observeAll().first()
            val history = scheduleImportRepository.getAll()
            preview.value = ScheduleImportParser.parseSharedText(text, templates, plans, history)
        }
    }

    fun parseFileContent(content: String, isJson: Boolean) {
        viewModelScope.launch {
            val templates = dressTemplateRepository.observeActiveTemplates().first()
            val plans = outfitPlanRepository.observeAll().first()
            val history = scheduleImportRepository.getAll()
            preview.value = if (isJson) {
                ScheduleImportParser.parseStructuredJson(content, templates, plans, history)
            } else {
                ScheduleImportParser.parseStructuredCsv(content, templates, plans, history)
            }
        }
    }

    fun updateCandidateTemplate(index: Int, templateId: String) {
        val current = preview.value ?: return
        val updated = current.candidates.toMutableList()
        if (index in updated.indices) {
            updated[index] = updated[index].copy(mappedTemplateId = templateId, isAmbiguous = false)
            preview.value = current.copy(candidates = updated)
        }
    }

    fun updateCandidateResolution(index: Int, resolution: ImportConflictResolution) {
        val current = preview.value ?: return
        val updated = current.candidates.toMutableList()
        if (index in updated.indices) {
            updated[index] = updated[index].copy(resolution = resolution)
            preview.value = current.copy(candidates = updated)
        }
    }

    fun applyImport() {
        val current = preview.value ?: return
        viewModelScope.launch {
            val templates = dressTemplateRepository.observeActiveTemplates().first().associateBy { it.id }
            val existingPlans = outfitPlanRepository.observeAll().first()
            var importedCount = 0
            val now = System.currentTimeMillis()

            for (c in current.candidates) {
                if (c.resolution == ImportConflictResolution.SKIP) continue
                val existing = existingPlans.firstOrNull {
                    it.localDateIso == c.localDateIso && it.segment == c.segment
                }
                if (existing != null && c.resolution == ImportConflictResolution.KEEP_EXISTING) {
                    continue
                }
                val template = c.mappedTemplateId?.let { templates[it] } ?: continue
                val plan = OutfitPlan(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    localDateIso = c.localDateIso,
                    zoneId = ZoneId.systemDefault().id,
                    segment = c.segment,
                    templateId = template.id,
                    templateNameSnapshot = template.name,
                    occasion = c.occasion,
                    notes = c.location?.let { "Location: $it" },
                    items = emptyList(),
                    createdAtEpochMs = existing?.createdAtEpochMs ?: now,
                    updatedAtEpochMs = now
                )
                outfitPlanRepository.savePlan(plan)
                importedCount++
            }

            scheduleImportRepository.recordImport(
                ImportSourceRecord(
                    sourceType = current.sourceType,
                    sourceIdentifier = current.candidates.firstNotNullOfOrNull { it.sourceId },
                    sourceHash = current.sourceHash,
                    summary = "Imported $importedCount schedule item(s)",
                    importedCount = importedCount,
                    importedAtEpochMs = now
                )
            )
            statusMessage.value = "Imported $importedCount dress schedule entry(s)."
            preview.value = null
        }
    }

    fun cancelPreview() {
        preview.value = null
    }

    fun clearStatus() {
        statusMessage.value = null
    }

    class Factory(
        private val dressTemplateRepository: DressTemplateRepository,
        private val outfitPlanRepository: OutfitPlanRepository,
        private val scheduleImportRepository: ScheduleImportRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ScheduleImportViewModel(
                dressTemplateRepository, outfitPlanRepository, scheduleImportRepository
            ) as T
        }
    }
}
