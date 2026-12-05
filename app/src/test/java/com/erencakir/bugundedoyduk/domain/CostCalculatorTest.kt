package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CostCalculatorTest {

    private val samplePrices = listOf(
        IngredientPrice("Yulaf ezmesi", "g", 0.09, "Aralık 2026 tahmini"),
        IngredientPrice("Muz", "adet", 12.0, "Aralık 2026 tahmini"),
        IngredientPrice("Süt", "ml", 0.04, "Aralık 2026 tahmini"),
        IngredientPrice("İnce bulgur", "g", 0.06, "Aralık 2026 tahmini")
    )

    @Test
    fun calculatesTotalAndPerPortionCostAccurately() {
        val recipe = Recipe(
            id = "r1",
            title = "Muzlu Yulaf",
            description = "Pratik",
            ingredients = listOf(
                IngredientItem("Yulaf ezmesi", 100.0, "g"), // 9.00 TL
                IngredientItem("Muz", 1.0, "adet"),         // 12.00 TL
                IngredientItem("Süt", 250.0, "ml")          // 10.00 TL
            ),
            steps = listOf("Karıştır"),
            equipment = EquipmentType.PISIRMESIZ,
            portions = 2,
            prepMinutes = 5,
            proteinGrams = 14,
            kcal = 400,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )

        val result = CostCalculator.calculate(recipe, samplePrices)

        assertEquals(31.0, result.totalCostTl, 0.01)
        assertEquals(15.5, result.perPortionCostTl, 0.01)
        assertFalse(result.hasUnpricedItems)
        assertEquals(3, result.lines.size)
    }

    @Test
    fun marksUnknownIngredientsAsUnpricedWithoutCrashing() {
        val recipe = Recipe(
            id = "r2",
            title = "Özel Tarif",
            description = "",
            ingredients = listOf(
                IngredientItem("Muz", 1.0, "adet"),
                IngredientItem("Ejder meyvesi", 1.0, "adet")
            ),
            steps = listOf("Doğra"),
            equipment = EquipmentType.PISIRMESIZ,
            portions = 1,
            prepMinutes = 3,
            proteinGrams = 2,
            kcal = 150,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )

        val result = CostCalculator.calculate(recipe, samplePrices)

        assertEquals(12.0, result.totalCostTl, 0.01)
        assertTrue(result.hasUnpricedItems)
        assertNull(result.lines[1].estimatedCostTl)
    }

    @Test
    fun matchesTurkishDottedIInPriceLookup() {
        val recipe = Recipe(
            id = "r3",
            title = "Kısır",
            description = "",
            ingredients = listOf(
                IngredientItem("ince bulgur", 100.0, "g")
            ),
            steps = listOf("Demle"),
            equipment = EquipmentType.KETTLE,
            portions = 1,
            prepMinutes = 10,
            proteinGrams = 10,
            kcal = 300,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )

        val result = CostCalculator.calculate(recipe, samplePrices)

        assertEquals(6.0, result.totalCostTl, 0.01)
        assertFalse(result.hasUnpricedItems)
    }
}
