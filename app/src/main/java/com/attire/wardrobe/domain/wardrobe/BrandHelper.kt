package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.Garment

/**
 * Pure Kotlin helper for brand normalisation, deduplication, and suggestions
 * derived directly from existing garment records (offline, no separate DB table).
 */
object BrandHelper {

    private val multiSpaceRegex = Regex("\\s+")

    fun cleanDisplayBrand(raw: String?): String? =
        raw?.trim()?.replace(multiSpaceRegex, " ")?.takeIf { it.isNotEmpty() }

    fun normalizeKey(raw: String): String =
        raw.trim().replace(multiSpaceRegex, " ").lowercase()

    /**
     * Resolves a user-entered brand against existing brands: if a case-insensitive
     * match already exists and the user typed all-lowercase/all-uppercase (or an
     * exact case-insensitive match), preserves the existing preferred capitalisation.
     */
    fun resolveCanonicalBrand(input: String, existingBrands: Collection<String>): String? {
        val cleaned = cleanDisplayBrand(input) ?: return null
        val key = normalizeKey(cleaned)
        val existingMatch = existingBrands
            .mapNotNull { cleanDisplayBrand(it) }
            .firstOrNull { normalizeKey(it) == key }
        return existingMatch ?: cleaned
    }

    /**
     * Returns deduplicated brand suggestions ordered by precedingBrand (if any),
     * frequency, recency, and alphabetical order, filtered case-insensitively by [query].
     */
    fun suggestBrands(
        garments: Collection<Garment>,
        query: String = "",
        precedingBrand: String? = null,
        limit: Int = 8
    ): List<String> {
        data class BrandStats(
            val displayByVariant: MutableMap<String, Int> = mutableMapOf(),
            var totalCount: Int = 0,
            var latestUpdatedMs: Long = 0L
        )

        val byKey = LinkedHashMap<String, BrandStats>()
        for (g in garments) {
            val cleaned = cleanDisplayBrand(g.brand) ?: continue
            val key = normalizeKey(cleaned)
            val stats = byKey.getOrPut(key) { BrandStats() }
            stats.displayByVariant[cleaned] = (stats.displayByVariant[cleaned] ?: 0) + 1
            stats.totalCount++
            if (g.updatedAtEpochMs > stats.latestUpdatedMs) {
                stats.latestUpdatedMs = g.updatedAtEpochMs
            }
        }

        val cleanedPreceding = cleanDisplayBrand(precedingBrand)
        val precedingKey = cleanedPreceding?.let(::normalizeKey)
        if (cleanedPreceding != null && precedingKey != null && precedingKey !in byKey) {
            byKey[precedingKey] = BrandStats(
                displayByVariant = mutableMapOf(cleanedPreceding to 1),
                totalCount = 1,
                latestUpdatedMs = Long.MAX_VALUE
            )
        }

        val queryKey = normalizeKey(query)
        return byKey.entries
            .map { (key, stats) ->
                val preferredDisplay = stats.displayByVariant.entries
                    .maxWithOrNull(compareBy<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                    ?.key.orEmpty()
                Triple(key, preferredDisplay, stats)
            }
            .filter { (key, _, _) ->
                queryKey.isEmpty() || key.contains(queryKey)
            }
            .sortedWith(
                compareByDescending<Triple<String, String, BrandStats>> { it.first == precedingKey }
                    .thenByDescending { it.third.totalCount }
                    .thenByDescending { it.third.latestUpdatedMs }
                    .thenBy { it.second.lowercase() }
            )
            .take(limit)
            .map { it.second }
    }

    /**
     * Returns all distinct normalised brand display names sorted alphabetically for filtering.
     */
    fun allDistinctBrands(garments: Collection<Garment>): List<String> =
        suggestBrands(garments = garments, query = "", limit = Int.MAX_VALUE)
            .sortedBy { it.lowercase() }
}
