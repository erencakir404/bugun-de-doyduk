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
    val activeRecipe: RecipeWithCost? = null,
    val lastSuggestedRecipe: RecipeWithCost? = null,
    val shoppingItemNames: List<String> = emptyList(),
    val shoppingCheapestMarket: MarketOption? = null,
    val shoppingCheapestTotalTl: Double? = null
)

sealed interface AppVoiceAction {
    val spokenReply: String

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
 * 7 süpermarket ürün/fiyat/marka ve kalori/protein sorularını yanıtlamayı sağlayan saf Kotlin motoru.
 */
object AppVoiceAssistantEngine {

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

        // 5. Alışveriş listesine ekle / sepet sorusu
        if (containsAny(folded, "alisveris listesine ekle", "alisveris listeme ekle", "sepete ekle", "listeye ekle", "listeme ekle")) {
            val target = focusRecipe
            return if (target != null) {
                AppVoiceAction.AddToShoppingList(
                    recipe = target,
                    spokenReply = "${target.recipe.title} malzemeleri alışveriş listene eklendi."
                )
            } else {
                AppVoiceAction.SpeakAnswer("Listeye eklemem için önce bir tarif seçmelisin.")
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

        // 7. Ürün & 7 Süpermarket Fiyat / Marka Soruları (66 ürün × 7 market)
        val mentionedMarket = detectMarket(folded, tokens)
        val isPriceOrMarketQuery = mentionedMarket != null || containsAny(
            folded,
            "kac lira", "kac tl", "ne kadar", "fiyat", "en ucuz", "hangi market",
            "nerede ucuz", "marka", "maliyet", "tutar", "ucret"
        )
        val isRecipeCostIntent = containsAny(folded, "bu tarif", "tarif kac", "tarifin fiyati", "tarif maliyeti", "yemegin maliyeti")

        if (isPriceOrMarketQuery && !isRecipeCostIntent) {
            val matchedProduct = findMentionedProduct(folded, tokens, ctx.prices)
            if (matchedProduct != null) {
                return AppVoiceAction.SpeakAnswer(
                    spokenReply = buildProductPriceAnswer(matchedProduct, mentionedMarket)
                )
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
        if (containsAny(folded, "kac kalori", "kalorisi", "kalori", "protein", "kac dakika", "hazirlama suresi", "ekipman", "makro") &&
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

        val requestedEquip = when {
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
            return AppVoiceAction.SpeakAnswer(
                "Uygulamada yedi süpermarket karşılaştırılıyor: BİM, ŞOK, A101, Migros, Metro, Furpa ve Mugi."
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

        // 16. Sadece ürün adı söylendiyse doğrudan fiyat/market özeti ver
        val bareProduct = findMentionedProduct(folded, tokens, ctx.prices)
        if (bareProduct != null) {
            return AppVoiceAction.SpeakAnswer(
                spokenReply = buildProductPriceAnswer(bareProduct, mentionedMarket)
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
            val used = totals.totalFor(market)
            return "${item.recipe.title} için ${market.label} kasa toplamı ${formatTlSpoken(checkout)}, tarifte kullanılan miktarın maliyeti yaklaşık ${formatTlSpoken(used)}."
        }
        val bestMarket = totals.cheapestCheckoutMarket
        val bestCheckout = totals.cheapestSingleCheckoutTotalTl
        val usedCost = item.cost.totalCostTl
        return "${item.recipe.title} en ucuz ${bestMarket.label} marketinde. Tam paket kasa toplamı ${formatTlSpoken(bestCheckout)}, sadece tarifte kullanılan miktarın maliyeti yaklaşık ${formatTlSpoken(usedCost)}."
    }

    private fun buildRecipeNutritionAnswer(item: RecipeWithCost): String {
        val r = item.recipe
        val macros = RecipeTools.estimateMacros(r, item.cost.perPortionKcal)
        return "${r.title}, ${r.equipment.label} ile ${r.prepMinutes} dakikada hazırlanır. Porsiyon başına ${item.cost.perPortionKcal} kalori, ${macros.proteinGrams} gram protein, yaklaşık ${macros.carbGrams} gram karbonhidrat ve ${macros.fatGrams} gram yağ içerir."
    }

    private fun buildProductPriceAnswer(product: IngredientPrice, requestedMarket: MarketOption?): String {
        val chains = product.activeChains()
        val ranked = chains.map { m ->
            Triple(m, product.packagePriceFor(m), product.brandFor(m))
        }.sortedBy { it.second }

        if (requestedMarket != null && requestedMarket != MarketOption.EN_UCUZ) {
            val exact = ranked.firstOrNull { it.first == requestedMarket }
            val cheapest = ranked.firstOrNull()
            if (exact != null) {
                val brandPart = if (exact.third.isNotBlank()) "${exact.third} markasıyla " else ""
                val comparePart = if (cheapest != null && cheapest.first != requestedMarket && cheapest.second + 0.05 < exact.second) {
                    " En ucuz ise ${cheapest.first.label} marketinde ${formatTlSpoken(cheapest.second)}."
                } else {
                    " Şu an en ucuz seçenek bu."
                }
                return "${product.name} (${product.resolvedPackageLabel()}) ${requestedMarket.label} marketinde ${brandPart}${formatTlSpoken(exact.second)}.$comparePart"
            }
        }

        val best = ranked.firstOrNull() ?: return "${product.name} için güncel market fiyatı bulunamadı."
        val second = ranked.getOrNull(1)
        val bestBrand = if (best.third.isNotBlank()) "${best.third} markasıyla " else ""
        val secondPart = if (second != null) {
            val secBrand = if (second.third.isNotBlank()) "${second.third} " else ""
            " İkinci en ucuz ${second.first.label} marketinde ${secBrand}${formatTlSpoken(second.second)}."
        } else {
            ""
        }
        return "${product.name} (${product.resolvedPackageLabel()}) en ucuz ${best.first.label} marketinde ${bestBrand}${formatTlSpoken(best.second)}.$secondPart"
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
            folded.contains("metro") -> MarketOption.METRO
            folded.contains("furpa") -> MarketOption.FURPA
            folded.contains("mugi") -> MarketOption.MUGI
            else -> null
        }
    }

    private fun findMentionedProduct(
        folded: String,
        tokens: List<String>,
        prices: List<IngredientPrice>
    ): IngredientPrice? {
        val meaningful = tokens.filter { it.length >= 3 && it !in STOP_WORDS }
        if (meaningful.isEmpty()) return null

        var bestItem: IngredientPrice? = null
        var bestScore = 0
        for (item in prices) {
            val pFolded = foldClean(item.name)
            if (pFolded.isBlank()) continue
            var score = 0
            if (folded.contains(pFolded)) {
                score += 100 + pFolded.length
            } else {
                val pTokens = pFolded.split(" ").filter { it.length >= 3 }
                var matchedCount = 0
                for (pt in pTokens) {
                    if (meaningful.any { ut -> ut == pt || (pt.length >= 4 && ut.startsWith(pt)) || (ut.length >= 4 && pt.startsWith(ut)) }) {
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
            if (folded.contains(titleFolded)) {
                score += 150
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
                    score += titleHits * 42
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
        Regex("""(\d{2,4})\s*(tl|lira)""").find(folded)?.let { m ->
            return m.groupValues[1].toDoubleOrNull()
        }
        return when {
            containsAny(folded, "elli lira", "elli tl") -> 50.0
            containsAny(folded, "yuz lira", "yuz tl") -> 100.0
            containsAny(folded, "iki yuz lira", "iki yuz tl") -> 200.0
            containsAny(folded, "uc yuz lira", "uc yuz tl") -> 300.0
            containsAny(folded, "bes yuz lira", "bes yuz tl") -> 500.0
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

    private fun foldClean(raw: String): String =
        TurkishText.foldForSearch(raw)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
