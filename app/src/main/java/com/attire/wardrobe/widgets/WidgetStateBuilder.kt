package com.attire.wardrobe.widgets

import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.OutfitSource
import com.attire.wardrobe.core.model.WearRecord
import com.attire.wardrobe.core.model.WidgetPrivacyMode
import com.attire.wardrobe.data.local.PersistedOutfitSelection

enum class WidgetOutfitStatus(val label: String) {
    NOT_GENERATED("Generate today's outfit"),
    RECOMMENDED("Recommendation ready"),
    SELECTED("Selected"),
    WORN("Worn today"),
    INVALIDATED("Needs attention")
}

data class WidgetDisplayState(
    val status: WidgetOutfitStatus,
    val title: String,
    val dressCodeLabel: String,
    val weatherLabel: String,
    val garmentLines: List<String>,
    val statusFootnote: String
)

object WidgetStateBuilder {

    fun build(
        selection: PersistedOutfitSelection?,
        wornToday: List<WearRecord>,
        garmentsById: Map<String, Garment>,
        templateName: String?,
        weatherTempC: Double?,
        weatherIsStale: Boolean,
        privacyMode: WidgetPrivacyMode
    ): WidgetDisplayState {
        val weatherLabel = when {
            weatherTempC == null -> "Weather unavailable"
            weatherIsStale -> "${weatherTempC.toInt()}°C (Cached)"
            else -> "${weatherTempC.toInt()}°C"
        }

        if (wornToday.isNotEmpty()) {
            val latest = wornToday.first()
            val lines = when (privacyMode) {
                WidgetPrivacyMode.GENERIC_ONLY -> listOf("Confirmed worn (${latest.segment.displayName})")
                else -> latest.items.take(4).map { it.displayNameSnapshot }
            }
            return WidgetDisplayState(
                status = WidgetOutfitStatus.WORN,
                title = "Worn Today",
                dressCodeLabel = latest.templateNameSnapshot ?: templateName ?: "Attire",
                weatherLabel = weatherLabel,
                garmentLines = lines,
                statusFootnote = "${latest.segment.displayName} • Confirmed"
            )
        }

        if (selection == null) {
            return WidgetDisplayState(
                status = WidgetOutfitStatus.NOT_GENERATED,
                title = "Generate today's outfit",
                dressCodeLabel = templateName ?: "Daily Attire",
                weatherLabel = weatherLabel,
                garmentLines = listOf("Tap to open Attire"),
                statusFootnote = "Not yet generated"
            )
        }

        val unavailableItem = selection.outfit.items.firstOrNull { item ->
            val g = garmentsById[item.garmentId]
            g == null || g.archivedAtEpochMs != null || !g.availability.isWearableCandidate
        }

        if (unavailableItem != null) {
            return WidgetDisplayState(
                status = WidgetOutfitStatus.INVALIDATED,
                title = "Outfit needs attention",
                dressCodeLabel = templateName ?: "Attire",
                weatherLabel = weatherLabel,
                garmentLines = listOf("${unavailableItem.displayNameSnapshot} is unavailable"),
                statusFootnote = "Tap to regenerate"
            )
        }

        val isSelected = selection.outfit.source != OutfitSource.ENGINE_RECOMMENDED
        val status = if (isSelected) WidgetOutfitStatus.SELECTED else WidgetOutfitStatus.RECOMMENDED
        val lines = when (privacyMode) {
            WidgetPrivacyMode.GENERIC_ONLY -> listOf(status.label)
            else -> selection.outfit.items.take(4).map { it.displayNameSnapshot }
        }

        return WidgetDisplayState(
            status = status,
            title = status.label,
            dressCodeLabel = templateName ?: "Attire",
            weatherLabel = weatherLabel,
            garmentLines = lines,
            statusFootnote = "${selection.context.segment.displayName} • ${selection.outfit.items.size} items"
        )
    }
}
