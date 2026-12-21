package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.CompatibilityMatrixOverride
import com.attire.wardrobe.core.model.CompatibilityMatrixType
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.ImportedRulePackPayload
import com.attire.wardrobe.core.model.RulePreferenceOverride
import kotlinx.serialization.json.Json

data class RuleCustomizationState(
    val disabledSoftRuleIds: Set<String> = emptySet(),
    val matrixOverrides: Map<Triple<CompatibilityMatrixType, String, String>, MatrixRating> = emptyMap()
) {
    fun isRuleEnabled(ruleId: String): Boolean {
        if (RuleCustomizationHelper.isMandatoryRule(ruleId)) return true
        return ruleId !in disabledSoftRuleIds
    }

    fun jacketAndTrousers(jacket: GarmentColor, trousers: GarmentColor): MatrixRating =
        matrixOverrides[Triple(CompatibilityMatrixType.JACKET_TROUSERS, jacket.code, trousers.code)]
            ?: CompatibilityMatrices.jacketAndTrousers(jacket, trousers)

    fun shirtAndTie(shirt: GarmentColor, tie: GarmentColor): MatrixRating =
        matrixOverrides[Triple(CompatibilityMatrixType.SHIRT_TIE, shirt.code, tie.code)]
            ?: CompatibilityMatrices.shirtAndTie(shirt, tie)

    fun trousersAndShoes(trousers: GarmentColor, shoes: GarmentColor): MatrixRating =
        matrixOverrides[Triple(CompatibilityMatrixType.TROUSERS_SHOES, trousers.code, shoes.code)]
            ?: CompatibilityMatrices.trousersAndShoes(trousers, shoes)

    companion object {
        fun fromEntities(
            ruleOverrides: List<RulePreferenceOverride>,
            matrixOverrideList: List<CompatibilityMatrixOverride>
        ): RuleCustomizationState {
            val disabled = ruleOverrides
                .filter { !it.isEnabled && !RuleCustomizationHelper.isMandatoryRule(it.ruleId) }
                .map { it.ruleId }
                .toSet()
            val matrixMap = matrixOverrideList.associate {
                Triple(it.matrixType, it.keyA, it.keyB) to it.rating
            }
            return RuleCustomizationState(
                disabledSoftRuleIds = disabled,
                matrixOverrides = matrixMap
            )
        }
    }
}

object RuleCustomizationHelper {
    private val mandatoryRuleIds: Set<String> by lazy {
        RulebookCatalog.rules
            .filter { it.category == RuleCategory.HARD_CONSTRAINT }
            .map { it.id }
            .toSet()
    }

    fun isMandatoryRule(ruleId: String): Boolean = ruleId in mandatoryRuleIds
}

sealed interface RulePackValidationResult {
    data class Valid(val payload: ImportedRulePackPayload) : RulePackValidationResult
    data class Invalid(val errors: List<String>) : RulePackValidationResult
}

object RulePackValidator {
    private val json = Json { ignoreUnknownKeys = false }

    fun parseAndValidate(rawJson: String): RulePackValidationResult {
        if (rawJson.isBlank()) {
            return RulePackValidationResult.Invalid(listOf("Rule pack JSON is empty."))
        }
        val payload = runCatching {
            json.decodeFromString<ImportedRulePackPayload>(rawJson)
        }.getOrElse { error ->
            return RulePackValidationResult.Invalid(
                listOf("Unsupported or malformed rule pack JSON: ${error.message ?: "parse error"}")
            )
        }

        val errors = mutableListOf<String>()
        if (payload.schemaVersion != 1) {
            errors += "Unsupported rule pack schemaVersion ${payload.schemaVersion} (expected 1)."
        }
        if (payload.packId.isBlank()) errors += "packId must not be blank."
        if (payload.name.isBlank()) errors += "name must not be blank."
        if (payload.version.isBlank()) errors += "version must not be blank."

        val knownRuleIds = RulebookCatalog.rules.map { it.id }.toSet()
        for ((ruleId, enabled) in payload.softRuleOverrides) {
            if (ruleId !in knownRuleIds) {
                errors += "Unknown rule identifier: $ruleId."
            } else if (RuleCustomizationHelper.isMandatoryRule(ruleId) && !enabled) {
                errors += "Mandatory structural rule $ruleId cannot be disabled."
            }
        }

        val validColorCodes = GarmentColor.entries.map { it.code }.toSet()
        val validMatrixCodes = CompatibilityMatrixType.entries.map { it.code }.toSet()
        val validRatings = MatrixRating.entries.map { it.name }.toSet()
        for (item in payload.matrixOverrides) {
            if (item.matrixTypeCode !in validMatrixCodes) {
                errors += "Invalid matrixTypeCode: ${item.matrixTypeCode}."
            }
            if (item.keyA !in validColorCodes || item.keyB !in validColorCodes) {
                errors += "Invalid colour code in matrix override (${item.keyA}, ${item.keyB})."
            }
            if (item.ratingCode !in validRatings) {
                errors += "Invalid ratingCode: ${item.ratingCode}."
            }
        }

        return if (errors.isEmpty()) {
            RulePackValidationResult.Valid(payload)
        } else {
            RulePackValidationResult.Invalid(errors)
        }
    }
}
