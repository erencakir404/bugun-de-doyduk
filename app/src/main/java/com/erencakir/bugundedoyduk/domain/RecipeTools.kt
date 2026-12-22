package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import kotlin.math.roundToInt

data class MacroBreakdown(
    val proteinGrams: Int,
    val carbGrams: Int,
    val fatGrams: Int
)

data class RecipeGuidance(
    val tips: List<String>,
    val storageAdvice: String,
    val shelfLifeBadge: String
)

data class AllergenSafetySummary(
    val tags: List<String>,
    val cookingRiskNote: String,
    val requiresColdChain: Boolean = false,
    val isVerifiedGlutenFree: Boolean = false,
    val crossContaminationNote: String = ""
)

data class PantryMatchResult(
    val item: RecipeWithCost,
    val matchedIngredients: List<String>,
    val missingIngredients: List<String>,
    val matchPercent: Int,
    val missingCostTl: Double = 0.0
) {
    val missingCount: Int get() = missingIngredients.size
}

object RecipeTools {

    fun scaleRecipeForPortions(recipe: Recipe, targetPortions: Int): Recipe {
        val base = recipe.portions.coerceAtLeast(1)
        val safeTarget = targetPortions.coerceIn(1, 12)
        if (safeTarget == base) return recipe
        val ratio = safeTarget.toDouble() / base.toDouble()
        val scaledIngredients = recipe.ingredients.map { ing ->
            val raw = ing.amount * ratio
            val rounded = (raw * 10.0).roundToInt() / 10.0
            ing.copy(amount = rounded.coerceAtLeast(0.1))
        }
        return recipe.copy(
            portions = safeTarget,
            ingredients = scaledIngredients
        )
    }

    /**
     * Porsiyon kalorisi ve protein miktarına tutarlı karbonhidrat & yağ tahmini (4*P + 4*C + 9*F ≈ kcal).
     */
    fun estimateMacros(recipe: Recipe, perPortionKcal: Int): MacroBreakdown {
        val protein = recipe.proteinGrams.coerceAtLeast(1)
        val remainingKcal = (perPortionKcal - protein * 4).coerceAtLeast(40)
        val carbShare = when (recipe.category) {
            RecipeCategory.KEK_TATLI -> 0.62
            RecipeCategory.KAHVALTI -> 0.56
            RecipeCategory.ATISTIRMALIK -> 0.58
            RecipeCategory.YEMEK -> 0.52
        }
        val carbKcal = remainingKcal * carbShare
        val fatKcal = (remainingKcal - carbKcal).coerceAtLeast(18.0)
        return MacroBreakdown(
            proteinGrams = protein,
            carbGrams = (carbKcal / 4.0).roundToInt().coerceAtLeast(1),
            fatGrams = (fatKcal / 9.0).roundToInt().coerceAtLeast(1)
        )
    }

    /**
     * "Elimdeki malzemeyle ne yapabilirim?" — Tersine tarif önerisi.
     *
     * Öncelik sırası:
     * 1. Eksik malzeme sayısı en az olan tarifler önce (0 eksik → 1 eksik → 2 eksik …)
     * 2. Eşit eksik sayısında uyum yüzdesi yüksek olan önce
     * 3. Eksik malzemelerin toplam kasa maliyeti (missingCostTl) en düşük olan önce
     */
    fun matchRecipesByPantry(
        items: List<RecipeWithCost>,
        selectedIngredientNames: Set<String>
    ): List<PantryMatchResult> {
        if (selectedIngredientNames.isEmpty()) return emptyList()
        val normalizedPantry = selectedIngredientNames.map { TurkishText.foldForSearch(it) }.toSet()

        return items.mapNotNull { entry ->
            val total = entry.recipe.ingredients.size
            if (total == 0) return@mapNotNull null
            val matched = mutableListOf<String>()
            val missing = mutableListOf<String>()
            var missingCost = 0.0
            entry.recipe.ingredients.forEachIndexed { idx, ing ->
                val norm = TurkishText.foldForSearch(ing.name)
                if (norm in normalizedPantry) {
                    matched.add(ing.name)
                } else {
                    missing.add(ing.name)
                    val line = entry.cost.lines.getOrNull(idx)
                    missingCost += line?.checkoutCostFor(MarketOption.EN_UCUZ) ?: 0.0
                }
            }
            if (matched.isEmpty()) return@mapNotNull null
            val pct = ((matched.size * 100.0) / total).roundToInt().coerceIn(1, 100)
            PantryMatchResult(
                item = entry,
                matchedIngredients = matched,
                missingIngredients = missing,
                matchPercent = pct,
                missingCostTl = (missingCost * 100.0).roundToInt() / 100.0
            )
        }.sortedWith(
            compareBy<PantryMatchResult> { it.missingIngredients.size }
                .thenByDescending { it.matchPercent }
                .thenBy { it.missingCostTl }
                .thenBy { it.item.cost.marketTotals.cheapestSingleCheckoutTotalTl }
        )
    }

    const val SAFETY_TAG_PREFIX = "[Güvenlik:"

    val ALLERGEN_SAFETY_OPTIONS: List<String> = listOf(
        "Gluten",
        "Süt / Laktoz",
        "Yumurta",
        "Kuruyemiş / Fıstık",
        "Balık / Ton Balığı",
        "Soya / Susam",
        "Pişirmesiz Taze Tüketim",
        "Alerjen İçermez"
    )

    fun appendSafetyTagsToDescription(description: String, selectedTags: Set<String>): String {
        val clean = stripSafetyFooter(description).trim()
        if (selectedTags.isEmpty()) return clean
        val ordered = ALLERGEN_SAFETY_OPTIONS.filter { it in selectedTags }
            .ifEmpty { selectedTags.toList() }
        val tagBlock = "$SAFETY_TAG_PREFIX ${ordered.joinToString(", ")}]"
        return if (clean.isBlank()) tagBlock else "$clean\n$tagBlock"
    }

    fun stripSafetyFooter(description: String): String {
        val idx = description.indexOf(SAFETY_TAG_PREFIX)
        return if (idx >= 0) description.substring(0, idx).trimEnd() else description
    }

    fun parseExplicitSafetyTags(description: String): List<String> {
        val start = description.indexOf(SAFETY_TAG_PREFIX)
        if (start < 0) return emptyList()
        val end = description.indexOf(']', start)
        if (end < 0) return emptyList()
        return description.substring(start + SAFETY_TAG_PREFIX.length, end)
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /**
     * Tarifin ekipmanına, kategorisine ve malzemelerine göre KYK yurdu uyumlu
     * Püf Noktaları ve Ürün Saklama Şekli üretir.
     */
    fun buildTipsAndStorage(recipe: Recipe): RecipeGuidance {
        val ingText = recipe.ingredients.joinToString(" ") { TurkishText.foldForSearch(it.name) }
        val tips = mutableListOf<String>()

        when (recipe.equipment) {
            EquipmentType.PISIRMESIZ -> tips += "Malzemeleri doğramadan önce kağıt havluyla kurulamak sosun sulanmasını önler ve lezzeti belirginleştirir."
            EquipmentType.KETTLE -> tips += "Kettle suyunu kaynattıktan sonra 30 saniye bekleyip eklemek malzemelerin dağılmadan kıvam almasını sağlar."
            EquipmentType.MIKRODALGA_ORTAK_MUTFAK -> tips += "Mikrodalgada kabın ağzını delikli kapak veya peçete ile örtmek nemi korur ve sıçramayı önler."
            EquipmentType.OCAK_TAVA -> tips += "Tavayı orta ateşte önceden ısıtıp tereyağı/zeytinyağını yakmadan kavurmak malzemelerin derin aromasını ortaya çıkarır."
        }

        if ("yulaf" in ingText) {
            tips += "Yulafı en az 10–15 dakika sıvı içinde dinlendirirsen çok daha yumuşak ve kremamsı kıvam alırsın."
        }
        if ("ton baligi" in ingText || "ton" in ingText) {
            tips += "Ton balığının yağını/suyunu iyice süzüp birkaç damla limon eklemek kokuyu tamamen giderir."
        }
        if ("yogurt" in ingText || "labne" in ingText || "peynir" in ingText) {
            tips += "Tuz ve baharatları servis hemen öncesinde eklemek süt ürünlerinin sulanmasını engeller."
        }
        if (recipe.category == RecipeCategory.KEK_TATLI) {
            tips += "Tatlıyı tüketmeden önce 10 dakika serin ortamda dinlendirmek katmanların oturmasını ve kıvamın toplanmasını sağlar."
        } else if (recipe.isSporcu || recipe.proteinGrams >= 20) {
            tips += "Yüksek proteinli bu öğünü antrenmandan sonraki 45–60 dakika içinde su ile birlikte tüketmek toparlanmayı hızlandırır."
        }
        if (tips.size < 2) {
            tips += "Kuru baharatları (kekik, pul biber, karabiber) en son ekleyerek aromayı taze tutabilirsin."
        }

        val hasFishOrMeat = "ton" in ingText || "hindi" in ingText || "tavuk" in ingText || "salam" in ingText || "sucuk" in ingText
        val hasDairyOrEgg = "sut" in ingText || "yogurt" in ingText || "peynir" in ingText || "labne" in ingText || "ayran" in ingText || "yumurta" in ingText || "kefir" in ingText
        val hasFreshProduce = "domates" in ingText || "salatalik" in ingText || "muz" in ingText || "marul" in ingText || "avokado" in ingText

        val (storageAdvice, badge) = when {
            hasFishOrMeat -> {
                "Açılan konserve ton balığı veya şarküteri ürünleri oda sıcaklığında bekletilmemelidir. Buzdolabı yoksa hazırladıktan sonra en geç 2 saat içinde tüketin; ortak yurt dolabı varsa hava almayan kapta +4°C'de en fazla 24 saat saklayın." to "En geç 2 saat (oda) • 24 saat (+4°C)"
            }
            hasDairyOrEgg -> {
                "Süt, yoğurt, peynir ve haşlanmış yumurta içeren karışımlar oda sıcaklığında 2–3 saatten fazla bırakılmamalıdır. Artan süt/peynir paketlerinin ağzını mandalla sıkıca kapatıp ortak buzdolabında +4°C'de 2–3 gün saklayabilirsiniz." to "2–3 saat (oda) • 2–3 gün (+4°C)"
            }
            hasFreshProduce -> {
                "Doğranmış sebze/meyveler sulanmaması için servis anında eklenmelidir. Bütün sebze ve meyveleri güneş almayan serin dolapta 2–4 gün, kuru malzemeleri (ekmek/lavaş) ağzı kapalı poşette 3–5 gün saklayabilirsiniz." to "Aynı gün tüketim • Kuru erzak 3–5 gün"
            }
            else -> {
                "Kuru malzemeler (yulaf, kuruyemiş, bisküvi, kakao, bal) nem almayacak şekilde kilitli poşette veya kavanozda yurt dolabında oda sıcaklığında 1–3 ay güvenle saklanabilir." to "Oda sıcaklığında kuru dolap • Uzun ömürlü"
            }
        }

        return RecipeGuidance(
            tips = tips.take(3),
            storageAdvice = storageAdvice,
            shelfLifeBadge = badge
        )
    }

    /**
     * Malzemelerden ve topluluk etiketlerinden Alerjen & Gıda Güvenliği özetini çıkarır.
     */
    fun detectAllergensAndSafety(recipe: Recipe): AllergenSafetySummary {
        val explicit = parseExplicitSafetyTags(recipe.description)
        val detected = linkedSetOf<String>()
        detected.addAll(explicit)

        val ingText = recipe.ingredients.joinToString(" ") { TurkishText.foldForSearch(it.name) }
        val hasDirectGluten = listOf(
            "ekmek", "lavas", "makarna", "noodle", "biskuvi", "petibor", "kedi dili",
            "un", "galeta", "kraker", "simit", "bulgur", "kuskus", "cig kofte", "hazir corba"
        ).any { it in ingText }
        val hasOatOrCornCrossRisk = "yulaf" in ingText || "tortilla" in ingText || "puding tozu" in ingText

        if (hasDirectGluten || hasOatOrCornCrossRisk) {
            detected += "Gluten"
        }
        val hasDairy = listOf(
            "sut", "yogurt", "peynir", "labne", "ayran", "kefir", "tereyag", "krema", "krem santi", "dondurma"
        ).any { it in ingText }
        if (hasDairy) {
            detected += "Süt / Laktoz"
        }
        if ("yumurta" in ingText || "mayonez" in ingText) {
            detected += "Yumurta"
        }
        if ("ceviz" in ingText || "badem" in ingText || "findik" in ingText || "fistik" in ingText || "tahin" in ingText) {
            detected += "Kuruyemiş / Fıstık"
        }
        val hasFishOrMeat = "ton" in ingText || "balik" in ingText || "hindi" in ingText
        if ("ton" in ingText || "balik" in ingText) {
            detected += "Balık / Ton Balığı"
        }
        if ("susam" in ingText || "tahin" in ingText || "soya" in ingText || "simit" in ingText) {
            detected += "Soya / Susam"
        }

        if (detected.isEmpty()) {
            detected += "Alerjen İçermez"
        } else if (detected.size > 1) {
            detected.remove("Alerjen İçermez")
        }

        val coldChain = hasDairy || hasFishOrMeat
        val verifiedGlutenFree = !hasDirectGluten && !hasOatOrCornCrossRisk && "Gluten" !in detected
        val crossNote = when {
            hasOatOrCornCrossRisk && !hasDirectGluten ->
                "Çapraz bulaşma riski: Standart yulaf/hazır toz paketleri gluten izi taşıyabilir; çölyak hassasiyetinde yalnızca 'Glutensiz' sertifikalı paket seçin."
            verifiedGlutenFree ->
                "Doğal olarak gluten içermez; ortak yurt tezgâhı ve kaşık/bıçak kullanımında çapraz bulaşmaya dikkat edin."
            else -> ""
        }

        val riskNote = when (recipe.equipment) {
            EquipmentType.PISIRMESIZ -> "Pişirmesiz tarif: Son kullanma tarihini (SKT) kontrol edin; açılmış süt/konserve ürünlerini 2 saat içinde tüketin."
            EquipmentType.KETTLE -> "Kettle uyarısı: Sıcak su dökülürken yanma riskine dikkat edin; kettle içine doğrudan yiyecek koymayın."
            EquipmentType.MIKRODALGA_ORTAK_MUTFAK -> "Mikrodalga uyarısı: Metal kap/folyo kullanmayın; ısıtma sonrası sıcak buhar çıkışına dikkat edin."
            EquipmentType.OCAK_TAVA -> "Ev / Aile (Ocak & Tava) tarifi: KYK yurt odasında kullanılmaz; yalnızca öğrenci evi veya aile mutfağında orta ateşte pişirin."
        }

        return AllergenSafetySummary(
            tags = detected.toList(),
            cookingRiskNote = riskNote,
            requiresColdChain = coldChain,
            isVerifiedGlutenFree = verifiedGlutenFree,
            crossContaminationNote = crossNote
        )
    }
}
