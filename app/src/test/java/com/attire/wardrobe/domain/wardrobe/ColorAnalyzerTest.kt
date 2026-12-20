package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.RgbColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorAnalyzerTest {

    private fun solidBitmapPixels(width: Int, height: Int, rgb: RgbColor, alpha: Int = 255): IntArray {
        val argb = (alpha shl 24) or (rgb.red shl 16) or (rgb.green shl 8) or rgb.blue
        return IntArray(width * height) { argb }
    }

    @Test
    fun `detects all 20 solid palette colours accurately`() {
        GarmentColor.paletteColors.forEach { expected ->
            val rgb = expected.anchorRgb!!
            val pixels = solidBitmapPixels(40, 40, rgb)
            val result = ColorAnalyzer.analyze(pixels, 40, 40)

            assertEquals("Failed for ${expected.code}", expected, result.primaryCandidate?.color)
            assertEquals(ColorConfidence.HIGH, result.confidence)
            assertNull(result.secondaryCandidate)
        }
    }

    @Test
    fun `distinguishes navy from black and blue, and light grey from white`() {
        val navyRes = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, GarmentColor.NAVY.anchorRgb!!),
            40,
            40
        )
        val blackRes = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, GarmentColor.BLACK.anchorRgb!!),
            40,
            40
        )
        val blueRes = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, GarmentColor.BLUE.anchorRgb!!),
            40,
            40
        )
        val lightGreyRes = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, GarmentColor.LIGHT_GREY.anchorRgb!!),
            40,
            40
        )

        assertEquals(GarmentColor.NAVY, navyRes.primaryCandidate?.color)
        assertEquals(GarmentColor.BLACK, blackRes.primaryCandidate?.color)
        assertEquals(GarmentColor.BLUE, blueRes.primaryCandidate?.color)
        assertEquals(GarmentColor.LIGHT_GREY, lightGreyRes.primaryCandidate?.color)
    }

    @Test
    fun `handles realistic indoor lighting for white shirt and dark navy shirt`() {
        // Indoor white shirt often photographs around RGB(205, 204, 200)
        val indoorWhite = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(205, 204, 200)),
            40,
            40
        )
        assertEquals(GarmentColor.WHITE, indoorWhite.primaryCandidate?.color)

        // Indoor shadowed navy shirt often photographs around RGB(28, 36, 54)
        val indoorNavy = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(28, 36, 54)),
            40,
            40
        )
        assertEquals(GarmentColor.NAVY, indoorNavy.primaryCandidate?.color)

        // True light grey and dark grey remain distinct
        val trueLightGrey = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(160, 162, 165)),
            40,
            40
        )
        val trueDarkGrey = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(75, 77, 80)),
            40,
            40
        )
        assertEquals(GarmentColor.LIGHT_GREY, trueLightGrey.primaryCandidate?.color)
        assertEquals(GarmentColor.DARK_GREY, trueDarkGrey.primaryCandidate?.color)

        // Uniform CIELAB also preserves other shadowed chromatic colours (Dark Green, Maroon, Cream)
        val shadowedDarkGreen = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(32, 54, 40)),
            40,
            40
        )
        val shadowedMaroon = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(82, 32, 42)),
            40,
            40
        )
        val indoorCream = ColorAnalyzer.analyze(
            solidBitmapPixels(40, 40, RgbColor(225, 214, 190)),
            40,
            40
        )
        assertEquals(GarmentColor.DARK_GREEN, shadowedDarkGreen.primaryCandidate?.color)
        assertEquals(GarmentColor.MAROON, shadowedMaroon.primaryCandidate?.color)
        assertEquals(GarmentColor.CREAM, indoorCream.primaryCandidate?.color)
    }

    @Test
    fun `ignores distracting border background via central 60 percent region`() {
        val w = 100
        val h = 100
        val bg = GarmentColor.ORANGE.anchorRgb!!
        val fg = GarmentColor.NAVY.anchorRgb!!
        val pixels = solidBitmapPixels(w, h, bg)

        // Fill central 60% (20..80) with Navy
        val fgArgb = fg.toArgbInt()
        for (y in 20 until 80) {
            for (x in 20 until 80) {
                pixels[y * w + x] = fgArgb
            }
        }

        val result = ColorAnalyzer.analyze(pixels, w, h)
        assertEquals(GarmentColor.NAVY, result.primaryCandidate?.color)
        assertEquals(ColorConfidence.HIGH, result.confidence)
    }

    @Test
    fun `detects distinct secondary colour when share is at least 20 percent`() {
        val w = 50
        val h = 50
        val primary = GarmentColor.WHITE.anchorRgb!!.toArgbInt()
        val secondary = GarmentColor.MAROON.anchorRgb!!.toArgbInt()
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w
            if (x < 30) primary else secondary
        }

        val result = ColorAnalyzer.analyze(pixels, w, h)
        assertEquals(GarmentColor.WHITE, result.primaryCandidate?.color)
        assertEquals(GarmentColor.MAROON, result.secondaryCandidate?.color)
    }

    @Test
    fun `returns CHECK_COLOR confidence for evenly split multi-colour sample`() {
        val w = 60
        val h = 60
        val c1 = GarmentColor.NAVY.anchorRgb!!.toArgbInt()
        val c2 = GarmentColor.MAROON.anchorRgb!!.toArgbInt()
        val pixels = IntArray(w * h) { idx ->
            if ((idx % w) < 30) c1 else c2
        }

        val result = ColorAnalyzer.analyze(pixels, w, h)
        assertEquals(ColorConfidence.CHECK_COLOR, result.confidence)
    }

    @Test
    fun `handles empty and fully transparent inputs gracefully`() {
        val emptyResult = ColorAnalyzer.analyze(IntArray(0), 0, 0)
        assertEquals(ColorConfidence.UNAVAILABLE, emptyResult.confidence)
        assertNull(emptyResult.primaryCandidate)

        val transparentPixels = solidBitmapPixels(40, 40, RgbColor(255, 0, 0), alpha = 0)
        val transparentResult = ColorAnalyzer.analyze(transparentPixels, 40, 40)
        assertEquals(ColorConfidence.UNAVAILABLE, transparentResult.confidence)
        assertNull(transparentResult.primaryCandidate)
    }

    @Test
    fun `samplePatch maps tap coordinates to local garment colour`() {
        val w = 100
        val h = 100
        val leftColor = GarmentColor.LIGHT_BLUE.anchorRgb!!.toArgbInt()
        val rightColor = GarmentColor.DARK_BROWN.anchorRgb!!.toArgbInt()
        val pixels = IntArray(w * h) { idx ->
            if ((idx % w) < 50) leftColor else rightColor
        }

        val leftSample = ColorAnalyzer.samplePatch(pixels, w, h, normalizedX = 0.25f, normalizedY = 0.5f)
        val rightSample = ColorAnalyzer.samplePatch(pixels, w, h, normalizedX = 0.75f, normalizedY = 0.5f)

        assertNotNull(leftSample)
        assertNotNull(rightSample)
        assertEquals(GarmentColor.LIGHT_BLUE, leftSample?.color)
        assertEquals(GarmentColor.DARK_BROWN, rightSample?.color)
        assertTrue((leftSample?.voteShare ?: 0.0) == 1.0)
    }
}
