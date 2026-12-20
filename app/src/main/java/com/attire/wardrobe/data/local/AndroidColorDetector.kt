package com.attire.wardrobe.data.local

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorSpace
import com.attire.wardrobe.domain.wardrobe.ColorAnalyzer
import com.attire.wardrobe.domain.wardrobe.ColorCandidate
import com.attire.wardrobe.domain.wardrobe.ColorConfidence
import com.attire.wardrobe.domain.wardrobe.ColorDetectionDefaults
import com.attire.wardrobe.domain.wardrobe.ColorDetectionInput
import com.attire.wardrobe.domain.wardrobe.ColorDetectionResult
import com.attire.wardrobe.domain.wardrobe.ColorDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Android implementation of [ColorDetector] that downsamples managed garment
 * photos to 256 px max edge on [Dispatchers.Default] / [Dispatchers.IO] and
 * delegates pixel analysis to [ColorAnalyzer].
 */
class AndroidColorDetector(
    private val photoStorageManager: PhotoStorageManager
) : ColorDetector {

    override suspend fun detectColors(input: ColorDetectionInput): ColorDetectionResult =
        withContext(Dispatchers.Default) {
            val bitmap = decodeForAnalysis(input.imagePath)
                ?: return@withContext ColorDetectionResult(
                    primaryCandidate = null,
                    secondaryCandidate = null,
                    confidence = ColorConfidence.UNAVAILABLE
                )
            try {
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                ColorAnalyzer.analyze(
                    pixels = pixels,
                    width = bitmap.width,
                    height = bitmap.height,
                    cropRect = input.cropRect
                )
            } finally {
                bitmap.recycle()
            }
        }

    override suspend fun sampleAtPoint(
        imagePath: String,
        normalizedX: Float,
        normalizedY: Float
    ): ColorCandidate? = withContext(Dispatchers.Default) {
        val bitmap = decodeForAnalysis(imagePath) ?: return@withContext null
        try {
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            ColorAnalyzer.samplePatch(
                pixels = pixels,
                width = bitmap.width,
                height = bitmap.height,
                normalizedX = normalizedX,
                normalizedY = normalizedY
            )
        } finally {
            bitmap.recycle()
        }
    }

    private fun decodeForAnalysis(imagePath: String): Bitmap? {
        val file = File(imagePath).takeIf { it.exists() }
            ?: photoStorageManager.resolveFile(imagePath).takeIf { it.exists() }
            ?: return null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val targetMax = ColorDetectionDefaults.ANALYSIS_MAX_EDGE_PX
        var inSampleSize = 1
        val longEdge = max(bounds.outWidth, bounds.outHeight)
        while (longEdge / inSampleSize > targetMax * 2) {
            inSampleSize *= 2
        }

        val opts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            this.inPreferredConfig = Bitmap.Config.ARGB_8888
            this.inPreferredColorSpace = ColorSpace.get(ColorSpace.Named.SRGB)
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        val decodedLong = max(decoded.width, decoded.height)
        if (decodedLong <= targetMax) return decoded

        val scale = targetMax.toFloat() / decodedLong.toFloat()
        val w = max(1, (decoded.width * scale).roundToInt())
        val h = max(1, (decoded.height * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(decoded, w, h, true)
        if (scaled !== decoded) {
            decoded.recycle()
        }
        return scaled
    }
}
