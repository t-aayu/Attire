package com.attire.wardrobe.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.domain.compatibility.RuleType
import com.attire.wardrobe.domain.compatibility.RulebookCatalog
import com.attire.wardrobe.domain.compatibility.RulebookSection

/**
 * Offline in-app Fashion Rulebook screen (§8-16).
 * Displays human-readable titles, plain-language explanations, reasons, examples,
 * and Required / Recommended / Personal Preference labels.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttireRulebookScreen(
    initialRuleId: String? = null,
    onNavigateBack: () -> Unit,
    onOpenRuleManagement: () -> Unit
) {
    var searchQuery by remember { mutableStateOf(initialRuleId.orEmpty()) }
    var selectedSection by remember { mutableStateOf<RulebookSection?>(null) }
    var selectedRuleType by remember { mutableStateOf<RuleType?>(null) }
    var expandedRuleIds by remember {
        mutableStateOf(if (!initialRuleId.isNullOrBlank()) setOf(initialRuleId) else emptySet())
    }

    val filteredRules = remember(searchQuery, selectedSection, selectedRuleType) {
        val q = searchQuery.trim().lowercase()
        RulebookCatalog.rules.filter { rule ->
            val matchesQuery = q.isEmpty() ||
                rule.id.lowercase().contains(q) ||
                rule.title.lowercase().contains(q) ||
                rule.explanation.lowercase().contains(q) ||
                rule.summary.lowercase().contains(q)
            val matchesSection = selectedSection == null || rule.section == selectedSection
            val matchesType = selectedRuleType == null || rule.ruleType == selectedRuleType
            matchesQuery && matchesSection && matchesType
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Attire Rulebook") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onOpenRuleManagement) {
                        Text("Customise")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Rulebook v${RulebookCatalog.metadata.version} · ${RulebookCatalog.rules.size} rules (offline)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Search rule name or code (e.g. R04, suit)") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear")
                            }
                        }
                    } else null,
                    singleLine = true
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedSection == null,
                        onClick = { selectedSection = null },
                        label = { Text("All Sections") }
                    )
                    RulebookSection.entries.forEach { sec ->
                        FilterChip(
                            selected = selectedSection == sec,
                            onClick = { selectedSection = if (selectedSection == sec) null else sec },
                            label = { Text(sec.displayName) }
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleType.entries.forEach { rt ->
                        FilterChip(
                            selected = selectedRuleType == rt,
                            onClick = { selectedRuleType = if (selectedRuleType == rt) null else rt },
                            label = { Text(rt.displayName) }
                        )
                    }
                }
            }

            items(filteredRules, key = { it.id }) { rule ->
                val isExpanded = rule.id in expandedRuleIds
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            expandedRuleIds = if (isExpanded) {
                                expandedRuleIds - rule.id
                            } else {
                                expandedRuleIds + rule.id
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rule.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${rule.id} · ${rule.section.displayName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = when (rule.ruleType) {
                                        RuleType.REQUIRED -> MaterialTheme.colorScheme.errorContainer
                                        RuleType.RECOMMENDED -> MaterialTheme.colorScheme.primaryContainer
                                        RuleType.PERSONAL_PREFERENCE -> MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = rule.ruleType.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Icon(
                                    imageVector = if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                                )
                            }
                        }

                        Text(
                            text = rule.explanation,
                            style = MaterialTheme.typography.bodySmall
                        )

                        if (isExpanded) {
                            if (rule.reason.isNotBlank()) {
                                Text(
                                    text = "Why: ${rule.reason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (rule.example.isNotBlank()) {
                                Text(
                                    text = "Example: ${rule.example}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Applies to: ${rule.applicableContext}" +
                                    if (rule.isConfigurable) " · Configurable in Customise" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
