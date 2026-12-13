package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesUnitTest {

    @Test
    fun authValidatorAcceptsEmailsAndRejectsPhoneNumbers() {
        assertTrue(AuthValidator.isValidEmail("eren.cakir@ogrenci.edu.tr"))
        assertFalse(AuthValidator.isValidEmail("05321234567"))
        assertFalse(AuthValidator.isValidEmail("not-an-email"))
        assertNull(AuthValidator.validatePassword("guclu123"))
        assertNotNull(AuthValidator.validatePassword("123"))
        assertEquals("eren_cakir", AuthValidator.deriveUsername("Eren Çakır", "test@mail.com"))

        val otp = AuthValidator.generateSixDigitCode()
        assertEquals(6, otp.length)
        assertTrue(otp.all { it.isDigit() })

        val hash1 = AuthValidator.hashPassword("eren@test.com", "parola123")
        val hash2 = AuthValidator.hashPassword("EREN@test.com", "parola123")
        // Rastgele tuz: aynı parola bile farklı karma üretir, ama doğrulama tutar
        assertNotEquals(hash1, hash2)
        assertTrue(AuthValidator.verifyPassword("EREN@test.com", "parola123", hash1))
        assertTrue(AuthValidator.verifyPassword("eren@test.com", "parola123", hash2))
        assertFalse(AuthValidator.verifyPassword("eren@test.com", "baska123", hash1))
    }

    @Test
    fun stepTimerParserExtractsMinutesSecondsAndHours() {
        assertEquals(180, StepTimerParser.extract("Kapağı kapatıp 3 dakika demleyin")?.seconds)
        assertEquals(90, StepTimerParser.extract("Mikrodalgada 75–90 saniye pişirin")?.seconds)
        assertEquals(30, StepTimerParser.extract("Şişede 30 sn hızlıca çalkalayın")?.seconds)
        assertEquals(7200, StepTimerParser.extract("Serin yerde 2 saat dinlendirin")?.seconds)
        assertNull(StepTimerParser.extract("Muzu kasede çatalla ezin"))
        assertEquals("03:00", StepTimerParser.formatClock(180))
    }

    @Test
    fun recipeNarratorIncludesExactGramsMeasuresAndNaturalTurkish() {
        val recipe = Recipe(
            id = "test_milkshake",
            title = "Muzlu & Kakaolu Dondurmalı Milkshake",
            description = "Pratik",
            ingredients = listOf(
                IngredientItem("Kakaolu dondurma", 200.0, "g"),
                IngredientItem("Süt", 300.0, "ml"),
                IngredientItem("Muz", 0.5, "adet"),
                IngredientItem("Kakao", 1.0, "tk")
            ),
            steps = listOf(
                "Muzu çatalla püre hâline getirin.",
                "Kakaolu dondurma, kakao ve sütü ekleyip 30 sn çalkalayın."
            ),
            equipment = EquipmentType.PISIRMESIZ,
            category = RecipeCategory.ATISTIRMALIK,
            portions = 2,
            prepMinutes = 4,
            proteinGrams = 10,
            kcal = 364,
            isSporcu = false,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1L
        )

        val steps = RecipeNarrator.buildGuidedSteps(recipe, 364)
        // Adım 1: Malzeme hazırlığı, Adım 2-3: Yapım aşamaları, Adım 4: Servis ve son dokunuş
        assertEquals(4, steps.size)
        assertTrue(steps[0].writtenText.contains("200 gram kakaolu dondurma"))
        assertTrue(steps[0].writtenText.contains("300 mililitre süt"))
        assertTrue(steps[0].writtenText.contains("yarım adet muz"))
        assertTrue(steps[0].writtenText.contains("1 tatlı kaşığı kakao"))
        // Konuşma metninde sayılar tamamen doğal Türkçe kelimelere çevrilmiş olmalı (şivesiz, tane tane akış)
        assertTrue(steps[0].spokenText.contains("iki yüz gram kakaolu dondurma"))
        assertTrue(steps[0].spokenText.contains("üç yüz mililitre süt"))
        assertTrue(steps[2].spokenText.contains("otuz saniye"))
        assertFalse("Konuşma metninde ham rakam kalmamalı", steps[0].spokenText.any { it.isDigit() })
        assertEquals(30, steps[2].detectedTimer?.seconds)
        assertTrue(steps[3].writtenText.contains("bir tutam kakao"))
    }

    @Test
    fun turkishNumberAndSpeechNormalizerProducesFluentWords() {
        assertEquals("sıfır", RecipeNarrator.numberToTurkishWords(0))
        assertEquals("yüz", RecipeNarrator.numberToTurkishWords(100))
        assertEquals("iki yüz", RecipeNarrator.numberToTurkishWords(200))
        assertEquals("üç yüz altmış dört", RecipeNarrator.numberToTurkishWords(364))
        assertEquals("bin üç yüz elli", RecipeNarrator.numberToTurkishWords(1350))

        val speech = RecipeNarrator.prepareForNaturalTurkishSpeech("75–90 sn pişirin, 1,5 yk kakao & 200 ml süt ekleyin.")
        assertTrue(speech.contains("yetmiş beş ile doksan saniye"))
        assertTrue(speech.contains("bir buçuk yemek kaşığı"))
        assertTrue(speech.contains("iki yüz mililitre"))
        assertFalse(speech.any { it.isDigit() })
    }

    @Test
    fun stitchFormattersKaraokeSplitterAndDraftGeneratorWork() {
        assertEquals("48,20 ₺", TurkishText.formatTl(48.2))
        assertEquals("1.335,00 ₺", TurkishText.formatTl(1335.0))
        assertEquals("~121,79 ₺", TurkishText.formatTl(121.79, approx = true))

        val sentences = RecipeNarrator.splitIntoKaraokeSentences(
            "60 g beyaz peyniri ezin. Üzerine 1 tutam nane ekleyin. 300 ml ayranla karıştırın."
        )
        assertEquals(3, sentences.size)
        assertEquals("60 g beyaz peyniri ezin.", sentences[0])

        val draft = RecipeDraftGenerator.generateFromPrompt("6 kişilik ton balıklı, peynirli ayran soslu yurt dürümü")
        assertEquals(6, draft.portions)
        assertEquals(4, draft.sections.size)
        assertEquals(EquipmentType.PISIRMESIZ, draft.equipment)

        val customDraft = RecipeDraftGenerator.generateFromPrompt("3 kişilik kettle yulaf ve muzlu kahvaltı")
        assertEquals(3, customDraft.portions)
        assertEquals(EquipmentType.KETTLE, customDraft.equipment)
        assertEquals(RecipeCategory.KAHVALTI, customDraft.category)
        assertTrue(customDraft.sections.flatMap { it.ingredients }.isNotEmpty())
    }
}
