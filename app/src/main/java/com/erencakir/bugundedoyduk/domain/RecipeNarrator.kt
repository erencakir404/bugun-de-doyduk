package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import kotlin.math.abs

data class GuidedStep(
    val stepNumber: Int,
    val title: String,
    val writtenText: String,
    val spokenText: String,
    val relevantIngredients: List<IngredientItem>,
    val detectedTimer: DetectedTimer?
)

object RecipeNarrator {

    fun formatNaturalMeasure(item: IngredientItem, forSpeech: Boolean = false): String {
        val amountText = formatNaturalAmount(item.amount, forSpeech = forSpeech)
        val unitText = expandUnit(item.unit)
        val cupHint = when {
            TurkishText.normalize(item.unit) == "ml" && item.amount >= 100.0 -> {
                val cups = item.amount / 200.0
                val rounded = ((cups * 2.0).toInt()) / 2.0
                if (abs(cups - rounded) < 0.15 && rounded >= 0.5) {
                    val cupStr = when {
                        rounded == 0.5 -> "yarım su bardağı"
                        rounded == 1.5 -> "bir buçuk su bardağı"
                        rounded % 1.0 == 0.0 ->
                            if (forSpeech) "${numberToTurkishWords(rounded.toInt())} su bardağı"
                            else "${rounded.toInt()} su bardağı"
                        else -> "${rounded.toString().replace('.', ',')} su bardağı"
                    }
                    if (forSpeech) ", yani yaklaşık $cupStr" else " (yaklaşık $cupStr)"
                } else {
                    ""
                }
            }
            else -> ""
        }
        return "$amountText $unitText ${item.name.lowercase(TurkishText.LOCALE)}$cupHint".trim()
    }

    fun formatCompactChip(item: IngredientItem): String {
        val amt = if (item.amount % 1.0 == 0.0) {
            item.amount.toInt().toString()
        } else {
            item.amount.toString().replace('.', ',')
        }
        return "$amt ${item.unit} ${item.name}"
    }

    /**
     * Başlıkta zaten "6 Kişilik" veya "(2 Kişilik)" gibi porsiyon bilgisi varsa
     * "6 kişilik 6 Kişilik..." tekrarını önler.
     */
    fun formatPortionedTitle(portions: Int, title: String, forSpeech: Boolean): String {
        val cleanTitle = if (forSpeech) prepareForNaturalTurkishSpeech(title) else title.trim()
        val folded = TurkishText.foldForSearch(title)
        if (folded.contains("kisilik")) {
            return cleanTitle
        }
        val portionPrefix = if (forSpeech) {
            "${numberToTurkishWords(portions)} kişilik"
        } else {
            "$portions kişilik"
        }
        return "$portionPrefix $cleanTitle"
    }

    /**
     * "Malzemeleri oku" sesli komutu için tarifin tüm malzemelerini gram, adet ve su bardağı
     * ölçüleriyle akıcı Türkçe metin olarak üretir.
     */
    fun buildIngredientsAnnouncement(recipe: Recipe): String {
        if (recipe.ingredients.isEmpty()) {
            return "Bu tarif için kayıtlı malzeme listesi bulunmuyor."
        }
        val spokenMeasures = joinTurkishList(
            recipe.ingredients.map { formatNaturalMeasure(it, forSpeech = true) }
        )
        val portionedSpokenTitle = formatPortionedTitle(recipe.portions, recipe.title, forSpeech = true)
        return prepareForNaturalTurkishSpeech(
            "$portionedSpokenTitle tarifinin malzemeleri şunlar: " +
                "$spokenMeasures. Hazır olduğunda sonraki adım veya tekrarla diyebilirsin."
        )
    }

    fun buildGuidedSteps(recipe: Recipe, perPortionKcal: Int = recipe.kcal): List<GuidedStep> {
        val result = mutableListOf<GuidedStep>()

        // Adım 1: Malzeme & Gramaj Hazırlığı
        val writtenMeasures = joinTurkishList(recipe.ingredients.map { formatNaturalMeasure(it, forSpeech = false) })
        val spokenMeasures = joinTurkishList(recipe.ingredients.map { formatNaturalMeasure(it, forSpeech = true) })
        val portionedWrittenTitle = formatPortionedTitle(recipe.portions, recipe.title, forSpeech = false)
        val portionedSpokenTitle = formatPortionedTitle(recipe.portions, recipe.title, forSpeech = true)

        val prepWritten = buildString {
            append("$portionedWrittenTitle için önce malzemeleri tam ölçüsünde hazırlayalım: ")
            append(writtenMeasures)
            append(". ")
            append("Ekipman: ${recipe.equipment.label}. Tahmini hazırlık süresi ${recipe.prepMinutes} dakika.")
        }
        val prepSpoken = prepareForNaturalTurkishSpeech(
            buildString {
                append("Merhaba. Şimdi $portionedSpokenTitle hazırlıyoruz. ")
                append("Önce tezgaha şu malzemeleri tam ölçüsünde koyalım: ")
                append(spokenMeasures)
                append(". Hazırlık yaklaşık ${numberToTurkishWords(recipe.prepMinutes)} dakika sürecek. Hazırsan başlayalım.")
            }
        )
        result.add(
            GuidedStep(
                stepNumber = 1,
                title = "Malzemeleri ve Ölçüleri Hazırla",
                writtenText = prepWritten,
                spokenText = prepSpoken,
                relevantIngredients = recipe.ingredients,
                detectedTimer = null
            )
        )

        // Adım 2..N+1: Her yapım aşaması ilgili gramaj/ölçü ile zenginleştirilir
        val rawSteps = recipe.steps.ifEmpty { listOf("Hazırlanan tüm malzemeleri birleştirip servis edin.") }
        rawSteps.forEachIndexed { idx, rawStep ->
            val hasCustomTitle = rawStep.contains(" :: ")
            val customTitle = if (hasCustomTitle) rawStep.substringBefore(" :: ").trim() else null
            val step = if (hasCustomTitle) rawStep.substringAfter(" :: ").trim() else rawStep
            val matched = findIngredientsForStep(step, recipe.ingredients)
            val measurePrefix = if (matched.isNotEmpty()) {
                val listText = joinTurkishList(matched.map { formatNaturalMeasure(it, forSpeech = false) })
                "Kullanılacak ölçü: $listText. "
            } else {
                ""
            }

            val spokenMeasureLead = if (matched.isNotEmpty()) {
                val listText = joinTurkishList(matched.map { formatNaturalMeasure(it, forSpeech = true) })
                "Bu adımda $listText kullanıyoruz. "
            } else {
                ""
            }

            val stepNum = idx + 2
            val spokenStep = prepareForNaturalTurkishSpeech(
                "${ordinalStepPrefix(idx + 1)} $spokenMeasureLead$step"
            )
            result.add(
                GuidedStep(
                    stepNumber = stepNum,
                    title = customTitle?.takeIf { it.isNotBlank() } ?: "Yapım Aşaması ${idx + 1}",
                    writtenText = "$measurePrefix$step",
                    spokenText = spokenStep,
                    relevantIngredients = matched,
                    detectedTimer = StepTimerParser.extract(step)
                )
            )
        }

        // Son adım: Tutam / servis & besin özeti
        val pinchTip = when {
            recipe.ingredients.any {
                val n = TurkishText.normalize(it.name)
                n.contains("tarcin") || n.contains("tarçın")
            } -> "Servis ederken üzerine bir tutam tarçın serperek aromayı güçlendirebilirsin."
            recipe.ingredients.any { TurkishText.normalize(it.name).contains("kakao") } ->
                "İstersen servis öncesi üzerine bir tutam kakao serpebilirsin."
            recipe.category == RecipeCategory.YEMEK || recipe.category == RecipeCategory.KAHVALTI ->
                "Damak tadına göre bir tutam tuz, karabiber veya kekik ekleyerek lezzeti tamamlayabilirsin."
            else ->
                "Tarifin servise hazır; taze ve bekletmeden tüketmen en iyi kıvamı verir."
        }
        val finalNum = result.size + 1
        val finalWritten = "$pinchTip Porsiyon başına yaklaşık $perPortionKcal kcal ve ${recipe.proteinGrams} gram protein içerir. Afiyet olsun!"
        val finalSpoken = prepareForNaturalTurkishSpeech(
            "Tarifin hazır. $pinchTip Porsiyon başına yaklaşık ${numberToTurkishWords(perPortionKcal)} kalori ve ${numberToTurkishWords(recipe.proteinGrams)} gram protein içeriyor. Şimdiden afiyet olsun."
        )

        result.add(
            GuidedStep(
                stepNumber = finalNum,
                title = "Servis ve Son Dokunuş",
                writtenText = finalWritten,
                spokenText = finalSpoken,
                relevantIngredients = emptyList(),
                detectedTimer = null
            )
        )

        return result
    }

    /**
     * AI33 (Fish Audio) ve Türkçe TTS motorlarının şivesiz, tane tane ve akıcı okuması için:
     * - Tüm sayı aralıklarını ("75–90 saniye"), ondalıkları ("1,5") ve tam sayıları Türkçe sözcüklere çevirir
     * - Kısaltmaları (dk, sn, g, ml, yk, tk, kcal, ₺) doğal Türkçe kelimelere açar
     * - Sembolleri (&, •, /, parantezler) temiz nefes duraklarına dönüştürür
     */
    fun prepareForNaturalTurkishSpeech(raw: String): String {
        var text = raw
            .replace("&", " ve ")
            .replace("•", ", ")
            .replace("+", " ve ")
            .replace("(", ", ")
            .replace(")", ", ")
            .replace("/", " veya ")
            .replace("₺", " lira ")
            .replace(Regex("\\bkcal\\b", RegexOption.IGNORE_CASE), "kalori")
            .replace(Regex("\\bdk\\b", RegexOption.IGNORE_CASE), "dakika")
            .replace(Regex("\\bsn\\b", RegexOption.IGNORE_CASE), "saniye")
            .replace(Regex("\\byk\\b", RegexOption.IGNORE_CASE), "yemek kaşığı")
            .replace(Regex("\\btk\\b", RegexOption.IGNORE_CASE), "tatlı kaşığı")
            .replace(Regex("\\bçk\\b", RegexOption.IGNORE_CASE), "çay kaşığı")
            .replace(Regex("\\bsb\\b", RegexOption.IGNORE_CASE), "su bardağı")
            .replace(Regex("\\bpkt\\b", RegexOption.IGNORE_CASE), "paket")
            .replace(Regex("\\bpors\\b", RegexOption.IGNORE_CASE), "porsiyon")
            .replace(Regex("\\bTL\\b"), "lira")
            .replace(Regex("(\\d+(?:[,.]\\d+)?)\\s*kg\\b", RegexOption.IGNORE_CASE), "$1 kilogram")
            .replace(Regex("\\bkg\\b", RegexOption.IGNORE_CASE), "kilogram")
            .replace(Regex("(\\d+(?:[,.]\\d+)?)\\s*mg\\b", RegexOption.IGNORE_CASE), "$1 miligram")
            .replace(Regex("\\bmg\\b", RegexOption.IGNORE_CASE), "miligram")
            .replace(Regex("(\\d+(?:[,.]\\d+)?)\\s*ml\\b", RegexOption.IGNORE_CASE), "$1 mililitre")
            .replace(Regex("\\bml\\b", RegexOption.IGNORE_CASE), "mililitre")
            .replace(Regex("(\\d+(?:[,.]\\d+)?)\\s*lt?\\b", RegexOption.IGNORE_CASE), "$1 litre")
            .replace(Regex("\\blt\\b", RegexOption.IGNORE_CASE), "litre")
            .replace(Regex("(\\d+(?:[,.]\\d+)?)\\s*gr?\\b", RegexOption.IGNORE_CASE), "$1 gram")

        // Aralıklar: "75–90" veya "3-4" -> "yetmiş beş ile doksan"
        text = Regex("(\\d+)\\s*[–\\-]\\s*(\\d+)").replace(text) { m ->
            val a = m.groupValues[1].toIntOrNull()
            val b = m.groupValues[2].toIntOrNull()
            if (a != null && b != null) {
                "${numberToTurkishWords(a)} ile ${numberToTurkishWords(b)}"
            } else {
                m.value
            }
        }

        // Ondalıklar: "1,5" veya "0,5"
        text = Regex("(\\d+)[,\\.](\\d+)").replace(text) { m ->
            val whole = m.groupValues[1].toIntOrNull() ?: 0
            val frac = m.groupValues[2]
            when {
                whole == 0 && frac == "5" -> "yarım"
                whole == 0 && frac == "25" -> "çeyrek"
                frac == "5" -> "${numberToTurkishWords(whole)} buçuk"
                else -> "${numberToTurkishWords(whole)} virgül ${numberToTurkishWords(frac.toIntOrNull() ?: 0)}"
            }
        }

        // Kalan tam sayıları doğal Türkçe okunuşa çevir (İngilizce ses modelinde sayı aksanını sıfırlar)
        text = Regex("\\b\\d{1,4}\\b").replace(text) { m ->
            val num = m.value.toIntOrNull()
            if (num != null) numberToTurkishWords(num) else m.value
        }

        return text
            .replace(Regex("\\s*,\\s*,+"), ", ")
            .replace(Regex("\\s+([.,!?])"), "$1")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
    }

    fun numberToTurkishWords(number: Int): String {
        if (number == 0) return "sıfır"
        if (number < 0) return "eksi ${numberToTurkishWords(-number)}"

        val ones = arrayOf("", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz")
        val tens = arrayOf("", "on", "yirmi", "otuz", "kırk", "elli", "altmış", "yetmiş", "seksen", "doksan")

        val parts = mutableListOf<String>()
        var n = number
        if (n >= 1000) {
            val thousands = n / 1000
            parts.add(if (thousands == 1) "bin" else "${ones[thousands.coerceAtMost(9)]} bin")
            n %= 1000
        }
        if (n >= 100) {
            val hundreds = n / 100
            parts.add(if (hundreds == 1) "yüz" else "${ones[hundreds]} yüz")
            n %= 100
        }
        if (n >= 10) {
            parts.add(tens[n / 10])
            n %= 10
        }
        if (n > 0) {
            parts.add(ones[n])
        }
        return parts.joinToString(" ")
    }

    /**
     * Splits a step description into single-sentence karaoke chunks on sentence punctuation (., !, ?)
     * without breaking numeric decimals like 1.5.
     */
    fun splitIntoKaraokeSentences(text: String): List<String> {
        val cleaned = text.trim()
        if (cleaned.isBlank()) return emptyList()
        val parts = cleaned
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return if (parts.isEmpty()) listOf(cleaned) else parts
    }

    private fun ordinalStepPrefix(index: Int): String = when (index) {
        1 -> "Birinci adım."
        2 -> "İkinci adım."
        3 -> "Üçüncü adım."
        4 -> "Dördüncü adım."
        5 -> "Beşinci adım."
        6 -> "Altıncı adım."
        else -> "Adım ${numberToTurkishWords(index)}."
    }

    private fun joinTurkishList(items: List<String>): String = when (items.size) {
        0 -> "gerekli malzemeleri"
        1 -> items.first()
        else -> items.dropLast(1).joinToString(", ") + " ve " + items.last()
    }

    private fun findIngredientsForStep(
        stepText: String,
        ingredients: List<IngredientItem>
    ): List<IngredientItem> {
        val normStep = TurkishText.normalize(stepText)
        return ingredients.filter { item ->
            val words = TurkishText.normalize(item.name)
                .split(" ")
                .filter { it.length >= 3 && it !in STOP_WORDS }
            words.any { word ->
                val stem = if (word.length >= 5) word.dropLast(1) else word
                normStep.contains(word) || normStep.contains(stem)
            }
        }
    }

    private fun formatNaturalAmount(amount: Double, forSpeech: Boolean): String {
        return when {
            abs(amount - 0.5) < 0.01 -> "yarım"
            abs(amount - 0.25) < 0.01 -> "çeyrek"
            abs(amount - 1.5) < 0.01 -> "bir buçuk"
            amount % 1.0 == 0.0 ->
                if (forSpeech) numberToTurkishWords(amount.toInt()) else amount.toInt().toString()
            else -> amount.toString().replace('.', ',')
        }
    }

    private fun expandUnit(unit: String): String = when (TurkishText.normalize(unit)) {
        "kg", "kilo" -> "kilogram"
        "g", "gr" -> "gram"
        "mg" -> "miligram"
        "ml" -> "mililitre"
        "cl" -> "santilitre"
        "l", "lt" -> "litre"
        "yk" -> "yemek kaşığı"
        "tk" -> "tatlı kaşığı"
        "çk", "ck" -> "çay kaşığı"
        "sb" -> "su bardağı"
        "adet", "ad" -> "adet"
        "paket", "pkt" -> "paket"
        "dilim" -> "dilim"
        "yaprak" -> "yaprak"
        "tutam" -> "tutam"
        else -> unit.trim()
    }

    private val STOP_WORDS = setOf(
        "konserve", "hazir", "hazır", "toz", "taze", "ince", "tam", "sivi", "sıvı", "haslanmis", "haşlanmış", "kuru"
    )
}
