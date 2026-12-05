package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CostCalculatorTest {

    private val samplePrices = listOf(
        IngredientPrice("Yulaf ezmesi", "g", 0.088, bimPriceTl = 0.088, sokPriceTl = 0.094, a101PriceTl = 0.090, kcalPerUnit = 3.79, updatedLabel = "Aralık 2026"),
        IngredientPrice("Muz", "adet", 11.5, bimPriceTl = 11.5, sokPriceTl = 12.5, a101PriceTl = 12.0, kcalPerUnit = 105.0, updatedLabel = "Aralık 2026"),
        IngredientPrice("Süt", "ml", 0.039, bimPriceTl = 0.041, sokPriceTl = 0.040, a101PriceTl = 0.039, kcalPerUnit = 0.61, updatedLabel = "Aralık 2026"),
        IngredientPrice("İnce bulgur", "g", 0.058, bimPriceTl = 0.058, sokPriceTl = 0.063, a101PriceTl = 0.059, kcalPerUnit = 3.42, updatedLabel = "Aralık 2026")
    )

    @Test
    fun calculatesMarketComparisonAndExactCaloriesAccurately() {
        val recipe = Recipe(
            id = "r1",
            title = "Muzlu Yulaf",
            description = "Pratik",
            ingredients = listOf(
                IngredientItem("Yulaf ezmesi", 100.0, "g"), // BİM 8.80, ŞOK 9.40, A101 9.00 | 379 kcal
                IngredientItem("Muz", 1.0, "adet"),         // BİM 11.50, ŞOK 12.50, A101 12.00 | 105 kcal
                IngredientItem("Süt", 250.0, "ml")          // BİM 10.25, ŞOK 10.00, A101 9.75 | 153 kcal
            ),
            steps = listOf("Karıştır"),
            equipment = EquipmentType.PISIRMESIZ,
            portions = 2,
            prepMinutes = 5,
            proteinGrams = 14,
            kcal = 0,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )

        val result = CostCalculator.calculate(recipe, samplePrices)

        assertEquals(30.55, result.marketTotals.bimTotalTl, 0.01)
        assertEquals(31.90, result.marketTotals.sokTotalTl, 0.01)
        assertEquals(30.75, result.marketTotals.a101TotalTl, 0.01)
        assertEquals(30.05, result.marketTotals.cheapestMixTotalTl, 0.01)
        assertEquals(MarketOption.BIM, result.marketTotals.cheapestSingleMarket)
        assertEquals(15.03, result.perPortionCostTl, 0.01)

        // Exact calorie sum: 379 + 105 + 153 = 637 total, 319 per portion
        assertEquals(379, result.lines[0].estimatedKcal)
        assertEquals(105, result.lines[1].estimatedKcal)
        assertEquals(153, result.lines[2].estimatedKcal)
        assertEquals(637, result.totalKcal)
        assertEquals(319, result.perPortionKcal)
        assertFalse(result.hasUnpricedItems)
        assertFalse(result.hasUnestimatedKcal)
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

        assertEquals(11.5, result.totalCostTl, 0.01)
        assertTrue(result.hasUnpricedItems)
        assertTrue(result.hasUnestimatedKcal)
        assertNull(result.lines[1].estimatedCostTl)
        assertNull(result.lines[1].estimatedKcal)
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
            kcal = 342,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )

        val result = CostCalculator.calculate(recipe, samplePrices)

        assertEquals(5.8, result.totalCostTl, 0.01)
        assertEquals(342, result.totalKcal)
        assertFalse(result.hasUnpricedItems)
    }
}
