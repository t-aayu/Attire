package com.attire.wardrobe.feature.wardrobe

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard

@Composable
fun WardrobeScreen(
    garmentCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateCard(
            icon = Icons.Outlined.Checkroom,
            title = "Your wardrobe is empty ($garmentCount items)",
            description = "Garment capture, local photo storage, and on-device colour detection will be introduced in Phase 1.",
            footnote = "20 broad colours • Simple patterns • Optional metadata"
        )
    }
}
