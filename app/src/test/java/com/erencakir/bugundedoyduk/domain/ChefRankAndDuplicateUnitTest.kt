package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChefRankAndDuplicateUnitTest {

    @Test
    fun `chef rank progresses accurately across 0, 5, 10, 20, and 50 unique recipes`() {
        assertEquals(ChefTier.CIRAK, ChefRankPolicy.evaluate(0).tier)
        assertEquals(ChefTier.CIRAK, ChefRankPolicy.evaluate(4).tier)
        assertEquals(ChefTier.YURT_ASCISI, ChefRankPolicy.evaluate(5).tier)
        assertEquals(ChefTier.USTA_SEF, ChefRankPolicy.evaluate(10).tier)
        assertEquals(ChefTier.KRISTAL_SEF, ChefRankPolicy.evaluate(20).tier)
        assertEquals(ChefTier.ALTIN_BAS_SEF, ChefRankPolicy.evaluate(50).tier)

        val highRatedCrystal = ChefRankPolicy.evaluate(22, averageRating = 9.1)
        assertTrue(highRatedCrystal.isHighRated)
        assertTrue(highRatedCrystal.displayLabel.contains("💎"))
        assertEquals(ChefTier.ALTIN_BAS_SEF, highRatedCrystal.nextTier)
        assertEquals(28, highRatedCrystal.remainingToNext)
    }

    @Test
    fun `duplicate detector blocks exact normalized title or high ingredient overlap`() {
        val existing = listOf(
            Recipe(
                id = "r1",
                title = "Ton Balıklı Mısırlı Sandviç",
                description = "Hızlı yurt sandviçi",
                ingredients = listOf(
                    IngredientItem("Ton Balığı", 160.0, "g"),
                    IngredientItem("Mısır", 80.0, "g"),
                    IngredientItem("Ekmek", 2.0, "dilim")
                ),
                steps = listOf("Karıştırıp ekmeğe koyun."),
                equipment = EquipmentType.PISIRMESIZ,
                category = RecipeCategory.YEMEK,
                portions = 1,
                prepMinutes = 5,
                proteinGrams = 32,
                kcal = 420,
                isSporcu = true,
                source = RecipeSource.COMMUNITY,
                authorName = "Bugün de Doyduk",
                createdAt = 1700000000000L
            )
        )

        // Aynı başlık (Türkçe karakter ve büyük/küçük harf farkıyla) reddedilmeli
        val sameTitle = RecipeDuplicateDetector.checkDuplicate(
            candidateTitle = "ton balikli misirli sandvic",
            candidateIngredients = listOf(IngredientItem("Farklı Malzeme", 1.0, "adet")),
            existingRecipes = existing
        )
        assertTrue(sameTitle.isDuplicate)

        // Farklı başlık ama %100 aynı malzeme listesi de reddedilmeli
        val copiedIngredients = RecipeDuplicateDetector.checkDuplicate(
            candidateTitle = "Benim Özel Akşam Sandviçim",
            candidateIngredients = listOf(
                IngredientItem("Ton Balığı", 150.0, "g"),
                IngredientItem("Mısır", 50.0, "g"),
                IngredientItem("Ekmek", 1.0, "adet")
            ),
            existingRecipes = existing
        )
        assertTrue(copiedIngredients.isDuplicate)

        // Gerçekten özgün yeni tarif kabul edilmeli
        val uniqueRecipe = RecipeDuplicateDetector.checkDuplicate(
            candidateTitle = "Kakaolu Fıstık Ezmeli Yulaf Topları",
            candidateIngredients = listOf(
                IngredientItem("Yulaf", 80.0, "g"),
                IngredientItem("Fıstık Ezmesi", 30.0, "g"),
                IngredientItem("Kakao", 10.0, "g")
            ),
            existingRecipes = existing
        )
        assertFalse(uniqueRecipe.isDuplicate)
    }

    @Test
    fun `moderation requires evidence detail and 3 distinct reporter emails for auto-ban`() {
        assertNotNull(ModerationPolicy.validateReportEvidence(ModerationPolicy.REPORT_REASONS.first(), "kısa"))
        assertNull(
            ModerationPolicy.validateReportEvidence(
                ModerationPolicy.REPORT_REASONS.first(),
                "Yemek tarifi yerine sürekli reklam linki paylaşıyor."
            )
        )

        // Aynı e-postanın 3 kez şikayeti 1 sayılır -> auto-ban false
        assertFalse(
            ModerationPolicy.shouldAutoBanByDistinctReporters(
                setOf("a@test.com", "A@TEST.COM", " a@test.com ")
            )
        )
        // 2 farklı e-posta -> auto-ban false
        assertFalse(
            ModerationPolicy.shouldAutoBanByDistinctReporters(
                setOf("a@test.com", "b@test.com")
            )
        )
        // 3 farklı e-posta -> auto-ban true
        assertTrue(
            ModerationPolicy.shouldAutoBanByDistinctReporters(
                setOf("a@test.com", "b@test.com", "c@test.com")
            )
        )
    }
}
