package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.Recipe
import kotlin.math.roundToInt

data class IngredientCostLine(
    val ingredient: IngredientItem,
    val estimatedCostTl: Double?
)

data class RecipeCostBreakdown(
    val totalCostTl: Double,
    val perPortionCostTl: Double,
    val lines: List<IngredientCostLine>,
    val hasUnpricedItems: Boolean,
    val priceLabel: String
)

object CostCalculator {

    fun calculate(
        recipe: Recipe,
        prices: List<IngredientPrice>
    ): RecipeCostBreakdown {
        val priceMap = prices.associateBy { TurkishText.normalize(it.name) }
        var total = 0.0
        var hasUnpriced = false

        val lines = recipe.ingredients.map { item ->
            val matched = priceMap[TurkishText.normalize(item.name)]
            if (matched != null) {
                val cost = roundTwoDecimals(item.amount * matched.unitPriceTl)
                total += cost
                IngredientCostLine(ingredient = item, estimatedCostTl = cost)
            } else {
                hasUnpriced = true
                IngredientCostLine(ingredient = item, estimatedCostTl = null)
            }
        }

        val roundedTotal = roundTwoDecimals(total)
        val perPortion = roundTwoDecimals(roundedTotal / recipe.portions)
        val label = prices.firstOrNull()?.updatedLabel ?: "Aralık 2026 tahmini"

        return RecipeCostBreakdown(
            totalCostTl = roundedTotal,
            perPortionCostTl = perPortion,
            lines = lines,
            hasUnpricedItems = hasUnpriced,
            priceLabel = label
        )
    }

    private fun roundTwoDecimals(value: Double): Double =
        (value * 100.0).roundToInt() / 100.0
}
