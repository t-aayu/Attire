package com.attire.wardrobe.domain.compatibility

import com.attire.wardrobe.core.model.ColorLightness
import com.attire.wardrobe.core.model.GarmentColor

/**
 * Exact colour compatibility matrices from Rulebook v1.0 §4.
 * Unlisted, OTHER, or UNKNOWN colours return [MatrixRating.NEUTRAL].
 */
object CompatibilityMatrices {

    fun jacketAndTrousers(jacket: GarmentColor, trousers: GarmentColor): MatrixRating {
        if (!jacket.isKnownPaletteColor || !trousers.isKnownPaletteColor) return MatrixRating.NEUTRAL
        val j = when (jacket) {
            GarmentColor.NAVY -> "NAVY"
            GarmentColor.LIGHT_GREY, GarmentColor.DARK_GREY -> "GREY"
            GarmentColor.BLACK -> "BLACK"
            GarmentColor.LIGHT_BROWN, GarmentColor.DARK_BROWN, GarmentColor.BEIGE, GarmentColor.CREAM -> "BROWN_BEIGE"
            GarmentColor.LIGHT_GREEN, GarmentColor.DARK_GREEN, GarmentColor.TEAL -> "GREEN_TEAL"
            else -> return MatrixRating.NEUTRAL
        }
        val t = when (trousers) {
            GarmentColor.BLACK -> "BLACK"
            GarmentColor.LIGHT_GREY, GarmentColor.DARK_GREY -> "GREY"
            GarmentColor.NAVY -> "NAVY"
            GarmentColor.BEIGE, GarmentColor.CREAM -> "BEIGE_CREAM"
            GarmentColor.LIGHT_BROWN, GarmentColor.DARK_BROWN -> "BROWN"
            else -> return MatrixRating.NEUTRAL
        }
        return when (j) {
            "NAVY" -> when (t) {
                "GREY", "BEIGE_CREAM" -> MatrixRating.PREFERRED
                "NAVY" -> MatrixRating.LESS_PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "GREY" -> when (t) {
                "BLACK", "NAVY" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "BLACK" -> when (t) {
                "BLACK" -> MatrixRating.LESS_PREFERRED
                "GREY" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "BROWN_BEIGE" -> when (t) {
                "GREY", "NAVY" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "GREEN_TEAL" -> when (t) {
                "GREY", "NAVY", "BEIGE_CREAM" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            else -> MatrixRating.NEUTRAL
        }
    }

    fun shirtAndTie(shirt: GarmentColor, tie: GarmentColor): MatrixRating {
        if (!shirt.isKnownPaletteColor || !tie.isKnownPaletteColor) return MatrixRating.NEUTRAL
        val s = when (shirt) {
            GarmentColor.WHITE, GarmentColor.CREAM -> "WHITE_CREAM"
            GarmentColor.LIGHT_BLUE -> "LIGHT_BLUE"
            GarmentColor.PINK -> "PINK"
            GarmentColor.LIGHT_GREY -> "GREY"
            else -> if (shirt.lightness == ColorLightness.DARK) "DARK" else return MatrixRating.NEUTRAL
        }
        val t = when (tie) {
            GarmentColor.NAVY, GarmentColor.BLUE, GarmentColor.LIGHT_BLUE -> "NAVY_BLUE"
            GarmentColor.MAROON, GarmentColor.RED -> "MAROON_RED"
            GarmentColor.LIGHT_GREY, GarmentColor.DARK_GREY, GarmentColor.BLACK -> "GREY_BLACK"
            GarmentColor.LIGHT_BROWN, GarmentColor.DARK_BROWN, GarmentColor.LIGHT_GREEN, GarmentColor.DARK_GREEN, GarmentColor.TEAL -> "BROWN_GREEN"
            GarmentColor.PURPLE, GarmentColor.YELLOW, GarmentColor.ORANGE, GarmentColor.PINK -> "PURPLE_WARM"
            else -> return MatrixRating.NEUTRAL
        }
        return when (s) {
            "WHITE_CREAM" -> when (t) {
                "NAVY_BLUE", "MAROON_RED", "GREY_BLACK", "BROWN_GREEN" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "LIGHT_BLUE" -> when (t) {
                "NAVY_BLUE", "MAROON_RED", "BROWN_GREEN" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "PINK" -> when (t) {
                "NAVY_BLUE", "MAROON_RED", "PURPLE_WARM" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "GREY" -> when (t) {
                "NAVY_BLUE", "MAROON_RED" -> MatrixRating.PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            else -> MatrixRating.NEUTRAL
        }
    }

    fun trousersAndShoes(trousers: GarmentColor, shoes: GarmentColor): MatrixRating {
        if (!trousers.isKnownPaletteColor || !shoes.isKnownPaletteColor) return MatrixRating.NEUTRAL
        val t = when (trousers) {
            GarmentColor.BLACK -> "BLACK"
            GarmentColor.NAVY -> "NAVY"
            GarmentColor.DARK_GREY -> "DARK_GREY"
            GarmentColor.LIGHT_GREY -> "LIGHT_GREY"
            GarmentColor.BEIGE, GarmentColor.CREAM -> "BEIGE_CREAM"
            GarmentColor.LIGHT_BROWN, GarmentColor.DARK_BROWN -> "BROWN"
            else -> return MatrixRating.NEUTRAL
        }
        val sh = when (shoes) {
            GarmentColor.BLACK -> "BLACK"
            GarmentColor.DARK_BROWN, GarmentColor.MAROON -> "DARK_BROWN_MAROON"
            GarmentColor.LIGHT_BROWN, GarmentColor.BEIGE -> "LIGHT_BROWN"
            else -> return MatrixRating.NEUTRAL
        }
        return when (t) {
            "BLACK" -> if (sh == "BLACK") MatrixRating.PREFERRED else MatrixRating.LESS_PREFERRED
            "NAVY" -> if (sh == "LIGHT_BROWN") MatrixRating.NEUTRAL else MatrixRating.PREFERRED
            "DARK_GREY" -> when (sh) {
                "BLACK" -> MatrixRating.PREFERRED
                "LIGHT_BROWN" -> MatrixRating.LESS_PREFERRED
                else -> MatrixRating.NEUTRAL
            }
            "LIGHT_GREY" -> if (sh == "LIGHT_BROWN") MatrixRating.NEUTRAL else MatrixRating.PREFERRED
            "BEIGE_CREAM", "BROWN" -> if (sh == "BLACK") MatrixRating.NEUTRAL else MatrixRating.PREFERRED
            else -> MatrixRating.NEUTRAL
        }
    }
}
