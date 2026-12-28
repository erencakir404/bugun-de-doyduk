package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import kotlin.math.roundToInt

enum class AppVoiceTab {
    HOME,
    DISCOVER_PANTRY,
    DISCOVER_COMMUNITY,
    DISCOVER_SHOPPING,
    SHARE,
    FAVORITES,
    PROFILE
}

data class VoiceAssistantContext(
    val recipes: List<RecipeWithCost>,
    val prices: List<IngredientPrice>,
    val selectedCity: String = CityMarketCatalog.ALL_TURKEY,
    val activeRecipe: RecipeWithCost? = null,
    val lastSuggestedRecipe: RecipeWithCost? = null,
    val shoppingItemNames: List<String> = emptyList(),
    val shoppingCheapestMarket: MarketOption? = null,
    val shoppingCheapestTotalTl: Double? = null
)

sealed interface AppVoiceAction {
    val spokenReply: String

    data class ChangeCity(
        val city: String,
        override val spokenReply: String
    ) : AppVoiceAction

    data class NavigateTab(
        val tab: AppVoiceTab,
        override val spokenReply: String
    ) : AppVoiceAction

    data class OpenRecipe(
        val recipe: RecipeWithCost,
        val startGuideImmediately: Boolean = false,
        override val spokenReply: String
    ) : AppVoiceAction

    data class StartGuidedCooking(
        val recipe: RecipeWithCost,
        override val spokenReply: String
    ) : AppVoiceAction

    data class AddToShoppingList(
        val recipe: RecipeWithCost,
        override val spokenReply: String
    ) : AppVoiceAction

    data class AddProductsToShoppingList(
        val products: List<IngredientPrice>,
        override val spokenReply: String
    ) : AppVoiceAction

    data class ApplyDietaryFilter(
        val filter: DietaryFilter,
        override val spokenReply: String
    ) : AppVoiceAction

    data class ToggleFavorite(
        val recipe: RecipeWithCost,
        val wantFavorite: Boolean,
        override val spokenReply: String
    ) : AppVoiceAction

    data class SpeakAnswer(
        override val spokenReply: String,
        val highlightRecipe: RecipeWithCost? = null
    ) : AppVoiceAction

    data class GoBack(
        override val spokenReply: String
    ) : AppVoiceAction

    data class StopListening(
        override val spokenReply: String
    ) : AppVoiceAction

    data object StopSpeaking : AppVoiceAction {
        override val spokenReply: String = ""
    }
}

/**
 * Uygulamanın tamamını dokunmadan Türkçe sesle yönetmeyi, tarif bulmayı,
 * 20 süpermarket (9 ulusal + 11 bölgesel) ürün/fiyat/marka ve kalori/protein sorularını yanıtlamayı sağlayan saf Kotlin motoru.
 */
object AppVoiceAssistantEngine {

    private val SHORT_FOOD_TOKENS = setOf("un", "et", "su")

    private val STOP_WORDS = setOf(
        "bir", "bu", "su", "o", "ve", "ile", "icin", "de", "da", "mi", "mu", "ne", "nasil",
        "kac", "tl", "lira", "fiyat", "fiyati", "fiyatlari", "ucuz", "en", "hangi", "market",
        "markette", "marketten", "nerede", "tarif", "tarifi", "tarifini", "tarifler", "tarifleri",
        "ac", "goster", "bak", "oku", "soyle", "oner", "getir", "git", "var", "mi", "bana",
        "benim", "olan", "yemek", "yapabilirim", "yapilir", "kadar", "marka", "markasi"
    )

    fun resolve(
        candidates: List<String>,
        ctx: VoiceAssistantContext
    ): AppVoiceAction? {
        for (raw in candidates) {
            val action = resolveSingle(raw, ctx)
            if (action != null) return action
        }
        return null
    }

    fun resolveSingle(
        rawTranscript: String,
        ctx: VoiceAssistantContext
    ): AppVoiceAction? {
        val folded = foldClean(rawTranscript)
        if (folded.isBlank()) return null
        val tokens = folded.split(" ").filter { it.isNotBlank() }

        // 1. Dinlemeyi kapat / Konuşmayı durdur
        if (containsAny(folded, "dinlemeyi kapat", "asistani kapat", "mikrofonu kapat", "sessiz mod", "dinleme kapat")) {
            return AppVoiceAction.StopListening("Sesli asistan kapatıldı. İstediğin zaman tekrar açabilirsin.")
        }
        if (tokens.size <= 2 && tokens.any { it in setOf("durdur", "sus", "bekle", "dur", "duraklat") }) {
            return AppVoiceAction.StopSpeaking
        }

        // 2. Geri dön
        if (containsAny(folded, "geri don", "onceki ekran", "geri git") || folded == "geri") {
            return AppVoiceAction.GoBack("Önceki ekrana dönüldü.")
        }

        // 2b. Şehir / Bölge değiştirme ("Bursa'da yaşıyorum", "Şehrimi Ankara yap", "İstanbul'a geç")
        val spokenCity = CityMarketCatalog.detectCityInSpeech(folded)
        val isCitySetOnly = spokenCity != null && containsAny(
            folded,
            "sehrimi", "sehri", "ilimi", "bolgem", "konumumu", "yasiyorum", "yasamaktayim",
            "dayim", "deyim", "gec", "sec", "degistir", "yap"
        )
        val mentionedProductsEarly = findAllMentionedProducts(folded, tokens, ctx.prices)
        if (isCitySetOnly && mentionedProductsEarly.isEmpty() && !containsAny(folded, "fiyat", "ucuz", "almak", "alacagim", "tarif")) {
            val activeList = CityMarketCatalog.marketsForCity(spokenCity)
            return AppVoiceAction.ChangeCity(
                city = spokenCity,
                spokenReply = "Şehrin $spokenCity olarak ayarlandı. $spokenCity için ${activeList.size} aktif süpermarket karşılaştırılıyor: ${activeList.joinToString(", ") { it.label }}."
            )
        }

        val effectiveCity = spokenCity ?: ctx.selectedCity
        val effectiveMarkets = CityMarketCatalog.marketsForCity(effectiveCity)

        val focusRecipe = findMentionedRecipe(folded, tokens, ctx.recipes)
            ?: ctx.activeRecipe
            ?: ctx.lastSuggestedRecipe

        // 3. Sesli adım adım rehberi başlat
        if (containsAny(
                folded,
                "sesli rehberi baslat", "sesli rehberi ac", "sesli rehber",
                "tarife basla", "pisirmeye basla", "adim adim oku", "tarifi sesli oku", "tarifi oku"
            )
        ) {
            val target = focusRecipe
            return if (target != null) {
                AppVoiceAction.StartGuidedCooking(
                    recipe = target,
                    spokenReply = "${target.recipe.title} için adım adım sesli rehber başlatılıyor."
                )
            } else {
                AppVoiceAction.SpeakAnswer("Hangi tarifi sesli okumamı istersin? Örneğin ton balıklı tarif aç diyebilirsin.")
            }
        }

        // 4. Malzemeleri oku
        if (containsAny(folded, "malzemeleri oku", "malzeme listesi", "neler lazim", "icindekiler", "hangi malzemeler")) {
            val target = focusRecipe
            return if (target != null) {
                AppVoiceAction.SpeakAnswer(
                    spokenReply = RecipeNarrator.buildIngredientsAnnouncement(target.recipe),
                    highlightRecipe = target
                )
            } else {
                AppVoiceAction.SpeakAnswer("Malzemelerini okumam için önce bir tarif açabilir veya tarif adını söyleyebilirsin.")
            }
        }

        // 4b. Sonraki tarife geç ("Bir sonraki tarife geç", "Sonraki tarif")
        if (containsAny(folded, "bir sonraki tarife gec", "sonraki tarife gec", "sonraki tarif", "diger tarife gec")) {
            val pool = ctx.recipes
            if (pool.isNotEmpty()) {
                val currentIdx = focusRecipe?.let { cur -> pool.indexOfFirst { it.recipe.id == cur.recipe.id } } ?: -1
                val nextRecipe = pool[(currentIdx + 1).coerceAtLeast(0) % pool.size]
                return AppVoiceAction.OpenRecipe(
                    recipe = nextRecipe,
                    startGuideImmediately = false,
                    spokenReply = "Sonraki tarife geçildi: ${nextRecipe.recipe.title}."
                )
            }
        }

        // 4c. Alerjen / Beslenme filtreleri ("Glutensiz tarifleri filtrele", "Sütsüz tarifleri göster")
        if (containsAny(folded, "glutensiz", "gluten icermeyen")) {
            return AppVoiceAction.ApplyDietaryFilter(
                filter = DietaryFilter.GLUTEN_FREE,
                spokenReply = "Keşfet ekranında doğrulanmış glutensiz tarifler filtrelendi."
            )
        }
        if (containsAny(folded, "sutsuz", "laktozsuz", "sut icermeyen")) {
            return AppVoiceAction.ApplyDietaryFilter(
                filter = DietaryFilter.DAIRY_FREE,
                spokenReply = "Süt ve laktoz içermeyen tarifler filtrelendi."
            )
        }
        if (containsAny(folded, "kuruyemissiz", "fistiksiz", "kuruyemis icermeyen")) {
            return AppVoiceAction.ApplyDietaryFilter(
                filter = DietaryFilter.NUT_FREE,
                spokenReply = "Kuruyemiş ve fıstık içermeyen tarifler filtrelendi."
            )
        }

        // 5. Alışveriş listesine ürün veya tarif ekle ("Alışveriş listeme süt ekle", "Sepete ekle")
        if (containsAny(folded, "alisveris listesine", "alisveris listeme", "sepete", "listeye", "listeme") &&
            containsAny(folded, "ekle", "koy")
        ) {
            val directProducts = findAllMentionedProducts(folded, tokens, ctx.prices)
            if (directProducts.isNotEmpty()) {
                val names = directProducts.joinToString(", ") { it.name }
                return AppVoiceAction.AddProductsToShoppingList(
                    products = directProducts,
                    spokenReply = "$names alışveriş listene eklendi."
                )
            }
            val target = focusRecipe
            return if (target != null) {
                AppVoiceAction.AddToShoppingList(
                    recipe = target,
                    spokenReply = "${target.recipe.title} malzemeleri alışveriş listene eklendi."
                )
            } else {
                AppVoiceAction.SpeakAnswer("Listeye eklemem için ürün adını söyleyebilir veya bir tarif seçebilirsin. Örneğin alışveriş listeme süt ekle diyebilirsin.")
            }
        }

        if (containsAny(folded, "alisveris listemde ne var", "sepetimde ne var", "sepetim kac lira", "listemde neler var", "sepet tutari")) {
            return buildShoppingBasketAnswer(ctx)
        }

        // 6. Favorilere ekle / çıkar
        if (containsAny(folded, "favoriden cikar", "favorilerden cikar", "favorilerden kaldir")) {
            val target = focusRecipe
            return if (target != null) {
                AppVoiceAction.ToggleFavorite(
                    recipe = target,
                    wantFavorite = false,
                    spokenReply = "${target.recipe.title} favorilerden çıkarıldı."
                )
            } else {
                AppVoiceAction.SpeakAnswer("Favoriden çıkarmak için önce bir tarif açmalısın.")
            }
        }
        if (containsAny(folded, "favorilere ekle", "favoriye ekle", "favorime ekle", "tarifi begen") ||
            tokens.any { it == "favorile" }
        ) {
            val target = focusRecipe
            return if (target != null) {
                AppVoiceAction.ToggleFavorite(
                    recipe = target,
                    wantFavorite = true,
                    spokenReply = "${target.recipe.title} favorilerine eklendi."
                )
            } else {
                AppVoiceAction.SpeakAnswer("Favorilere eklemek için önce bir tarif açmalısın.")
            }
        }

        // 7. Çoklu Ürün Alışveriş Sepeti & Şehre Özel Süpermarket Karşılaştırması
        // Örn: "Bursa'da yaşıyorum menemen için süt domates yumurta biber alacağım en ucuz nerede?"
        val mentionedMarket = detectMarket(folded, tokens)
        val wantsProductInfo = containsAny(
            folded,
            "hakkinda bilgi", "bilgi ver", "nasil saklanir", "nasil tuketilir",
            "tuketimi", "yapimi", "markasi ne", "hangi marka", "ozelligi"
        )
        val isPriceOrMarketQuery = mentionedMarket != null || wantsProductInfo || containsAny(
            folded,
            "kac lira", "kac tl", "kac para", "kaca", "ne kadar", "eder", "fiyat",
            "en ucuz", "hangi market", "nerede ucuz", "nerde ucuz", "nerede satilir",
            "nerde satilir", "satiliyor", "marka", "maliyet", "tutar", "ucret",
            "almak istiyorum", "alacagim", "nereden alayim", "nerden alayim", "tek market", "sepet"
        )
        val isRecipeCostIntent = containsAny(folded, "bu tarif", "tarif kac", "tarifin fiyati", "tarif maliyeti", "yemegin maliyeti")

        if (mentionedProductsEarly.size >= 2 && (isPriceOrMarketQuery || containsAny(folded, "icin", "lazim", "almak", "alacagim", "listele"))) {
            return AppVoiceAction.SpeakAnswer(
                spokenReply = buildMultiProductBasketAnswer(
                    products = mentionedProductsEarly,
                    city = effectiveCity,
                    allowedMarkets = effectiveMarkets
                )
            )
        }

        // 7b. Tekil Ürün & Şehre Özel Süpermarket Fiyat / Marka / Bilgi Soruları
        if (isPriceOrMarketQuery && !isRecipeCostIntent) {
            if (ctx.prices.isEmpty()) {
                return AppVoiceAction.SpeakAnswer("Market fiyatları şu an yükleniyor, birkaç saniye sonra tekrar sorabilirsin.")
            }
            val matchedProduct = mentionedProductsEarly.firstOrNull() ?: findMentionedProduct(folded, tokens, ctx.prices)
            if (matchedProduct != null) {
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = buildProductPriceAnswer(
                        product = matchedProduct,
                        requestedMarket = mentionedMarket,
                        city = effectiveCity,
                        allowedMarkets = effectiveMarkets,
                        includeKnowledge = wantsProductInfo
                    )
                )
            }
            // Kullanıcı "peynir kaç lira" gibi genel bir ürün ailesi sorduysa ilk uyuşan peynirleri özetle
            if (tokens.any { it.startsWith("peynir") }) {
                val cheeses = ctx.prices.filter { foldClean(it.name).contains("peynir") }.take(3)
                if (cheeses.isNotEmpty()) {
                    return AppVoiceAction.SpeakAnswer(
                        spokenReply = buildMultiProductBasketAnswer(
                            products = cheeses,
                            city = effectiveCity,
                            allowedMarkets = effectiveMarkets
                        )
                    )
                }
            }
        }

        // 8. Aktif/sorulan tarifin maliyeti veya market kıyaslaması
        if (isPriceOrMarketQuery && (isRecipeCostIntent || ctx.activeRecipe != null || findMentionedRecipe(folded, tokens, ctx.recipes) != null)) {
            val target = findMentionedRecipe(folded, tokens, ctx.recipes) ?: ctx.activeRecipe
            if (target != null && !containsAny(folded, "alti", "ekonomik tarif", "ucuz tarif", "ucuz yemek")) {
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = buildRecipeCostAnswer(target, mentionedMarket),
                    highlightRecipe = target
                )
            }
        }

        // 9. Kalori / Protein / Makro / Süre / Ekipman sorusu
        val isExplicitOpenCommand = tokens.any { it in setOf("ac", "goster", "baslat", "pisir", "hazirla") } &&
            !containsAny(folded, "kac kalori", "kalorisi", "kac gram", "proteini", "kac dakika", "hazirlama suresi", "makro")
        if (!isExplicitOpenCommand &&
            containsAny(folded, "kac kalori", "kalorisi", "kalori", "protein", "kac dakika", "hazirlama suresi", "ekipman", "makro") &&
            !containsAny(folded, "sporcu tarif", "yuksek proteinli tarif", "proteinli tarif", "proteinli ne var", "oner")
        ) {
            val target = focusRecipe
            if (target != null) {
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = buildRecipeNutritionAnswer(target),
                    highlightRecipe = target
                )
            }
        }

        // 10. Elimdeki malzemelerle ne yapabilirim? (Pantry Q&A)
        if (containsAny(folded, "elimde", "dolabimda", "ile ne yapabilirim", "ile ne yapilir", "ne pisirebilirim")) {
            val pantryNames = extractPantryIngredients(folded, ctx.prices, ctx.recipes)
            if (pantryNames.isNotEmpty()) {
                val matches = RecipeTools.matchRecipesByPantry(ctx.recipes, pantryNames)
                if (matches.isNotEmpty()) {
                    val top = matches.take(3)
                    val summary = top.joinToString(", ") { m ->
                        "${m.item.recipe.title} yüzde ${m.matchPercent} uyumlu"
                    }
                    return AppVoiceAction.SpeakAnswer(
                        spokenReply = "Elindeki malzemelerle yapabileceğin en uygun tarifler: $summary. Birincisini açmam için tarifi aç diyebilirsin.",
                        highlightRecipe = top.first().item
                    )
                }
            }
        }

        // 11. Bütçe / Sporcu / Ekipman / Kategori önerileri
        val budgetLimit = extractBudgetLimitTl(folded)
        if (budgetLimit != null || containsAny(folded, "ekonomik tarif", "ucuz tarif", "ucuz yemek", "en ucuz tarif")) {
            val limit = budgetLimit ?: 120.0
            val filtered = ctx.recipes
                .filter { it.cost.marketTotals.cheapestSingleCheckoutTotalTl <= limit }
                .sortedBy { it.cost.marketTotals.cheapestSingleCheckoutTotalTl }
                .ifEmpty { ctx.recipes.sortedBy { it.cost.marketTotals.cheapestSingleCheckoutTotalTl } }
                .take(3)
            if (filtered.isNotEmpty()) {
                val listText = filtered.joinToString(", ") { item ->
                    "${item.recipe.title} ${formatTlSpoken(item.cost.marketTotals.cheapestSingleCheckoutTotalTl)}"
                }
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = "${limit.roundToInt()} lira civarı en ekonomik tarifler: $listText. Hangisini açmamı istersin?",
                    highlightRecipe = filtered.first()
                )
            }
        }

        if (containsAny(folded, "sporcu tarif", "yuksek protein", "proteinli tarif", "proteinli ne var", "sporcu yemek")) {
            val topProtein = ctx.recipes
                .filter { it.recipe.isSporcu || it.recipe.proteinGrams >= 20 }
                .sortedByDescending { it.recipe.proteinGrams }
                .take(3)
            if (topProtein.isNotEmpty()) {
                val listText = topProtein.joinToString(", ") { item ->
                    "${item.recipe.title} ${item.recipe.proteinGrams} gram protein"
                }
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = "Yüksek proteinli sporcu tarifleri: $listText. Açmamı istediğin tarifin adını söyleyebilirsin.",
                    highlightRecipe = topProtein.first()
                )
            }
        }

        // 11b. Ülke / Dünya Mutfağı bazlı sesli tarif önerisi (Türkiye + 12 dünya mutfağı)
        val requestedCuisine = when {
            containsAny(folded, "italyan", "italya") -> RecipeCuisine.ITALYA
            containsAny(folded, "meksika") -> RecipeCuisine.MEKSIKA
            containsAny(folded, "japon", "japonya") -> RecipeCuisine.JAPONYA
            containsAny(folded, "kore") -> RecipeCuisine.KORE
            containsAny(folded, "fransiz", "fransa") -> RecipeCuisine.FRANSA
            containsAny(folded, "ispanyol", "ispanya") -> RecipeCuisine.ISPANYA
            containsAny(folded, "yunan", "yunanistan") -> RecipeCuisine.YUNANISTAN
            containsAny(folded, "amerikan", "amerika") -> RecipeCuisine.AMERIKA
            containsAny(folded, "lubnan") -> RecipeCuisine.LUBNAN
            containsAny(folded, "ingiliz", "ingiltere") -> RecipeCuisine.INGILTERE
            containsAny(folded, "avustralya") -> RecipeCuisine.AVUSTRALYA
            containsAny(folded, "isvicre") -> RecipeCuisine.ISVICRE
            containsAny(folded, "turk mutfagi", "turkiye mutfagi") -> RecipeCuisine.TURKIYE
            else -> null
        }
        val hasExactRecipeTitleOpen = tokens.any { it in setOf("ac", "goster") } &&
            ctx.recipes.any { entry ->
                val tf = foldClean(entry.recipe.title)
                tf.isNotEmpty() && folded.contains(tf)
            }
        if (!hasExactRecipeTitleOpen && requestedCuisine != null && containsAny(folded, "tarif", "oner", "ne var", "yemek", "mutfak", "mutfag", "tatli", "kahvalti", "atistirmalik", "ac", "goster")) {
            val catFilter = when {
                containsAny(folded, "tatli", "kek", "pasta") -> RecipeCategory.KEK_TATLI
                containsAny(folded, "kahvalti") -> RecipeCategory.KAHVALTI
                containsAny(folded, "atistirmalik") -> RecipeCategory.ATISTIRMALIK
                else -> null
            }
            val matching = ctx.recipes
                .filter { RecipeCuisine.resolveFor(it.recipe) == requestedCuisine && (catFilter == null || it.recipe.category == catFilter) }
                .ifEmpty { ctx.recipes.filter { RecipeCuisine.resolveFor(it.recipe) == requestedCuisine } }
                .sortedBy { it.cost.marketTotals.cheapestSingleCheckoutTotalTl }
            if (matching.isNotEmpty()) {
                val top = matching.take(3)
                val listText = top.joinToString(", ") { it.recipe.title }
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = "${requestedCuisine.label} mutfağından ${matching.size} tarif buldum: $listText. Hangisini açayım?",
                    highlightRecipe = top.first()
                )
            }
        }

        val requestedEquip = when {
            containsAny(folded, "ocak", "tava", "tencere", "ev yemegi") -> EquipmentType.OCAK_TAVA
            containsAny(folded, "kettle", "su isitici") -> EquipmentType.KETTLE
            containsAny(folded, "mikrodalga") -> EquipmentType.MIKRODALGA_ORTAK_MUTFAK
            containsAny(folded, "pisirmesiz", "ekipmansiz", "ocaksiz") -> EquipmentType.PISIRMESIZ
            else -> null
        }
        if (requestedEquip != null && containsAny(folded, "tarif", "oner", "ne var", "ne yapabilirim", "yemek")) {
            val matching = ctx.recipes
                .filter { it.recipe.equipment == requestedEquip }
                .sortedBy { it.cost.marketTotals.cheapestSingleCheckoutTotalTl }
                .take(3)
            if (matching.isNotEmpty()) {
                val listText = matching.joinToString(", ") { it.recipe.title }
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = "${requestedEquip.label} ile hazırlayabileceğin pratik tarifler: $listText. Hangisini açayım?",
                    highlightRecipe = matching.first()
                )
            }
        }

        val requestedCategory = when {
            containsAny(folded, "tatli", "kek", "pasta", "dondurma") -> RecipeCategory.KEK_TATLI
            containsAny(folded, "kahvalti") -> RecipeCategory.KAHVALTI
            containsAny(folded, "atistirmalik") -> RecipeCategory.ATISTIRMALIK
            else -> null
        }
        if (requestedCategory != null && containsAny(folded, "oner", "tarifleri", "ne var", "goster", "listele")) {
            val matching = ctx.recipes
                .filter { it.recipe.category == requestedCategory }
                .sortedBy { it.cost.marketTotals.cheapestSingleCheckoutTotalTl }
                .take(3)
            if (matching.isNotEmpty()) {
                val listText = matching.joinToString(", ") { it.recipe.title }
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = "${requestedCategory.label} kategorisindeki önerilerim: $listText. İstediğinin adını söyleyip açabilirsin.",
                    highlightRecipe = matching.first()
                )
            }
        }

        // 12. Uygulama bilgisi / yardım soruları
        if (containsAny(folded, "hangi marketler", "kac market")) {
            val cityLabel = if (effectiveCity == CityMarketCatalog.ALL_TURKEY) {
                "Türkiye genelinde ${effectiveMarkets.size} süpermarket"
            } else {
                "$effectiveCity için ${effectiveMarkets.size} aktif süpermarket"
            }
            return AppVoiceAction.SpeakAnswer(
                "$cityLabel karşılaştırılıyor: ${effectiveMarkets.joinToString(", ") { it.label }}."
            )
        }
        if (containsAny(folded, "kac tarif var", "toplam tarif")) {
            return AppVoiceAction.SpeakAnswer(
                "Şu an yurt dostu ${ctx.recipes.size} tarif ve ${ctx.prices.size} market ürünü kayıtlı. İstediğin tarifin adını veya ürün fiyatını sorabilirsin."
            )
        }
        if (containsAny(folded, "yardim", "ne sorabilirim", "neler yapabilirsin", "komutlar")) {
            return AppVoiceAction.SpeakAnswer(
                "Bana ton balıklı tarif aç, yumurta en ucuz hangi markette, elli lira altı tarif öner, sporcu tarifleri, alışveriş listesini aç veya sesli rehberi başlat diyebilirsin."
            )
        }

        // 13. Ekran Navigasyonu
        when {
            containsAny(folded, "alisveris listesi", "sepeti ac", "sepetimi ac", "alisveris sepeti") ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.DISCOVER_SHOPPING, "Alışveriş listen açıldı.")
            containsAny(folded, "elimdeki malzemeler", "dolabimdaki malzemeler", "kesfet ac", "kesfete git") || folded == "kesfet" ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.DISCOVER_PANTRY, "Keşfet ve elimdeki malzemeler açıldı.")
            containsAny(folded, "topluluk ac", "topluluga git", "ogrenci tarifleri") || folded == "topluluk" ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.DISCOVER_COMMUNITY, "Öğrenci topluluğu tarifleri açıldı.")
            containsAny(folded, "favorileri ac", "favorilerime git", "favorilerim") || folded == "favoriler" ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.FAVORITES, "Favori tariflerin açıldı.")
            containsAny(folded, "profili ac", "profile git", "ayarlar", "ses ayari") || folded == "profil" ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.PROFILE, "Profil ve ayarlar ekranı açıldı.")
            containsAny(folded, "tarif paylas", "yeni tarif ekle") ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.SHARE, "Tarif paylaşma ekranı açıldı.")
            containsAny(folded, "ana sayfaya git", "ana sayfayi ac", "ana sayfa", "tariflere don") ->
                return AppVoiceAction.NavigateTab(AppVoiceTab.HOME, "Ana sayfaya dönüldü.")
        }

        // 14. "Bunu aç / tarifi aç" (son önerilen tarifi aç)
        if (containsAny(folded, "bunu ac", "tarifi ac", "birincisini ac", "ilkini ac", "onu ac")) {
            val target = ctx.lastSuggestedRecipe ?: ctx.activeRecipe
            if (target != null) {
                return AppVoiceAction.OpenRecipe(
                    recipe = target,
                    startGuideImmediately = false,
                    spokenReply = buildRecipeOpenSummary(target)
                )
            }
        }

        // 15. Doğrudan Tarif Adı ile Eşleştirme ve Açma
        val directRecipe = findMentionedRecipe(folded, tokens, ctx.recipes)
        if (directRecipe != null) {
            val startGuide = containsAny(folded, "sesli", "dinle", "rehber", "basla")
            return AppVoiceAction.OpenRecipe(
                recipe = directRecipe,
                startGuideImmediately = startGuide,
                spokenReply = if (startGuide) {
                    "${directRecipe.recipe.title} açılıyor ve adım adım sesli rehber başlatılıyor."
                } else {
                    buildRecipeOpenSummary(directRecipe)
                }
            )
        }

        // 16. Sadece ürün adı söylendiyse doğrudan şehre özel fiyat/market özeti ver
        val bareProduct = mentionedProductsEarly.firstOrNull() ?: findMentionedProduct(folded, tokens, ctx.prices)
        if (bareProduct != null) {
            return AppVoiceAction.SpeakAnswer(
                spokenReply = buildProductPriceAnswer(
                    product = bareProduct,
                    requestedMarket = mentionedMarket,
                    city = effectiveCity,
                    allowedMarkets = effectiveMarkets,
                    includeKnowledge = wantsProductInfo
                )
            )
        }

        // 17. Genel selamlama / "Beni duyuyor musun?"
        if (containsAny(folded, "merhaba", "selam", "hey", "oradamisin", "orada misin", "duyuyor musun", "sesimi")) {
            return AppVoiceAction.SpeakAnswer(
                "Evet, seni net duyuyorum! İstediğin ürünün fiyatını, market sıralamasını veya yurt dostu bir tarifi sorabilirsin."
            )
        }

        // 18. Katalogda olmayan bilinen bir tarif sorulduysa (ör. menemen, tost, makarna, omlet) yararlı yönlendirme ver
        if (containsAny(folded, "nasil yapilir", "tarifi", "tarif", "yapimi") && ctx.recipes.isNotEmpty()) {
            val suggestion = ctx.recipes
                .sortedBy { it.cost.marketTotals.cheapestSingleCheckoutTotalTl }
                .firstOrNull()
            val extra = suggestion?.let {
                " Örneğin yurtta kolayca yapabileceğin ${it.recipe.title} tarifini açmamı ister misin?"
            }.orEmpty()
            return AppVoiceAction.SpeakAnswer(
                spokenReply = "Bu tarif şu an yurt dostu 42 tarif listemizde yok; ocak gerektirmeyen alternatiflerimiz hazır.$extra",
                highlightRecipe = suggestion
            )
        }

        return null
    }

    private fun buildRecipeOpenSummary(item: RecipeWithCost): String {
        val r = item.recipe
        val bestMarket = item.cost.marketTotals.cheapestCheckoutMarket
        val bestCheckout = item.cost.marketTotals.cheapestSingleCheckoutTotalTl
        return "${r.title} açıldı. Hazırlama süresi ${r.prepMinutes} dakika, porsiyon başına ${item.cost.perPortionKcal} kalori ve ${r.proteinGrams} gram protein. En ucuz ${bestMarket.label} kasa toplamı ${formatTlSpoken(bestCheckout)}. İstersen sesli rehberi başlat veya malzemeleri oku diyebilirsin."
    }

    private fun buildRecipeCostAnswer(item: RecipeWithCost, market: MarketOption?): String {
        val totals = item.cost.marketTotals
        if (market != null && market != MarketOption.EN_UCUZ) {
            val checkout = totals.checkoutTotalFor(market)
            return "${item.recipe.title} için ${market.label} net kasa toplamı ${formatTlSpoken(checkout)}."
        }
        val bestMarket = totals.cheapestCheckoutMarket
        val bestCheckout = totals.cheapestSingleCheckoutTotalTl
        return "${item.recipe.title} en ucuz ${bestMarket.label} marketinde. Net kasa toplamı ${formatTlSpoken(bestCheckout)}."
    }

    private fun buildRecipeNutritionAnswer(item: RecipeWithCost): String {
        val r = item.recipe
        val macros = RecipeTools.estimateMacros(r, item.cost.perPortionKcal)
        return "${r.title}, ${r.equipment.label} ile ${r.prepMinutes} dakikada hazırlanır. Porsiyon başına ${item.cost.perPortionKcal} kalori, ${macros.proteinGrams} gram protein, yaklaşık ${macros.carbGrams} gram karbonhidrat ve ${macros.fatGrams} gram yağ içerir."
    }

    private fun buildMultiProductBasketAnswer(
        products: List<IngredientPrice>,
        city: String,
        allowedMarkets: List<MarketOption>
    ): String {
        val scoped = products.take(6)
        val cityPrefix = if (city == CityMarketCatalog.ALL_TURKEY) {
            "Türkiye geneli marketlerine göre"
        } else {
            "$city marketlerine göre"
        }

        // 1. Ürün ürün en ucuz market + gerçek marka + paket fiyatı
        val perItemLines = scoped.map { prod ->
            val chains = prod.activeChains().filter { it in allowedMarkets }.ifEmpty { prod.activeChains() }
            val best = chains.minByOrNull { prod.packagePriceFor(it) } ?: MarketOption.BIM
            val brand = prod.brandFor(best)
            val brandText = if (brand.isNotBlank()) " ($brand)" else ""
            "${prod.name} en ucuz ${best.label}'de$brandText ${formatTlSpoken(prod.packagePriceFor(best))}"
        }

        // 2. Tüm ürünleri tek marketten ve 2 marketten alma optimizasyonu
        val optimizable = scoped.map { prod ->
            val chains = prod.activeChains().filter { it in allowedMarkets }.ifEmpty { prod.activeChains() }
            BasketOptimizableItem(
                key = prod.name,
                name = prod.name,
                pricesByMarket = chains.associateWith { prod.packagePriceFor(it) },
                brandsByMarket = chains.associateWith { prod.brandFor(it) }
            )
        }

        val singleMarketRanking = allowedMarkets
            .filter { m -> optimizable.all { it.pricesByMarket.containsKey(m) } }
            .map { m -> m to optimizable.sumOf { it.pricesByMarket[m] ?: 0.0 } }
            .sortedBy { it.second }

        val plan = BasketOptimizer.optimize(
            items = optimizable,
            markets = allowedMarkets
        )

        val sb = StringBuilder()
        sb.append("$cityPrefix tek tek en ucuz ürünler: ${perItemLines.joinToString("; ")}.")
        if (plan != null) {
            sb.append(" Tek tek farklı marketlerden alırsan toplam ${formatTlSpoken(plan.allMixTotalTl)}.")
        }
        if (singleMarketRanking.isNotEmpty()) {
            val top3 = singleMarketRanking.take(3).mapIndexed { idx, (m, total) ->
                "${idx + 1}. ${m.label} ${formatTlSpoken(total)}"
            }.joinToString(", ")
            sb.append(" Hepsini tek marketten alacaksan en ucuz sıralama: $top3.")
        }
        if (plan != null && plan.isTwoMarketWorthIt && plan.bestTwoMarkets.size >= 2) {
            val pairName = plan.bestTwoMarkets.joinToString(" ve ") { it.label }
            sb.append(" En iyi 2 market kombinasyonu $pairName ile ${formatTlSpoken(plan.bestTwoTotalTl)} tutar, tek markete göre ${formatTlSpoken(plan.twoMarketSavingsTl)} tasarruf edersin.")
        }
        return sb.toString()
    }

    private fun buildProductPriceAnswer(
        product: IngredientPrice,
        requestedMarket: MarketOption?,
        city: String = CityMarketCatalog.ALL_TURKEY,
        allowedMarkets: List<MarketOption> = MarketOption.CHAINS,
        includeKnowledge: Boolean = false
    ): String {
        val chains = product.activeChains().filter { it in allowedMarkets }.ifEmpty { product.activeChains() }
        val ranked = chains.map { m ->
            Triple(m, product.packagePriceFor(m), product.brandFor(m))
        }.sortedBy { it.second }

        val cityTag = if (city == CityMarketCatalog.ALL_TURKEY) "" else "$city için "
        val best = ranked.firstOrNull() ?: return "${product.name} için güncel market fiyatı bulunamadı."

        val baseAnswer = if (requestedMarket != null && requestedMarket != MarketOption.EN_UCUZ) {
            val exact = ranked.firstOrNull { it.first == requestedMarket }
                ?: product.activeChains().firstOrNull { it == requestedMarket }?.let {
                    Triple(it, product.packagePriceFor(it), product.brandFor(it))
                }
            if (exact != null) {
                val brandPart = if (exact.third.isNotBlank()) "${exact.third} markasıyla " else ""
                val comparePart = if (best.first != requestedMarket && best.second + 0.05 < exact.second) {
                    val bestBrand = if (best.third.isNotBlank()) "${best.third} " else ""
                    " $cityTag en ucuz ise ${best.first.label} marketinde ${bestBrand}${formatTlSpoken(best.second)}."
                } else {
                    " Şu an en ucuz seçenek bu."
                }
                "${product.name} (${product.resolvedPackageLabel()}) ${requestedMarket.label} marketinde ${brandPart}${formatTlSpoken(exact.second)}.$comparePart"
            } else {
                ""
            }
        } else {
            ""
        }

        val priceSummary = baseAnswer.ifBlank {
            val top3Text = ranked.take(3).mapIndexed { index, (market, price, brand) ->
                val rankWord = when (index) {
                    0 -> "1. en ucuz"
                    1 -> "2."
                    else -> "3."
                }
                val brandPart = if (brand.isNotBlank()) "$brand markasıyla " else ""
                "$rankWord ${market.label} marketinde ${brandPart}${formatTlSpoken(price)}"
            }.joinToString("; ")
            "${cityTag}${product.name} (${product.resolvedPackageLabel()}) sıralaması: $top3Text."
        }

        return if (includeKnowledge) {
            val guide = ProductKnowledgeCatalog.buildFullProductBrief(product, best.first, best.third)
            "$priceSummary $guide"
        } else {
            priceSummary
        }
    }

    private fun buildShoppingBasketAnswer(ctx: VoiceAssistantContext): AppVoiceAction {
        if (ctx.shoppingItemNames.isEmpty()) {
            return AppVoiceAction.SpeakAnswer("Alışveriş listen şu an boş. Bir tarif açıp alışveriş listesine ekle diyebilirsin.")
        }
        val preview = ctx.shoppingItemNames.take(5).joinToString(", ")
        val more = if (ctx.shoppingItemNames.size > 5) " ve ${ctx.shoppingItemNames.size - 5} ürün daha" else ""
        val totalPart = if (ctx.shoppingCheapestMarket != null && ctx.shoppingCheapestTotalTl != null) {
            " En ucuz ${ctx.shoppingCheapestMarket.label} toplamı ${formatTlSpoken(ctx.shoppingCheapestTotalTl)}."
        } else ""
        return AppVoiceAction.SpeakAnswer("Alışveriş listende ${ctx.shoppingItemNames.size} ürün var: $preview$more.$totalPart")
    }

    private fun detectMarket(folded: String, tokens: List<String>): MarketOption? {
        return when {
            tokens.any { it == "bim" || it.startsWith("bimde") || it.startsWith("bimden") || it.startsWith("bimin") } -> MarketOption.BIM
            tokens.any { it == "sok" || it.startsWith("sokta") || it.startsWith("soktan") || it.startsWith("sokun") } -> MarketOption.SOK
            folded.contains("a101") || folded.contains("a 101") || folded.contains("yuz bir") -> MarketOption.A101
            folded.contains("migros") -> MarketOption.MIGROS
            folded.contains("carrefour") || folded.contains("karfur") -> MarketOption.CARREFOURSA
            folded.contains("tarim kredi") || folded.contains("koop") -> MarketOption.TARIM_KREDI
            folded.contains("metro") -> MarketOption.METRO
            tokens.any { it == "file" || it.startsWith("filede") || it.startsWith("fileden") } -> MarketOption.FILE
            folded.contains("hakmar") -> MarketOption.HAKMAR
            folded.contains("furpa") -> MarketOption.FURPA
            folded.contains("ozdilek") -> MarketOption.OZDILEK
            folded.contains("mugi") -> MarketOption.MUGI
            folded.contains("yunus") -> MarketOption.YUNUS
            tokens.any { it == "onur" || it.startsWith("onurda") || it.startsWith("onurdan") } -> MarketOption.ONUR
            folded.contains("kim market") || tokens.any { it == "kimde" || it == "kimden" } -> MarketOption.KIM
            folded.contains("happy") -> MarketOption.HAPPY_CENTER
            folded.contains("pehlivan") -> MarketOption.PEHLIVANOGLU
            folded.contains("groseri") -> MarketOption.GROSERI
            folded.contains("cagdas") -> MarketOption.CAGDAS
            folded.contains("mopas") -> MarketOption.MOPAS
            else -> null
        }
    }

    private fun findAllMentionedProducts(
        folded: String,
        tokens: List<String>,
        prices: List<IngredientPrice>
    ): List<IngredientPrice> {
        val meaningful = tokens.filter { (it.length >= 3 || it in SHORT_FOOD_TOKENS) && it !in STOP_WORDS }
        if (meaningful.isEmpty()) return emptyList()
        val stemmedUserTokens = tokens.map { normalizeTurkishStem(it) }

        val matches = mutableListOf<Pair<Int, IngredientPrice>>()
        for (item in prices) {
            val pFolded = foldClean(item.name)
            if (pFolded.isBlank()) continue
            val directIdx = if (pFolded.length <= 2) {
                if (tokens.any { it == pFolded }) tokens.indexOfFirst { it == pFolded } * 10 else -1
            } else {
                folded.indexOf(pFolded)
            }
            if (directIdx >= 0) {
                matches.add(directIdx to item)
                continue
            }
            val pTokens = pFolded.split(" ").filter { it.length >= 3 }
            // Kısa tek kelimelik ürünler ("sut", "muz", "bal", "un") ve özel bileşikler ("biber" -> "yesil biber")
            val primaryToken = pTokens.lastOrNull() ?: continue
            val primaryStem = normalizeTurkishStem(primaryToken)
            val tokenMatchIdx = stemmedUserTokens.indexOfFirst { ut ->
                val rawUt = tokens.getOrElse(stemmedUserTokens.indexOf(ut)) { ut }
                rawUt == primaryToken || ut == primaryStem ||
                    (primaryStem.length >= 4 && ut.startsWith(primaryStem)) ||
                    (pTokens.size == 1 && ut.startsWith(primaryStem) && ut.length <= primaryStem.length + 3)
            }
            if (tokenMatchIdx >= 0 && (pTokens.size == 1 || primaryToken in setOf("biber", "yumurta", "peynir", "yulaf", "bulgur", "nohut", "fasulye", "mercimek", "misir", "ton"))) {
                // "süzme yoğurt" vs "yoğurt" veya "beyaz peynir" vs "kaşar peyniri" çakışmasını önle
                if (primaryToken == "peynir" && !folded.contains(normalizeTurkishStem(pTokens.first()))) continue
                if (primaryToken == "yogurt" && pTokens.size > 1 && !folded.contains(normalizeTurkishStem(pTokens.first()))) continue
                matches.add((tokenMatchIdx * 10) to item)
            }
        }
        return matches
            .sortedBy { it.first }
            .map { it.second }
            .distinctBy { it.name }
    }

    private fun findMentionedProduct(
        folded: String,
        tokens: List<String>,
        prices: List<IngredientPrice>
    ): IngredientPrice? {
        val meaningful = tokens.filter { (it.length >= 3 || it in SHORT_FOOD_TOKENS) && it !in STOP_WORDS }
        if (meaningful.isEmpty()) return null

        var bestItem: IngredientPrice? = null
        var bestScore = 0
        for (item in prices) {
            val pFolded = foldClean(item.name)
            if (pFolded.isBlank()) continue
            var score = 0
            if (pFolded.length <= 2) {
                if (meaningful.any { it == pFolded }) {
                    score += 100 + pFolded.length
                }
            } else if (folded.contains(pFolded)) {
                score += 100 + pFolded.length
            } else {
                val pTokens = pFolded.split(" ").filter { it.length >= 3 }
                var matchedCount = 0
                for (pt in pTokens) {
                    val pStem = normalizeTurkishStem(pt)
                    if (meaningful.any { rawUt ->
                            val uStem = normalizeTurkishStem(rawUt)
                            rawUt == pt || uStem == pStem ||
                                (pStem.length >= 4 && uStem.startsWith(pStem)) ||
                                (uStem.length >= 4 && pStem.startsWith(uStem))
                        }
                    ) {
                        matchedCount += 1
                    }
                }
                if (matchedCount > 0) {
                    score += matchedCount * 35
                    if (matchedCount == pTokens.size) score += 45
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestItem = item
            }
        }
        return if (bestScore >= 35) bestItem else null
    }

    private fun findMentionedRecipe(
        folded: String,
        tokens: List<String>,
        recipes: List<RecipeWithCost>
    ): RecipeWithCost? {
        val meaningful = tokens.filter { it.length >= 3 && it !in STOP_WORDS }
        if (meaningful.isEmpty()) return null

        var bestItem: RecipeWithCost? = null
        var bestScore = 0
        for (entry in recipes) {
            val titleFolded = foldClean(entry.recipe.title)
            val titleTokens = titleFolded.split(" ").filter { it.length >= 3 && it !in STOP_WORDS }
            var score = 0
            if (titleFolded.isNotEmpty() && folded.contains(titleFolded)) {
                // Birebir başlık eşleşmesi daima kısmi kelime eşleşmelerinin üstünde tutulur
                score += 10_000 + titleFolded.length * 10
            } else {
                var titleHits = 0
                for (tt in titleTokens) {
                    if (meaningful.any { ut ->
                            ut == tt || (tt.length >= 4 && ut.startsWith(tt)) || (ut.length >= 4 && tt.startsWith(ut))
                        }
                    ) {
                        titleHits += 1
                    }
                }
                if (titleHits > 0) {
                    val coverageBonus = if (titleTokens.isNotEmpty()) (titleHits * 100) / titleTokens.size else 0
                    score += titleHits * 42 + coverageBonus
                    if (titleHits >= 2) score += 25
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestItem = entry
            }
        }
        return if (bestScore >= 42) bestItem else null
    }

    private fun extractPantryIngredients(
        folded: String,
        prices: List<IngredientPrice>,
        recipes: List<RecipeWithCost>
    ): Set<String> {
        val knownNames = buildSet {
            prices.forEach { add(it.name) }
            recipes.forEach { r -> r.recipe.ingredients.forEach { add(it.name) } }
        }
        val tokens = folded.split(" ").filter { it.length >= 3 && it !in STOP_WORDS }
        val matched = mutableSetOf<String>()
        for (name in knownNames) {
            val nf = foldClean(name)
            if (folded.contains(nf)) {
                matched.add(name)
                continue
            }
            val nTokens = nf.split(" ").filter { it.length >= 4 }
            if (nTokens.isNotEmpty() && nTokens.any { nt -> tokens.any { ut -> ut == nt || ut.startsWith(nt) } }) {
                matched.add(name)
            }
        }
        return matched
    }

    private fun extractBudgetLimitTl(folded: String): Double? {
        val normalizedNumberText = folded
            .replace(Regex("""\b(\d{1,2})\s+(\d{3})\b"""), "$1$2")
            .replace(Regex("""(\d)\.(\d{3})"""), "$1$2")
        Regex("""(\d{2,5})\s*(tl|lira)""").find(normalizedNumberText)?.let { m ->
            return m.groupValues[1].toDoubleOrNull()
        }
        return when {
            containsAny(folded, "yedi yuz elli lira", "yedi yuz elli tl", "yediyuzelli lira", "yediyuzelli tl") -> 750.0
            containsAny(folded, "bin lira", "bin tl") -> 1000.0
            containsAny(folded, "yedi yuz lira", "yedi yuz tl") -> 700.0
            containsAny(folded, "bes yuz lira", "bes yuz tl", "besyuz lira", "besyuz tl") -> 500.0
            containsAny(folded, "dort yuz lira", "dort yuz tl") -> 400.0
            containsAny(folded, "uc yuz lira", "uc yuz tl") -> 300.0
            containsAny(folded, "iki yuz lira", "iki yuz tl") -> 200.0
            containsAny(folded, "yuz elli lira", "yuz elli tl") -> 150.0
            containsAny(folded, "yuz lira", "yuz tl") -> 100.0
            containsAny(folded, "yetmis bes lira", "yetmis bes tl") -> 75.0
            containsAny(folded, "elli lira", "elli tl") -> 50.0
            else -> null
        }
    }

    fun formatTlSpoken(amount: Double): String {
        val roundedCents = (amount * 100.0).roundToInt().coerceAtLeast(0)
        val lira = roundedCents / 100
        val kurus = roundedCents % 100
        return if (kurus == 0) {
            "$lira lira"
        } else {
            "$lira lira $kurus kuruş"
        }
    }

    private fun containsAny(folded: String, vararg phrases: String): Boolean =
        phrases.any { phrase -> folded.contains(phrase) }

    /**
     * Türkçe ünsüz yumuşaması ve belirtme/tamlayan eklerini sadeleştirir:
     * "yogurdun" -> "yogurt", "ekmegin" -> "ekmek", "simidin" -> "simit",
     * "nohudun" -> "nohut", "baligin" -> "balik", "cilegin" -> "cilek", "sutun" -> "sut".
     */
    private fun normalizeTurkishStem(word: String): String {
        val w = word.trim()
        if (w.length < 3) return w
        return when {
            w.startsWith("yogurd") -> "yogurt"
            w.startsWith("ekmeg") -> "ekmek"
            w.startsWith("simid") -> "simit"
            w.startsWith("nohud") -> "nohut"
            w.startsWith("balig") -> "balik"
            w.startsWith("cileg") -> "cilek"
            w.startsWith("tavug") -> "tavuk"
            w.startsWith("peynir") -> "peynir"
            w.startsWith("sutun") || w.startsWith("sutu") || w.startsWith("sude") || w.startsWith("sutte") -> "sut"
            w.startsWith("yumurt") -> "yumurta"
            w.startsWith("kasar") -> "kasar"
            w.startsWith("biber") -> "biber"
            w.startsWith("domates") -> "domates"
            w.startsWith("salatalig") -> "salatalik"
            w.startsWith("zeytin") -> "zeytin"
            w.startsWith("sucug") -> "sucuk"
            w.startsWith("yulaf") -> "yulaf"
            w.startsWith("ayran") -> "ayran"
            else -> w
        }
    }

    private fun foldClean(raw: String): String =
        TurkishText.foldForSearch(raw)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
