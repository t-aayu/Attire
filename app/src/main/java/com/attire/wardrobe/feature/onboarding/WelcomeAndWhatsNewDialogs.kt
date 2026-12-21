package com.attire.wardrobe.feature.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun WelcomeDialog(
    onAddFirstGarment: () -> Unit,
    onSkip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onSkip,
        title = { Text("Welcome to Attire", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Attire helps you decide what to wear each day using your own wardrobe, dress codes, weather, and rotation.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text("• Add ordinary wardrobe garments in seconds.")
                Text("• Photograph clothes for on-device colour suggestions.")
                Text("• Choose a dress code or optionally add a free WeatherAPI key.")
                Text("• Everything stays offline and private on your device.")
            }
        },
        confirmButton = {
            Button(onClick = onAddFirstGarment) {
                Text("Add My First Garment")
            }
        },
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("Skip")
            }
        }
    )
}

@Composable
fun WhatsNewDialog(
    versionName: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("What's New in Attire v$versionName", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("• Daily outfit recommendations with Rulebook v1.0 & 9 dress templates")
                Text("• Digital wardrobe with on-device CIELAB colour detection")
                Text("• WeatherAPI.com 3-day hourly forecasts & manual weather override")
                Text("• Wear history, intelligent rotation, laundry & preference learning")
                Text("• Weekly planning, travel packing assistant & wardrobe insights")
                Text("• Home screen widgets, reminders & encrypted .attirebackup backups")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Tip: Visit Settings → Application Health or Backup & Restore anytime to protect your wardrobe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Got it")
            }
        }
    )
}
