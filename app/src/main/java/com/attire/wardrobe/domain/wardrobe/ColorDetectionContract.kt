package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.ColorSource
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.RgbColor

/**
 * Provisional defaults from Rulebook v1.0 §3 for Phase 1 on-device colour detection.
 */
object ColorDetectionDefaults {
    const val DETECTION_VERSION: String = "1.0"
    const val ANALYSIS_MAX_EDGE_PX: Int = 256
    const val CENTER_SAMPLE_FRACTION: Double = 0.60
    const val QUANTIZATION_LEVELS_PER_CHANNEL: Int = 16
    const val SECONDARY_COLOR_MIN_SHARE: Double = 0.20
    const val HIGH_CONFIDENCE_TOP_SHARE: Double = 0.60
    const val HIGH_CONFIDENCE_LEAD_MARGIN: Double = 0.20
}

enum class ColorConfidence(val code: String) {
    HIGH("HIGH"),
    CHECK_COLOR("CHECK_COLOR"),
    UNAVAILABLE("UNAVAILABLE")
}

data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    init {
        require(left in 0f..1f && top in 0f..1f && right in 0f..1f && bottom in 0f..1f)
        require(left < right && top < bottom)
    }
}

data class ColorDetectionInput(
    val imagePath: String,
    val cropRect: NormalizedCropRect? = null
)

data class ColorCandidate(
    val color: GarmentColor,
    val representativeRgb: RgbColor,
    val voteShare: Double
)

data class ColorDetectionResult(
    val primaryCandidate: ColorCandidate?,
    val secondaryCandidate: ColorCandidate?,
    val confidence: ColorConfidence,
    val source: ColorSource = ColorSource.AUTOMATIC,
    val detectionVersion: String = ColorDetectionDefaults.DETECTION_VERSION
)

/**
 * Phase 1 on-device colour detection contract.
 * Must run locally without network access, image uploads, or external AI APIs.
 */
interface ColorDetector {
    suspend fun detectColors(input: ColorDetectionInput): ColorDetectionResult
    suspend fun sampleAtPoint(
        imagePath: String,
        normalizedX: Float,
        normalizedY: Float
    ): ColorCandidate?
}
