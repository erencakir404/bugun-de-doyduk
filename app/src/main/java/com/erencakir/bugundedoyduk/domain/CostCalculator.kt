package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import kotlin.math.roundToInt

data class IngredientCostLine(
    val ingredient: IngredientItem,
    val estimatedCostTl: Double?,
    val bimCostTl: Double? = estimatedCostTl,
    val sokCostTl: Double? = estimatedCostTl,
    val a101CostTl: Double? = estimatedCostTl,
    val cheapestMarket: MarketOption? = null,
    val estimatedKcal: Int? = null
) {
    fun costFor(market: MarketOption): Double? = when (market) {
        MarketOption.BIM -> bimCostTl
        MarketOption.SOK -> sokCostTl
        MarketOption.A101 -> a101CostTl
        MarketOption.EN_UCUZ -> estimatedCostTl
    }
}

data class MarketTotals(
    val bimTotalTl: Double,
    val sokTotalTl: Double,
    val a101TotalTl: Double,
    val cheapestMixTotalTl: Double,
    val cheapestSingleMarket: MarketOption
) {
    fun totalFor(market: MarketOption): Double = when (market) {
        MarketOption.BIM -> bimTotalTl
        MarketOption.SOK -> sokTotalTl
        MarketOption.A101 -> a101TotalTl
        MarketOption.EN_UCUZ -> cheapestMixTotalTl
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
                val lineKcal = (safeAmount * matched.kcalPerUnit).roundToInt().coerceAtLeast(0)

                bimSum += bimLine
                sokSum += sokLine
                a101Sum += a101Line
                bestMixSum += bestLine
                kcalSum += lineKcal

                IngredientCostLine(
                    ingredient = item,
                    estimatedCostTl = bestLine,
                    bimCostTl = bimLine,
                    sokCostTl = sokLine,
                    a101CostTl = a101Line,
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
                    cheapestMarket = null,
                    estimatedKcal = null
                )
            }
        }

        val bimTotal = roundTwoDecimals(bimSum)
        val sokTotal = roundTwoDecimals(sokSum)
        val a101Total = roundTwoDecimals(a101Sum)
        val cheapestMixTotal = roundTwoDecimals(bestMixSum)

        val cheapestSingle = when {
            bimTotal <= sokTotal && bimTotal <= a101Total -> MarketOption.BIM
            a101Total <= sokTotal -> MarketOption.A101
            else -> MarketOption.SOK
        }

        val marketTotals = MarketTotals(
            bimTotalTl = bimTotal,
            sokTotalTl = sokTotal,
            a101TotalTl = a101Total,
            cheapestMixTotalTl = cheapestMixTotal,
            cheapestSingleMarket = cheapestSingle
        )

        val resolvedTotalKcal = if (!hasUnestimatedKcal && lines.isNotEmpty()) {
            kcalSum
        } else if (kcalSum > 0) {
            kcalSum
        } else {
            recipe.kcal * safePortions
        }
        val resolvedPerPortionKcal = (resolvedTotalKcal.toDouble() / safePortions).roundToInt()

        val label = prices.firstOrNull()?.updatedLabel ?: "Aralık 2026 • BİM/ŞOK/A101 tahmini"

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
