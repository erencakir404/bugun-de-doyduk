package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import kotlin.math.ceil
import kotlin.math.roundToInt

data class IngredientCostLine(
    val ingredient: IngredientItem,
    val estimatedCostTl: Double?,
    val bimCostTl: Double? = estimatedCostTl,
    val sokCostTl: Double? = estimatedCostTl,
    val a101CostTl: Double? = estimatedCostTl,
    val packageLabel: String? = null,
    val neededPackages: Int = 1,
    val bimShelfPriceTl: Double? = null,
    val sokShelfPriceTl: Double? = null,
    val a101ShelfPriceTl: Double? = null,
    val bestShelfPriceTl: Double? = null,
    val bimCheckoutCostTl: Double? = null,
    val sokCheckoutCostTl: Double? = null,
    val a101CheckoutCostTl: Double? = null,
    val bestCheckoutCostTl: Double? = null,
    val marketCosts: Map<MarketOption, Double> = emptyMap(),
    val marketShelfPrices: Map<MarketOption, Double> = emptyMap(),
    val marketCheckoutCosts: Map<MarketOption, Double> = emptyMap(),
    val marketBrands: Map<MarketOption, String> = emptyMap(),
    val cheapestMarket: MarketOption? = null,
    val estimatedKcal: Int? = null
) {
    fun costFor(market: MarketOption): Double? = when (market) {
        MarketOption.EN_UCUZ -> estimatedCostTl
        else -> marketCosts[market] ?: when (market) {
            MarketOption.BIM -> bimCostTl
            MarketOption.SOK -> sokCostTl
            MarketOption.A101 -> a101CostTl
            else -> estimatedCostTl
        }
    }

    fun shelfPriceFor(market: MarketOption): Double? = when (market) {
        MarketOption.EN_UCUZ -> bestShelfPriceTl
        else -> marketShelfPrices[market] ?: when (market) {
            MarketOption.BIM -> bimShelfPriceTl
            MarketOption.SOK -> sokShelfPriceTl
            MarketOption.A101 -> a101ShelfPriceTl
            else -> bestShelfPriceTl
        }
    }

    fun checkoutCostFor(market: MarketOption): Double? = when (market) {
        MarketOption.EN_UCUZ -> bestCheckoutCostTl
        else -> marketCheckoutCosts[market] ?: when (market) {
            MarketOption.BIM -> bimCheckoutCostTl
            MarketOption.SOK -> sokCheckoutCostTl
            MarketOption.A101 -> a101CheckoutCostTl
            else -> bestCheckoutCostTl
        }
    }

    fun brandFor(market: MarketOption): String? {
        val target = if (market == MarketOption.EN_UCUZ) cheapestMarket ?: MarketOption.BIM else market
        return marketBrands[target]?.takeIf { it.isNotBlank() }
    }
}

data class MarketTotals(
    val bimTotalTl: Double,
    val sokTotalTl: Double,
    val a101TotalTl: Double,
    val cheapestMixTotalTl: Double,
    val cheapestSingleMarket: MarketOption,
    val bimCheckoutTotalTl: Double = bimTotalTl,
    val sokCheckoutTotalTl: Double = sokTotalTl,
    val a101CheckoutTotalTl: Double = a101TotalTl,
    val cheapestMixCheckoutTotalTl: Double = cheapestMixTotalTl,
    val cheapestCheckoutMarket: MarketOption = cheapestSingleMarket,
    val cheapestSingleCheckoutTotalTl: Double = minOf(bimCheckoutTotalTl, sokCheckoutTotalTl, a101CheckoutTotalTl),
    val totalsByMarket: Map<MarketOption, Double> = mapOf(
        MarketOption.BIM to bimTotalTl,
        MarketOption.SOK to sokTotalTl,
        MarketOption.A101 to a101TotalTl
    ),
    val checkoutByMarket: Map<MarketOption, Double> = mapOf(
        MarketOption.BIM to bimCheckoutTotalTl,
        MarketOption.SOK to sokCheckoutTotalTl,
        MarketOption.A101 to a101CheckoutTotalTl
    )
) {
    val availableMarkets: List<MarketOption>
        get() = MarketOption.CHAINS.filter { it in checkoutByMarket }

    fun totalFor(market: MarketOption): Double = when (market) {
        MarketOption.EN_UCUZ -> cheapestMixTotalTl
        else -> totalsByMarket[market] ?: when (market) {
            MarketOption.BIM -> bimTotalTl
            MarketOption.SOK -> sokTotalTl
            MarketOption.A101 -> a101TotalTl
            else -> cheapestMixTotalTl
        }
    }

    fun checkoutTotalFor(market: MarketOption): Double = when (market) {
        MarketOption.EN_UCUZ -> cheapestMixCheckoutTotalTl
        else -> checkoutByMarket[market] ?: when (market) {
            MarketOption.BIM -> bimCheckoutTotalTl
            MarketOption.SOK -> sokCheckoutTotalTl
            MarketOption.A101 -> a101CheckoutTotalTl
            else -> cheapestMixCheckoutTotalTl
        }
    }
}

data class RecipeCostBreakdown(
    val totalCostTl: Double,
    val perPortionCostTl: Double,
    val marketTotals: MarketTotals,
    val totalKcal: Int,
    val perPortionKcal: Int,
    val hasUnpricedItems: Boolean,
    val hasUnestimatedKcal: Boolean,
    val lines: List<IngredientCostLine>,
    val priceLabel: String
) {
    fun totalCostFor(market: MarketOption): Double = marketTotals.totalFor(market)

    fun checkoutTotalFor(market: MarketOption): Double = marketTotals.checkoutTotalFor(market)

    fun perPortionCostFor(market: MarketOption, portions: Int): Double {
        val safePortions = portions.coerceAtLeast(1)
        return ((marketTotals.totalFor(market) / safePortions) * 100.0).roundToInt() / 100.0
    }
}

object CostCalculator {

    fun calculate(
        recipe: Recipe,
        prices: List<IngredientPrice>
    ): RecipeCostBreakdown {
        val priceMap = prices.associateBy { TurkishText.normalize(it.name) }
        val safePortions = recipe.portions.coerceAtLeast(1)

        val hasExtendedMarkets = prices.any { it.offers.isNotEmpty() }
        val trackedMarkets = if (hasExtendedMarkets) {
            MarketOption.CHAINS
        } else {
            listOf(MarketOption.BIM, MarketOption.SOK, MarketOption.A101)
        }

        val marketSums = trackedMarkets.associateWith { 0.0 }.toMutableMap()
        val marketCheckoutSums = trackedMarkets.associateWith { 0.0 }.toMutableMap()
        var bestMixSum = 0.0
        var bestMixCheckoutSum = 0.0
        var kcalSum = 0
        var hasUnpriced = false
        var hasUnestimatedKcal = false

        val lines = recipe.ingredients.map { item ->
            val safeAmount = item.amount.coerceAtLeast(0.0)
            val matched = priceMap[TurkishText.normalize(item.name)]
            if (matched != null) {
                val neededPackages = if (safeAmount <= 0.0) {
                    0
                } else {
                    ceil(safeAmount / matched.safePackageUnits()).toInt().coerceAtLeast(1)
                }

                val lineMarketCosts = linkedMapOf<MarketOption, Double>()
                val lineShelfPrices = linkedMapOf<MarketOption, Double>()
                val lineCheckoutCosts = linkedMapOf<MarketOption, Double>()
                val lineBrands = linkedMapOf<MarketOption, String>()

                trackedMarkets.forEach { market ->
                    val lineCost = roundTwoDecimals(safeAmount * matched.priceFor(market))
                    val shelf = roundTwoDecimals(matched.packagePriceFor(market))
                    val checkout = roundTwoDecimals(neededPackages * shelf)
                    lineMarketCosts[market] = lineCost
                    lineShelfPrices[market] = shelf
                    lineCheckoutCosts[market] = checkout
                    val brand = matched.brandFor(market)
                    if (brand.isNotBlank()) {
                        lineBrands[market] = brand
                    }
                    marketSums[market] = (marketSums[market] ?: 0.0) + lineCost
                    marketCheckoutSums[market] = (marketCheckoutSums[market] ?: 0.0) + checkout
                }

                val bestMarket = trackedMarkets.minByOrNull { lineCheckoutCosts[it] ?: Double.MAX_VALUE }
                    ?: MarketOption.BIM
                val bestLine = lineMarketCosts.values.minOrNull() ?: 0.0
                val bestShelf = lineShelfPrices.values.minOrNull() ?: 0.0
                val bestCheckout = lineCheckoutCosts.values.minOrNull() ?: 0.0
                val lineKcal = (safeAmount * matched.kcalPerUnit).roundToInt().coerceAtLeast(0)

                bestMixSum += bestLine
                bestMixCheckoutSum += bestCheckout
                kcalSum += lineKcal

                IngredientCostLine(
                    ingredient = item,
                    estimatedCostTl = bestLine,
                    bimCostTl = lineMarketCosts[MarketOption.BIM],
                    sokCostTl = lineMarketCosts[MarketOption.SOK],
                    a101CostTl = lineMarketCosts[MarketOption.A101],
                    packageLabel = matched.resolvedPackageLabel(),
                    neededPackages = neededPackages,
                    bimShelfPriceTl = lineShelfPrices[MarketOption.BIM],
                    sokShelfPriceTl = lineShelfPrices[MarketOption.SOK],
                    a101ShelfPriceTl = lineShelfPrices[MarketOption.A101],
                    bestShelfPriceTl = bestShelf,
                    bimCheckoutCostTl = lineCheckoutCosts[MarketOption.BIM],
                    sokCheckoutCostTl = lineCheckoutCosts[MarketOption.SOK],
                    a101CheckoutCostTl = lineCheckoutCosts[MarketOption.A101],
                    bestCheckoutCostTl = bestCheckout,
                    marketCosts = lineMarketCosts,
                    marketShelfPrices = lineShelfPrices,
                    marketCheckoutCosts = lineCheckoutCosts,
                    marketBrands = lineBrands,
                    cheapestMarket = bestMarket,
                    estimatedKcal = lineKcal
                )
            } else {
                hasUnpriced = true
                hasUnestimatedKcal = true
                IngredientCostLine(
                    ingredient = item,
                    estimatedCostTl = null,
                    bimCostTl = null,
                    sokCostTl = null,
                    a101CostTl = null,
                    packageLabel = null,
                    neededPackages = 0,
                    cheapestMarket = null,
                    estimatedKcal = null
                )
            }
        }

        val roundedTotals = trackedMarkets.associateWith { roundTwoDecimals(marketSums[it] ?: 0.0) }
        val roundedCheckouts = trackedMarkets.associateWith { roundTwoDecimals(marketCheckoutSums[it] ?: 0.0) }

        val cheapestMixTotal = roundTwoDecimals(bestMixSum)
        val cheapestMixCheckoutTotal = roundTwoDecimals(bestMixCheckoutSum)

        val cheapestSingle = trackedMarkets.minByOrNull { roundedTotals[it] ?: Double.MAX_VALUE }
            ?: MarketOption.BIM
        val cheapestCheckoutSingle = trackedMarkets.minByOrNull { roundedCheckouts[it] ?: Double.MAX_VALUE }
            ?: MarketOption.BIM
        val cheapestCheckoutSingleTotal = roundedCheckouts[cheapestCheckoutSingle] ?: cheapestMixCheckoutTotal

        val marketTotals = MarketTotals(
            bimTotalTl = roundedTotals[MarketOption.BIM] ?: 0.0,
            sokTotalTl = roundedTotals[MarketOption.SOK] ?: 0.0,
            a101TotalTl = roundedTotals[MarketOption.A101] ?: 0.0,
            cheapestMixTotalTl = cheapestMixTotal,
            cheapestSingleMarket = cheapestSingle,
            bimCheckoutTotalTl = roundedCheckouts[MarketOption.BIM] ?: 0.0,
            sokCheckoutTotalTl = roundedCheckouts[MarketOption.SOK] ?: 0.0,
            a101CheckoutTotalTl = roundedCheckouts[MarketOption.A101] ?: 0.0,
            cheapestMixCheckoutTotalTl = cheapestMixCheckoutTotal,
            cheapestCheckoutMarket = cheapestCheckoutSingle,
            cheapestSingleCheckoutTotalTl = cheapestCheckoutSingleTotal,
            totalsByMarket = roundedTotals,
            checkoutByMarket = roundedCheckouts
        )

        val resolvedTotalKcal = if (!hasUnestimatedKcal && lines.isNotEmpty()) {
            kcalSum
        } else if (kcalSum > 0) {
            kcalSum
        } else {
            recipe.kcal * safePortions
        }
        val resolvedPerPortionKcal = (resolvedTotalKcal.toDouble() / safePortions).roundToInt()

        val label = prices.firstOrNull()?.updatedLabel
            ?: "Aralık 2026 • 7 Süpermarket (BİM/ŞOK/A101/Migros/Metro/Furpa/Mugi) güncel raf fiyatları"

        return RecipeCostBreakdown(
            totalCostTl = cheapestMixTotal,
            perPortionCostTl = roundTwoDecimals(cheapestMixTotal / safePortions),
            marketTotals = marketTotals,
            totalKcal = resolvedTotalKcal,
            perPortionKcal = resolvedPerPortionKcal,
            hasUnpricedItems = hasUnpriced,
            hasUnestimatedKcal = hasUnestimatedKcal,
            lines = lines,
            priceLabel = label
        )
    }

    private fun roundTwoDecimals(value: Double): Double =
        (value * 100.0).roundToInt() / 100.0
}
