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
    val cheapestMarket: MarketOption? = null,
    val estimatedKcal: Int? = null
) {
    fun costFor(market: MarketOption): Double? = when (market) {
        MarketOption.BIM -> bimCostTl
        MarketOption.SOK -> sokCostTl
        MarketOption.A101 -> a101CostTl
        MarketOption.EN_UCUZ -> estimatedCostTl
    }

    fun shelfPriceFor(market: MarketOption): Double? = when (market) {
        MarketOption.BIM -> bimShelfPriceTl
        MarketOption.SOK -> sokShelfPriceTl
        MarketOption.A101 -> a101ShelfPriceTl
        MarketOption.EN_UCUZ -> bestShelfPriceTl
    }

    fun checkoutCostFor(market: MarketOption): Double? = when (market) {
        MarketOption.BIM -> bimCheckoutCostTl
        MarketOption.SOK -> sokCheckoutCostTl
        MarketOption.A101 -> a101CheckoutCostTl
        MarketOption.EN_UCUZ -> bestCheckoutCostTl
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
    val cheapestSingleCheckoutTotalTl: Double = minOf(bimCheckoutTotalTl, sokCheckoutTotalTl, a101CheckoutTotalTl)
) {
    fun totalFor(market: MarketOption): Double = when (market) {
        MarketOption.BIM -> bimTotalTl
        MarketOption.SOK -> sokTotalTl
        MarketOption.A101 -> a101TotalTl
        MarketOption.EN_UCUZ -> cheapestMixTotalTl
    }

    fun checkoutTotalFor(market: MarketOption): Double = when (market) {
        MarketOption.BIM -> bimCheckoutTotalTl
        MarketOption.SOK -> sokCheckoutTotalTl
        MarketOption.A101 -> a101CheckoutTotalTl
        MarketOption.EN_UCUZ -> cheapestMixCheckoutTotalTl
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

        var bimSum = 0.0
        var sokSum = 0.0
        var a101Sum = 0.0
        var bestMixSum = 0.0
        var bimCheckoutSum = 0.0
        var sokCheckoutSum = 0.0
        var a101CheckoutSum = 0.0
        var bestMixCheckoutSum = 0.0
        var kcalSum = 0
        var hasUnpriced = false
        var hasUnestimatedKcal = false

        val lines = recipe.ingredients.map { item ->
            val safeAmount = item.amount.coerceAtLeast(0.0)
            val matched = priceMap[TurkishText.normalize(item.name)]
            if (matched != null) {
                val bimLine = roundTwoDecimals(safeAmount * matched.bimPriceTl)
                val sokLine = roundTwoDecimals(safeAmount * matched.sokPriceTl)
                val a101Line = roundTwoDecimals(safeAmount * matched.a101PriceTl)
                val bestLine = minOf(bimLine, sokLine, a101Line)

                val neededPackages = if (safeAmount <= 0.0) {
                    0
                } else {
                    ceil(safeAmount / matched.safePackageUnits()).toInt().coerceAtLeast(1)
                }
                val bimShelf = roundTwoDecimals(matched.packagePriceFor(MarketOption.BIM))
                val sokShelf = roundTwoDecimals(matched.packagePriceFor(MarketOption.SOK))
                val a101Shelf = roundTwoDecimals(matched.packagePriceFor(MarketOption.A101))
                val bestShelf = roundTwoDecimals(matched.packagePriceFor(MarketOption.EN_UCUZ))

                val bimCheckout = roundTwoDecimals(neededPackages * bimShelf)
                val sokCheckout = roundTwoDecimals(neededPackages * sokShelf)
                val a101Checkout = roundTwoDecimals(neededPackages * a101Shelf)
                val bestCheckout = roundTwoDecimals(neededPackages * bestShelf)

                val lineKcal = (safeAmount * matched.kcalPerUnit).roundToInt().coerceAtLeast(0)

                bimSum += bimLine
                sokSum += sokLine
                a101Sum += a101Line
                bestMixSum += bestLine

                bimCheckoutSum += bimCheckout
                sokCheckoutSum += sokCheckout
                a101CheckoutSum += a101Checkout
                bestMixCheckoutSum += bestCheckout

                kcalSum += lineKcal

                IngredientCostLine(
                    ingredient = item,
                    estimatedCostTl = bestLine,
                    bimCostTl = bimLine,
                    sokCostTl = sokLine,
                    a101CostTl = a101Line,
                    packageLabel = matched.resolvedPackageLabel(),
                    neededPackages = neededPackages,
                    bimShelfPriceTl = bimShelf,
                    sokShelfPriceTl = sokShelf,
                    a101ShelfPriceTl = a101Shelf,
                    bestShelfPriceTl = bestShelf,
                    bimCheckoutCostTl = bimCheckout,
                    sokCheckoutCostTl = sokCheckout,
                    a101CheckoutCostTl = a101Checkout,
                    bestCheckoutCostTl = bestCheckout,
                    cheapestMarket = matched.cheapestMarket(),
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

        val bimTotal = roundTwoDecimals(bimSum)
        val sokTotal = roundTwoDecimals(sokSum)
        val a101Total = roundTwoDecimals(a101Sum)
        val cheapestMixTotal = roundTwoDecimals(bestMixSum)

        val bimCheckoutTotal = roundTwoDecimals(bimCheckoutSum)
        val sokCheckoutTotal = roundTwoDecimals(sokCheckoutSum)
        val a101CheckoutTotal = roundTwoDecimals(a101CheckoutSum)
        val cheapestMixCheckoutTotal = roundTwoDecimals(bestMixCheckoutSum)

        val cheapestSingle = when {
            bimTotal <= sokTotal && bimTotal <= a101Total -> MarketOption.BIM
            a101Total <= sokTotal -> MarketOption.A101
            else -> MarketOption.SOK
        }

        val cheapestCheckoutSingle = when {
            bimCheckoutTotal <= sokCheckoutTotal && bimCheckoutTotal <= a101CheckoutTotal -> MarketOption.BIM
            a101CheckoutTotal <= sokCheckoutTotal -> MarketOption.A101
            else -> MarketOption.SOK
        }

        val cheapestCheckoutSingleTotal = minOf(bimCheckoutTotal, sokCheckoutTotal, a101CheckoutTotal)

        val marketTotals = MarketTotals(
            bimTotalTl = bimTotal,
            sokTotalTl = sokTotal,
            a101TotalTl = a101Total,
            cheapestMixTotalTl = cheapestMixTotal,
            cheapestSingleMarket = cheapestSingle,
            bimCheckoutTotalTl = bimCheckoutTotal,
            sokCheckoutTotalTl = sokCheckoutTotal,
            a101CheckoutTotalTl = a101CheckoutTotal,
            cheapestMixCheckoutTotalTl = cheapestMixCheckoutTotal,
            cheapestCheckoutMarket = cheapestCheckoutSingle,
            cheapestSingleCheckoutTotalTl = cheapestCheckoutSingleTotal
        )

        val resolvedTotalKcal = if (!hasUnestimatedKcal && lines.isNotEmpty()) {
            kcalSum
        } else if (kcalSum > 0) {
            kcalSum
        } else {
            recipe.kcal * safePortions
        }
        val resolvedPerPortionKcal = (resolvedTotalKcal.toDouble() / safePortions).roundToInt()

        val label = prices.firstOrNull()?.updatedLabel ?: "Aralık 2026 • BİM/ŞOK/A101 güncel raf fiyatları"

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
