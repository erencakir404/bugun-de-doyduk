package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeFilterTest {

    private fun fakeItem(
        id: String,
        title: String,
        equipment: EquipmentType,
        category: RecipeCategory,
        protein: Int,
        isSporcu: Boolean,
        totalPrice: Double,
        portions: Int = 1,
        ingredientName: String = "Yulaf"
    ): RecipeWithCost {
        val recipe = Recipe(
            id = id,
            title = title,
            description = "Açıklama",
            ingredients = listOf(IngredientItem(ingredientName, 50.0, "g")),
            steps = listOf("Adım 1"),
            equipment = equipment,
            category = category,
            portions = portions,
            prepMinutes = 5,
            proteinGrams = protein,
            kcal = 300,
            isSporcu = isSporcu,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )
        val cost = RecipeCostBreakdown(
            totalCostTl = totalPrice,
            perPortionCostTl = totalPrice / portions,
            marketTotals = MarketTotals(
                bimTotalTl = totalPrice,
                sokTotalTl = totalPrice + 2.0,
                a101TotalTl = totalPrice + 1.0,
                cheapestMixTotalTl = totalPrice,
                cheapestSingleMarket = com.erencakir.bugundedoyduk.data.model.MarketOption.BIM
            ),
            totalKcal = 300 * portions,
            perPortionKcal = 300,
            lines = emptyList(),
            hasUnpricedItems = false,
            hasUnestimatedKcal = false,
            priceLabel = "Aralık 2026 tahmini"
        )
        return RecipeWithCost(recipe = recipe, cost = cost)
    }

    private val items = listOf(
        fakeItem("1", "Kettle Yulaf", EquipmentType.KETTLE, RecipeCategory.KAHVALTI, 10, false, 25.0, 1, "Yulaf ezmesi"),
        fakeItem("2", "Ton Balıklı Nohut", EquipmentType.PISIRMESIZ, RecipeCategory.YEMEK, 29, true, 48.0, 1, "Konserve ton balığı"),
        fakeItem("3", "Mikrodalga Lavaş", EquipmentType.MIKRODALGA_ORTAK_MUTFAK, RecipeCategory.YEMEK, 24, true, 62.0, 1, "Kaşar peyniri"),
        fakeItem("4", "Demleme Kısır", EquipmentType.KETTLE, RecipeCategory.YEMEK, 12, false, 38.0, 2, "İnce bulgur"),
        fakeItem("5", "Oda Mozaik Pastası", EquipmentType.KETTLE, RecipeCategory.KEK_TATLI, 8, false, 165.0, 4, "Petibör bisküvi"),
        fakeItem("6", "Doğum Günü Pastası", EquipmentType.KETTLE, RecipeCategory.KEK_TATLI, 8, false, 480.0, 6, "Bitter çikolata"),
        fakeItem("7", "Yurt Katı Ziyafeti", EquipmentType.PISIRMESIZ, RecipeCategory.YEMEK, 38, true, 650.0, 6, "Hindi füme")
    )

    @Test
    fun filtersByEquipment() {
        val result = RecipeFilter.apply(items, RecipeFilterCriteria(equipment = EquipmentType.KETTLE))
        assertEquals(listOf("1", "4", "5", "6"), result.map { it.recipe.id })
    }

    @Test
    fun filtersBySporcuAndMaxTotalPrice50() {
        val result = RecipeFilter.apply(
            items,
            RecipeFilterCriteria(onlySporcu = true, maxTotalPriceTl = 50.0)
        )
        assertEquals(listOf("2"), result.map { it.recipe.id })
    }

    @Test
    fun filtersByBudgetTiers100And300And500And1000() {
        assertEquals(
            listOf("1", "2", "3", "4"),
            RecipeFilter.apply(items, RecipeFilterCriteria(maxTotalPriceTl = 100.0)).map { it.recipe.id }
        )
        assertEquals(
            listOf("1", "2", "3", "4", "5"),
            RecipeFilter.apply(items, RecipeFilterCriteria(maxTotalPriceTl = 300.0)).map { it.recipe.id }
        )
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6"),
            RecipeFilter.apply(items, RecipeFilterCriteria(maxTotalPriceTl = 500.0)).map { it.recipe.id }
        )
        assertEquals(
            listOf("1", "2", "3", "4", "5", "6", "7"),
            RecipeFilter.apply(items, RecipeFilterCriteria(maxTotalPriceTl = 1000.0)).map { it.recipe.id }
        )
    }

    @Test
    fun filtersByCategoryAndTotalBudgetCombined() {
        val result = RecipeFilter.apply(
            items,
            RecipeFilterCriteria(category = RecipeCategory.KEK_TATLI, maxTotalPriceTl = 300.0)
        )
        assertEquals(listOf("5"), result.map { it.recipe.id })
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
