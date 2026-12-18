package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Week6EnhancementsUnitTest {

    private fun sampleRecipe(
        ingredients: List<IngredientItem>,
        equipment: EquipmentType = EquipmentType.PISIRMESIZ,
        category: RecipeCategory = RecipeCategory.YEMEK,
        description: String = "Pratik KYK tarifi"
    ) = Recipe(
        id = "r_test",
        title = "Test Tarifi",
        description = description,
        ingredients = ingredients,
        steps = listOf("Karıştır", "Servis et"),
        equipment = equipment,
        category = category,
        portions = 1,
        prepMinutes = 5,
        proteinGrams = 24,
        kcal = 420,
        isSporcu = true,
        source = RecipeSource.COMMUNITY,
        authorName = "Test",
        createdAt = 1_750_000_000_000L
    )

    @Test
    fun `buildTipsAndStorage returns fish storage warning for tuna recipe`() {
        val recipe = sampleRecipe(
            ingredients = listOf(IngredientItem("Ton Balığı", 1.0, "adet"))
        )
        val guidance = RecipeTools.buildTipsAndStorage(recipe)
        assertTrue(guidance.tips.size >= 2)
        assertTrue(guidance.storageAdvice.contains("2 saat"))
        assertTrue(guidance.shelfLifeBadge.contains("2 saat"))
    }

    @Test
    fun `detectAllergensAndSafety detects dairy gluten and explicit community tags`() {
        val taggedDesc = RecipeTools.appendSafetyTagsToDescription(
            description = "Lezzetli kase",
            selectedTags = setOf("Pişirmesiz Taze Tüketim", "Süt / Laktoz")
        )
        assertEquals("Lezzetli kase", RecipeTools.stripSafetyFooter(taggedDesc))

        val recipe = sampleRecipe(
            ingredients = listOf(
                IngredientItem("Yoğurt", 200.0, "g"),
                IngredientItem("Yulaf", 60.0, "g")
            ),
            description = taggedDesc
        )
        val safety = RecipeTools.detectAllergensAndSafety(recipe)
        assertTrue("Süt / Laktoz" in safety.tags)
        assertTrue("Gluten" in safety.tags)
        assertTrue("Pişirmesiz Taze Tüketim" in safety.tags)
        assertFalse("Alerjen İçermez" in safety.tags)
    }

    @Test
    fun `estimateTwoMarketTrip evaluates walking time and map query`() {
        val items = listOf(
            BasketOptimizableItem(
                key = "sut",
                name = "Süt",
                pricesByMarket = mapOf(MarketOption.BIM to 25.0, MarketOption.SOK to 50.0)
            ),
            BasketOptimizableItem(
                key = "peynir",
                name = "Peynir",
                pricesByMarket = mapOf(MarketOption.BIM to 100.0, MarketOption.SOK to 60.0)
            )
        )
        val plan = BasketOptimizer.optimize(
            items = items,
            markets = listOf(MarketOption.BIM, MarketOption.SOK),
            secondMarketThresholdTl = 15.0
        )!!
        val nearTrip = BasketOptimizer.estimateTwoMarketTrip(plan, MarketDistancePreset.NEAR)
        assertTrue(nearTrip.worthByTimeAndMoney)
        assertTrue(nearTrip.savingsPerMinuteTl >= 4.0)

        val query = BasketOptimizer.buildMarketsMapQuery(plan.bestTwoMarkets, "Bursa")
        assertTrue(query.contains("Bursa"))
        assertTrue(query.contains("market"))
    }

    @Test
    fun `findTopCampaignDeals ranks highest market discount percentage first`() {
        val prices = listOf(
            com.erencakir.bugundedoyduk.data.model.IngredientPrice(
                name = "Süt 1L",
                unit = "lt",
                unitPriceTl = 28.0,
                packageLabel = "1 L",
                packageUnits = 1.0,
                bimPackagePriceTl = 28.0,
                sokPackagePriceTl = 40.0,
                updatedLabel = "18.12.2026"
            ),
            com.erencakir.bugundedoyduk.data.model.IngredientPrice(
                name = "Yumurta",
                unit = "adet",
                unitPriceTl = 75.0,
                packageLabel = "15'li",
                packageUnits = 15.0,
                bimPackagePriceTl = 75.0,
                sokPackagePriceTl = 85.0,
                updatedLabel = "18.12.2026"
            )
        )
        val deals = PriceAlertEngine.findTopCampaignDeals(
            prices = prices,
            markets = listOf(MarketOption.BIM, MarketOption.SOK),
            limit = 5
        )
        assertEquals(2, deals.size)
        assertEquals("Süt 1L", deals.first().productName)
        assertEquals(30, deals.first().savingsPercent)
    }
}
