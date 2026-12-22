package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.local.MonthlySavingsScorecard
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardCalculator
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetMenuAndScorecardUnitTest {

    @Test
    fun kykModeRanksNoCookAndKettleBudgetRecipesFirstWhileFamilyRanksMultiPortionFirst() {
        val kykSnack = makeRecipe("r_kyk", "Simit Peynir", RecipeCategory.KAHVALTI, EquipmentType.PISIRMESIZ, portions = 1, totalTl = 48.0, protein = 18)
        val microDish = makeRecipe("r_micro", "Mikrodalga Kupa", RecipeCategory.KEK_TATLI, EquipmentType.MIKRODALGA_ORTAK_MUTFAK, portions = 1, totalTl = 55.0, protein = 8)
        val familyFeast = makeRecipe("r_family", "6 Kişilik Ziyafet", RecipeCategory.YEMEK, EquipmentType.PISIRMESIZ, portions = 6, totalTl = 360.0, protein = 30)

        val pool = listOf(microDish, familyFeast, kykSnack)

        val kykRanked = UserModePersonalizer.rankForYou(pool, UserUsageMode.KYK_YURT)
        assertEquals("r_kyk", kykRanked.first().recipe.id)

        val familyRanked = UserModePersonalizer.rankForYou(pool, UserUsageMode.AILE)
        assertEquals("r_family", familyRanked.first().recipe.id)
    }

    @Test
    fun dailyBudgetPlannerBuildsRealMenuWithinBudgetAndRespectsKykEquipment() {
        val pool = listOf(
            makeRecipe("b1", "Simit Ayran", RecipeCategory.KAHVALTI, EquipmentType.PISIRMESIZ, 1, 45.0, 18),
            makeRecipe("b2", "Yulaf Lapası", RecipeCategory.KAHVALTI, EquipmentType.KETTLE, 1, 38.0, 14),
            makeRecipe("m1", "Ton Balıklı Nohut", RecipeCategory.YEMEK, EquipmentType.PISIRMESIZ, 1, 62.0, 29),
            makeRecipe("m2", "Acılı Kettle Noodle", RecipeCategory.YEMEK, EquipmentType.KETTLE, 1, 36.0, 10),
            makeRecipe("m_micro", "Mikrodalga Makarna", RecipeCategory.YEMEK, EquipmentType.MIKRODALGA_ORTAK_MUTFAK, 1, 25.0, 12),
            makeRecipe("m_stove", "Tavada Fasulye Şakşuka", RecipeCategory.YEMEK, EquipmentType.OCAK_TAVA, 2, 22.0, 22)
        )

        val result = DailyBudgetMenuPlanner.plan(
            allRecipes = pool,
            budgetTl = 110.0,
            scope = MealPlanScope.TWO_MEALS,
            mode = UserUsageMode.KYK_YURT,
            portions = 1,
            respectModeEquipment = true
        )

        assertTrue("110 TL bütçe 2 öğün için yeterli olmalı: $result", result is BudgetMenuResult.Success)
        val success = result as BudgetMenuResult.Success
        assertEquals(2, success.meals.size)
        assertTrue("Toplam tutar bütçeyi aşmamalı", success.totalCostTl <= 110.01)
        assertEquals("Farklı tarifler seçilmeli", 2, success.meals.map { it.item.recipe.id }.toSet().size)
        assertTrue(
            "KYK modunda mikrodalga veya ocak/tava tarifi seçilmemeli",
            success.meals.none {
                it.item.recipe.equipment == EquipmentType.MIKRODALGA_ORTAK_MUTFAK ||
                    it.item.recipe.equipment == EquipmentType.OCAK_TAVA
            }
        )

        // Öğrenci Evi / Aile modunda Ocak & Tava serbest olmalı
        assertTrue(EquipmentType.OCAK_TAVA in UserUsageMode.OGRENCI_EVI.allowedEquipments)
        assertTrue(EquipmentType.OCAK_TAVA in UserUsageMode.AILE.allowedEquipments)
        assertTrue(EquipmentType.OCAK_TAVA !in UserUsageMode.KYK_YURT.allowedEquipments)
    }

    @Test
    fun dailyBudgetPlannerHonestlyReportsInsufficientBudgetInsteadOfFakingPrices() {
        val pool = listOf(
            makeRecipe("b1", "Simit Ayran", RecipeCategory.KAHVALTI, EquipmentType.PISIRMESIZ, 1, 45.0, 18),
            makeRecipe("m1", "Ton Balıklı Nohut", RecipeCategory.YEMEK, EquipmentType.PISIRMESIZ, 1, 62.0, 29)
        )

        val result = DailyBudgetMenuPlanner.plan(
            allRecipes = pool,
            budgetTl = 50.0,
            scope = MealPlanScope.TWO_MEALS,
            mode = UserUsageMode.KYK_YURT,
            portions = 1
        )

        assertTrue("50 TL yetmediği için InsufficientBudget dönmeli", result is BudgetMenuResult.InsufficientBudget)
        val insufficient = result as BudgetMenuResult.InsufficientBudget
        assertEquals(107.0, insufficient.minimumAchievableTl, 0.05)
        assertTrue(insufficient.explanation.contains("107"))
    }

    @Test
    fun savingsScorecardNeverFabricatesSavingsWhenComparisonIsMissingOrUnfavorable() {
        assertEquals(
            0.0,
            SavingsScorecardCalculator.computeVerifiedBasketSaving(null, MarketOption.CHAINS, 150.0),
            0.001
        )

        val singleMarketTotals = MarketTotals(
            bimTotalTl = 200.0,
            sokTotalTl = 200.0,
            a101TotalTl = 200.0,
            cheapestMixTotalTl = 200.0,
            cheapestSingleMarket = MarketOption.BIM,
            checkoutByMarket = mapOf(MarketOption.BIM to 200.0)
        )
        assertEquals(
            0.0,
            SavingsScorecardCalculator.computeVerifiedBasketSaving(singleMarketTotals, listOf(MarketOption.BIM), 180.0),
            0.001
        )

        val multiMarketTotals = MarketTotals(
            bimTotalTl = 220.0,
            sokTotalTl = 240.0,
            a101TotalTl = 200.0,
            cheapestMixTotalTl = 200.0,
            cheapestSingleMarket = MarketOption.A101,
            checkoutByMarket = mapOf(
                MarketOption.BIM to 220.0,
                MarketOption.A101 to 200.0,
                MarketOption.MIGROS to 270.0
            )
        ) // average of BIM/A101/MIGROS = 230.0
        val threeMarkets = listOf(MarketOption.BIM, MarketOption.A101, MarketOption.MIGROS)
        assertEquals(
            30.0,
            SavingsScorecardCalculator.computeVerifiedBasketSaving(multiMarketTotals, threeMarkets, 200.0),
            0.01
        )
        assertEquals(
            0.0,
            SavingsScorecardCalculator.computeVerifiedBasketSaving(multiMarketTotals, threeMarkets, 250.0),
            0.01
        )

        val report = SavingsScorecardCalculator.buildShareableReport(
            MonthlySavingsScorecard(
                monthKey = "2026-12",
                monthDisplayLabel = "Aralık 2026",
                verifiedSavingsTl = 185.5,
                totalRecordedSpendTl = 1240.0,
                comparedBasketsCount = 4,
                cookedRecipesCount = 9,
                uniqueCookedRecipeIds = setOf("seed_01", "seed_02"),
                monthlyBudgetTl = 3500.0,
                bestSavedMarketLabel = "A101"
            )
        )
        assertTrue(report.contains("Aralık 2026"))
        assertTrue(report.contains("185,50"))
        assertTrue(report.contains("A101"))
    }

    private fun makeRecipe(
        id: String,
        title: String,
        category: RecipeCategory,
        equipment: EquipmentType,
        portions: Int,
        totalTl: Double,
        protein: Int
    ): RecipeWithCost {
        val recipe = Recipe(
            id = id,
            title = title,
            description = "",
            ingredients = listOf(IngredientItem("Malzeme", 100.0, "g")),
            steps = listOf("Hazırla"),
            equipment = equipment,
            category = category,
            portions = portions,
            prepMinutes = 5,
            proteinGrams = protein,
            kcal = 420,
            isSporcu = protein >= 20,
            source = RecipeSource.SEED,
            authorName = "Test",
            createdAt = 1700000000000L
        )
        val totals = MarketTotals(
            bimTotalTl = totalTl,
            sokTotalTl = totalTl + 2.0,
            a101TotalTl = totalTl + 4.0,
            cheapestMixTotalTl = totalTl,
            cheapestSingleMarket = MarketOption.BIM,
            bimCheckoutTotalTl = totalTl * 1.5,
            sokCheckoutTotalTl = totalTl * 1.55,
            a101CheckoutTotalTl = totalTl * 1.6,
            cheapestMixCheckoutTotalTl = totalTl * 1.45,
            checkoutByMarket = mapOf(
                MarketOption.BIM to totalTl * 1.5,
                MarketOption.SOK to totalTl * 1.55,
                MarketOption.A101 to totalTl * 1.6
            )
        )
        val cost = RecipeCostBreakdown(
            lines = emptyList(),
            totalCostTl = totalTl,
            perPortionCostTl = totalTl / portions.coerceAtLeast(1),
            hasUnpricedItems = false,
            priceLabel = TurkishText.formatTl(totalTl),
            marketTotals = totals,
            totalKcal = 420 * portions,
            perPortionKcal = 420,
            hasUnestimatedKcal = false
        )
        return RecipeWithCost(recipe = recipe, cost = cost, isFavorite = false)
    }
}
