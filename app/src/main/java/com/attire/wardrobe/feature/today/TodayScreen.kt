package com.attire.wardrobe.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Today
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard

@Composable
fun TodayScreen(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        EmptyStateCard(
            icon = Icons.Outlined.Today,
            title = "No daily outfit recommendation yet",
            description = "Once garments are added in Phase 1 and the compatibility engine is enabled in Phase 2, Today will present one clear outfit recommendation with lock, swap, and confirm-wear actions.",
            footnote = "Phase 0 foundation • Offline-first"
        )
    }
}
