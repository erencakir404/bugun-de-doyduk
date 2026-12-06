package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import kotlin.math.roundToInt

data class MacroBreakdown(
    val proteinGrams: Int,
    val carbGrams: Int,
    val fatGrams: Int
)

data class PantryMatchResult(
    val item: RecipeWithCost,
    val matchedIngredients: List<String>,
    val missingIngredients: List<String>,
    val matchPercent: Int
)

object RecipeTools {

    fun scaleRecipeForPortions(recipe: Recipe, targetPortions: Int): Recipe {
        val base = recipe.portions.coerceAtLeast(1)
        val safeTarget = targetPortions.coerceIn(1, 12)
        if (safeTarget == base) return recipe
        val ratio = safeTarget.toDouble() / base.toDouble()
        val scaledIngredients = recipe.ingredients.map { ing ->
            val raw = ing.amount * ratio
            val rounded = (raw * 10.0).roundToInt() / 10.0
            ing.copy(amount = rounded.coerceAtLeast(0.1))
        }
        return recipe.copy(
            portions = safeTarget,
            ingredients = scaledIngredients
        )
    }

    /**
     * Porsiyon kalorisi ve protein miktarına tutarlı karbonhidrat & yağ tahmini (4*P + 4*C + 9*F ≈ kcal).
     */
    fun estimateMacros(recipe: Recipe, perPortionKcal: Int): MacroBreakdown {
        val protein = recipe.proteinGrams.coerceAtLeast(1)
        val remainingKcal = (perPortionKcal - protein * 4).coerceAtLeast(40)
        val carbShare = when (recipe.category) {
            RecipeCategory.KEK_TATLI -> 0.62
            RecipeCategory.KAHVALTI -> 0.56
            RecipeCategory.ATISTIRMALIK -> 0.58
            RecipeCategory.YEMEK -> 0.52
        }
        val carbKcal = remainingKcal * carbShare
        val fatKcal = (remainingKcal - carbKcal).coerceAtLeast(18.0)
        return MacroBreakdown(
            proteinGrams = protein,
            carbGrams = (carbKcal / 4.0).roundToInt().coerceAtLeast(1),
            fatGrams = (fatKcal / 9.0).roundToInt().coerceAtLeast(1)
        )
    }

    /**
     * Öğrencinin elindeki malzemelere göre tarifleri eşleşme yüzdesine göre sıralar.
     */
    fun matchRecipesByPantry(
        items: List<RecipeWithCost>,
        selectedIngredientNames: Set<String>
    ): List<PantryMatchResult> {
        if (selectedIngredientNames.isEmpty()) return emptyList()
        val normalizedPantry = selectedIngredientNames.map { TurkishText.foldForSearch(it) }.toSet()

        return items.mapNotNull { entry ->
            val total = entry.recipe.ingredients.size
            if (total == 0) return@mapNotNull null
            val matched = mutableListOf<String>()
            val missing = mutableListOf<String>()
            entry.recipe.ingredients.forEach { ing ->
                val norm = TurkishText.foldForSearch(ing.name)
                if (norm in normalizedPantry) {
                    matched.add(ing.name)
                } else {
                    missing.add(ing.name)
                }
            }
            if (matched.isEmpty()) return@mapNotNull null
            val pct = ((matched.size * 100.0) / total).roundToInt().coerceIn(1, 100)
            PantryMatchResult(
                item = entry,
                matchedIngredients = matched,
                missingIngredients = missing,
                matchPercent = pct
            )
        }.sortedWith(
            compareByDescending<PantryMatchResult> { it.matchPercent }
                .thenBy { it.missingIngredients.size }
                .thenBy { it.item.cost.marketTotals.cheapestSingleCheckoutTotalTl }
        )
    }
}
