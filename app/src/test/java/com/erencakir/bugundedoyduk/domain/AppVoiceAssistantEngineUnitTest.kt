package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOffer
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppVoiceAssistantEngineUnitTest {

    private val prices = listOf(
        IngredientPrice(
            name = "Ayran",
            unit = "ml",
            unitPriceTl = 0.0355,
            packageLabel = "1 L",
            packageUnits = 1000.0,
            offers = mapOf(
                MarketOption.A101 to MarketOffer("Birşah", 35.50, 0.0355),
                MarketOption.BIM to MarketOffer("Dost", 36.50, 0.0365),
                MarketOption.SOK to MarketOffer("Mis", 37.00, 0.0370)
            ),
            kcalPerUnit = 0.37,
            updatedLabel = "Aralık 2026"
        ),
        IngredientPrice(
            name = "Konserve ton balığı",
            unit = "g",
            unitPriceTl = 0.55,
            packageLabel = "2x80 g",
            packageUnits = 160.0,
            offers = mapOf(
                MarketOption.BIM to MarketOffer("Dardanel", 88.00, 0.55),
                MarketOption.MIGROS to MarketOffer("SuperFresh", 99.00, 0.618)
            ),
            kcalPerUnit = 1.32,
            updatedLabel = "Aralık 2026"
        ),
        IngredientPrice(
            name = "Haşlanmış nohut konserve",
            unit = "g",
            unitPriceTl = 0.116,
            packageLabel = "400 g",
            packageUnits = 400.0,
            offers = mapOf(
                MarketOption.SOK to MarketOffer("Vatan", 46.50, 0.116)
            ),
            kcalPerUnit = 1.39,
            updatedLabel = "Aralık 2026"
        )
    )

    private val tunaRecipe = Recipe(
        id = "r_tuna",
        title = "Ton Balıklı Nohut Salatası",
        description = "Yüksek proteinli yurt salatası",
        ingredients = listOf(
            IngredientItem("Konserve ton balığı", 160.0, "g"),
            IngredientItem("Haşlanmış nohut konserve", 200.0, "g")
        ),
        steps = listOf("Ton balığını süzüp nohutla karıştırın."),
        equipment = EquipmentType.PISIRMESIZ,
        category = RecipeCategory.YEMEK,
        portions = 1,
        prepMinutes = 5,
        proteinGrams = 34,
        kcal = 490,
        isSporcu = true,
        source = RecipeSource.SEED,
        authorName = "Bugün de Doyduk",
        createdAt = 1L
    )

    private val sampleRecipes = listOf(
        RecipeWithCost(
            recipe = tunaRecipe,
            cost = CostCalculator.calculate(tunaRecipe, prices),
            isFavorite = false
        )
    )

    private val ctx = VoiceAssistantContext(
        recipes = sampleRecipes,
        prices = prices,
        activeRecipe = sampleRecipes.first()
    )

    @Test
    fun answersCheapestMarketForProductQuestion() {
        val action = AppVoiceAssistantEngine.resolveSingle("Ayran en ucuz hangi markette", ctx)
        assertTrue(action is AppVoiceAction.SpeakAnswer)
        val reply = (action as AppVoiceAction.SpeakAnswer).spokenReply
        assertTrue(reply.contains("A101"))
        assertTrue(reply.contains("Birşah"))
        assertTrue(reply.contains("35 lira 50 kuruş"))
    }

    @Test
    fun answersSpecificMarketPriceQuestion() {
        val action = AppVoiceAssistantEngine.resolveSingle("Ton balığı Migros'ta kaç lira", ctx)
        assertTrue(action is AppVoiceAction.SpeakAnswer)
        val reply = (action as AppVoiceAction.SpeakAnswer).spokenReply
        assertTrue(reply.contains("Migros"))
        assertTrue(reply.contains("99 lira"))
        assertTrue(reply.contains("BİM"))
    }

    @Test
    fun opensRecipeDirectlyBySpokenName() {
        val noActiveCtx = ctx.copy(activeRecipe = null)
        val action = AppVoiceAssistantEngine.resolveSingle("Ton balıklı nohut salatası aç", noActiveCtx)
        assertTrue(action is AppVoiceAction.OpenRecipe)
        assertEquals("r_tuna", (action as AppVoiceAction.OpenRecipe).recipe.recipe.id)
    }

    @Test
    fun navigatesToShoppingListAndFavoritesByVoice() {
        val shop = AppVoiceAssistantEngine.resolveSingle("Alışveriş listesini aç", ctx)
        assertTrue(shop is AppVoiceAction.NavigateTab)
        assertEquals(AppVoiceTab.DISCOVER_SHOPPING, (shop as AppVoiceAction.NavigateTab).tab)

        val fav = AppVoiceAssistantEngine.resolveSingle("Favorileri aç", ctx)
        assertTrue(fav is AppVoiceAction.NavigateTab)
        assertEquals(AppVoiceTab.FAVORITES, (fav as AppVoiceAction.NavigateTab).tab)
    }

    @Test
    fun readsActiveRecipeIngredientsAndStartsGuide() {
        val ing = AppVoiceAssistantEngine.resolveSingle("Malzemeleri oku", ctx)
        assertTrue(ing is AppVoiceAction.SpeakAnswer)
        assertTrue((ing as AppVoiceAction.SpeakAnswer).spokenReply.contains("ton balığı", ignoreCase = true))

        val guide = AppVoiceAssistantEngine.resolveSingle("Sesli rehberi başlat", ctx)
        assertTrue(guide is AppVoiceAction.StartGuidedCooking)
        assertEquals("r_tuna", (guide as AppVoiceAction.StartGuidedCooking).recipe.recipe.id)
    }

    @Test
    fun answersPantryQuestionWithMatchingRecipes() {
        val pantry = AppVoiceAssistantEngine.resolveSingle("Elimde ton balığı ve nohut var ne yapabilirim", ctx.copy(activeRecipe = null))
        assertTrue(pantry is AppVoiceAction.SpeakAnswer)
        val reply = (pantry as AppVoiceAction.SpeakAnswer).spokenReply
        assertTrue(reply.contains("Ton Balıklı Nohut Salatası"))
        assertTrue(reply.contains("yüzde 100"))
    }

    @Test
    fun answersTurkishConsonantMutationAndKacParaQueries() {
        val extraPrices = prices + listOf(
            IngredientPrice(
                name = "Yoğurt",
                unit = "g",
                unitPriceTl = 0.055,
                packageLabel = "1 kg",
                packageUnits = 1000.0,
                offers = mapOf(MarketOption.BIM to MarketOffer("Dost", 55.0, 0.055)),
                updatedLabel = "Aralık 2026"
            ),
            IngredientPrice(
                name = "Beyaz peynir",
                unit = "g",
                unitPriceTl = 0.299,
                packageLabel = "500 g",
                packageUnits = 500.0,
                offers = mapOf(MarketOption.A101 to MarketOffer("Birşah", 149.5, 0.299)),
                updatedLabel = "Aralık 2026"
            )
        )
        val testCtx = VoiceAssistantContext(recipes = sampleRecipes, prices = extraPrices)

        val yogurtAction = AppVoiceAssistantEngine.resolveSingle("Yoğurdun fiyatı kaç para", testCtx)
        assertTrue(yogurtAction is AppVoiceAction.SpeakAnswer)
        assertTrue(yogurtAction!!.spokenReply.contains("Dost"))
        assertTrue(yogurtAction.spokenReply.contains("55 lira"))

        val cheeseAction = AppVoiceAssistantEngine.resolveSingle("Peynir en ucuz nerede", testCtx)
        assertTrue(cheeseAction is AppVoiceAction.SpeakAnswer)
        assertTrue(cheeseAction!!.spokenReply.contains("Beyaz peynir"))
        assertTrue(cheeseAction.spokenReply.contains("A101"))

        val greeting = AppVoiceAssistantEngine.resolveSingle("Beni duyuyor musun", testCtx)
        assertTrue(greeting is AppVoiceAction.SpeakAnswer)
    }
}
