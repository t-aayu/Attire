package com.attire.wardrobe.core.model

/**
 * Broad garment categories defined in Product Spec §2 (F03) and Rulebook §1.
 * Stable [code] values are persisted instead of enum ordinals.
 */
enum class GarmentCategory(
    val code: String,
    val displayName: String,
    val defaultWarmth: GarmentWarmth,
    val isUpperBodyLayer: Boolean,
    val desiredRotationDays: Int?,
    val isActiveInCatalog: Boolean = true
) {
    SHIRT("SHIRT", "Shirt", GarmentWarmth.NORMAL, isUpperBodyLayer = true, desiredRotationDays = 3),
    TROUSERS("TROUSERS", "Trousers", GarmentWarmth.NORMAL, isUpperBodyLayer = false, desiredRotationDays = 2),
    BLAZER("BLAZER", "Blazer", GarmentWarmth.WARM, isUpperBodyLayer = true, desiredRotationDays = 1),
    SUIT("SUIT", "Suit", GarmentWarmth.WARM, isUpperBodyLayer = true, desiredRotationDays = 3),
    TIE("TIE", "Tie", GarmentWarmth.UNKNOWN, isUpperBodyLayer = false, desiredRotationDays = 3),
    SWEATER("SWEATER", "Sweater", GarmentWarmth.WARM, isUpperBodyLayer = true, desiredRotationDays = 1),
    THERMAL_INNERWEAR("THERMAL_INNERWEAR", "Thermal Innerwear", GarmentWarmth.WARM, isUpperBodyLayer = true, desiredRotationDays = 2),
    NEHRU_JACKET("NEHRU_JACKET", "Nehru Jacket", GarmentWarmth.NORMAL, isUpperBodyLayer = true, desiredRotationDays = 2),
    WAISTCOAT("WAISTCOAT", "Waistcoat (Legacy)", GarmentWarmth.NORMAL, isUpperBodyLayer = true, desiredRotationDays = 2, isActiveInCatalog = false),
    OVERCOAT("OVERCOAT", "Overcoat", GarmentWarmth.HEAVY, isUpperBodyLayer = true, desiredRotationDays = 1),
    SHOES("SHOES", "Shoes", GarmentWarmth.UNKNOWN, isUpperBodyLayer = false, desiredRotationDays = null),
    BELT("BELT", "Belt", GarmentWarmth.UNKNOWN, isUpperBodyLayer = false, desiredRotationDays = null),
    SOCKS("SOCKS", "Socks", GarmentWarmth.UNKNOWN, isUpperBodyLayer = false, desiredRotationDays = null),
    ACCESSORY("ACCESSORY", "Accessory", GarmentWarmth.UNKNOWN, isUpperBodyLayer = false, desiredRotationDays = null),
    TRADITIONAL_WEAR("TRADITIONAL_WEAR", "Traditional Wear", GarmentWarmth.NORMAL, isUpperBodyLayer = true, desiredRotationDays = 3),
    CASUAL("CASUAL", "Casual", GarmentWarmth.NORMAL, isUpperBodyLayer = true, desiredRotationDays = 2),
    PT_WEAR("PT_WEAR", "PT / Active Wear", GarmentWarmth.LIGHT, isUpperBodyLayer = true, desiredRotationDays = 2),
    OTHER("OTHER", "Other", GarmentWarmth.UNKNOWN, isUpperBodyLayer = false, desiredRotationDays = null);

    companion object {
        val activeEntries: List<GarmentCategory>
            get() = entries.filter { it.isActiveInCatalog }

        fun fromCode(code: String?): GarmentCategory =
            entries.firstOrNull { it.code == code } ?: OTHER

        fun suggestedSubtypes(category: GarmentCategory): List<String> = when (category) {
            SHIRT -> listOf("Formal shirt", "Casual shirt", "Polo shirt", "T-shirt")
            TROUSERS -> listOf("Formal trousers", "Chinos", "Jeans", "Other")
            BLAZER -> listOf("Single-breasted", "Double-breasted", "Sport coat")
            SUIT -> listOf("Two-piece suit", "Three-piece suit", "Suit jacket", "Suit trousers")
            TIE -> listOf("Silk tie", "Knit tie", "Bow tie")
            SWEATER -> listOf("Crewneck", "V-neck", "Cardigan", "Sleeveless")
            THERMAL_INNERWEAR -> listOf("Upper-body thermal", "Lower-body thermal")
            SHOES -> listOf("Oxford", "Derby", "Loafer", "Brogue", "Sneakers", "Other")
            TRADITIONAL_WEAR -> listOf("Kurta", "Nehru jacket", "Bandhgala", "Pyjama / churidar")
            else -> emptyList()
        }
    }
}
