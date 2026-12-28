package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.local.MarketPriceDto
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Sesli asistanın 92 gerçek tarifin TAMAMI, 13 ülke mutfağı, 20 süpermarket,
 * bütçe/diyet/makro sorguları ve aktif tarif adım adım rehber aşamaları üzerindeki
 * uçtan uca kapsamlı denetim testi.
 */
class VoiceAssistantFullCatalogAuditTest {

    @Serializable
    private data class SeedRecipeDto(
        val id: String,
        val title: String,
        val description: String,
        val ingredients: List<IngredientItem>,
        val steps: List<String>,
        val equipment: String,
        val category: String,
        val portions: Int,
        val prepMinutes: Int,
        val proteinGrams: Int,
        val kcal: Int,
        val isSporcu: Boolean,
        val authorName: String,
        val createdAt: Long
    )

    private val json = Json { ignoreUnknownKeys = true }

    private fun resolveAsset(name: String): File {
        val candidates = listOf(File("src/main/assets/$name"), File("app/src/main/assets/$name"))
        return candidates.firstOrNull { it.exists() } ?: error("Asset bulunamadı: $name")
    }

    private fun loadRealContext(): VoiceAssistantContext {
        val priceDtos = json.decodeFromString<List<MarketPriceDto>>(
            AssetVault.decrypt(resolveAsset("prices.enc").readBytes())
        )
        val prices = priceDtos.map { it.toEntity().toDomain() }
        val recipeDtos = json.decodeFromString<List<SeedRecipeDto>>(
            AssetVault.decrypt(resolveAsset("recipes.enc").readBytes())
        )
        val recipes = recipeDtos.map { dto ->
            val recipe = Recipe(
                id = dto.id,
                title = dto.title,
                description = dto.description,
                ingredients = dto.ingredients,
                steps = dto.steps,
                equipment = EquipmentType.valueOf(dto.equipment),
                category = RecipeCategory.valueOf(dto.category),
                portions = dto.portions,
                prepMinutes = dto.prepMinutes,
                proteinGrams = dto.proteinGrams,
                kcal = dto.kcal,
                isSporcu = dto.isSporcu,
                source = RecipeSource.SEED,
                authorName = dto.authorName,
                createdAt = dto.createdAt
            )
            RecipeWithCost(recipe, CostCalculator.calculate(recipe, prices))
        }
        return VoiceAssistantContext(recipes = recipes, prices = prices, selectedCity = "Muş")
    }

    @Test
    fun voiceAssistantOpensEverySingleOneOf92RealRecipesByTitle() {
        val ctx = loadRealContext()
        assertEquals(92, ctx.recipes.size)

        val failures = mutableListOf<String>()
        ctx.recipes.forEach { target ->
            val cmd = "${target.recipe.title} aç"
            val action = AppVoiceAssistantEngine.resolveSingle(cmd, ctx)
            val opened = (action as? AppVoiceAction.OpenRecipe)?.recipe
                ?: (action as? AppVoiceAction.StartGuidedCooking)?.recipe
            if (opened == null || opened.recipe.id != target.recipe.id) {
                failures += "${target.recipe.id} ('${target.recipe.title}') -> got=$action"
            }
        }
        assertTrue(
            "Tüm 92 tarif sesli komutla birebir açılabilmeli; eşleşmeyenler (${failures.size}):\n${failures.take(15).joinToString("\n")}",
            failures.isEmpty()
        )
    }

    @Test
    fun voiceAssistantHandlesAll13WorldCuisinesAndAll20Supermarkets() {
        val ctx = loadRealContext()

        val cuisinePrompts = listOf(
            RecipeCuisine.TURKIYE to "Türk mutfağından tarif öner",
            RecipeCuisine.ITALYA to "İtalyan mutfağından tarif öner",
            RecipeCuisine.MEKSIKA to "Meksika mutfağı ne var",
            RecipeCuisine.JAPONYA to "Japon mutfağından tarif öner",
            RecipeCuisine.KORE to "Kore mutfağından tarif öner",
            RecipeCuisine.FRANSA to "Fransız mutfağından tarif öner",
            RecipeCuisine.ISPANYA to "İspanyol mutfağı ne var",
            RecipeCuisine.YUNANISTAN to "Yunan mutfağından tarif öner",
            RecipeCuisine.AMERIKA to "Amerikan mutfağından tarif öner",
            RecipeCuisine.LUBNAN to "Lübnan mutfağından tarif öner",
            RecipeCuisine.INGILTERE to "İngiliz mutfağından tarif öner",
            RecipeCuisine.AVUSTRALYA to "Avustralya mutfağından tarif öner",
            RecipeCuisine.ISVICRE to "İsviçre mutfağından tarif öner"
        )
        cuisinePrompts.forEach { (cuisine, prompt) ->
            val action = AppVoiceAssistantEngine.resolveSingle(prompt, ctx)
            assertNotNull("Ülke komutu yanıt vermeli: $prompt", action)
            val speak = action as? AppVoiceAction.SpeakAnswer
            assertNotNull("Ülke komutu SpeakAnswer dönmeli ($cuisine): $action", speak)
            assertNotNull("Ülke komutu highlightRecipe içermeli ($cuisine)", speak!!.highlightRecipe)
            assertEquals(
                "Önerilen tarif doğru ülkeye ait olmalı ($cuisine)",
                cuisine,
                RecipeCuisine.resolveFor(speak.highlightRecipe!!.recipe)
            )
        }

        // Tüm 20 süpermarkette canlı fiyat sorgulama
        MarketOption.CHAINS.forEach { market ->
            val query = "${market.label} markette ayran ne kadar"
            val action = AppVoiceAssistantEngine.resolveSingle(query, ctx)
            assertNotNull("${market.label} fiyat sorgusu yanıt vermeli", action)
            assertTrue(
                "${market.label} yanıtı lira/fiyat içermeli: ${action?.spokenReply}",
                action!!.spokenReply.contains("lira", ignoreCase = true)
            )
        }
    }

    @Test
    fun voiceAssistantHandlesAllStagesActiveRecipeFollowupsAndGuidedCooking() {
        val ctx = loadRealContext()
        val sampleRecipes = listOf(
            ctx.recipes.first { it.recipe.id == "seed_02" }, // Ton Balıklı Nohut (KYK)
            ctx.recipes.first { it.recipe.id == "seed_53" }, // Tavuk Göğsü & Pilav (Sporcu)
            ctx.recipes.first { it.recipe.id == "seed_59" }, // Japon Ton Balıklı Donburi (Dünya)
            ctx.recipes.first { it.recipe.id == "seed_69" }, // Kore Usulü Acılı Ramen (Dünya)
            ctx.recipes.first { it.recipe.id == "seed_75" }  // Fransız Çikolatalı Muzlu Krep (Tatlı)
        )

        sampleRecipes.forEach { active ->
            val activeCtx = ctx.copy(activeRecipe = active)

            // 1. Kalori, Protein & Maliyet sorguları
            val kcalAns = AppVoiceAssistantEngine.resolveSingle("bu tarif kaç kalori", activeCtx)
            assertNotNull(kcalAns)
            assertTrue("${active.recipe.title} kalori yanıtı: ${kcalAns?.spokenReply}", kcalAns!!.spokenReply.contains("kalori", ignoreCase = true))

            val protAns = AppVoiceAssistantEngine.resolveSingle("kaç gram protein var", activeCtx)
            assertNotNull(protAns)
            assertTrue("${active.recipe.title} protein yanıtı: ${protAns?.spokenReply}", protAns!!.spokenReply.contains("protein", ignoreCase = true))

            val costAns = AppVoiceAssistantEngine.resolveSingle("maliyeti ne kadar", activeCtx)
            assertNotNull(costAns)
            assertTrue("${active.recipe.title} maliyet yanıtı: ${costAns?.spokenReply}", costAns!!.spokenReply.contains("lira", ignoreCase = true))

            // 2. Favori & Alışveriş listesi & Sesli rehber başlatma
            val favAns = AppVoiceAssistantEngine.resolveSingle("favorilere ekle", activeCtx)
            assertTrue("Favorilere ekleme aksiyonu dönmeli: $favAns", favAns is AppVoiceAction.ToggleFavorite)

            val shopAns = AppVoiceAssistantEngine.resolveSingle("alışveriş listesine ekle", activeCtx)
            assertTrue("Alışveriş listesine ekleme aksiyonu dönmeli: $shopAns", shopAns is AppVoiceAction.AddToShoppingList)

            val guideAns = AppVoiceAssistantEngine.resolveSingle("sesli rehberi başlat", activeCtx)
            assertTrue("Sesli rehber başlatma aksiyonu dönmeli: $guideAns", guideAns is AppVoiceAction.StartGuidedCooking)

            // 3. Adım adım anlatım & malzeme duyurusu
            val ingSpeech = RecipeNarrator.buildIngredientsAnnouncement(active.recipe)
            val guidedSteps = RecipeNarrator.buildGuidedSteps(active.recipe, active.cost.perPortionKcal)
            assertTrue(ingSpeech.isNotBlank())
            assertTrue("Rehber adımları dolu olmalı: ${active.recipe.title}", guidedSteps.isNotEmpty())
            guidedSteps.forEach { st ->
                assertTrue("Adım ${st.stepNumber} konuşma metni boş olmamalı", st.spokenText.isNotBlank())
            }
        }

        // TÜM 92 tarif için RecipeNarrator adım adım anlatım & malzeme okuma sağlamlık kontrolü
        ctx.recipes.forEach { item ->
            val ing = RecipeNarrator.buildIngredientsAnnouncement(item.recipe)
            val steps = RecipeNarrator.buildGuidedSteps(item.recipe, item.cost.perPortionKcal)
            assertTrue("${item.recipe.title} malzeme okuması boş olmamalı", ing.isNotBlank())
            assertTrue("${item.recipe.title} rehber adımları boş olmamalı", steps.isNotEmpty())
            assertTrue("${item.recipe.title} tüm adım konuşmaları dolu olmalı", steps.all { it.spokenText.isNotBlank() })
        }

        // Tüm adım adım mutfak rehberi komutları
        assertEquals(CookingVoiceCommand.NEXT_STEP, VoiceCommandParser.parse(listOf("sonraki adım"))?.command)
        assertEquals(CookingVoiceCommand.PREVIOUS_STEP, VoiceCommandParser.parse(listOf("önceki adım"))?.command)
        assertEquals(CookingVoiceCommand.REPEAT_STEP, VoiceCommandParser.parse(listOf("tekrarla"))?.command)
        assertEquals(CookingVoiceCommand.READ_INGREDIENTS, VoiceCommandParser.parse(listOf("malzemeleri oku"))?.command)
        assertEquals(CookingVoiceCommand.START_TIMER, VoiceCommandParser.parse(listOf("zamanlayıcıyı başlat"))?.command)
        assertEquals(CookingVoiceCommand.PAUSE_OR_STOP, VoiceCommandParser.parse(listOf("durdur"))?.command)
        assertEquals(CookingVoiceCommand.RESUME_PLAY, VoiceCommandParser.parse(listOf("oynat"))?.command)
        assertEquals(CookingVoiceCommand.STOP_HANDS_FREE, VoiceCommandParser.parse(listOf("dinlemeyi kapat"))?.command)
        assertEquals(CookingVoiceCommand.EXIT_GUIDE, VoiceCommandParser.parse(listOf("rehberden çık"))?.command)

        // Navigasyon, şehir değişimi, diyet & yüksek bütçe komutları
        assertTrue(AppVoiceAssistantEngine.resolveSingle("İstanbul'a geç", ctx) is AppVoiceAction.ChangeCity)
        assertTrue(AppVoiceAssistantEngine.resolveSingle("alışveriş listesini aç", ctx) is AppVoiceAction.NavigateTab)
        assertTrue(AppVoiceAssistantEngine.resolveSingle("glutensiz tarifler", ctx) is AppVoiceAction.ApplyDietaryFilter)
        assertTrue(AppVoiceAssistantEngine.resolveSingle("yedi yüz elli lira altı tarif öner", ctx)?.spokenReply?.contains("750") == true)
        assertTrue(AppVoiceAssistantEngine.resolveSingle("bin lira altı tarif öner", ctx)?.spokenReply?.contains("1000") == true)
    }

    @Test
    fun voiceAssistantAnswersAll75RealProductsAndMultiCityBaskets() {
        val ctx = loadRealContext()
        assertTrue("En az 75 ürün olmalı", ctx.prices.size >= 75)

        val productFailures = mutableListOf<String>()
        ctx.prices.forEach { product ->
            val q = "${product.name} ne kadar"
            val ans = AppVoiceAssistantEngine.resolveSingle(q, ctx)
            if (ans == null || !ans.spokenReply.contains("lira", ignoreCase = true)) {
                productFailures += "${product.name} -> $ans"
            }
        }
        assertTrue(
            "75 ürünün tamamı sesli fiyat sorgusuna lira ile yanıt vermeli; başarısızlar (${productFailures.size}):\n${productFailures.take(15).joinToString("\n")}",
            productFailures.isEmpty()
        )

        // Çoklu ürün & farklı şehir sepet kıyaslamaları
        val multiCityQueries = listOf(
            "Bursa'da süt domates yumurta en ucuz nerede",
            "Muş'ta ayran ekmek peynir kaç lira",
            "İstanbul'da tavuk göğsü pirinç yoğurt nereden alayım",
            "Ankara'da yulaf süt muz ne kadar"
        )
        multiCityQueries.forEach { q ->
            val ans = AppVoiceAssistantEngine.resolveSingle(q, ctx)
            assertNotNull("Çoklu şehir sepeti yanıt vermeli: $q", ans)
            assertTrue("Çoklu sepet yanıtı lira içermeli ($q): ${ans?.spokenReply}", ans!!.spokenReply.contains("lira", ignoreCase = true))
        }
    }

    @Test
    fun voiceAssistantHandlesTurkishSuffixesPantryEquipmentCategoriesAndFuzzInputs() {
        val ctx = loadRealContext()

        // 1. Türkçe ünsüz yumuşaması & çekim ekleri (ASR doğal konuşma)
        listOf(
            "yumurtanın fiyatı ne kadar",
            "sütün fiyatı kaç lira",
            "yoğurdun fiyatı",
            "ekmeğin fiyatı",
            "tavuğun fiyatı ne kadar",
            "nohudun fiyatı"
        ).forEach { q ->
            val ans = AppVoiceAssistantEngine.resolveSingle(q, ctx)
            assertNotNull("Ekli ürün sorgusu yanıt vermeli: $q", ans)
            assertTrue("Ekli ürün yanıtı lira içermeli ($q): ${ans?.spokenReply}", ans!!.spokenReply.contains("lira", ignoreCase = true))
        }

        // 2. Elimdekiler (Pantry) sesli sorguları
        listOf(
            "elimde ton balığı nohut limon var ne yapabilirim",
            "dolabımda yumurta süt yulaf muz var ne pişirebilirim",
            "elimde tavuk göğsü pirinç var ne yapılır"
        ).forEach { q ->
            val ans = AppVoiceAssistantEngine.resolveSingle(q, ctx)
            assertNotNull("Elimdekiler sorgusu yanıt vermeli: $q", ans)
            assertTrue("Elimdekiler yanıtı uyumlu tarif içermeli ($q): ${ans?.spokenReply}", ans!!.spokenReply.contains("uyumlu", ignoreCase = true))
        }

        // 3. Ekipman, kategori, sporcu & alerjen önerileri
        listOf(
            "pişirmesiz tarif öner",
            "kettle ile ne yapabilirim",
            "mikrodalga tarifleri",
            "ocak tava ev yemeği öner",
            "sporcu tarifi öner",
            "yüksek proteinli ne var",
            "tatlı öner",
            "kahvaltı tarifleri",
            "atıştırmalık ne var"
        ).forEach { q ->
            val ans = AppVoiceAssistantEngine.resolveSingle(q, ctx)
            assertNotNull("Kategori/ekipman sorgusu yanıt vermeli: $q", ans)
            assertTrue("Yanıt boş olmamalı ($q)", ans!!.spokenReply.isNotBlank())
        }

        // 4. Alerjen filtreleri
        assertTrue(AppVoiceAssistantEngine.resolveSingle("sütsüz tarifler", ctx) is AppVoiceAction.ApplyDietaryFilter)
        assertTrue(AppVoiceAssistantEngine.resolveSingle("kuruyemişsiz tarifler", ctx) is AppVoiceAction.ApplyDietaryFilter)

        // 5. Tüm 92 tarifin tüm adımlarında StepTimerParser + karaoke cümle bölme sıfır çökme
        ctx.recipes.forEach { item ->
            item.recipe.steps.forEach { step ->
                StepTimerParser.extract(step)
                val sentences = RecipeNarrator.splitIntoKaraokeSentences(step)
                assertTrue("Karaoke cümleleri boş olmamalı: ${item.recipe.id}", sentences.isNotEmpty())
            }
        }

        // 6. Doğal Türkçe mutfak rehberi kısaltmaları
        assertEquals(CookingVoiceCommand.NEXT_STEP, VoiceCommandParser.parse(listOf("ileri"))?.command)
        assertEquals(CookingVoiceCommand.PREVIOUS_STEP, VoiceCommandParser.parse(listOf("önceki"))?.command)
        assertEquals(CookingVoiceCommand.REPEAT_STEP, VoiceCommandParser.parse(listOf("bir daha oku"))?.command)
        assertEquals(CookingVoiceCommand.READ_INGREDIENTS, VoiceCommandParser.parse(listOf("neler lazım"))?.command)
        assertEquals(CookingVoiceCommand.START_TIMER, VoiceCommandParser.parse(listOf("süre başlat"))?.command)
        assertEquals(CookingVoiceCommand.PAUSE_OR_STOP, VoiceCommandParser.parse(listOf("bekle"))?.command)

        // 7. Fuzz / Boş / Aşırı uzun / Enjeksiyon girdilerinde sıfır çökme (Güvenlik sağlamlığı)
        val fuzzInputs = listOf(
            "",
            "   ",
            "??!!@#\$%^&*()",
            "🍕🥗🚀".repeat(50),
            "'; DROP TABLE recipes; --",
            "<script>alert(1)</script>",
            "a ".repeat(2500)
        )
        fuzzInputs.forEach { bad ->
            AppVoiceAssistantEngine.resolveSingle(bad, ctx)
            VoiceCommandParser.parse(listOf(bad))
        }
    }
}
