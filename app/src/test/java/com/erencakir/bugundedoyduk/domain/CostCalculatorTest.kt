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
        IngredientPrice(
            name = "Yulaf ezmesi",
            unit = "g",
            unitPriceTl = 0.113,
            bimPriceTl = 0.119,
            sokPriceTl = 0.129,
            a101PriceTl = 0.113,
            packageLabel = "500 g",
            packageUnits = 500.0,
            bimPackagePriceTl = 59.50,
            sokPackagePriceTl = 64.50,
            a101PackagePriceTl = 56.50,
            kcalPerUnit = 3.79,
            updatedLabel = "Aralık 2026"
        ),
        IngredientPrice(
            name = "Muz",
            unit = "adet",
            unitPriceTl = 16.90,
            bimPriceTl = 16.90,
            sokPriceTl = 18.50,
            a101PriceTl = 17.50,
            packageLabel = "1 adet (~170 g)",
            packageUnits = 1.0,
            bimPackagePriceTl = 16.90,
            sokPackagePriceTl = 18.50,
            a101PackagePriceTl = 17.50,
            kcalPerUnit = 105.0,
            updatedLabel = "Aralık 2026"
        ),
        IngredientPrice(
            name = "Süt",
            unit = "ml",
            unitPriceTl = 0.0465,
            bimPriceTl = 0.0465,
            sokPriceTl = 0.0485,
            a101PriceTl = 0.0475,
            packageLabel = "1 L",
            packageUnits = 1000.0,
            bimPackagePriceTl = 46.50,
            sokPackagePriceTl = 48.50,
            a101PackagePriceTl = 47.50,
            kcalPerUnit = 0.61,
            updatedLabel = "Aralık 2026"
        ),
        IngredientPrice(
            name = "İnce bulgur",
            unit = "g",
            unitPriceTl = 0.0415,
            bimPriceTl = 0.0445,
            sokPriceTl = 0.0465,
            a101PriceTl = 0.0415,
            packageLabel = "1 kg",
            packageUnits = 1000.0,
            bimPackagePriceTl = 44.50,
            sokPackagePriceTl = 46.50,
            a101PackagePriceTl = 41.50,
            kcalPerUnit = 3.42,
            updatedLabel = "Aralık 2026"
        )
    )

    @Test
    fun calculatesMarketComparisonShelfCheckoutAndExactCaloriesAccurately() {
        val recipe = Recipe(
            id = "r1",
            title = "Muzlu Yulaf",
            description = "Pratik",
            ingredients = listOf(
                IngredientItem("Yulaf ezmesi", 100.0, "g"), // BİM 11.90, ŞOK 12.90, A101 11.30 | 379 kcal | raf 56.50/59.50/64.50
                IngredientItem("Muz", 1.0, "adet"),         // BİM 16.90, ŞOK 18.50, A101 17.50 | 105 kcal | raf 16.90/18.50/17.50
                IngredientItem("Süt", 250.0, "ml")          // BİM 11.63, ŞOK 12.13, A101 11.88 | 153 kcal | raf 46.50/48.50/47.50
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

        // Tarif payları (orantılı)
        assertEquals(40.43, result.marketTotals.bimTotalTl, 0.01)
        assertEquals(43.53, result.marketTotals.sokTotalTl, 0.01)
        assertEquals(40.68, result.marketTotals.a101TotalTl, 0.01)
        assertEquals(39.83, result.marketTotals.cheapestMixTotalTl, 0.01)
        assertEquals(MarketOption.BIM, result.marketTotals.cheapestSingleMarket)
        assertEquals(19.92, result.perPortionCostTl, 0.01)

        // Sıfırdan kasa (gerçek market paket raf tutarları)
        assertEquals(122.90, result.marketTotals.bimCheckoutTotalTl, 0.01)   // 59.50 + 16.90 + 46.50
        assertEquals(131.50, result.marketTotals.sokCheckoutTotalTl, 0.01)   // 64.50 + 18.50 + 48.50
        assertEquals(121.50, result.marketTotals.a101CheckoutTotalTl, 0.01)  // 56.50 + 17.50 + 47.50
        assertEquals(119.90, result.marketTotals.cheapestMixCheckoutTotalTl, 0.01) // 56.50 + 16.90 + 46.50
        assertEquals(121.50, result.marketTotals.cheapestSingleCheckoutTotalTl, 0.01) // A101 en ucuz tek market kasası
        assertEquals(MarketOption.A101, result.marketTotals.cheapestCheckoutMarket)
        assertEquals(46.50, result.lines[2].shelfPriceFor(MarketOption.BIM)!!, 0.01)
        assertEquals("1 L", result.lines[2].packageLabel)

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

        assertEquals(16.90, result.totalCostTl, 0.01)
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

        assertEquals(4.15, result.totalCostTl, 0.01)
        assertEquals(41.50, result.checkoutTotalFor(MarketOption.EN_UCUZ), 0.01)
        assertEquals(342, result.totalKcal)
        assertFalse(result.hasUnpricedItems)
    }
}
