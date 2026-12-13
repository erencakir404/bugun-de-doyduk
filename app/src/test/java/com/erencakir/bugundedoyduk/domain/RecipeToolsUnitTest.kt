package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeToolsUnitTest {

    private fun sampleRecipe(
        id: String,
        title: String,
        portions: Int = 1,
        protein: Int = 24,
        kcal: Int = 460,
        category: RecipeCategory = RecipeCategory.YEMEK,
        ingredients: List<IngredientItem>
    ) = Recipe(
        id = id,
        title = title,
        description = "Test",
        ingredients = ingredients,
        steps = listOf("Karıştır"),
        equipment = EquipmentType.PISIRMESIZ,
        category = category,
        portions = portions,
        prepMinutes = 5,
        proteinGrams = protein,
        kcal = kcal,
        isSporcu = protein >= 20,
        source = RecipeSource.SEED,
        authorName = "Test",
        createdAt = 0L
    )

    @Test
    fun `scaleRecipeForPortions scales ingredient amounts proportionally`() {
        val base = sampleRecipe(
            id = "r1",
            title = "Ton Balıklı Kase",
            portions = 1,
            ingredients = listOf(
                IngredientItem("Ton balığı", 80.0, "g"),
                IngredientItem("Yoğurt", 150.0, "g"),
                IngredientItem("Lavaş", 1.0, "adet")
            )
        )

        val scaled3 = RecipeTools.scaleRecipeForPortions(base, 3)
        assertEquals(3, scaled3.portions)
        assertEquals(240.0, scaled3.ingredients[0].amount, 0.01)
        assertEquals(450.0, scaled3.ingredients[1].amount, 0.01)
        assertEquals(3.0, scaled3.ingredients[2].amount, 0.01)

        val clamped = RecipeTools.scaleRecipeForPortions(base, 99)
        assertEquals(12, clamped.portions)
    }

    @Test
    fun `estimateMacros stays balanced with perPortionKcal`() {
        val recipe = sampleRecipe(
            id = "r2",
            title = "Yulaf Kasesi",
            protein = 22,
            kcal = 480,
            category = RecipeCategory.KAHVALTI,
            ingredients = listOf(IngredientItem("Yulaf", 60.0, "g"))
        )

        val macros = RecipeTools.estimateMacros(recipe, 480)
        assertEquals(22, macros.proteinGrams)
        assertTrue(macros.carbGrams > 0)
        assertTrue(macros.fatGrams > 0)
        val reconstructedKcal = macros.proteinGrams * 4 + macros.carbGrams * 4 + macros.fatGrams * 9
        assertTrue("Reconstructed kcal ($reconstructedKcal) should be close to 480", kotlin.math.abs(reconstructedKcal - 480) <= 20)
    }

    @Test
    fun `matchRecipesByPantry ranks higher match percentage first with Turkish normalization`() {
        val rFull = sampleRecipe(
            id = "full",
            title = "Yoğurtlu Yulaf",
            ingredients = listOf(
                IngredientItem("Yoğurt", 200.0, "g"),
                IngredientItem("Yulaf", 60.0, "g")
            )
        )
        val rPartial = sampleRecipe(
            id = "partial",
            title = "Muzlu Kase",
            ingredients = listOf(
                IngredientItem("Yoğurt", 200.0, "g"),
                IngredientItem("Muz", 1.0, "adet"),
                IngredientItem("Bal", 15.0, "g")
            )
        )
        val items = listOf(rPartial, rFull).map {
            RecipeWithCost(
                recipe = it,
                cost = CostCalculator.calculate(it, emptyList()),
                isFavorite = false
            )
        }

        val results = RecipeTools.matchRecipesByPantry(items, setOf("YOGURT", "yulaf"))
        assertEquals(2, results.size)
        assertEquals("full", results[0].item.recipe.id)
        assertEquals(100, results[0].matchPercent)
        assertTrue(results[0].missingIngredients.isEmpty())

        assertEquals("partial", results[1].item.recipe.id)
        assertEquals(33, results[1].matchPercent)
        assertEquals(2, results[1].missingIngredients.size)
    }

    @Test
    fun `matchRecipesByPantry prioritizes fewest missing ingredients (1 missing before 2 missing)`() {
        val rOneMissing = sampleRecipe(
            id = "one_missing",
            title = "Peynirli Yumurta",
            ingredients = listOf(
                IngredientItem("Yumurta", 2.0, "adet"),
                IngredientItem("Beyaz peynir", 50.0, "g")
            )
        )
        val rTwoMissingHighPct = sampleRecipe(
            id = "two_missing",
            title = "6 Malzemeli Tabak",
            ingredients = listOf(
                IngredientItem("Yumurta", 2.0, "adet"),
                IngredientItem("Domates", 1.0, "adet"),
                IngredientItem("Salatalık", 1.0, "adet"),
                IngredientItem("Zeytin", 30.0, "g"),
                IngredientItem("Biber", 1.0, "adet"),
                IngredientItem("Lavaş", 1.0, "adet")
            )
        )
        val items = listOf(rTwoMissingHighPct, rOneMissing).map {
            RecipeWithCost(it, CostCalculator.calculate(it, emptyList()), false)
        }
        val results = RecipeTools.matchRecipesByPantry(items, setOf("Yumurta", "Domates", "Salatalık", "Zeytin"))
        assertEquals(2, results.size)
        // 1 eksik (%50) olan tarif, 2 eksik (%67) olan tariften ÖNCE gelmeli!
        assertEquals("one_missing", results[0].item.recipe.id)
        assertEquals(1, results[0].missingCount)
        assertEquals("two_missing", results[1].item.recipe.id)
        assertEquals(2, results[1].missingCount)
    }

    @Test
    fun `recipe narrator expands kg and L abbreviations into natural Turkish words`() {
        val spoken1 = RecipeNarrator.prepareForNaturalTurkishSpeech("Domates (1 kg) ve Ayran (1 L) ile 1,5 kg yoğurt, 250 g peynir")
        assertTrue("kg kilogram olmalı: $spoken1", spoken1.contains("bir kilogram"))
        assertTrue("1,5 kg bir buçuk kilogram olmalı: $spoken1", spoken1.contains("bir buçuk kilogram"))
        assertTrue("1 L bir litre olmalı: $spoken1", spoken1.contains("bir litre"))
        assertTrue("250 g gram olmalı: $spoken1", spoken1.contains("iki yüz elli gram"))
        assertTrue("kısaltma kg kalmamalı: $spoken1", !spoken1.lowercase().contains(" kg"))

        val kgMeasure = RecipeNarrator.formatNaturalMeasure(IngredientItem("Domates", 1.5, "kg"), forSpeech = true)
        assertEquals("bir buçuk kilogram domates", kgMeasure)
    }
}
