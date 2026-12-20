package com.attire.wardrobe.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.attire.wardrobe.core.design.EmptyStateCard
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentCategory

@Composable
fun TodayScreen(
    activeGarments: List<Garment>,
    onAddGarment: () -> Unit,
    onOpenWardrobe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalActive = activeGarments.size
    val availableCount = activeGarments.count { it.availability.isWearableCandidate }
    val hasTop = activeGarments.any {
        it.availability.isWearableCandidate &&
            it.category in setOf(GarmentCategory.SHIRT, GarmentCategory.SUIT, GarmentCategory.TRADITIONAL_WEAR, GarmentCategory.CASUAL)
    }
    val hasBottom = activeGarments.any {
        it.availability.isWearableCandidate &&
            it.category in setOf(GarmentCategory.TROUSERS, GarmentCategory.SUIT, GarmentCategory.TRADITIONAL_WEAR)
    }
    val hasShoes = activeGarments.any {
        it.availability.isWearableCandidate && it.category == GarmentCategory.SHOES
    }
    val hasCoreCategories = hasTop && hasBottom && hasShoes

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (totalActive == 0) {
            EmptyStateCard(
                icon = Icons.Outlined.Today,
                title = "Your wardrobe is ready to begin",
                description = "Add your shirts, trousers, blazers, suits, and shoes. Automatic outfit recommendations will become available in Phase 2.",
                footnote = "Phase 1 • Digital wardrobe & on-device colour detection"
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onAddGarment) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add garment")
            }
        } else {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Wardrobe status",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "$totalActive active garments • $availableCount available",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (hasCoreCategories) {
                            "Core categories (tops, trousers/sets, and shoes) are present. Automatic daily outfit recommendations will be enabled in Phase 2."
                        } else {
                            "Add at least a shirt (or suit), trousers, and shoes to prepare your wardrobe for Phase 2 outfit recommendations."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = onAddGarment,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add garment")
                        }
                        OutlinedButton(
                            onClick = onOpenWardrobe,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Checkroom, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Wardrobe")
                        }
                    }
                }
            }
        }
    }
}
