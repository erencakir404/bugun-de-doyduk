package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import kotlin.math.roundToInt

data class UnitMacroDensity(
    val proteinPerUnit: Double,
    val carbPerUnit: Double,
    val fatPerUnit: Double,
    val kcalPerUnit: Double
)

/**
 * USDA FoodData Central ve TÜBİTAK TürKomp referanslarına dayalı kesin malzeme makro & birim fiyat kataloğu.
 *
 * - Her malzemenin tarif birimine (`g`, `ml`, `adet`, `dilim`, `yk`, `tk`, `paket`, `yaprak`) karşılık gelen
 *   gerçek Protein, Karbonhidrat, Yağ ve Kalori yoğunluğunu tutar.
 * - Tarifin tüm malzemelerini gramaj bazında toplayarak hem 1 porsiyon hem de toplam tarif makrolarını
 *   Atwater fizik kuralıyla (4*P + 4*C + 9*F ≈ kcal) tutarlı şekilde hesaplar.
 * - 500 g / 1,5 kg / 2×80 g gibi farklı paket boyutlarını resmi birim fiyat (`₺/kg`, `₺/L`, `₺/adet`) formatına dönüştürür.
 */
object NutritionCatalog {

    private val rawCatalog: Map<String, UnitMacroDensity> = mapOf(
        "Yulaf ezmesi" to UnitMacroDensity(0.132, 0.677, 0.065, 3.79),
        "Süt" to UnitMacroDensity(0.033, 0.048, 0.033, 0.61),
        "Ayran" to UnitMacroDensity(0.020, 0.027, 0.020, 0.37),
        "Kefir" to UnitMacroDensity(0.033, 0.045, 0.027, 0.56),
        "Muz" to UnitMacroDensity(1.3, 27.0, 0.4, 105.0),
        "Elma" to UnitMacroDensity(0.5, 25.0, 0.3, 95.0),
        "Çilek" to UnitMacroDensity(0.007, 0.077, 0.003, 0.32),
        "Avokado" to UnitMacroDensity(3.0, 12.8, 22.0, 240.0),
        "Hurma" to UnitMacroDensity(0.4, 18.0, 0.05, 66.0),
        "Konserve ton balığı" to UnitMacroDensity(0.255, 0.0, 0.033, 1.32),
        "Tavuk göğsü" to UnitMacroDensity(0.231, 0.0, 0.026, 1.20),
        "Haşlanmış nohut konserve" to UnitMacroDensity(0.076, 0.225, 0.021, 1.39),
        "Haşlanmış fasulye konserve" to UnitMacroDensity(0.075, 0.198, 0.005, 1.14),
        "Haşlanmış Meksika fasulyesi" to UnitMacroDensity(0.075, 0.190, 0.005, 1.08),
        "Haşlanmış mercimek konserve" to UnitMacroDensity(0.090, 0.201, 0.004, 1.16),
        "Haşlanmış mısır konserve" to UnitMacroDensity(0.032, 0.187, 0.012, 0.86),
        "Yoğurt" to UnitMacroDensity(0.038, 0.047, 0.033, 0.63),
        "Süzme yoğurt" to UnitMacroDensity(0.090, 0.042, 0.080, 1.25),
        "Lor peyniri" to UnitMacroDensity(0.172, 0.025, 0.028, 1.03),
        "Beyaz peynir" to UnitMacroDensity(0.165, 0.018, 0.213, 2.65),
        "Süzme peynir" to UnitMacroDensity(0.155, 0.032, 0.160, 2.18),
        "Kaşar peyniri" to UnitMacroDensity(0.255, 0.015, 0.274, 3.55),
        "Labne" to UnitMacroDensity(0.058, 0.042, 0.195, 2.15),
        "Sıvı krema" to UnitMacroDensity(0.021, 0.028, 0.350, 3.40),
        "Krem şanti" to UnitMacroDensity(4.2, 51.0, 18.8, 390.0),
        "Fıstık ezmesi" to UnitMacroDensity(4.2, 3.2, 8.0, 94.0),
        "Fındık kreması" to UnitMacroDensity(1.0, 8.8, 4.7, 81.0),
        "Bal" to UnitMacroDensity(0.02, 5.7, 0.0, 21.0),
        "Pekmez" to UnitMacroDensity(0.2, 14.2, 0.0, 58.0),
        "Tahin" to UnitMacroDensity(2.6, 3.2, 8.0, 89.0),
        "İnce bulgur" to UnitMacroDensity(0.123, 0.759, 0.013, 3.42),
        "Kuskus" to UnitMacroDensity(0.128, 0.750, 0.011, 3.60),
        "Pirinç" to UnitMacroDensity(0.071, 0.790, 0.006, 3.58),
        "Tam buğday makarna" to UnitMacroDensity(0.134, 0.680, 0.025, 3.48),
        "Hazır noodle" to UnitMacroDensity(7.2, 45.5, 14.2, 340.0),
        "Hazır çorba" to UnitMacroDensity(6.5, 38.0, 4.5, 220.0),
        "Lavaş" to UnitMacroDensity(5.4, 33.5, 3.2, 185.0),
        "Tam buğday ekmek" to UnitMacroDensity(3.4, 12.6, 1.1, 74.0),
        "Simit" to UnitMacroDensity(9.2, 48.0, 5.1, 275.0),
        "Zeytin" to UnitMacroDensity(0.011, 0.038, 0.140, 1.45),
        "Domates" to UnitMacroDensity(1.1, 4.8, 0.2, 22.0),
        "Salatalık" to UnitMacroDensity(0.9, 4.5, 0.2, 22.0),
        "Marul" to UnitMacroDensity(0.2, 0.4, 0.03, 2.5),
        "Yeşil biber" to UnitMacroDensity(0.5, 2.2, 0.1, 10.0),
        "Limon suyu" to UnitMacroDensity(0.05, 1.0, 0.0, 4.0),
        "Zeytinyağı" to UnitMacroDensity(0.0, 0.0, 13.5, 119.0),
        "Salça" to UnitMacroDensity(0.8, 3.0, 0.1, 14.0),
        "Nar ekşisi" to UnitMacroDensity(0.1, 11.2, 0.0, 45.0),
        "Chia tohumu" to UnitMacroDensity(2.0, 5.1, 3.7, 58.0),
        "Kabak çekirdeği içi" to UnitMacroDensity(0.302, 0.107, 0.490, 5.59),
        "Kuru üzüm" to UnitMacroDensity(0.031, 0.792, 0.005, 2.99),
        "Ceviz içi" to UnitMacroDensity(0.152, 0.137, 0.652, 6.54),
        "Kakao" to UnitMacroDensity(0.8, 2.3, 0.5, 7.0),
        "Tarçın" to UnitMacroDensity(0.1, 2.4, 0.04, 6.0),
        "Hindistan cevizi" to UnitMacroDensity(0.6, 1.9, 5.1, 52.0),
        "Hindi füme" to UnitMacroDensity(0.210, 0.020, 0.020, 1.10),
        "Çiğ badem" to UnitMacroDensity(0.212, 0.216, 0.499, 5.79),
        "Petibör bisküvi" to UnitMacroDensity(14.0, 144.0, 15.0, 770.0),
        "Kedi dili bisküvi" to UnitMacroDensity(16.0, 156.0, 7.6, 760.0),
        "Yulaflı bisküvi" to UnitMacroDensity(10.5, 99.0, 22.0, 605.0),
        "Bitter çikolata" to UnitMacroDensity(0.078, 0.460, 0.420, 5.46),
        "Sütlü çikolata" to UnitMacroDensity(0.076, 0.590, 0.300, 5.35),
        "Tereyağı" to UnitMacroDensity(0.009, 0.001, 0.811, 7.17),
        "Un" to UnitMacroDensity(1.3, 9.5, 0.12, 36.0),
        "Toz şeker" to UnitMacroDensity(0.0, 12.5, 0.0, 48.0),
        "Kabartma tozu" to UnitMacroDensity(0.0, 0.5, 0.0, 2.0),
        "Vanilin" to UnitMacroDensity(0.0, 5.0, 0.0, 20.0),
        "Granül kahve" to UnitMacroDensity(0.25, 0.3, 0.0, 2.0),
        "Puding tozu" to UnitMacroDensity(4.5, 112.0, 2.2, 465.0),
        "Hazır çiğ köfte" to UnitMacroDensity(0.052, 0.335, 0.036, 1.85),
        "Tortilla cips" to UnitMacroDensity(9.0, 85.0, 30.0, 640.0),
        "Vanilyalı dondurma" to UnitMacroDensity(0.035, 0.236, 0.110, 2.07),
        "Kakaolu dondurma" to UnitMacroDensity(0.038, 0.252, 0.110, 2.16),
        "Çilekli dondurma" to UnitMacroDensity(0.032, 0.240, 0.092, 1.92),
        "Yumurta" to UnitMacroDensity(6.3, 0.4, 4.8, 72.0)
    )

    private val byNormalizedName: Map<String, UnitMacroDensity> =
        rawCatalog.entries.associate { (k, v) -> TurkishText.normalize(k) to v }

    fun lookup(ingredientName: String): UnitMacroDensity? =
        byNormalizedName[TurkishText.normalize(ingredientName)]

    /**
     * Tarifin gerçek malzeme gramajlarından porsiyon başı ve toplam (tüm tencere/tabak)
     * Protein, Karbonhidrat ve Yağ değerlerini hesaplar.
     */
    fun calculateRecipeMacros(recipe: Recipe, perPortionKcal: Int): MacroBreakdown {
        val safePortions = recipe.portions.coerceAtLeast(1)
        var totalProtein = 0.0
        var totalCarbs = 0.0
        var totalFat = 0.0
        var matchedCount = 0

        recipe.ingredients.forEach { ing ->
            val density = lookup(ing.name)
            if (density != null) {
                val amt = ing.amount.coerceAtLeast(0.0)
                totalProtein += amt * density.proteinPerUnit
                totalCarbs += amt * density.carbPerUnit
                totalFat += amt * density.fatPerUnit
                matchedCount += 1
            }
        }

        if (matchedCount > 0 && matchedCount == recipe.ingredients.size) {
            return MacroBreakdown(
                proteinGrams = (totalProtein / safePortions).roundToInt().coerceAtLeast(1),
                carbGrams = (totalCarbs / safePortions).roundToInt().coerceAtLeast(1),
                fatGrams = (totalFat / safePortions).roundToInt().coerceAtLeast(1),
                totalProteinGrams = totalProtein.roundToInt().coerceAtLeast(1),
                totalCarbGrams = totalCarbs.roundToInt().coerceAtLeast(1),
                totalFatGrams = totalFat.roundToInt().coerceAtLeast(1)
            )
        }

        // Özel topluluk tarifleri için bilinmeyen malzemelerde güvenli Atwater yedeği
        val protein = recipe.proteinGrams.coerceAtLeast(1)
        val remainingKcal = (perPortionKcal - protein * 4).coerceAtLeast(40)
        val carbShare = when (recipe.category) {
            RecipeCategory.KEK_TATLI -> 0.62
            RecipeCategory.KAHVALTI -> 0.56
            RecipeCategory.ATISTIRMALIK -> 0.58
            RecipeCategory.YEMEK -> 0.52
        }
        val carb = ((remainingKcal * carbShare) / 4.0).roundToInt().coerceAtLeast(1)
        val fat = (((remainingKcal * (1.0 - carbShare)).coerceAtLeast(18.0)) / 9.0).roundToInt().coerceAtLeast(1)
        return MacroBreakdown(
            proteinGrams = protein,
            carbGrams = carb,
            fatGrams = fat,
            totalProteinGrams = protein * safePortions,
            totalCarbGrams = carb * safePortions,
            totalFatGrams = fat * safePortions
        )
    }

    /**
     * Standart perakende birim fiyat etiketi (`₺/kg`, `₺/L`, `₺/adet`).
     */
    fun formatStandardUnitPrice(price: IngredientPrice, market: MarketOption): String {
        val unitPrice = price.priceFor(market)
        val u = TurkishText.normalize(price.unit)
        return when (u) {
            "g" -> "${TurkishText.formatTl(unitPrice * 1000.0)}/kg"
            "ml" -> "${TurkishText.formatTl(unitPrice * 1000.0)}/L"
            else -> {
                val pkg = price.packagePriceFor(market)
                val label = price.packageLabel
                val kgMatch = Regex("""(\d+(?:[.,]\d+)?)\s*kg""", RegexOption.IGNORE_CASE).find(label)
                val gMatch = Regex("""(\d+(?:[.,]\d+)?)\s*g\b""", RegexOption.IGNORE_CASE).find(label)
                val lMatch = Regex("""(\d+(?:[.,]\d+)?)\s*L\b""", RegexOption.IGNORE_CASE).find(label)
                val mlMatch = Regex("""(\d+(?:[.,]\d+)?)\s*ml\b""", RegexOption.IGNORE_CASE).find(label)
                when {
                    kgMatch != null -> {
                        val kg = kgMatch.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (kg > 0.0) "${TurkishText.formatTl(pkg / kg)}/kg" else "${TurkishText.formatTl(unitPrice)}/$u"
                    }
                    gMatch != null -> {
                        val g = gMatch.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (g > 0.0) "${TurkishText.formatTl(pkg * 1000.0 / g)}/kg" else "${TurkishText.formatTl(unitPrice)}/$u"
                    }
                    lMatch != null -> {
                        val l = lMatch.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (l > 0.0) "${TurkishText.formatTl(pkg / l)}/L" else "${TurkishText.formatTl(unitPrice)}/$u"
                    }
                    mlMatch != null -> {
                        val ml = mlMatch.groupValues[1].replace(',', '.').toDoubleOrNull() ?: 0.0
                        if (ml > 0.0) "${TurkishText.formatTl(pkg * 1000.0 / ml)}/L" else "${TurkishText.formatTl(unitPrice)}/$u"
                    }
                    else -> "${TurkishText.formatTl(unitPrice)}/$u"
                }
            }
        }
    }
}
