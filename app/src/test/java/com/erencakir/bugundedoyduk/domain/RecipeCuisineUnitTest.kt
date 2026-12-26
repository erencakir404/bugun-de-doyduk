package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeCuisineUnitTest {

    private fun stubRecipe(id: String, title: String) = Recipe(
        id = id,
        title = title,
        description = "",
        ingredients = emptyList(),
        steps = emptyList(),
        equipment = EquipmentType.PISIRMESIZ,
        category = RecipeCategory.YEMEK,
        portions = 1,
        prepMinutes = 5,
        proteinGrams = 20,
        kcal = 400,
        isSporcu = true,
        source = RecipeSource.SEED,
        authorName = "Test",
        createdAt = 0L
    )

    @Test
    fun resolvesAllWorldCuisineSeedIdsAccurately() {
        assertEquals(RecipeCuisine.TURKIYE, RecipeCuisine.resolveFor(stubRecipe("seed_01", "Muzlu Yulaf")))
        assertEquals(RecipeCuisine.ITALYA, RecipeCuisine.resolveFor(stubRecipe("seed_57", "Pasta al Pomodoro")))
        assertEquals(RecipeCuisine.MEKSIKA, RecipeCuisine.resolveFor(stubRecipe("seed_58", "Quesadilla")))
        assertEquals(RecipeCuisine.JAPONYA, RecipeCuisine.resolveFor(stubRecipe("seed_59", "Donburi")))
        assertEquals(RecipeCuisine.KORE, RecipeCuisine.resolveFor(stubRecipe("seed_69", "Kore Ramen")))
        assertEquals(RecipeCuisine.FRANSA, RecipeCuisine.resolveFor(stubRecipe("seed_75", "Fransız Krep")))
        assertEquals(RecipeCuisine.ISPANYA, RecipeCuisine.resolveFor(stubRecipe("seed_77", "Paella")))
        assertEquals(RecipeCuisine.YUNANISTAN, RecipeCuisine.resolveFor(stubRecipe("seed_78", "Horiatiki")))
        assertEquals(RecipeCuisine.AMERIKA, RecipeCuisine.resolveFor(stubRecipe("seed_79", "Protein Pankek")))
        assertEquals(RecipeCuisine.JAPONYA, RecipeCuisine.resolveFor(stubRecipe("seed_80", "Fruit Sando")))
    }

    @Test
    fun allThirteenCuisinesHaveNonEmptyFlagAndLabel() {
        assertTrue(RecipeCuisine.entries.size >= 13)
        RecipeCuisine.entries.forEach { c ->
            assertTrue(c.label.isNotBlank())
            assertTrue(c.flag.isNotBlank())
        }
    }
}
