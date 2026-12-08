package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserUnitTest {

    @Test
    fun `parses core professor constraint commands accurately`() {
        assertEquals(CookingVoiceCommand.NEXT_STEP, VoiceCommandParser.parse("sonraki adım")?.command)
        assertEquals(CookingVoiceCommand.NEXT_STEP, VoiceCommandParser.parse("Sonraki adim")?.command)
        assertEquals(CookingVoiceCommand.NEXT_STEP, VoiceCommandParser.parse("bir sonraki")?.command)

        assertEquals(CookingVoiceCommand.REPEAT_STEP, VoiceCommandParser.parse("tekrarla")?.command)
        assertEquals(CookingVoiceCommand.REPEAT_STEP, VoiceCommandParser.parse("Tekrar oku")?.command)
        assertEquals(CookingVoiceCommand.REPEAT_STEP, VoiceCommandParser.parse("anlamadım bir daha")?.command)

        assertEquals(CookingVoiceCommand.READ_INGREDIENTS, VoiceCommandParser.parse("malzemeleri oku")?.command)
        assertEquals(CookingVoiceCommand.READ_INGREDIENTS, VoiceCommandParser.parse("Malzeme listesi")?.command)
        assertEquals(CookingVoiceCommand.READ_INGREDIENTS, VoiceCommandParser.parse("neler lazım")?.command)
    }

    @Test
    fun `parses secondary hands-free navigation and control commands`() {
        assertEquals(CookingVoiceCommand.PREVIOUS_STEP, VoiceCommandParser.parse("önceki adım")?.command)
        assertEquals(CookingVoiceCommand.PREVIOUS_STEP, VoiceCommandParser.parse("geri dön")?.command)
        assertEquals(CookingVoiceCommand.PAUSE_OR_STOP, VoiceCommandParser.parse("durdur")?.command)
        assertEquals(CookingVoiceCommand.START_TIMER, VoiceCommandParser.parse("zamanlayıcıyı başlat")?.command)
        assertEquals(CookingVoiceCommand.STOP_HANDS_FREE, VoiceCommandParser.parse("dinlemeyi kapat")?.command)
        assertEquals(CookingVoiceCommand.EXIT_GUIDE, VoiceCommandParser.parse("rehberden çık")?.command)
        assertEquals(CookingVoiceCommand.EXIT_GUIDE, VoiceCommandParser.parse("tariften çık")?.command)
        assertEquals(CookingVoiceCommand.RESUME_PLAY, VoiceCommandParser.parse("devam")?.command?.let {
            // "devam" maps to NEXT_STEP; "oynat" maps to RESUME_PLAY
            VoiceCommandParser.parse("oynat")?.command
        })
    }

    @Test
    fun `formatPortionedTitle avoids duplicating kisilik when title already includes portions`() {
        assertEquals(
            "6 Kişilik Yurt Katı Sporcu Sofrası",
            RecipeNarrator.formatPortionedTitle(6, "6 Kişilik Yurt Katı Sporcu Sofrası", forSpeech = false)
        )
        assertEquals(
            "2 kişilik Menemen",
            RecipeNarrator.formatPortionedTitle(2, "Menemen", forSpeech = false)
        )
    }

    @Test
    fun `partial results block bare oku to prevent cutting off malzemeleri oku`() {
        assertNull(VoiceCommandParser.parse("oku", isPartial = true))
        assertEquals(CookingVoiceCommand.RESUME_PLAY, VoiceCommandParser.parse("oku", isPartial = false)?.command)
        assertEquals(
            CookingVoiceCommand.READ_INGREDIENTS,
            VoiceCommandParser.parse("malzemeleri oku", isPartial = true)?.command
        )
    }

    @Test
    fun `n-best candidate list falls back to second hypothesis on misrecognition`() {
        val parsed = VoiceCommandParser.parse(listOf("sandalye al", "sonraki adım"))
        assertEquals(CookingVoiceCommand.NEXT_STEP, parsed?.command)
        assertEquals("sonraki adım", parsed?.matchedPhrase)
    }

    @Test
    fun `buildIngredientsAnnouncement produces fluent Turkish speech without raw digits`() {
        val recipe = Recipe(
            id = "test_r",
            title = "Simit & Ayran",
            description = "Pratik",
            ingredients = listOf(
                IngredientItem("Simit", 1.0, "adet"),
                IngredientItem("Beyaz peynir", 60.0, "g"),
                IngredientItem("Ayran", 300.0, "ml")
            ),
            steps = listOf("Dilimle ve servis et."),
            equipment = EquipmentType.PISIRMESIZ,
            category = RecipeCategory.KAHVALTI,
            portions = 1,
            prepMinutes = 2,
            proteinGrams = 20,
            kcal = 567,
            isSporcu = true,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 0L
        )

        val spoken = RecipeNarrator.buildIngredientsAnnouncement(recipe)
        assertTrue(spoken.contains("altmış gram beyaz peynir"))
        assertTrue(spoken.contains("üç yüz mililitre ayran"))
        assertTrue(spoken.contains("bir buçuk su bardağı"))
        assertFalse("Should not contain raw digits: $spoken", Regex("\\d").containsMatchIn(spoken))
    }
}
