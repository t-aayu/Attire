package com.attire.wardrobe.feature.planner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard

@Composable
fun PlannerScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateCard(
            icon = Icons.Outlined.CalendarMonth,
            title = "Outfit planner",
            description = "Reserved for scheduling outfits across multiple daily segments and upcoming engagements in Phases 3 and 5.",
            footnote = "Plans remain separate from actual wear records"
        )
    }
}
