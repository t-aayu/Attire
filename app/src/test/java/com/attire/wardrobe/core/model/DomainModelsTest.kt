package com.attire.wardrobe.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class DomainModelsTest {

    @Test
    fun `garmentColor supports 20 broad palette colours plus OTHER and UNKNOWN`() {
        assertEquals(22, GarmentColor.entries.size)
        assertEquals(20, GarmentColor.paletteColors.size)
        assertTrue(GarmentColor.OTHER in GarmentColor.entries)
        assertTrue(GarmentColor.UNKNOWN in GarmentColor.entries)
        assertFalse(GarmentColor.OTHER.isKnownPaletteColor)
        assertFalse(GarmentColor.UNKNOWN.isKnownPaletteColor)
    }

    @Test
    fun `garmentColor palette anchors match rulebook hex and rgb values`() {
        assertEquals("#FFFFFF", GarmentColor.WHITE.anchorHex)
        assertEquals(RgbColor(255, 255, 255), GarmentColor.WHITE.anchorRgb)
        assertEquals("#253C60", GarmentColor.NAVY.anchorHex)
        assertEquals(RgbColor(37, 60, 96), GarmentColor.NAVY.anchorRgb)
        assertEquals("#347A7A", GarmentColor.TEAL.anchorHex)
        assertEquals(RgbColor(52, 122, 122), GarmentColor.TEAL.anchorRgb)
        assertNull(GarmentColor.OTHER.anchorHex)
        assertNull(GarmentColor.UNKNOWN.anchorRgb)

        // All 20 palette colours have unique codes and non-null RGB anchors
        val codes = GarmentColor.entries.map { it.code }.toSet()
        assertEquals(GarmentColor.entries.size, codes.size)
        GarmentColor.paletteColors.forEach { color ->
            assertTrue("${color.code} must have anchorRgb", color.anchorRgb != null)
            assertTrue("${color.code} must have anchorHex", color.anchorHex != null)
        }
    }

    @Test
    fun `garmentColor lightness groups match rulebook definitions`() {
        assertEquals(ColorLightness.LIGHT, GarmentColor.WHITE.lightness)
        assertEquals(ColorLightness.LIGHT, GarmentColor.LIGHT_BLUE.lightness)
        assertEquals(ColorLightness.LIGHT, GarmentColor.CREAM.lightness)
        assertEquals(ColorLightness.LIGHT, GarmentColor.PINK.lightness)
        assertEquals(ColorLightness.LIGHT, GarmentColor.YELLOW.lightness)

        assertEquals(ColorLightness.DARK, GarmentColor.BLACK.lightness)
        assertEquals(ColorLightness.DARK, GarmentColor.NAVY.lightness)
        assertEquals(ColorLightness.DARK, GarmentColor.MAROON.lightness)
        assertEquals(ColorLightness.DARK, GarmentColor.DARK_BROWN.lightness)

        assertEquals(ColorLightness.MEDIUM, GarmentColor.BLUE.lightness)
        assertEquals(ColorLightness.MEDIUM, GarmentColor.TEAL.lightness)
        assertEquals(ColorLightness.MEDIUM, GarmentColor.RED.lightness)
        assertEquals(ColorLightness.NONE, GarmentColor.UNKNOWN.lightness)
    }

    @Test
    fun `garmentPattern and warmth classifications include unknown fallbacks`() {
        assertEquals(
            setOf("SOLID", "STRIPED", "CHECKED", "OTHER", "UNKNOWN"),
            GarmentPattern.entries.map { it.code }.toSet()
        )
        assertFalse(GarmentPattern.SOLID.isPatterned)
        assertTrue(GarmentPattern.STRIPED.isPatterned)
        assertTrue(GarmentPattern.CHECKED.isPatterned)
        assertEquals(GarmentPattern.UNKNOWN, GarmentPattern.fromCode("NON_EXISTENT"))

        assertEquals(1, GarmentWarmth.LIGHT.warmthScore)
        assertEquals(2, GarmentWarmth.NORMAL.warmthScore)
        assertEquals(3, GarmentWarmth.WARM.warmthScore)
        assertEquals(4, GarmentWarmth.HEAVY.warmthScore)
        assertNull(GarmentWarmth.UNKNOWN.warmthScore)
    }

    @Test
    fun `garmentCategory provides sensible default warmth and rotation intervals`() {
        assertEquals(GarmentWarmth.NORMAL, GarmentCategory.SHIRT.defaultWarmth)
        assertEquals(GarmentWarmth.WARM, GarmentCategory.BLAZER.defaultWarmth)
        assertEquals(GarmentWarmth.HEAVY, GarmentCategory.OVERCOAT.defaultWarmth)
        assertEquals(3, GarmentCategory.SHIRT.desiredRotationDays)
        assertEquals(2, GarmentCategory.TROUSERS.desiredRotationDays)
        assertEquals(1, GarmentCategory.BLAZER.desiredRotationDays)
        assertNull(GarmentCategory.SHOES.desiredRotationDays)
    }

    @Test
    fun `garment supports UUID ids and missing optional metadata`() {
        val g1 = Garment(
            category = GarmentCategory.SHIRT,
            displayName = "White shirt",
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L
        )
        val g2 = Garment(
            category = GarmentCategory.SHIRT,
            displayName = "White shirt",
            createdAtEpochMs = 1000L,
            updatedAtEpochMs = 1000L
        )

        // Valid UUIDs and distinct per instance
        UUID.fromString(g1.id)
        UUID.fromString(g2.id)
        assertNotEquals(g1.id, g2.id)

        // Missing metadata defaults safely to UNKNOWN / null / empty
        assertEquals(GarmentColor.UNKNOWN, g1.primaryColor.color)
        assertFalse(g1.primaryColor.isConfirmed)
        assertNull(g1.secondaryColor)
        assertEquals(GarmentPattern.UNKNOWN, g1.pattern)
        assertEquals(GarmentWarmth.UNKNOWN, g1.warmth)
        assertTrue(g1.availability.isWearableCandidate)
    }

    @Test
    fun `outfit fingerprint is deterministic regardless of item order`() {
        val itemA = OutfitItem("id-1", OutfitSlotRole.SHIRT, "White Shirt", GarmentColor.WHITE)
        val itemB = OutfitItem("id-2", OutfitSlotRole.TROUSERS, "Grey Trousers", GarmentColor.LIGHT_GREY)

        val outfit1 = Outfit(
            templateId = "formal",
            source = OutfitSource.ENGINE_RECOMMENDED,
            items = listOf(itemA, itemB),
            createdAtEpochMs = 1000L
        )
        val outfit2 = Outfit(
            templateId = "formal",
            source = OutfitSource.ENGINE_RECOMMENDED,
            items = listOf(itemB, itemA),
            createdAtEpochMs = 2000L
        )

        assertEquals(outfit1.fingerprint(), outfit2.fingerprint())
    }
}
