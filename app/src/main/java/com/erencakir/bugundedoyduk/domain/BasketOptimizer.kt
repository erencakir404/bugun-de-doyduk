package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.MarketOption
import kotlin.math.roundToInt

enum class BasketOptimizationMode(val label: String) {
    SINGLE_MARKET("Tek Market"),
    BEST_TWO_MARKETS("En İyi 2 Market"),
    CHEAPEST_ALL_MIX("20 Market Karma")
}

enum class MarketDistancePreset(
    val shortLabel: String,
    val distanceMeters: Int,
    val roundTripWalkMinutes: Int
) {
    NEAR("Yakın ~350 m", 350, 5),
    MEDIUM("Orta ~800 m", 800, 11),
    FAR("Uzak ~1,5 km", 1500, 20)
}

data class TwoMarketTripEstimate(
    val preset: MarketDistancePreset,
    val savingsTl: Double,
    val savingsPerMinuteTl: Double,
    val worthByTimeAndMoney: Boolean,
    val summaryText: String
)

data class BasketOptimizableItem(
    val key: String,
    val name: String,
    val pricesByMarket: Map<MarketOption, Double>,
    val brandsByMarket: Map<MarketOption, String> = emptyMap()
)

data class AssignedBasketItem(
    val key: String,
    val name: String,
    val market: MarketOption,
    val priceTl: Double,
    val brand: String
)

data class MarketBasketGroup(
    val market: MarketOption,
    val items: List<AssignedBasketItem>,
    val subtotalTl: Double
)

data class BasketOptimizationPlan(
    val bestSingleMarket: MarketOption,
    val bestSingleTotalTl: Double,
    val singleMarketAssignments: List<AssignedBasketItem>,
    val bestTwoMarkets: List<MarketOption>,
    val bestTwoTotalTl: Double,
    val twoMarketSavingsTl: Double,
    val twoMarketSavingsPercent: Int,
    val twoMarketAssignments: List<AssignedBasketItem>,
    val allMixTotalTl: Double,
    val allMixSavingsTl: Double,
    val allMixAssignments: List<AssignedBasketItem>,
    val thresholdTl: Double,
    val isTwoMarketWorthIt: Boolean,
    val recommendedMode: BasketOptimizationMode,
    val recommendationTitle: String,
    val recommendationSubtitle: String
) {
    fun assignmentsFor(
        mode: BasketOptimizationMode,
        explicitSingleMarket: MarketOption? = null,
        items: List<BasketOptimizableItem> = emptyList()
    ): List<AssignedBasketItem> = when (mode) {
        BasketOptimizationMode.SINGLE_MARKET -> {
            if (explicitSingleMarket != null && explicitSingleMarket != MarketOption.EN_UCUZ && items.isNotEmpty()) {
                BasketOptimizer.assignAllToSingleMarket(items, explicitSingleMarket)
            } else {
                singleMarketAssignments
            }
        }
        BasketOptimizationMode.BEST_TWO_MARKETS -> twoMarketAssignments
        BasketOptimizationMode.CHEAPEST_ALL_MIX -> allMixAssignments
    }

    fun groupedFor(
        mode: BasketOptimizationMode,
        explicitSingleMarket: MarketOption? = null,
        items: List<BasketOptimizableItem> = emptyList()
    ): List<MarketBasketGroup> = BasketOptimizer.groupByMarket(
        assignmentsFor(mode, explicitSingleMarket, items)
    )

    fun totalFor(
        mode: BasketOptimizationMode,
        explicitSingleMarket: MarketOption? = null,
        items: List<BasketOptimizableItem> = emptyList()
    ): Double = when (mode) {
        BasketOptimizationMode.SINGLE_MARKET -> {
            if (explicitSingleMarket != null && explicitSingleMarket != MarketOption.EN_UCUZ && items.isNotEmpty()) {
                BasketOptimizer.roundTl(assignAllTotal(items, explicitSingleMarket))
            } else {
                bestSingleTotalTl
            }
        }
        BasketOptimizationMode.BEST_TWO_MARKETS -> bestTwoTotalTl
        BasketOptimizationMode.CHEAPEST_ALL_MIX -> allMixTotalTl
    }

    private fun assignAllTotal(items: List<BasketOptimizableItem>, market: MarketOption): Double =
        items.sumOf { it.pricesByMarket[market] ?: it.pricesByMarket.values.minOrNull() ?: 0.0 }
}

/**
 * 20 Süpermarket (9 Ulusal + 11 Bölgesel) Kombinasyonel Sepet Optimizasyonu Motoru (saf Kotlin, JVM test edilebilir).
 *
 * - Tüm 7 tekil marketi değerlendirir (`bestSingleMarket`).
 * - Açgözlü (greedy) yaklaşım yerine tüm C(7, 2) = 21 market ikilisini eksiksiz tarayarak
 *   matematiksel global minimum 2-market kombinasyonunu bulur.
 * - "2 markete gitmeye değer mi?" kararını ayarlanabilir tasarruf eşiğiyle (`thresholdTl`,
 *   varsayılan 15 ₺) hesaplar; fark eşiğin altındaysa tek market önerir.
 * - Seçilen moda göre alışveriş listesini market market gruplar.
 */
object BasketOptimizer {

    const val DEFAULT_SECOND_MARKET_THRESHOLD_TL = 15.0
    val THRESHOLD_PRESETS_TL = listOf(10.0, 15.0, 25.0)

    /**
     * "2 markete gitmeye değer mi?" kararını yalnız TL değil yol mesafesi ve yürüyüş süresiyle zenginleştirir.
     * Konum izni veya ücretli harita API'si gerektirmez (0 TL maliyet).
     */
    fun estimateTwoMarketTrip(
        plan: BasketOptimizationPlan,
        distancePreset: MarketDistancePreset
    ): TwoMarketTripEstimate {
        val mins = distancePreset.roundTripWalkMinutes.coerceAtLeast(1)
        val perMin = roundTl(plan.twoMarketSavingsTl / mins.toDouble())
        val worth = plan.isTwoMarketWorthIt && perMin >= 1.0
        val distStr = if (distancePreset.distanceMeters >= 1000) {
            String.format(TurkishText.LOCALE, "%.1f km", distancePreset.distanceMeters / 1000.0)
        } else {
            "${distancePreset.distanceMeters} m"
        }
        val summary = if (plan.bestTwoMarkets.size < 2 || plan.twoMarketSavingsTl < 0.05) {
            "Tek market zaten en ucuz — ek yol/zaman harcamaya gerek yok."
        } else if (worth) {
            "~$distStr • ~$mins dk yürüyüş → dk başı ${TurkishText.formatTl(perMin)} kazanç — Yol + TL olarak DEĞER!"
        } else {
            "~$distStr • ~$mins dk yürüyüş → dk başı ${TurkishText.formatTl(perMin)} — Yola değmez, tek market al."
        }
        return TwoMarketTripEstimate(
            preset = distancePreset,
            savingsTl = plan.twoMarketSavingsTl,
            savingsPerMinuteTl = perMin,
            worthByTimeAndMoney = worth,
            summaryText = summary
        )
    }

    fun buildMarketsMapQuery(markets: List<MarketOption>, city: String): String {
        val names = markets.take(2).joinToString(" ") { it.label }
        val cityPart = if (city.isBlank() || city == CityMarketCatalog.ALL_TURKEY) "" else " $city"
        return "$names market$cityPart".trim()
    }

    fun optimize(
        items: List<BasketOptimizableItem>,
        markets: List<MarketOption> = MarketOption.CHAINS,
        secondMarketThresholdTl: Double = DEFAULT_SECOND_MARKET_THRESHOLD_TL
    ): BasketOptimizationPlan? {
        if (items.isEmpty() || markets.isEmpty()) return null
        val activeMarkets = markets
            .filter { m -> items.any { it.pricesByMarket.containsKey(m) } }
            .ifEmpty { markets }
        val safeThreshold = secondMarketThresholdTl.coerceAtLeast(0.0)

        // 1. Tek market en ucuz (aktif marketlerin tamamı)
        var bestSingleMarket = activeMarkets.first()
        var bestSingleTotal = Double.MAX_VALUE
        for (m in activeMarkets) {
            val total = roundTl(items.sumOf { priceAt(it, m) })
            if (total < bestSingleTotal - 0.001) {
                bestSingleTotal = total
                bestSingleMarket = m
            }
        }
        val singleAssignments = assignAllToSingleMarket(items, bestSingleMarket)

        // 2. Tüm C(N, 2) ikili market kombinasyonlarının eksiksiz global optimizasyonu
        var bestPairMarkets: List<MarketOption> = listOf(bestSingleMarket)
        var bestPairTotal = bestSingleTotal
        var bestPairAssignments = singleAssignments

        for (i in activeMarkets.indices) {
            for (j in i + 1 until activeMarkets.size) {
                val m1 = activeMarkets[i]
                val m2 = activeMarkets[j]
                val pairAssignments = assignToSubset(items, listOf(m1, m2))
                val pairTotal = roundTl(pairAssignments.sumOf { it.priceTl })
                val distinctUsed = pairAssignments.map { it.market }.distinct()
                val isStrictlyBetter = pairTotal < bestPairTotal - 0.009
                val isTieWithFewerStops = kotlin.math.abs(pairTotal - bestPairTotal) <= 0.009 &&
                    distinctUsed.size < bestPairMarkets.size
                if (isStrictlyBetter || isTieWithFewerStops) {
                    bestPairTotal = pairTotal
                    bestPairAssignments = pairAssignments
                    bestPairMarkets = distinctUsed
                }
            }
        }

        // 3. Sınırsız aktif market karma en ucuz
        val allMixAssignments = assignToSubset(items, activeMarkets)
        val allMixTotal = roundTl(allMixAssignments.sumOf { it.priceTl })

        val twoSavings = roundTl((bestSingleTotal - bestPairTotal).coerceAtLeast(0.0))
        val allSavings = roundTl((bestSingleTotal - allMixTotal).coerceAtLeast(0.0))
        val twoSavingsPct = if (bestSingleTotal > 0.0) {
            ((twoSavings / bestSingleTotal) * 100.0).roundToInt().coerceIn(0, 100)
        } else {
            0
        }

        val usedTwoDistinct = bestPairMarkets.size >= 2
        val worthTwo = usedTwoDistinct && twoSavings >= safeThreshold

        val recommendedMode = if (worthTwo) {
            BasketOptimizationMode.BEST_TWO_MARKETS
        } else {
            BasketOptimizationMode.SINGLE_MARKET
        }

        val (recTitle, recSubtitle) = when {
            !usedTwoDistinct || twoSavings < 0.05 -> {
                "Tek Market En Ucuzu: ${bestSingleMarket.label} ★" to
                    "Tüm ürünler zaten ${bestSingleMarket.label} marketinde en avantajlı (${TurkishText.formatTl(bestSingleTotal)})."
            }
            worthTwo -> {
                val comboLabel = bestPairMarkets.joinToString(" + ") { it.label }
                "2 Markete Gitmeye Değer! ($comboLabel)" to
                    "Tek markete göre ${TurkishText.formatTl(twoSavings)} (%$twoSavingsPct) net tasarruf (≥${TurkishText.formatTl(safeThreshold)} eşiği)."
            }
            else -> {
                val comboLabel = bestPairMarkets.joinToString(" + ") { it.label }
                "Tek Market Yeterli — 2. Markete Değmez" to
                    "$comboLabel farkı yalnızca ${TurkishText.formatTl(twoSavings)} (<${TurkishText.formatTl(safeThreshold)} eşiği); tümünü ${bestSingleMarket.label}'den al."
            }
        }

        return BasketOptimizationPlan(
            bestSingleMarket = bestSingleMarket,
            bestSingleTotalTl = bestSingleTotal,
            singleMarketAssignments = singleAssignments,
            bestTwoMarkets = bestPairMarkets,
            bestTwoTotalTl = bestPairTotal,
            twoMarketSavingsTl = twoSavings,
            twoMarketSavingsPercent = twoSavingsPct,
            twoMarketAssignments = bestPairAssignments,
            allMixTotalTl = allMixTotal,
            allMixSavingsTl = allSavings,
            allMixAssignments = allMixAssignments,
            thresholdTl = safeThreshold,
            isTwoMarketWorthIt = worthTwo,
            recommendedMode = recommendedMode,
            recommendationTitle = recTitle,
            recommendationSubtitle = recSubtitle
        )
    }

    fun assignAllToSingleMarket(
        items: List<BasketOptimizableItem>,
        market: MarketOption
    ): List<AssignedBasketItem> = items.map { item ->
        val price = roundTl(priceAt(item, market))
        AssignedBasketItem(
            key = item.key,
            name = item.name,
            market = market,
            priceTl = price,
            brand = item.brandsByMarket[market].orEmpty()
        )
    }

    fun groupByMarket(assignments: List<AssignedBasketItem>): List<MarketBasketGroup> {
        val grouped = LinkedHashMap<MarketOption, MutableList<AssignedBasketItem>>()
        assignments.forEach { a ->
            grouped.getOrPut(a.market) { mutableListOf() }.add(a)
        }
        return grouped.entries.map { (market, list) ->
            MarketBasketGroup(
                market = market,
                items = list,
                subtotalTl = roundTl(list.sumOf { it.priceTl })
            )
        }.sortedWith(
            compareByDescending<MarketBasketGroup> { it.items.size }
                .thenByDescending { it.subtotalTl }
        )
    }

    private fun assignToSubset(
        items: List<BasketOptimizableItem>,
        subset: List<MarketOption>
    ): List<AssignedBasketItem> {
        // Eşit fiyat durumunda sepetin zaten yoğunlaştığı ilk marketi seçerek gereksiz bölünmeyi önler
        val counts = mutableMapOf<MarketOption, Int>()
        return items.map { item ->
            val best = subset.minWith(
                compareBy<MarketOption> { priceAt(item, it) }
                    .thenByDescending { counts[it] ?: 0 }
            )
            counts[best] = (counts[best] ?: 0) + 1
            AssignedBasketItem(
                key = item.key,
                name = item.name,
                market = best,
                priceTl = roundTl(priceAt(item, best)),
                brand = item.brandsByMarket[best].orEmpty()
            )
        }
    }

    private fun priceAt(item: BasketOptimizableItem, market: MarketOption): Double =
        item.pricesByMarket[market] ?: item.pricesByMarket.values.maxOrNull() ?: 0.0

    internal fun roundTl(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
