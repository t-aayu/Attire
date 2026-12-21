package com.attire.wardrobe.domain.wardrobe

import com.attire.wardrobe.core.model.AvailabilityEvent
import com.attire.wardrobe.core.model.ColourUsageStat
import com.attire.wardrobe.core.model.FavouriteOutfit
import com.attire.wardrobe.core.model.FeedbackType
import com.attire.wardrobe.core.model.Garment
import com.attire.wardrobe.core.model.GarmentAvailability
import com.attire.wardrobe.core.model.GarmentCategory
import com.attire.wardrobe.core.model.GarmentColor
import com.attire.wardrobe.core.model.GarmentUsageStat
import com.attire.wardrobe.core.model.InsightsPeriod
import com.attire.wardrobe.core.model.LaundryInsightsSummary
import com.attire.wardrobe.core.model.OutfitFeedback
import com.attire.wardrobe.core.model.OutfitPlanItem
import com.attire.wardrobe.core.model.OutfitSlotRole
import com.attire.wardrobe.core.model.PairingInsight
import com.attire.wardrobe.core.model.RotationConfig
import com.attire.wardrobe.core.model.WardrobeInsightsReport
import com.attire.wardrobe.core.model.WearRecord
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure Kotlin Wardrobe Insights & Analytics engine (Phase 5 Part C).
 * Recomputes all metrics directly from authoritative wardrobe, wear history,
 * feedback, favourite outfits, and laundry events.
 */
object WardrobeInsightsEngine {

    fun computeReport(
        wardrobe: List<Garment>,
        wearRecords: List<WearRecord>,
        availabilityEvents: List<AvailabilityEvent>,
        feedback: List<OutfitFeedback> = emptyList(),
        favouriteOutfits: List<FavouriteOutfit> = emptyList(),
        rotationConfig: RotationConfig = RotationConfig(),
        period: InsightsPeriod = InsightsPeriod.LAST_30_DAYS,
        customFromDateIso: String? = null,
        customToDateIso: String? = null,
        todayIso: String = LocalDate.now().toString()
    ): WardrobeInsightsReport {
        val today = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        val (fromDate, toDate) = resolveDateRange(period, customFromDateIso, customToDateIso, today)

        val activeGarments = wardrobe.filter {
            it.archivedAtEpochMs == null && it.availability != GarmentAvailability.ARCHIVED
        }
        val activeIds = activeGarments.map { it.id }.toSet()

        val recordsInPeriod = wearRecords.filter { record ->
            val d = runCatching { LocalDate.parse(record.localDateIso) }.getOrNull() ?: return@filter false
            val afterFrom = fromDate == null || !d.isBefore(fromDate)
            val beforeTo = toDate == null || !d.isAfter(toDate)
            afterFrom && beforeTo
        }

        val distinctActiveWornIds = recordsInPeriod
            .flatMap { it.items }
            .map { it.garmentId }
            .filter { it in activeIds }
            .toSet()

        val utilisationRatio = if (activeGarments.isEmpty()) {
            0.0
        } else {
            distinctActiveWornIds.size.toDouble() / activeGarments.size.toDouble()
        }

        // Per-garment stats across the selected period (and overall last worn)
        val allDatesByGarment = mutableMapOf<String, MutableList<LocalDate>>()
        val sessionCountInPeriodByGarment = mutableMapOf<String, Int>()
        val distinctDaysInPeriodByGarment = mutableMapOf<String, MutableSet<String>>()

        for (record in wearRecords) {
            val d = runCatching { LocalDate.parse(record.localDateIso) }.getOrNull() ?: continue
            for (item in record.items) {
                allDatesByGarment.getOrPut(item.garmentId) { mutableListOf() }.add(d)
            }
        }

        for (record in recordsInPeriod) {
            for (item in record.items) {
                sessionCountInPeriodByGarment[item.garmentId] =
                    (sessionCountInPeriodByGarment[item.garmentId] ?: 0) + 1
                distinctDaysInPeriodByGarment
                    .getOrPut(item.garmentId) { mutableSetOf() }
                    .add(record.localDateIso)
            }
        }

        val usageStats = activeGarments.map { garment ->
            val lastWornDate = allDatesByGarment[garment.id]?.maxOrNull()
            val daysSince = lastWornDate?.let { ChronoUnit.DAYS.between(it, today).toInt().coerceAtLeast(0) }
            GarmentUsageStat(
                garment = garment,
                distinctWearDays = distinctDaysInPeriodByGarment[garment.id]?.size ?: 0,
                wearSessionCount = sessionCountInPeriodByGarment[garment.id] ?: 0,
                lastWornDateIso = lastWornDate?.toString(),
                daysSinceLastWear = daysSince
            )
        }

        val mostWornByCategory = usageStats
            .filter { it.wearSessionCount > 0 }
            .groupBy { it.garment.category }
            .mapValues { (_, list) ->
                list.sortedWith(compareByDescending<GarmentUsageStat> { it.distinctWearDays }.thenByDescending { it.wearSessionCount })
                    .take(5)
            }

        val underused = usageStats
            .filter { it.wearSessionCount == 0 || (it.daysSinceLastWear != null && it.daysSinceLastWear >= 30) }
            .sortedWith(compareBy<GarmentUsageStat> { it.distinctWearDays }.thenByDescending { it.daysSinceLastWear ?: Int.MAX_VALUE })

        // Colour distribution (wardrobe + worn)
        val wornSessionsByColor = mutableMapOf<GarmentColor, Int>()
        val wornSessionsByCategoryColor = mutableMapOf<GarmentCategory, MutableMap<GarmentColor, Int>>()
        for (record in recordsInPeriod) {
            for (item in record.items) {
                val color = item.primaryColor
                wornSessionsByColor[color] = (wornSessionsByColor[color] ?: 0) + 1
                val catMap = wornSessionsByCategoryColor.getOrPut(item.category) { mutableMapOf() }
                catMap[color] = (catMap[color] ?: 0) + 1
            }
        }

        val wardrobeColourDist = activeGarments
            .groupBy { it.primaryColor.color }
            .map { (color, list) ->
                ColourUsageStat(
                    color = color,
                    wardrobeCount = list.size,
                    wearSessionCount = wornSessionsByColor[color] ?: 0
                )
            }
            .sortedByDescending { it.wardrobeCount }

        val wornColourByCategory = wornSessionsByCategoryColor.mapValues { (_, map) ->
            map.entries.map { (color, count) ->
                ColourUsageStat(
                    color = color,
                    wardrobeCount = activeGarments.count { it.primaryColor.color == color },
                    wearSessionCount = count
                )
            }.sortedByDescending { it.wearSessionCount }
        }

        // Frequent pairings (shirt+tie, jacket+trousers, shirt+jacket)
        val pairingCounts = mutableMapOf<List<String>, Pair<String, Int>>()
        for (record in recordsInPeriod) {
            val byRole = record.items.associateBy { it.role }
            val shirt = byRole[OutfitSlotRole.SHIRT]
            val tie = byRole[OutfitSlotRole.TIE]
            val jacket = byRole[OutfitSlotRole.BLAZER] ?: byRole[OutfitSlotRole.SUIT_JACKET]
            val trousers = byRole[OutfitSlotRole.TROUSERS] ?: byRole[OutfitSlotRole.SUIT_TROUSERS]

            val pairs = listOfNotNull(
                if (jacket != null && trousers != null) jacket to trousers else null,
                if (shirt != null && tie != null) shirt to tie else null,
                if (shirt != null && jacket != null) shirt to jacket else null
            )
            for ((a, b) in pairs) {
                val ids = listOf(a.garmentId, b.garmentId).sorted()
                val label = "${a.displayNameSnapshot} + ${b.displayNameSnapshot}"
                val prev = pairingCounts[ids]
                pairingCounts[ids] = (prev?.first ?: label) to ((prev?.second ?: 0) + 1)
            }
        }

        val favIdSets = favouriteOutfits.map { fav -> fav.items.map { it.garmentId }.toSet() }
        val likedIdSets = feedback.filter { it.type == FeedbackType.LIKE }.map { it.garmentIds.toSet() }
        val dislikedIdSets = feedback.filter { it.type == FeedbackType.DISLIKE || it.type == FeedbackType.PAIRING_BLOCK }.map { it.garmentIds.toSet() }

        val frequentPairings = pairingCounts.entries
            .sortedByDescending { it.value.second }
            .take(8)
            .map { (ids, pair) ->
                val idSet = ids.toSet()
                PairingInsight(
                    garmentIds = ids,
                    label = pair.first,
                    wearCount = pair.second,
                    isExplicitlyLiked = likedIdSets.any { idSet.all(it::contains) },
                    isFavourite = favIdSets.any { idSet.all(it::contains) },
                    isDisliked = dislikedIdSets.any { idSet.all(it::contains) }
                )
            }

        // Rotation insights
        val recentlyWorn = usageStats
            .filter { it.daysSinceLastWear != null && it.daysSinceLastWear <= 3 }
            .sortedBy { it.daysSinceLastWear }

        val approachingRotation = usageStats.filter { stat ->
            val desired = rotationConfig.desiredIntervalDays(stat.garment.category) ?: return@filter false
            val daysSince = stat.daysSinceLastWear ?: return@filter false
            daysSince in 1 until desired
        }

        val longUnworn = usageStats
            .filter { it.daysSinceLastWear == null || it.daysSinceLastWear >= 30 }
            .sortedByDescending { it.daysSinceLastWear ?: Int.MAX_VALUE }

        // Laundry insights using actual timestamps only
        val inLaundry = activeGarments.count { it.availability == GarmentAvailability.LAUNDRY }
        val inDryCleaning = activeGarments.count { it.availability == GarmentAvailability.DRY_CLEANING }
        val openEvents = availabilityEvents.filter { it.actualReturnTimestampEpochMs == null }
        val upcomingReturns = openEvents.count { event ->
            val d = event.expectedReturnDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            d != null && !d.isBefore(today)
        }
        val overdueReturns = openEvents.count { event ->
            val d = event.expectedReturnDateIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            d != null && d.isBefore(today)
        }
        val completedEvents = availabilityEvents.filter { it.actualReturnTimestampEpochMs != null }
        val avgTurnaroundDays = if (completedEvents.isNotEmpty()) {
            completedEvents.map { ev ->
                val diffMs = (ev.actualReturnTimestampEpochMs!! - ev.eventTimestampEpochMs).coerceAtLeast(0L)
                diffMs / 86_400_000.0
            }.average()
        } else {
            null
        }

        return WardrobeInsightsReport(
            period = period,
            fromDateIso = fromDate?.toString(),
            toDateIso = toDate?.toString(),
            totalActiveGarments = activeGarments.size,
            availableGarments = activeGarments.count { it.availability == GarmentAvailability.READY },
            inLaundryOrCleaning = inLaundry + inDryCleaning,
            recordedOutfitsWorn = recordsInPeriod.size,
            distinctActiveGarmentsWorn = distinctActiveWornIds.size,
            activeGarmentsWithoutWearInPeriod = (activeGarments.size - distinctActiveWornIds.size).coerceAtLeast(0),
            utilisationRatio = utilisationRatio,
            mostWornByCategory = mostWornByCategory,
            underusedGarments = underused,
            wardrobeColourDistribution = wardrobeColourDist,
            wornColourByCategory = wornColourByCategory,
            frequentPairings = frequentPairings,
            recentlyWornGarments = recentlyWorn,
            approachingRotationGarments = approachingRotation,
            longUnwornGarments = longUnworn,
            laundrySummary = LaundryInsightsSummary(
                currentlyInLaundry = inLaundry,
                currentlyInDryCleaning = inDryCleaning,
                upcomingReturns = upcomingReturns,
                overdueReturns = overdueReturns,
                completedEvents = completedEvents.size,
                averageTurnaroundDays = avgTurnaroundDays
            )
        )
    }

    private fun resolveDateRange(
        period: InsightsPeriod,
        customFromIso: String?,
        customToIso: String?,
        today: LocalDate
    ): Pair<LocalDate?, LocalDate?> {
        return when (period) {
            InsightsPeriod.ALL_TIME -> null to today
            InsightsPeriod.CUSTOM -> {
                val from = customFromIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val to = customToIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
                from to to
            }
            else -> {
                val days = period.days ?: 30
                today.minusDays((days - 1).toLong()) to today
            }
        }
    }
}
