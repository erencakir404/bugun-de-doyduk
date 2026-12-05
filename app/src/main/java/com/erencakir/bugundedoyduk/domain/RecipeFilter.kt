package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.Recipe

data class RecipeWithCost(
    val recipe: Recipe,
    val cost: RecipeCostBreakdown,
    val isFavorite: Boolean = false
)

data class RecipeFilterCriteria(
    val query: String = "",
    val equipment: EquipmentType? = null,
    val onlySporcu: Boolean = false,
    val maxPortionPriceTl: Double? = null
)

object RecipeFilter {
    const val SPORCU_MIN_PROTEIN_G = 20

    fun apply(
        items: List<RecipeWithCost>,
        criteria: RecipeFilterCriteria
    ): List<RecipeWithCost> {
        val trimmedQuery = TurkishText.normalize(criteria.query)

        return items.filter { entry ->
            val recipe = entry.recipe
            val matchesEquipment = criteria.equipment == null || recipe.equipment == criteria.equipment
            val matchesSporcu = !criteria.onlySporcu || (recipe.isSporcu || recipe.proteinGrams >= SPORCU_MIN_PROTEIN_G)
            val matchesPrice = criteria.maxPortionPriceTl == null ||
                entry.cost.perPortionCostTl <= criteria.maxPortionPriceTl
            val matchesQuery = trimmedQuery.isEmpty() ||
                TurkishText.normalize(recipe.title).contains(trimmedQuery) ||
                TurkishText.normalize(recipe.description).contains(trimmedQuery) ||
                recipe.ingredients.any { TurkishText.normalize(it.name).contains(trimmedQuery) }

            matchesEquipment && matchesSporcu && matchesPrice && matchesQuery
        }
    }
}
