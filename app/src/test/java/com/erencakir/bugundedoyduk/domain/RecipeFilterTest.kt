package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeFilterTest {

    private fun fakeItem(
        id: String,
        title: String,
        equipment: EquipmentType,
        protein: Int,
        isSporcu: Boolean,
        portionPrice: Double,
        ingredientName: String = "Yulaf"
    ): RecipeWithCost {
        val recipe = Recipe(
            id = id,
            title = title,
            description = "Açıklama",
            ingredients = listOf(IngredientItem(ingredientName, 50.0, "g")),
            steps = listOf("Adım 1"),
            equipment = equipment,
            portions = 1,
            prepMinutes = 5,
            proteinGrams = protein,
            kcal = 300,
            isSporcu = isSporcu,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )
        val cost = RecipeCostBreakdown(
            totalCostTl = portionPrice,
            perPortionCostTl = portionPrice,
            lines = emptyList(),
            hasUnpricedItems = false,
            priceLabel = "Aralık 2026 tahmini"
        )
        return RecipeWithCost(recipe = recipe, cost = cost)
    }

    private val items = listOf(
        fakeItem("1", "Kettle Yulaf", EquipmentType.KETTLE, 10, false, 25.0, "Yulaf ezmesi"),
        fakeItem("2", "Ton Balıklı Nohut", EquipmentType.PISIRMESIZ, 29, true, 48.0, "Konserve ton balığı"),
        fakeItem("3", "Mikrodalga Lavaş", EquipmentType.MIKRODALGA_ORTAK_MUTFAK, 24, true, 62.0, "Kaşar peyniri"),
        fakeItem("4", "Demleme Kısır", EquipmentType.KETTLE, 12, false, 19.0, "İnce bulgur")
    )

    @Test
    fun filtersByEquipment() {
        val result = RecipeFilter.apply(items, RecipeFilterCriteria(equipment = EquipmentType.KETTLE))
        assertEquals(listOf("1", "4"), result.map { it.recipe.id })
    }

    @Test
    fun filtersBySporcuAndMaxPrice() {
        val result = RecipeFilter.apply(
            items,
            RecipeFilterCriteria(onlySporcu = true, maxPortionPriceTl = 50.0)
        )
        assertEquals(listOf("2"), result.map { it.recipe.id })
    }

    @Test
    fun filtersByIngredientSearchQuery() {
        val result = RecipeFilter.apply(items, RecipeFilterCriteria(query = "ton balığı"))
        assertEquals(listOf("2"), result.map { it.recipe.id })
    }

    @Test
    fun findsTurkishDottedIIngredientWithLowercaseQuery() {
        val result = RecipeFilter.apply(items, RecipeFilterCriteria(query = "ince"))
        assertEquals(listOf("4"), result.map { it.recipe.id })
    }
}
