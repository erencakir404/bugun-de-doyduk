package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeValidatorTest {

    @Test
    fun parsesStandardIngredientLine() {
        val parsed = RecipeValidator.parseIngredients("Yulaf ezmesi, 60, g")
        assertEquals(1, parsed.size)
        assertEquals("Yulaf ezmesi", parsed[0].name)
        assertEquals(60.0, parsed[0].amount, 0.001)
        assertEquals("g", parsed[0].unit)
    }

    @Test
    fun parsesTurkishDecimalCommaInIngredientLine() {
        val parsed = RecipeValidator.parseIngredients("Muz, 1,5, adet")
        assertEquals(1, parsed.size)
        assertEquals("Muz", parsed[0].name)
        assertEquals(1.5, parsed[0].amount, 0.001)
        assertEquals("adet", parsed[0].unit)
    }

    @Test
    fun rejectsShortTitle() {
        val result = RecipeValidator.validate(
            ShareFormDraft(
                title = "Ab",
                ingredientsText = "Muz, 1, adet",
                stepsText = "Karıştır"
            )
        )
        assertTrue(result is ValidationResult.Invalid)
    }

    @Test
    fun rejectsForbiddenDormAppliance() {
        val result = RecipeValidator.validate(
            ShareFormDraft(
                title = "Sıcak Tost",
                description = "Ocak üzerinde ısıtılır",
                ingredientsText = "Tam buğday ekmek, 2, dilim",
                stepsText = "Tavada pişirin"
            )
        )
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertTrue(errors.any { it.contains("yasaklı cihaz", ignoreCase = true) })
    }

    @Test
    fun acceptsValidDraftAndMarksSporcuWhenProteinAtLeast20() {
        val result = RecipeValidator.validate(
            ShareFormDraft(
                title = "Lorlu Yulaf Kasesi",
                description = "Ekonomik sporcu kahvaltısı",
                authorName = "Selin",
                equipment = EquipmentType.PISIRMESIZ,
                ingredientsText = "Yulaf ezmesi, 60, g\nLor peyniri, 100, g",
                stepsText = "Kasede karıştır\nTüket",
                portionsText = "1",
                prepMinutesText = "5",
                proteinGramsText = "24",
                kcalText = "380"
            )
        )
        assertTrue(result is ValidationResult.Valid)
        val recipe = (result as ValidationResult.Valid).recipe
        assertTrue(recipe.isSporcu)
        assertEquals(2, recipe.ingredients.size)
        assertEquals("Selin", recipe.authorName)
    }
}
