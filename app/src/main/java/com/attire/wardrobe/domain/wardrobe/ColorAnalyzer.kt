package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.ColorFamily
import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.RgbColor
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Pure Kotlin, independently testable on-device colour analysis implementing
 * Rulebook v1.0 §3 (16-level RGB quantisation, centre-weighted sampling,
 * nearest palette anchor mapping, and provisional confidence).
 */
object ColorAnalyzer {

    private data class QuantizedBin(
        var weightedCount: Double = 0.0,
        var weightedR: Double = 0.0,
        var weightedG: Double = 0.0,
        var weightedB: Double = 0.0
    )

    fun analyze(
        pixels: IntArray,
        width: Int,
        height: Int,
        cropRect: NormalizedCropRect? = null
    ): ColorDetectionResult {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return ColorDetectionResult(
                primaryCandidate = null,
                secondaryCandidate = null,
                confidence = ColorConfidence.UNAVAILABLE
            )
        }

        val left: Int
        val top: Int
        val right: Int
        val bottom: Int
        if (cropRect != null) {
            left = (cropRect.left * width).toInt().coerceIn(0, width - 1)
            top = (cropRect.top * height).toInt().coerceIn(0, height - 1)
            right = (cropRect.right * width).toInt().coerceIn(left + 1, width)
            bottom = (cropRect.bottom * height).toInt().coerceIn(top + 1, height)
        } else {
            val marginFraction = (1.0 - ColorDetectionDefaults.CENTER_SAMPLE_FRACTION) / 2.0
            left = (width * marginFraction).toInt().coerceIn(0, width - 1)
            top = (height * marginFraction).toInt().coerceIn(0, height - 1)
            right = (width * (1.0 - marginFraction)).toInt().coerceIn(left + 1, width)
            bottom = (height * (1.0 - marginFraction)).toInt().coerceIn(top + 1, height)
        }

        val centerX = (left + right) / 2.0
        val centerY = (top + bottom) / 2.0
        val halfW = max(1.0, (right - left) / 2.0)
        val halfH = max(1.0, (bottom - top) / 2.0)

        val bins = HashMap<Int, QuantizedBin>()
        var totalWeight = 0.0

        for (y in top until bottom) {
            val dy = (y - centerY) / halfH
            val rowOffset = y * width
            for (x in left until right) {
                val argb = pixels[rowOffset + x]
                val alpha = (argb ushr 24) and 0xFF
                if (alpha < 128) continue

                val r = (argb shr 16) and 0xFF
                val g = (argb shr 8) and 0xFF
                val b = argb and 0xFF

                val dx = (x - centerX) / halfW
                val dist = sqrt(dx * dx + dy * dy).coerceIn(0.0, 1.5)
                val weight = (1.5 - 0.5 * (dist / 1.5)).coerceAtLeast(0.5)

                // 16 levels per channel (4 bits per channel)
                val binKey = ((r shr 4) shl 8) or ((g shr 4) shl 4) or (b shr 4)
                val bin = bins.getOrPut(binKey) { QuantizedBin() }
                bin.weightedCount += weight
                bin.weightedR += r * weight
                bin.weightedG += g * weight
                bin.weightedB += b * weight
                totalWeight += weight
            }
        }

        if (totalWeight <= 0.0 || bins.isEmpty()) {
            return ColorDetectionResult(
                primaryCandidate = null,
                secondaryCandidate = null,
                confidence = ColorConfidence.UNAVAILABLE
            )
        }

        val colorVotes = HashMap<GarmentColor, Double>()
        val colorWeightedRgb = HashMap<GarmentColor, DoubleArray>()

        for (bin in bins.values) {
            val avgR = (bin.weightedR / bin.weightedCount).toInt().coerceIn(0, 255)
            val avgG = (bin.weightedG / bin.weightedCount).toInt().coerceIn(0, 255)
            val avgB = (bin.weightedB / bin.weightedCount).toInt().coerceIn(0, 255)
            val nearest = mapRgbToPalette(RgbColor(avgR, avgG, avgB))

            colorVotes[nearest] = (colorVotes[nearest] ?: 0.0) + bin.weightedCount
            val acc = colorWeightedRgb.getOrPut(nearest) { DoubleArray(3) }
            acc[0] += bin.weightedR
            acc[1] += bin.weightedG
            acc[2] += bin.weightedB
        }

        val ranked = colorVotes.entries
            .sortedByDescending { it.value }
            .map { (color, votes) ->
                val share = votes / totalWeight
                val acc = colorWeightedRgb.getValue(color)
                val rgb = RgbColor(
                    red = (acc[0] / votes).toInt().coerceIn(0, 255),
                    green = (acc[1] / votes).toInt().coerceIn(0, 255),
                    blue = (acc[2] / votes).toInt().coerceIn(0, 255)
                )
                ColorCandidate(color = color, representativeRgb = rgb, voteShare = share)
            }

        val primary = ranked.firstOrNull()
        if (primary == null) {
            return ColorDetectionResult(
                primaryCandidate = null,
                secondaryCandidate = null,
                confidence = ColorConfidence.UNAVAILABLE
            )
        }

        val runnerUp = ranked.getOrNull(1)
        val secondary = ranked.drop(1).firstOrNull { candidate ->
            candidate.voteShare >= ColorDetectionDefaults.SECONDARY_COLOR_MIN_SHARE &&
                !areNeighbouringShades(primary.color, candidate.color)
        }

        val leadMargin = primary.voteShare - (runnerUp?.voteShare ?: 0.0)
        val confidence = if (
            primary.voteShare >= ColorDetectionDefaults.HIGH_CONFIDENCE_TOP_SHARE &&
            leadMargin >= ColorDetectionDefaults.HIGH_CONFIDENCE_LEAD_MARGIN
        ) {
            ColorConfidence.HIGH
        } else {
            ColorConfidence.CHECK_COLOR
        }

        return ColorDetectionResult(
            primaryCandidate = primary,
            secondaryCandidate = secondary,
            confidence = confidence,
            source = ColorSource.AUTOMATIC,
            detectionVersion = ColorDetectionDefaults.DETECTION_VERSION
        )
    }

    fun samplePatch(
        pixels: IntArray,
        width: Int,
        height: Int,
        normalizedX: Float,
        normalizedY: Float,
        radiusPx: Int = 5
    ): ColorCandidate? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        val cx = (normalizedX.coerceIn(0f, 1f) * (width - 1)).toInt()
        val cy = (normalizedY.coerceIn(0f, 1f) * (height - 1)).toInt()

        val reds = ArrayList<Int>()
        val greens = ArrayList<Int>()
        val blues = ArrayList<Int>()

        val minX = max(0, cx - radiusPx)
        val maxX = min(width - 1, cx + radiusPx)
        val minY = max(0, cy - radiusPx)
        val maxY = min(height - 1, cy + radiusPx)

        for (y in minY..maxY) {
            val rowOffset = y * width
            for (x in minX..maxX) {
                val argb = pixels[rowOffset + x]
                val alpha = (argb ushr 24) and 0xFF
                if (alpha < 128) continue
                reds += (argb shr 16) and 0xFF
                greens += (argb shr 8) and 0xFF
                blues += argb and 0xFF
            }
        }

        if (reds.isEmpty()) return null
        reds.sort()
        greens.sort()
        blues.sort()
        val mid = reds.size / 2
        val medianRgb = RgbColor(reds[mid], greens[mid], blues[mid])
        val mapped = mapRgbToPalette(medianRgb)
        return ColorCandidate(color = mapped, representativeRgb = medianRgb, voteShare = 1.0)
    }

    private data class LabColor(val l: Double, val a: Double, val b: Double)

    private val chromaticLabAnchors: List<Pair<GarmentColor, LabColor>> by lazy {
        GarmentColor.paletteColors
            .filter { it.family != ColorFamily.NEUTRAL }
            .mapNotNull { color ->
                color.anchorRgb?.let { color to rgbToLab(it) }
            }
    }

    fun mapRgbToPalette(rgb: RgbColor): GarmentColor {
        val r = rgb.red
        val g = rgb.green
        val b = rgb.blue
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val chroma = maxC - minC
        val sat = if (maxC > 0) chroma.toDouble() / maxC.toDouble() else 0.0

        // Neutral / achromatic axis: calibrated indoor brightness thresholds so
        // real indoor white shirts (~195-215) are not misclassified as Light Grey.
        if (chroma < 18 && sat < 0.14) {
            val luma = 0.299 * r + 0.587 * g + 0.114 * b
            return when {
                luma >= 195.0 -> GarmentColor.WHITE
                luma >= 125.0 -> GarmentColor.LIGHT_GREY
                luma >= 50.0 -> GarmentColor.DARK_GREY
                else -> GarmentColor.BLACK
            }
        }

        // Uniform perceptual CIELAB distance for all 20 colours with reduced
        // lightness weight (0.45) so indoor shadows do not shift chromatic
        // garments (Navy, Dark Green, Maroon, etc.) into Dark Grey.
        val sampleLab = rgbToLab(rgb)
        var bestColor = GarmentColor.UNKNOWN
        var bestDist = Double.MAX_VALUE
        for ((candidate, anchorLab) in chromaticLabAnchors) {
            val dl = sampleLab.l - anchorLab.l
            val da = sampleLab.a - anchorLab.a
            val db = sampleLab.b - anchorLab.b
            val d = 0.45 * dl * dl + da * da + db * db
            if (d < bestDist) {
                bestDist = d
                bestColor = candidate
            }
        }
        return bestColor
    }

    private fun rgbToLab(rgb: RgbColor): LabColor {
        fun linearize(channel: Int): Double {
            val c = channel / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }

        val r = linearize(rgb.red)
        val g = linearize(rgb.green)
        val b = linearize(rgb.blue)

        // sRGB -> XYZ (D65)
        val x = (r * 0.4124564 + g * 0.3575761 + b * 0.1804375) / 0.95047
        val y = (r * 0.2126729 + g * 0.7151522 + b * 0.0721750) / 1.00000
        val z = (r * 0.0193339 + g * 0.1191920 + b * 0.9503041) / 1.08883

        fun f(t: Double): Double = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116.0

        val fx = f(x)
        val fy = f(y)
        val fz = f(z)

        return LabColor(
            l = 116.0 * fy - 16.0,
            a = 500.0 * (fx - fy),
            b = 200.0 * (fy - fz)
        )
    }

    private fun areNeighbouringShades(a: GarmentColor, b: GarmentColor): Boolean {
        if (a == b) return true
        // Same non-accent family (e.g. LIGHT_BLUE & BLUE, CREAM & BEIGE, LIGHT_GREY & WHITE)
        if (a.family == b.family && a.family != ColorFamily.ACCENT) {
            // Black & White in NEUTRAL are clearly distinct, not neighbouring shades
            val blackWhitePair = (a == GarmentColor.BLACK && b == GarmentColor.WHITE) ||
                (a == GarmentColor.WHITE && b == GarmentColor.BLACK)
            if (!blackWhitePair) return true
        }
        val anchorA = a.anchorRgb ?: return false
        val anchorB = b.anchorRgb ?: return false
        val maxDiff = max(
            abs(anchorA.red - anchorB.red),
            max(abs(anchorA.green - anchorB.green), abs(anchorA.blue - anchorB.blue))
        )
        return maxDiff < 48
    }
}
