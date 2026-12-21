package com.attire.wardrobe.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.attire.wardrobe.core.model.CompatibilityMatrixType
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.ImportedRulePack
import com.attire.wardrobe.data.repository.RuleCustomizationRepository
import com.attire.wardrobe.domain.compatibility.FashionRuleDefinition
import com.attire.wardrobe.domain.compatibility.MatrixRating
import com.attire.wardrobe.domain.compatibility.RuleCustomizationHelper
import com.attire.wardrobe.domain.compatibility.RuleCustomizationState
import com.attire.wardrobe.domain.compatibility.RulePackValidationResult
import com.attire.wardrobe.domain.compatibility.RulebookCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RuleManagementUiState(
    val packVersion: String = RulebookCatalog.metadata.version,
    val rules: List<FashionRuleDefinition> = RulebookCatalog.rules,
    val customization: RuleCustomizationState = RuleCustomizationState(),
    val importedPacks: List<ImportedRulePack> = emptyList(),
    val statusMessage: String? = null
)

class RuleManagementViewModel(
    private val repository: RuleCustomizationRepository
) : ViewModel() {

    private val statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<RuleManagementUiState> = combine(
        repository.observeCustomizationState(),
        repository.observeImportedRulePacks(),
        statusMessage
    ) { state, packs, msg ->
        RuleManagementUiState(
            customization = state,
            importedPacks = packs,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RuleManagementUiState()
    )

    fun toggleSoftRule(ruleId: String, enabled: Boolean) {
        if (RuleCustomizationHelper.isMandatoryRule(ruleId)) {
            statusMessage.value = "Mandatory structural rule $ruleId cannot be disabled."
            return
        }
        viewModelScope.launch {
            repository.setRuleEnabled(ruleId, enabled)
        }
    }

    fun setMatrixRating(
        matrixType: CompatibilityMatrixType,
        keyA: GarmentColor,
        keyB: GarmentColor,
        rating: MatrixRating
    ) {
        viewModelScope.launch {
            repository.setMatrixRating(matrixType, keyA.code, keyB.code, rating)
            statusMessage.value = "Updated ${matrixType.displayName}: ${keyA.displayName} + ${keyB.displayName} -> ${rating.name}."
        }
    }

    fun importRulePackJson(rawJson: String) {
        viewModelScope.launch {
            when (val res = repository.importAndActivateRulePack(rawJson)) {
                is RulePackValidationResult.Valid -> {
                    statusMessage.value = "Activated rule pack '${res.payload.name}' v${res.payload.version}."
                }
                is RulePackValidationResult.Invalid -> {
                    statusMessage.value = "Rule pack rejected: ${res.errors.joinToString("; ")}"
                }
            }
        }
    }

    fun rollbackRulePack() {
        viewModelScope.launch {
            repository.rollbackRulePacks()
            statusMessage.value = "Rolled back imported rule packs and restored defaults."
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            repository.resetAllCustomizations()
            statusMessage.value = "Restored default Rulebook v1.0 preferences."
        }
    }

    fun clearStatus() {
        statusMessage.value = null
    }

    class Factory(
        private val repository: RuleCustomizationRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RuleManagementViewModel(repository) as T
        }
    }
}
