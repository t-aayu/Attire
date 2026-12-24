package com.attire.wardrobe.feature.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.attire.wardrobe.core.model.InsightsPeriod
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WardrobeInsightsScreen(
    viewModel: WardrobeInsightsViewModel,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val report = state.report
    val coverage = state.coverage

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Wardrobe Insights",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        }

        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InsightsPeriod.entries.filter { it != InsightsPeriod.CUSTOM }.forEach { period ->
                    FilterChip(
                        selected = state.period == period,
                        onClick = { viewModel.selectPeriod(period) },
                        label = { Text(period.displayName) }
                    )
                }
            }
        }

        if (report != null) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Overview (${report.period.displayName})", fontWeight = FontWeight.SemiBold)
                        val pct = (report.utilisationRatio * 100.0).roundToInt()
                        Text("Wardrobe utilisation: $pct% (${report.distinctActiveGarmentsWorn} of ${report.totalActiveGarments} active garments worn)")
                        LinearProgressIndicator(
                            progress = { report.utilisationRatio.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Available: ${report.availableGarments} · In laundry/cleaning: ${report.inLaundryOrCleaning} · Recorded outfits worn: ${report.recordedOutfitsWorn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Not recorded in period: ${report.activeGarmentsWithoutWearInPeriod} active garment(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (report.mostWornByCategory.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Frequently Used (by Distinct Wear Days)", fontWeight = FontWeight.SemiBold)
                            report.mostWornByCategory.forEach { (category, stats) ->
                                val top = stats.firstOrNull() ?: return@forEach
                                Text(
                                    "${category.displayName}: ${top.garment.displayName} (${top.distinctWearDays} day(s), ${top.wearSessionCount} session(s))",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            if (report.underusedGarments.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Underused / Long-Unworn Garments", fontWeight = FontWeight.SemiBold)
                            report.underusedGarments.take(6).forEach { stat ->
                                val desc = if (stat.lastWornDateIso == null) {
                                    "No recorded wear history"
                                } else {
                                    "Not recorded in ${stat.daysSinceLastWear} day(s)"
                                }
                                Text(
                                    "• ${stat.garment.displayName} (${stat.garment.category.displayName}) — $desc",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            if (report.wardrobeColourDistribution.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Colour Distribution", fontWeight = FontWeight.SemiBold)
                            report.wardrobeColourDistribution.take(8).forEach { stat ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(stat.color.displayName, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${stat.wardrobeCount} owned · ${stat.wearSessionCount} wear(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (report.frequentPairings.isNotEmpty()) {
                item {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Frequent Pairings", fontWeight = FontWeight.SemiBold)
                            report.frequentPairings.forEach { pairing ->
                                val tag = when {
                                    pairing.isFavourite -> "Favourite"
                                    pairing.isExplicitlyLiked -> "Liked"
                                    pairing.isDisliked -> "Disliked"
                                    else -> "Frequently worn"
                                }
                                Text(
                                    "• ${pairing.label} (${pairing.wearCount}x · $tag)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Laundry Summary", fontWeight = FontWeight.SemiBold)
                        val l = report.laundrySummary
                        Text(
                            "In laundry: ${l.currentlyInLaundry} · Dry cleaning: ${l.currentlyInDryCleaning} · Upcoming returns: ${l.upcomingReturns} · Overdue: ${l.overdueReturns}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        l.averageTurnaroundDays?.let { avg ->
                            Text(
                                "Average recorded turnaround: ${"%.1f".format(avg)} day(s) across ${l.completedEvents} completed event(s)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        if (coverage != null && (coverage.items.isNotEmpty() || coverage.limitedPairingGarments.isNotEmpty())) {
            item {
                Text(
                    "Wardrobe Coverage & Gap Analysis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (coverage.templateSummaries.isNotEmpty()) {
                item {
                    val completeCount = coverage.templateSummaries.count { it.isStructurallyComplete }
                    val wearableCount = coverage.templateSummaries.count { it.isCurrentlyWearable }
                    val tempUnavailCount = coverage.templateSummaries.count { it.isStructurallyComplete && !it.isCurrentlyWearable }
                    val needsGarmentsCount = coverage.templateSummaries.count { !it.isStructurallyComplete }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Approved Combinations (${coverage.templateSummaries.size})", fontWeight = FontWeight.Medium)
                            Text(
                                "Wearable now: $wearableCount · Complete: $completeCount · Temporarily unavailable: $tempUnavailCount · Needs garments: $needsGarmentsCount",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            items(coverage.items) { gap ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(gap.title, fontWeight = FontWeight.Medium)
                        Text(gap.detail, style = MaterialTheme.typography.bodySmall)
                        Text(gap.status.displayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}
