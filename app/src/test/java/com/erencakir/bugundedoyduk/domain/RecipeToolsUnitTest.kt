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
}
