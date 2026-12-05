package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory

enum class BudgetTier(
    val maxTotalTl: Double,
    val chipLabel: String,
    val menuLabel: String,
    val subtitle: String
) {
    UP_TO_50(50.0, "≤ 50 ₺", "50 ₺ ve altı", "Tek kişilik en ekonomik öğün ve atıştırmalıklar"),
    UP_TO_100(100.0, "≤ 100 ₺", "100 ₺ ve altı", "Bol proteinli öğünler ve 2 kişilik tatlılar"),
    UP_TO_300(300.0, "≤ 300 ₺", "300 ₺ ve altı", "Oda arkadaşlarıyla paylaşımlık kek, pasta ve tabaklar"),
    UP_TO_500(500.0, "≤ 500 ₺", "500 ₺ ve altı", "Doğum günü pastası ve kalabalık oda ikramları"),
    UP_TO_1000(1000.0, "≤ 1.000 ₺", "1.000 ₺ ve altı", "Kat buluşması ve geniş ziyafet sofraları")
}

data class RecipeWithCost(
    val recipe: Recipe,
    val cost: RecipeCostBreakdown,
    val isFavorite: Boolean = false
)

data class RecipeFilterCriteria(
    val query: String = "",
    val category: RecipeCategory? = null,
    val equipment: EquipmentType? = null,
    val onlySporcu: Boolean = false,
    val maxTotalPriceTl: Double? = null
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
            val matchesCategory = criteria.category == null || recipe.category == criteria.category
            val matchesEquipment = criteria.equipment == null || recipe.equipment == criteria.equipment
            val matchesSporcu = !criteria.onlySporcu || (recipe.isSporcu || recipe.proteinGrams >= SPORCU_MIN_PROTEIN_G)
            val matchesPrice = criteria.maxTotalPriceTl == null ||
                entry.cost.marketTotals.cheapestSingleCheckoutTotalTl <= criteria.maxTotalPriceTl
            val matchesQuery = trimmedQuery.isEmpty() ||
                TurkishText.normalize(recipe.title).contains(trimmedQuery) ||
                TurkishText.normalize(recipe.description).contains(trimmedQuery) ||
                TurkishText.normalize(recipe.category.label).contains(trimmedQuery) ||
                recipe.ingredients.any { TurkishText.normalize(it.name).contains(trimmedQuery) }

            matchesCategory && matchesEquipment && matchesSporcu && matchesPrice && matchesQuery
        }
    }
}
