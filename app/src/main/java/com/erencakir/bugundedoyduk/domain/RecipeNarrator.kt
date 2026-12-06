package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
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

    fun formatNaturalMeasure(item: IngredientItem): String {
        val amountText = formatNaturalAmount(item.amount)
        val unitText = expandUnit(item.unit)
        val cupHint = when {
            TurkishText.normalize(item.unit) == "ml" && item.amount >= 100.0 -> {
                val cups = item.amount / 200.0
                val rounded = ((cups * 2.0).toInt()) / 2.0
                if (abs(cups - rounded) < 0.15 && rounded >= 0.5) {
                    val cupStr = if (rounded % 1.0 == 0.0) {
                        "${rounded.toInt()} su bardağı"
                    } else if (rounded == 0.5) {
                        "yarım su bardağı"
                    } else {
                        "${rounded.toString().replace('.', ',')} su bardağı"
                    }
                    " (yaklaşık $cupStr)"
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

    fun buildGuidedSteps(recipe: Recipe, perPortionKcal: Int = recipe.kcal): List<GuidedStep> {
        val result = mutableListOf<GuidedStep>()

        // Adım 1: Malzeme & Gramaj Hazırlığı
        val measureList = recipe.ingredients.map { formatNaturalMeasure(it) }
        val joinedMeasures = when (measureList.size) {
            0 -> "gerekli malzemeleri"
            1 -> measureList.first()
            else -> measureList.dropLast(1).joinToString(", ") + " ve " + measureList.last()
        }
        val prepWritten = buildString {
            append("${recipe.portions} kişilik ${recipe.title} için önce malzemeleri tam ölçüsünde hazırlayalım: ")
            append(joinedMeasures)
            append(". ")
            append("Ekipman: ${recipe.equipment.label}. Tahmini hazırlık süresi ${recipe.prepMinutes} dakika.")
        }
        val prepSpoken = buildString {
            append("Merhaba! Şimdi ${recipe.portions} kişilik ${recipe.title} hazırlıyoruz. ")
            append("Önce tezgaha şu malzemeleri tam ölçüsünde koyalım: ")
            append(joinedMeasures)
            append(". Hazırsan bir sonraki adıma geçelim.")
        }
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
        rawSteps.forEachIndexed { idx, step ->
            val matched = findIngredientsForStep(step, recipe.ingredients)
            val measurePrefix = if (matched.isNotEmpty()) {
                val listText = if (matched.size == 1) {
                    formatNaturalMeasure(matched.first())
                } else {
                    matched.dropLast(1).joinToString(", ") { formatNaturalMeasure(it) } +
                        " ve " + formatNaturalMeasure(matched.last())
                }
                "Kullanılacak ölçü: $listText. "
            } else {
                ""
            }

            val spokenNaturalStep = expandInlineAbbreviations(step)
            val spokenMeasureLead = if (matched.isNotEmpty()) {
                val listText = if (matched.size == 1) {
                    formatNaturalMeasure(matched.first())
                } else {
                    matched.dropLast(1).joinToString(", ") { formatNaturalMeasure(it) } +
                        " ve " + formatNaturalMeasure(matched.last())
                }
                "Bu adımda $listText kullanıyoruz. "
            } else {
                ""
            }

            val stepNum = idx + 2
            result.add(
                GuidedStep(
                    stepNumber = stepNum,
                    title = "Yapım Aşaması ${idx + 1}",
                    writtenText = "$measurePrefix$step",
                    spokenText = "Adım ${idx + 1}. $spokenMeasureLead$spokenNaturalStep",
                    relevantIngredients = matched,
                    detectedTimer = StepTimerParser.extract(step)
                )
            )
        }

        // Son adım: Tutam / servis & besin özeti
        val pinchTip = when {
            recipe.ingredients.any { TurkishText.normalize(it.name).contains("tarcin") || TurkishText.normalize(it.name).contains("tarçın") } ->
                "Servis ederken üzerine bir tutam tarçın serperek aromayı güçlendirebilirsin."
            recipe.ingredients.any { TurkishText.normalize(it.name).contains("kakao") } ->
                "İstersen servis öncesi üzerine bir tutam kakao serpebilirsin."
            recipe.category == com.erencakir.bugundedoyduk.data.model.RecipeCategory.YEMEK ||
                recipe.category == com.erencakir.bugundedoyduk.data.model.RecipeCategory.KAHVALTI ->
                "Damak tadına göre bir tutam tuz, karabiber veya kekik ekleyerek lezzeti tamamlayabilirsin."
            else ->
                "Tarifin servise hazır; taze ve bekletmeden tüketmen en iyi kıvamı verir."
        }
        val finalNum = result.size + 1
        val finalWritten = "$pinchTip Porsiyon başına yaklaşık $perPortionKcal kcal ve ${recipe.proteinGrams} gram protein içerir. Afiyet olsun!"
        val finalSpoken = "Harika iş çıkardın, tarifin hazır! $pinchTip Bu tarif porsiyon başına yaklaşık $perPortionKcal kalori ve ${recipe.proteinGrams} gram protein içeriyor. Şimdiden afiyet olsun!"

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

    private fun formatNaturalAmount(amount: Double): String {
        return when {
            abs(amount - 0.5) < 0.01 -> "yarım"
            abs(amount - 0.25) < 0.01 -> "çeyrek"
            abs(amount - 1.5) < 0.01 -> "bir buçuk"
            amount % 1.0 == 0.0 -> amount.toInt().toString()
            else -> amount.toString().replace('.', ',')
        }
    }

    private fun expandUnit(unit: String): String = when (TurkishText.normalize(unit)) {
        "g", "gr" -> "gram"
        "ml" -> "mililitre"
        "l", "lt" -> "litre"
        "yk" -> "yemek kaşığı"
        "tk" -> "tatlı kaşığı"
        "çk", "ck" -> "çay kaşığı"
        "adet", "ad" -> "adet"
        "paket", "pkt" -> "paket"
        "dilim" -> "dilim"
        "yaprak" -> "yaprak"
        "tutam" -> "tutam"
        else -> unit.trim()
    }

    private fun expandInlineAbbreviations(text: String): String = text
        .replace(Regex("\\b(\\d+)\\s*dk\\b", RegexOption.IGNORE_CASE), "$1 dakika")
        .replace(Regex("\\b(\\d+)\\s*sn\\b", RegexOption.IGNORE_CASE), "$1 saniye")
        .replace(Regex("\\b(\\d+)\\s*yk\\b", RegexOption.IGNORE_CASE), "$1 yemek kaşığı")
        .replace(Regex("\\b(\\d+)\\s*tk\\b", RegexOption.IGNORE_CASE), "$1 tatlı kaşığı")
        .replace(Regex("\\b(\\d+)\\s*ml\\b", RegexOption.IGNORE_CASE), "$1 mililitre")
        .replace(Regex("\\b(\\d+)\\s*gr?\\b", RegexOption.IGNORE_CASE), "$1 gram")

    private val STOP_WORDS = setOf(
        "konserve", "hazir", "hazır", "toz", "taze", "ince", "tam", "sivi", "sıvı", "haslanmis", "haşlanmış", "kuru"
    )
}
