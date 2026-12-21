package com.attire.wardrobe.domain.outfit

import com.attire.wardrobe.core.model.DressCodeTemplate
import com.attire.wardrobe.core.model.ImportConflictResolution
import com.attire.wardrobe.core.model.ImportSourceRecord
import com.attire.wardrobe.core.model.ImportSourceType
import com.attire.wardrobe.core.model.ImportedScheduleCandidate
import com.attire.wardrobe.core.model.OutfitPlan
import com.attire.wardrobe.core.model.TimeSegment
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Serializable
data class StructuredScheduleImportItem(
    val date: String,
    val segment: String? = null,
    val dressCode: String,
    val occasion: String? = null,
    val location: String? = null,
    val sourceId: String? = null
)

data class ScheduleImportPreview(
    val sourceType: ImportSourceType,
    val sourceHash: String,
    val isDuplicateImport: Boolean,
    val candidates: List<ImportedScheduleCandidate>,
    val errors: List<String> = emptyList()
)

/**
 * Pure Kotlin parser & conflict detector for optional timetable/dress-schedule imports (Phase 5 Part E).
 */
object ScheduleImportParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseSharedText(
        rawText: String,
        templates: List<DressCodeTemplate>,
        existingPlans: List<OutfitPlan>,
        priorImports: List<ImportSourceRecord>,
        referenceDate: LocalDate = LocalDate.now()
    ): ScheduleImportPreview {
        val hash = sha256(rawText.trim())
        val isDuplicate = priorImports.any { it.sourceHash == hash }
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return ScheduleImportPreview(
                sourceType = ImportSourceType.SHARESHEET,
                sourceHash = hash,
                isDuplicateImport = isDuplicate,
                candidates = emptyList(),
                errors = listOf("Shared text is empty.")
            )
        }

        val candidates = mutableListOf<ImportedScheduleCandidate>()
        for (line in lines) {
            val parts = line.split(":", limit = 2)
            if (parts.size < 2) {
                candidates += ImportedScheduleCandidate(
                    localDateIso = referenceDate.toString(),
                    segment = TimeSegment.ALL_DAY,
                    rawDressDescription = line,
                    mappedTemplateId = matchTemplate(line, templates)?.id,
                    isAmbiguous = true
                )
                continue
            }
            val left = parts[0].trim()
            val right = parts[1].trim()
            val (resolvedDate, dateAmbiguous) = resolveDateExpression(left, referenceDate)
            val segment = resolveSegment(left)
            val matchedTemplate = matchTemplate(right, templates)
            val existing = existingPlans.firstOrNull {
                it.localDateIso == resolvedDate.toString() && it.segment == segment
            }

            candidates += ImportedScheduleCandidate(
                localDateIso = resolvedDate.toString(),
                segment = segment,
                rawDressDescription = right,
                mappedTemplateId = matchedTemplate?.id,
                occasion = right,
                isAmbiguous = dateAmbiguous || matchedTemplate == null,
                hasConflict = existing != null,
                isDuplicateSource = isDuplicate,
                existingPlanSummary = existing?.let {
                    "${it.templateNameSnapshot ?: it.templateId} (${it.items.size} items)"
                },
                resolution = if (existing != null) ImportConflictResolution.KEEP_EXISTING else ImportConflictResolution.REPLACE_WITH_IMPORTED
            )
        }

        return ScheduleImportPreview(
            sourceType = ImportSourceType.SHARESHEET,
            sourceHash = hash,
            isDuplicateImport = isDuplicate,
            candidates = candidates
        )
    }

    fun parseStructuredJson(
        rawJson: String,
        templates: List<DressCodeTemplate>,
        existingPlans: List<OutfitPlan>,
        priorImports: List<ImportSourceRecord>
    ): ScheduleImportPreview {
        val hash = sha256(rawJson.trim())
        val items = runCatching {
            json.decodeFromString<List<StructuredScheduleImportItem>>(rawJson)
        }.getOrElse { err ->
            return ScheduleImportPreview(
                sourceType = ImportSourceType.JSON,
                sourceHash = hash,
                isDuplicateImport = false,
                candidates = emptyList(),
                errors = listOf("Invalid schedule JSON: ${err.message ?: "parse error"}")
            )
        }

        return buildCandidatesFromStructured(
            sourceType = ImportSourceType.JSON,
            hash = hash,
            items = items,
            templates = templates,
            existingPlans = existingPlans,
            priorImports = priorImports
        )
    }

    fun parseStructuredCsv(
        rawCsv: String,
        templates: List<DressCodeTemplate>,
        existingPlans: List<OutfitPlan>,
        priorImports: List<ImportSourceRecord>
    ): ScheduleImportPreview {
        val hash = sha256(rawCsv.trim())
        val lines = rawCsv.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) {
            return ScheduleImportPreview(
                sourceType = ImportSourceType.CSV,
                sourceHash = hash,
                isDuplicateImport = false,
                candidates = emptyList(),
                errors = listOf("CSV file is empty.")
            )
        }

        val dataLines = if (lines.first().lowercase().startsWith("date,")) lines.drop(1) else lines
        val items = mutableListOf<StructuredScheduleImportItem>()
        val errors = mutableListOf<String>()

        dataLines.forEachIndexed { idx, line ->
            val cols = line.split(",").map { it.trim() }
            if (cols.size < 3) {
                errors += "Row ${idx + 1} has fewer than 3 columns (expected date,segment,dressCode)."
            } else {
                items += StructuredScheduleImportItem(
                    date = cols[0],
                    segment = cols.getOrNull(1)?.takeIf { it.isNotBlank() },
                    dressCode = cols[2],
                    occasion = cols.getOrNull(3)?.takeIf { it.isNotBlank() },
                    location = cols.getOrNull(4)?.takeIf { it.isNotBlank() },
                    sourceId = cols.getOrNull(5)?.takeIf { it.isNotBlank() }
                )
            }
        }

        if (errors.isNotEmpty() && items.isEmpty()) {
            return ScheduleImportPreview(
                sourceType = ImportSourceType.CSV,
                sourceHash = hash,
                isDuplicateImport = false,
                candidates = emptyList(),
                errors = errors
            )
        }

        return buildCandidatesFromStructured(
            sourceType = ImportSourceType.CSV,
            hash = hash,
            items = items,
            templates = templates,
            existingPlans = existingPlans,
            priorImports = priorImports,
            extraErrors = errors
        )
    }

    private fun buildCandidatesFromStructured(
        sourceType: ImportSourceType,
        hash: String,
        items: List<StructuredScheduleImportItem>,
        templates: List<DressCodeTemplate>,
        existingPlans: List<OutfitPlan>,
        priorImports: List<ImportSourceRecord>,
        extraErrors: List<String> = emptyList()
    ): ScheduleImportPreview {
        val knownSourceIds = priorImports.mapNotNull { it.sourceIdentifier }.toSet()
        val isHashDup = priorImports.any { it.sourceHash == hash }
        val errors = extraErrors.toMutableList()
        val candidates = mutableListOf<ImportedScheduleCandidate>()

        for (item in items) {
            val parsedDate = runCatching { LocalDate.parse(item.date) }.getOrNull()
            if (parsedDate == null) {
                errors += "Invalid ISO date '${item.date}'."
                continue
            }
            val segment = resolveSegment(item.segment ?: "")
            val template = matchTemplate(item.dressCode, templates)
            val existing = existingPlans.firstOrNull {
                it.localDateIso == parsedDate.toString() && it.segment == segment
            }
            val dupSource = (item.sourceId != null && item.sourceId in knownSourceIds) || isHashDup

            candidates += ImportedScheduleCandidate(
                sourceId = item.sourceId,
                localDateIso = parsedDate.toString(),
                segment = segment,
                rawDressDescription = item.dressCode,
                mappedTemplateId = template?.id,
                occasion = item.occasion,
                location = item.location,
                isAmbiguous = template == null,
                hasConflict = existing != null,
                isDuplicateSource = dupSource,
                existingPlanSummary = existing?.let {
                    "${it.templateNameSnapshot ?: it.templateId} (${it.items.size} items)"
                },
                resolution = if (existing != null) ImportConflictResolution.KEEP_EXISTING else ImportConflictResolution.REPLACE_WITH_IMPORTED
            )
        }

        return ScheduleImportPreview(
            sourceType = sourceType,
            sourceHash = hash,
            isDuplicateImport = isHashDup || candidates.any { it.isDuplicateSource },
            candidates = candidates,
            errors = errors
        )
    }

    private fun resolveDateExpression(raw: String, referenceDate: LocalDate): Pair<LocalDate, Boolean> {
        val lower = raw.lowercase()
        val isoMatch = Regex("""\d{4}-\d{2}-\d{2}""").find(lower)?.value
        if (isoMatch != null) {
            val parsed = runCatching { LocalDate.parse(isoMatch) }.getOrNull()
            if (parsed != null) return parsed to false
        }
        if ("tomorrow" in lower) return referenceDate.plusDays(1) to false
        if ("today" in lower) return referenceDate to false

        val dayMap = mapOf(
            "monday" to DayOfWeek.MONDAY,
            "tuesday" to DayOfWeek.TUESDAY,
            "wednesday" to DayOfWeek.WEDNESDAY,
            "thursday" to DayOfWeek.THURSDAY,
            "friday" to DayOfWeek.FRIDAY,
            "saturday" to DayOfWeek.SATURDAY,
            "sunday" to DayOfWeek.SUNDAY
        )
        for ((name, dow) in dayMap) {
            if (name in lower) {
                return referenceDate.with(TemporalAdjusters.nextOrSame(dow)) to false
            }
        }
        return referenceDate to true
    }

    private fun resolveSegment(raw: String): TimeSegment {
        val lower = raw.lowercase()
        return when {
            "morning" in lower || "pt" in lower -> TimeSegment.MORNING
            "evening" in lower || "dinner" in lower -> TimeSegment.EVENING
            "daytime" in lower || "afternoon" in lower -> TimeSegment.AFTERNOON
            else -> TimeSegment.ALL_DAY
        }
    }

    private fun matchTemplate(description: String, templates: List<DressCodeTemplate>): DressCodeTemplate? {
        val lower = description.lowercase()
        templates.firstOrNull { it.id.equals(description, ignoreCase = true) }?.let { return it }
        templates.firstOrNull { it.name.equals(description, ignoreCase = true) }?.let { return it }
        templates.firstOrNull { lower.contains(it.name.lowercase()) }?.let { return it }
        return when {
            "winter" in lower -> templates.firstOrNull { it.id == "builtin-formal-winter" }
            "summer" in lower -> templates.firstOrNull { it.id == "builtin-formal-summer" }
            "lounge" in lower || "suit" in lower -> templates.firstOrNull { it.id == "builtin-lounge-suit" }
            "business casual" in lower -> templates.firstOrNull { it.id == "builtin-business-casual" }
            "traditional" in lower -> templates.firstOrNull { it.id == "builtin-traditional-formal" }
            "smart casual" in lower -> templates.firstOrNull { it.id == "builtin-smart-casual" }
            "physical" in lower || "pt" in lower -> templates.firstOrNull { it.id == "builtin-physical-training" }
            "casual" in lower -> templates.firstOrNull { it.id == "builtin-casual" }
            else -> null
        }
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
