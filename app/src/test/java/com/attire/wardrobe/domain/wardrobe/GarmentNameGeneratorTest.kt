package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentPattern
import org.junit.Assert.assertEquals
import org.junit.Test

class GarmentNameGeneratorTest {

    @Test
    fun `generates descriptive name from colour, pattern, and category`() {
        assertEquals(
            "White Shirt",
            GarmentNameGenerator.generateName(GarmentCategory.SHIRT, GarmentColor.WHITE)
        )
        assertEquals(
            "Navy Blazer",
            GarmentNameGenerator.generateName(GarmentCategory.BLAZER, GarmentColor.NAVY)
        )
        assertEquals(
            "Maroon Striped Tie",
            GarmentNameGenerator.generateName(
                GarmentCategory.TIE,
                GarmentColor.MAROON,
                GarmentPattern.STRIPED
            )
        )
    }

    @Test
    fun `omits unknown colour and solid pattern from generated name`() {
        assertEquals(
            "Shirt",
            GarmentNameGenerator.generateName(
                GarmentCategory.SHIRT,
                GarmentColor.UNKNOWN,
                GarmentPattern.SOLID
            )
        )
    }

    @Test
    fun `appends distinguishing suffix when similar name already exists`() {
        val existing = listOf("White Shirt", "White Shirt (2)")
        assertEquals(
            "White Shirt (3)",
            GarmentNameGenerator.generateName(
                GarmentCategory.SHIRT,
                GarmentColor.WHITE,
                existingNames = existing
            )
        )
    }
}
