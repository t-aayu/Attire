package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern

/**
 * Generates concise, human-readable garment names from known attributes
 * without requiring fashion terminology.
 */
object GarmentNameGenerator {

    fun generateName(
        category: GarmentCategory,
        primaryColor: GarmentColor,
        pattern: GarmentPattern = GarmentPattern.UNKNOWN,
        existingNames: Collection<String> = emptyList()
    ): String {
        val parts = mutableListOf<String>()
        if (primaryColor.isKnownPaletteColor) {
            parts += primaryColor.displayName
        }
        if (pattern == GarmentPattern.STRIPED || pattern == GarmentPattern.CHECKED) {
            parts += pattern.displayName
        }
        parts += category.displayName

        val baseName = parts.joinToString(" ")
        if (existingNames.none { it.equals(baseName, ignoreCase = true) }) {
            return baseName
        }

        var suffix = 2
        while (existingNames.any { it.equals("$baseName ($suffix)", ignoreCase = true) }) {
            suffix++
        }
        return "$baseName ($suffix)"
    }
}
