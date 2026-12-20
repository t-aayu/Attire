package com.attire.wardrobe.core.model

/**
 * Simple sRGB representation used for representative palette swatches and
 * Phase 1 on-device colour sampling.
 */
data class RgbColor(
    val red: Int,
    val green: Int,
    val blue: Int
) {
    init {
        require(red in 0..255) { "red must be in 0..255, was $red" }
        require(green in 0..255) { "green must be in 0..255, was $green" }
        require(blue in 0..255) { "blue must be in 0..255, was $blue" }
    }

    fun toArgbInt(): Int = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}

enum class ColorFamily(val code: String) {
    NEUTRAL("NEUTRAL"),
    BLUE("BLUE"),
    EARTH("EARTH"),
    GREEN("GREEN"),
    ACCENT("ACCENT"),
    OTHER("OTHER"),
    UNKNOWN("UNKNOWN")
}

enum class ColorLightness(val code: String) {
    LIGHT("LIGHT"),
    MEDIUM("MEDIUM"),
    DARK("DARK"),
    NONE("NONE")
}

/**
 * 20 broad colour categories plus OTHER and UNKNOWN fallback states
 * as defined in Fashion Intelligence and Compatibility Rulebook v1.0 §2.
 */
enum class GarmentColor(
    val code: String,
    val displayName: String,
    val anchorHex: String?,
    val anchorRgb: RgbColor?,
    val family: ColorFamily,
    val lightness: ColorLightness
) {
    WHITE("WHITE", "White", "#FFFFFF", RgbColor(255, 255, 255), ColorFamily.NEUTRAL, ColorLightness.LIGHT),
    BLACK("BLACK", "Black", "#171719", RgbColor(23, 23, 25), ColorFamily.NEUTRAL, ColorLightness.DARK),
    LIGHT_GREY("LIGHT_GREY", "Light Grey", "#B8BABD", RgbColor(184, 186, 189), ColorFamily.NEUTRAL, ColorLightness.LIGHT),
    DARK_GREY("DARK_GREY", "Dark Grey", "#414349", RgbColor(65, 67, 73), ColorFamily.NEUTRAL, ColorLightness.DARK),
    LIGHT_BLUE("LIGHT_BLUE", "Light Blue", "#ABCBE4", RgbColor(171, 203, 228), ColorFamily.BLUE, ColorLightness.LIGHT),
    BLUE("BLUE", "Blue", "#4275B7", RgbColor(66, 117, 183), ColorFamily.BLUE, ColorLightness.MEDIUM),
    NAVY("NAVY", "Navy", "#253C60", RgbColor(37, 60, 96), ColorFamily.BLUE, ColorLightness.DARK),
    CREAM("CREAM", "Cream", "#F0E6CF", RgbColor(240, 230, 207), ColorFamily.EARTH, ColorLightness.LIGHT),
    BEIGE("BEIGE", "Beige", "#D5C0A1", RgbColor(213, 192, 161), ColorFamily.EARTH, ColorLightness.LIGHT),
    LIGHT_BROWN("LIGHT_BROWN", "Light Brown", "#AD8762", RgbColor(173, 135, 98), ColorFamily.EARTH, ColorLightness.MEDIUM),
    DARK_BROWN("DARK_BROWN", "Dark Brown", "#624332", RgbColor(98, 67, 50), ColorFamily.EARTH, ColorLightness.DARK),
    PINK("PINK", "Pink", "#E1A6B3", RgbColor(225, 166, 179), ColorFamily.ACCENT, ColorLightness.LIGHT),
    RED("RED", "Red", "#AB3843", RgbColor(171, 56, 67), ColorFamily.ACCENT, ColorLightness.MEDIUM),
    MAROON("MAROON", "Maroon", "#72303D", RgbColor(114, 48, 61), ColorFamily.ACCENT, ColorLightness.DARK),
    LIGHT_GREEN("LIGHT_GREEN", "Light Green", "#A2B49B", RgbColor(162, 180, 155), ColorFamily.GREEN, ColorLightness.LIGHT),
    DARK_GREEN("DARK_GREEN", "Dark Green", "#365845", RgbColor(54, 88, 69), ColorFamily.GREEN, ColorLightness.DARK),
    TEAL("TEAL", "Teal", "#347A7A", RgbColor(52, 122, 122), ColorFamily.GREEN, ColorLightness.MEDIUM),
    PURPLE("PURPLE", "Purple", "#856598", RgbColor(133, 101, 152), ColorFamily.ACCENT, ColorLightness.MEDIUM),
    YELLOW("YELLOW", "Yellow", "#E7C66B", RgbColor(231, 198, 107), ColorFamily.ACCENT, ColorLightness.LIGHT),
    ORANGE("ORANGE", "Orange", "#CC8247", RgbColor(204, 130, 71), ColorFamily.ACCENT, ColorLightness.MEDIUM),
    OTHER("OTHER", "Other", null, null, ColorFamily.OTHER, ColorLightness.NONE),
    UNKNOWN("UNKNOWN", "Unknown", null, null, ColorFamily.UNKNOWN, ColorLightness.NONE);

    val isKnownPaletteColor: Boolean
        get() = this != OTHER && this != UNKNOWN

    companion object {
        val paletteColors: List<GarmentColor> = entries.filter { it.isKnownPaletteColor }

        fun fromCode(code: String?): GarmentColor =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

enum class ColorSource(val code: String) {
    MANUAL("MANUAL"),
    AUTOMATIC("AUTOMATIC"),
    SAMPLED("SAMPLED"),
    UNKNOWN("UNKNOWN");

    companion object {
        fun fromCode(code: String?): ColorSource =
            entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}

data class ColorSpec(
    val color: GarmentColor = GarmentColor.UNKNOWN,
    val sampledRgb: RgbColor? = null,
    val source: ColorSource = ColorSource.UNKNOWN,
    val isConfirmed: Boolean = false,
    val detectionVersion: String? = null
)
