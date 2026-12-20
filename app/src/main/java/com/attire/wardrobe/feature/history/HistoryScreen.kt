package com.attire.wardrobe.feature.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard

@Composable
fun HistoryScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateCard(
            icon = Icons.Outlined.History,
            title = "Wear history",
            description = "Confirmed outfits, same-day multiple wears, and garment rotation intervals will appear here starting in Phase 3.",
            footnote = "Only manually confirmed outfits are recorded"
        )
    }
}
