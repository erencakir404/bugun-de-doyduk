package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory

enum class RecipePhotoKey {
    SEED_01_BANANA_OATS,
    SEED_02_TUNA_CHICKPEA,
    SEED_03_KISIR,
    SEED_04_LOR_WRAP,
    SEED_05_OVERNIGHT_OATS,
    SEED_06_TUNA_SANDWICH,
    SEED_07_COUSCOUS_YOGURT,
    SEED_08_LENTIL_WRAP,
    SEED_09_PROTEIN_SHAKE_BOWL,
    SEED_10_PB_BANANA_TOAST,
    SEED_11_KASAR_LAVAS,
    SEED_12_CORN_CHEESE_NOODLE,
    SEED_13_MUG_COCOA_CAKE,
    SEED_14_BEAN_PIYAZ,
    SEED_15_YOGURT_TURKEY_BOWL,
    SEED_16_SIMIT_LABNE_OLIVE,
    SEED_17_SOUP_CROUTON,
    SEED_18_TAHINI_APPLE_OATS,
    SEED_19_CHICKPEA_CHEESE_BOWL,
    SEED_20_YOGURT_ALMOND_BOWL,
    SEED_21_MUG_BROWNIE,
    SEED_22_DATE_ENERGY_BALLS,
    SEED_23_ICED_FROTHY_COFFEE,
    SEED_24_MOSAIC_CAKE,
    SEED_25_TIRAMISU,
    SEED_26_STRAWBERRY_CHEESECAKE,
    SEED_27_CHOCO_HAZELNUT_CAKE,
    SEED_28_CIGKOFTE_PLATTER,
    SEED_29_PROTEIN_BAR,
    SEED_30_BIRTHDAY_FRUIT_CAKE,
    SEED_31_MEZE_FEAST,
    SEED_32_PUDDING_BISCUIT_CUP,
    SEED_33_ESPRESSO_AFFOGATO,
    SEED_34_BROWNIE_ICECREAM,
    SEED_35_ICECREAM_SANDWICH,
    SEED_36_CHOCO_BANANA_SHAKE,
    SEED_37_SPICY_TOMATO_NOODLE,
    SEED_38_SIMIT_VEGGIE_BREAKFAST,
    SEED_39_WARM_PUDDING,
    SEED_40_OAT_BISCUIT_MILK_BOWL,
    SEED_41_CIGKOFTE_WRAP_AYRAN,
    SEED_42_SIMIT_PEYNIR_AYRAN,
    SEED_43_CRISPY_CHICKPEA_BOREK,
    SEED_44_TAHINI_LENTIL_SOUP,
    SEED_45_COUSCOUS_TURKEY_RISOTTO,
    SEED_46_CARAMEL_APPLE_PANCAKE,
    SEED_47_BEAN_SHAKSHUKA,
    SEED_48_MOLASSES_OAT_HALVA,
    SEED_49_CHICKPEA_LOR_SALAD,
    SEED_50_TUNA_BEAN_AVOCADO_BOWL,
    SEED_51_KEFIR_OAT_RECOVERY_BOWL,
    SEED_52_AVOCADO_TURKEY_WRAP,
    SEED_53_CHICKEN_RICE_BULK,
    SEED_54_CHICKEN_WHOLE_WHEAT_PASTA,
    SEED_55_LOR_AVOCADO_OMELET,
    SEED_56_BEAN_CHICKPEA_PROTEIN_BOWL,
    SEED_57_ITALIAN_PASTA_POMODORO,
    SEED_58_MEXICAN_QUESADILLA,
    SEED_59_JAPANESE_TUNA_DONBURI,
    SEED_60_AUSTRALIAN_SMASHED_AVO,
    SEED_61_FRENCH_PAIN_PERDU,
    SEED_62_SWISS_BIRCHER_MUESLI,
    SEED_63_ITALIAN_MUG_TIRAMISU,
    SEED_64_BRITISH_BANOFFEE_BOWL,
    SEED_65_AMERICAN_PB_BROWNIE,
    SEED_66_LEBANESE_HUMMUS_LAVASH,
    SEED_67_SPANISH_PAN_CON_TOMATE,
    SEED_68_GREEK_HONEY_YOGURT_PARFAIT,
    SEED_69_KOREAN_SPICY_RAMEN,
    SEED_70_KOREAN_STREET_TOAST,
    SEED_71_ITALIAN_FRITTATA,
    SEED_72_ITALIAN_CAPRESE_PLATE,
    SEED_73_MEXICAN_HUEVOS_RANCHEROS,
    SEED_74_MEXICAN_GUACAMOLE_CHIPS,
    SEED_75_FRENCH_CHOCO_BANANA_CREPE,
    SEED_76_FRENCH_CHICKEN_GALETTE,
    SEED_77_SPANISH_CHICKEN_PAELLA,
    SEED_78_GREEK_HORIATIKI_SALAD,
    SEED_79_AMERICAN_PROTEIN_PANCAKES,
    SEED_80_JAPANESE_FRUIT_SANDO,
    SEED_81_BRITISH_BEANS_TOAST,
    SEED_82_BRITISH_ETON_MESS,
    SEED_83_AUSTRALIAN_LAMINGTON,
    SEED_84_AUSTRALIAN_AVO_WRAP,
    SEED_85_SWISS_CHEESE_FONDUE,
    SEED_86_SWISS_HOT_CHOCO,
    SEED_87_LEBANESE_TABBOULEH,
    SEED_88_LEBANESE_LABNEH_PLATE,
    SEED_89_KOREAN_KIMBAP_BOWL,
    SEED_90_JAPANESE_TERIYAKI_BOWL,
    SEED_91_SPANISH_GAZPACHO,
    SEED_92_GREEK_TZATZIKI_LAVASH,
    FOOD_OATS_BOWL,
    FOOD_WRAP_DURUM,
    FOOD_NOODLE_SOUP,
    FOOD_BREAKFAST_SIMIT,
    FOOD_CAKE_DESSERT,
    FOOD_ICECREAM_SHAKE,
    FOOD_TUNA_SALAD
}

data class PhotoMatchResult(
    val key: RecipePhotoKey,
    val matchedTags: List<String>
)

private data class PhotoProfile(
    val key: RecipePhotoKey,
    val category: RecipeCategory,
    val titleKeywords: List<String>,
    val ingredients: List<String>
)

/**
 * Her tarifi önce kendi özel fotoğrafıyla (`seed_XX`), yeni eklenen veya özel fotoğrafı
 * olmayan tarifleri ise tarifin gerçek malzeme listesi ve başlık anahtar kelimelerinin
 * ağırlıklı kesişim puanına göre en uygun yemek fotoğrafıyla eşleştirir.
 */
object RecipePhotoMatcher {

    // Her 92 yerleşik tarif ID bazında kendine has benzersiz fotoğrafına birebir bağlanır (0 tekrar!)
    private val exactSeedMap: Map<String, RecipePhotoKey> = mapOf(
        "seed_01" to RecipePhotoKey.SEED_01_BANANA_OATS,
        "seed_02" to RecipePhotoKey.SEED_02_TUNA_CHICKPEA,
        "seed_03" to RecipePhotoKey.SEED_03_KISIR,
        "seed_04" to RecipePhotoKey.SEED_04_LOR_WRAP,
        "seed_05" to RecipePhotoKey.SEED_05_OVERNIGHT_OATS,
        "seed_06" to RecipePhotoKey.SEED_06_TUNA_SANDWICH,
        "seed_07" to RecipePhotoKey.SEED_07_COUSCOUS_YOGURT,
        "seed_08" to RecipePhotoKey.SEED_08_LENTIL_WRAP,
        "seed_09" to RecipePhotoKey.SEED_09_PROTEIN_SHAKE_BOWL,
        "seed_10" to RecipePhotoKey.SEED_10_PB_BANANA_TOAST,
        "seed_11" to RecipePhotoKey.SEED_11_KASAR_LAVAS,
        "seed_12" to RecipePhotoKey.SEED_12_CORN_CHEESE_NOODLE,
        "seed_13" to RecipePhotoKey.SEED_13_MUG_COCOA_CAKE,
        "seed_14" to RecipePhotoKey.SEED_14_BEAN_PIYAZ,
        "seed_15" to RecipePhotoKey.SEED_15_YOGURT_TURKEY_BOWL,
        "seed_16" to RecipePhotoKey.SEED_16_SIMIT_LABNE_OLIVE,
        "seed_17" to RecipePhotoKey.SEED_17_SOUP_CROUTON,
        "seed_18" to RecipePhotoKey.SEED_18_TAHINI_APPLE_OATS,
        "seed_19" to RecipePhotoKey.SEED_19_CHICKPEA_CHEESE_BOWL,
        "seed_20" to RecipePhotoKey.SEED_20_YOGURT_ALMOND_BOWL,
        "seed_21" to RecipePhotoKey.SEED_21_MUG_BROWNIE,
        "seed_22" to RecipePhotoKey.SEED_22_DATE_ENERGY_BALLS,
        "seed_23" to RecipePhotoKey.SEED_23_ICED_FROTHY_COFFEE,
        "seed_24" to RecipePhotoKey.SEED_24_MOSAIC_CAKE,
        "seed_25" to RecipePhotoKey.SEED_25_TIRAMISU,
        "seed_26" to RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE,
        "seed_27" to RecipePhotoKey.SEED_27_CHOCO_HAZELNUT_CAKE,
        "seed_28" to RecipePhotoKey.SEED_28_CIGKOFTE_PLATTER,
        "seed_29" to RecipePhotoKey.SEED_29_PROTEIN_BAR,
        "seed_30" to RecipePhotoKey.SEED_30_BIRTHDAY_FRUIT_CAKE,
        "seed_31" to RecipePhotoKey.SEED_31_MEZE_FEAST,
        "seed_32" to RecipePhotoKey.SEED_32_PUDDING_BISCUIT_CUP,
        "seed_33" to RecipePhotoKey.SEED_33_ESPRESSO_AFFOGATO,
        "seed_34" to RecipePhotoKey.SEED_34_BROWNIE_ICECREAM,
        "seed_35" to RecipePhotoKey.SEED_35_ICECREAM_SANDWICH,
        "seed_36" to RecipePhotoKey.SEED_36_CHOCO_BANANA_SHAKE,
        "seed_37" to RecipePhotoKey.SEED_37_SPICY_TOMATO_NOODLE,
        "seed_38" to RecipePhotoKey.SEED_38_SIMIT_VEGGIE_BREAKFAST,
        "seed_39" to RecipePhotoKey.SEED_39_WARM_PUDDING,
        "seed_40" to RecipePhotoKey.SEED_40_OAT_BISCUIT_MILK_BOWL,
        "seed_41" to RecipePhotoKey.SEED_41_CIGKOFTE_WRAP_AYRAN,
        "seed_42" to RecipePhotoKey.SEED_42_SIMIT_PEYNIR_AYRAN,
        "seed_43" to RecipePhotoKey.SEED_43_CRISPY_CHICKPEA_BOREK,
        "seed_44" to RecipePhotoKey.SEED_44_TAHINI_LENTIL_SOUP,
        "seed_45" to RecipePhotoKey.SEED_45_COUSCOUS_TURKEY_RISOTTO,
        "seed_46" to RecipePhotoKey.SEED_46_CARAMEL_APPLE_PANCAKE,
        "seed_47" to RecipePhotoKey.SEED_47_BEAN_SHAKSHUKA,
        "seed_48" to RecipePhotoKey.SEED_48_MOLASSES_OAT_HALVA,
        "seed_49" to RecipePhotoKey.SEED_49_CHICKPEA_LOR_SALAD,
        "seed_50" to RecipePhotoKey.SEED_50_TUNA_BEAN_AVOCADO_BOWL,
        "seed_51" to RecipePhotoKey.SEED_51_KEFIR_OAT_RECOVERY_BOWL,
        "seed_52" to RecipePhotoKey.SEED_52_AVOCADO_TURKEY_WRAP,
        "seed_53" to RecipePhotoKey.SEED_53_CHICKEN_RICE_BULK,
        "seed_54" to RecipePhotoKey.SEED_54_CHICKEN_WHOLE_WHEAT_PASTA,
        "seed_55" to RecipePhotoKey.SEED_55_LOR_AVOCADO_OMELET,
        "seed_56" to RecipePhotoKey.SEED_56_BEAN_CHICKPEA_PROTEIN_BOWL,
        "seed_57" to RecipePhotoKey.SEED_57_ITALIAN_PASTA_POMODORO,
        "seed_58" to RecipePhotoKey.SEED_58_MEXICAN_QUESADILLA,
        "seed_59" to RecipePhotoKey.SEED_59_JAPANESE_TUNA_DONBURI,
        "seed_60" to RecipePhotoKey.SEED_60_AUSTRALIAN_SMASHED_AVO,
        "seed_61" to RecipePhotoKey.SEED_61_FRENCH_PAIN_PERDU,
        "seed_62" to RecipePhotoKey.SEED_62_SWISS_BIRCHER_MUESLI,
        "seed_63" to RecipePhotoKey.SEED_63_ITALIAN_MUG_TIRAMISU,
        "seed_64" to RecipePhotoKey.SEED_64_BRITISH_BANOFFEE_BOWL,
        "seed_65" to RecipePhotoKey.SEED_65_AMERICAN_PB_BROWNIE,
        "seed_66" to RecipePhotoKey.SEED_66_LEBANESE_HUMMUS_LAVASH,
        "seed_67" to RecipePhotoKey.SEED_67_SPANISH_PAN_CON_TOMATE,
        "seed_68" to RecipePhotoKey.SEED_68_GREEK_HONEY_YOGURT_PARFAIT,
        "seed_69" to RecipePhotoKey.SEED_69_KOREAN_SPICY_RAMEN,
        "seed_70" to RecipePhotoKey.SEED_70_KOREAN_STREET_TOAST,
        "seed_71" to RecipePhotoKey.SEED_71_ITALIAN_FRITTATA,
        "seed_72" to RecipePhotoKey.SEED_72_ITALIAN_CAPRESE_PLATE,
        "seed_73" to RecipePhotoKey.SEED_73_MEXICAN_HUEVOS_RANCHEROS,
        "seed_74" to RecipePhotoKey.SEED_74_MEXICAN_GUACAMOLE_CHIPS,
        "seed_75" to RecipePhotoKey.SEED_75_FRENCH_CHOCO_BANANA_CREPE,
        "seed_76" to RecipePhotoKey.SEED_76_FRENCH_CHICKEN_GALETTE,
        "seed_77" to RecipePhotoKey.SEED_77_SPANISH_CHICKEN_PAELLA,
        "seed_78" to RecipePhotoKey.SEED_78_GREEK_HORIATIKI_SALAD,
        "seed_79" to RecipePhotoKey.SEED_79_AMERICAN_PROTEIN_PANCAKES,
        "seed_80" to RecipePhotoKey.SEED_80_JAPANESE_FRUIT_SANDO,
        "seed_81" to RecipePhotoKey.SEED_81_BRITISH_BEANS_TOAST,
        "seed_82" to RecipePhotoKey.SEED_82_BRITISH_ETON_MESS,
        "seed_83" to RecipePhotoKey.SEED_83_AUSTRALIAN_LAMINGTON,
        "seed_84" to RecipePhotoKey.SEED_84_AUSTRALIAN_AVO_WRAP,
        "seed_85" to RecipePhotoKey.SEED_85_SWISS_CHEESE_FONDUE,
        "seed_86" to RecipePhotoKey.SEED_86_SWISS_HOT_CHOCO,
        "seed_87" to RecipePhotoKey.SEED_87_LEBANESE_TABBOULEH,
        "seed_88" to RecipePhotoKey.SEED_88_LEBANESE_LABNEH_PLATE,
        "seed_89" to RecipePhotoKey.SEED_89_KOREAN_KIMBAP_BOWL,
        "seed_90" to RecipePhotoKey.SEED_90_JAPANESE_TERIYAKI_BOWL,
        "seed_91" to RecipePhotoKey.SEED_91_SPANISH_GAZPACHO,
        "seed_92" to RecipePhotoKey.SEED_92_GREEK_TZATZIKI_LAVASH
    )

    private val profiles: List<PhotoProfile> = listOf(
        PhotoProfile(
            key = RecipePhotoKey.SEED_01_BANANA_OATS,
            category = RecipeCategory.KAHVALTI,
            titleKeywords = listOf("yulaf lapa", "muzlu yulaf", "süt kasesi", "sut kasesi", "yulaflı"),
            ingredients = listOf("yulaf ezmesi", "muz", "tarçın", "bal", "süt", "yulaflı bisküvi")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_02_TUNA_CHICKPEA,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("ton balıklı nohut", "nohut salata", "ton balık"),
            ingredients = listOf("konserve ton balığı", "haşlanmış nohut konserve", "limon suyu", "zeytinyağı")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_07_COUSCOUS_YOGURT,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("kuskus", "yoğurt salata", "yogurt salata", "kısır", "kisir"),
            ingredients = listOf("kuskus", "yoğurt", "haşlanmış mısır konserve", "salatalık", "ince bulgur")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_08_LENTIL_WRAP,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("mercimek", "piyaz dürüm", "dürüm", "durum", "çiğ köfte", "cig kofte"),
            ingredients = listOf("lavaş", "haşlanmış mercimek konserve", "domates", "nar ekşisi", "zeytinyağı", "hazır çiğ köfte")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_13_MUG_COCOA_CAKE,
            category = RecipeCategory.KEK_TATLI,
            titleKeywords = listOf("kupa", "puding", "brownie", "sıcak kakaolu", "sicak kakaolu", "yulaf kek"),
            ingredients = listOf("kakao", "süt", "puding tozu", "muz", "yulaf ezmesi", "bitter çikolata", "bal")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_14_BEAN_PIYAZ,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("fasulye", "piyaz", "salata"),
            ingredients = listOf("haşlanmış fasulye konserve", "domates", "yeşil biber", "limon suyu", "zeytinyağı")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_15_YOGURT_TURKEY_BOWL,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("süzme yoğurt", "hindi füme", "hindi fume", "kase"),
            ingredients = listOf("süzme yoğurt", "hindi füme", "salatalık", "ceviz içi", "yoğurt")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_19_CHICKPEA_CHEESE_BOWL,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("nohutlu", "sıcak kase", "sicak kase", "salçalı", "peynirli"),
            ingredients = listOf("haşlanmış nohut konserve", "salça", "beyaz peynir", "zeytinyağı")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_20_YOGURT_ALMOND_BOWL,
            category = RecipeCategory.ATISTIRMALIK,
            titleKeywords = listOf("enerji kase", "elma", "badem", "tahin", "pekmez", "yoğurtlu"),
            ingredients = listOf("yoğurt", "elma", "çiğ badem", "kuru üzüm", "tarçın", "tahin", "pekmez")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_25_TIRAMISU,
            category = RecipeCategory.KEK_TATLI,
            titleKeywords = listOf("tiramisu", "kedi dili", "kahveli tatlı", "puding kup"),
            ingredients = listOf("kedi dili bisküvi", "labne", "krem şanti", "granül kahve", "kakao", "süt")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE,
            category = RecipeCategory.KEK_TATLI,
            titleKeywords = listOf("çilek", "cilek", "cheesecake", "kup", "sandviç", "dondurma sandviç"),
            ingredients = listOf("çilek", "çilekli dondurma", "yulaflı bisküvi", "labne", "sıvı krema", "petibör bisküvi")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_27_CHOCO_HAZELNUT_CAKE,
            category = RecipeCategory.KEK_TATLI,
            titleKeywords = listOf("tepsi kek", "fındıklı", "protein bar", "bar", "enerji top", "çikolatalı kek"),
            ingredients = listOf("fındık kreması", "sütlü çikolata", "bitter çikolata", "kakao", "un", "fıstık ezmesi", "hurma", "çiğ badem")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_31_MEZE_FEAST,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("ziyafet", "sofra", "meze", "tabağı", "tabagi", "tortilla"),
            ingredients = listOf("kaşar peyniri", "beyaz peynir", "hindi füme", "lavaş", "ceviz içi", "çiğ badem", "tortilla cips")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_37_SPICY_TOMATO_NOODLE,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("acılı noodle", "acili noodle", "domatesli noodle", "biberli noodle"),
            ingredients = listOf("hazır noodle", "domates", "yeşil biber")
        ),
        PhotoProfile(
            key = RecipePhotoKey.SEED_38_SIMIT_VEGGIE_BREAKFAST,
            category = RecipeCategory.KAHVALTI,
            titleKeywords = listOf("ekonomik kahvaltı", "sebzeli", "beyaz peynir", "simit"),
            ingredients = listOf("simit", "domates", "salatalık", "yeşil biber", "beyaz peynir", "ayran")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_OATS_BOWL,
            category = RecipeCategory.KAHVALTI,
            titleKeywords = listOf("gece yulaf", "chia", "fıstık ezmeli", "fistik ezmeli", "ekmek"),
            ingredients = listOf("yulaf ezmesi", "fıstık ezmesi", "chia tohumu", "yoğurt", "bal", "muz", "tam buğday ekmek")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_WRAP_DURUM,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("dürüm", "durum", "lavaş", "lavas", "kaşarlı", "kasarli", "çiğ köfte", "ayran"),
            ingredients = listOf("lavaş", "lor peyniri", "kaşar peyniri", "marul", "domates", "hindi füme", "ayran", "hazır çiğ köfte")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_NOODLE_SOUP,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("noodle", "çorba", "corba", "kruton", "makarna"),
            ingredients = listOf("hazır noodle", "hazır çorba", "haşlanmış mısır konserve", "kaşar peyniri", "tam buğday ekmek")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_BREAKFAST_SIMIT,
            category = RecipeCategory.KAHVALTI,
            titleKeywords = listOf("simit", "labne", "zeytin", "kahvaltı", "kahvalti"),
            ingredients = listOf("simit", "labne", "zeytin", "domates")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_CAKE_DESSERT,
            category = RecipeCategory.KEK_TATLI,
            titleKeywords = listOf("mozaik", "pasta", "doğum günü", "dogum gunu", "bisküvili"),
            ingredients = listOf("petibör bisküvi", "tereyağı", "bitter çikolata", "kakao", "ceviz içi", "sıvı krema")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_ICECREAM_SHAKE,
            category = RecipeCategory.ATISTIRMALIK,
            titleKeywords = listOf("milkshake", "shake", "dondurma", "affogato", "kahve", "buzlu"),
            ingredients = listOf("kakaolu dondurma", "vanilyalı dondurma", "granül kahve", "süt", "muz", "kakao", "lor peyniri")
        ),
        PhotoProfile(
            key = RecipePhotoKey.FOOD_TUNA_SALAD,
            category = RecipeCategory.YEMEK,
            titleKeywords = listOf("sandviç", "sandvic", "ton balıklı", "ton balikli"),
            ingredients = listOf("tam buğday ekmek", "konserve ton balığı", "haşlanmış mısır konserve", "marul", "limon suyu")
        )
    )

    fun match(recipe: Recipe): PhotoMatchResult {
        exactSeedMap[recipe.id]?.let { exact ->
            return PhotoMatchResult(
                key = exact,
                matchedTags = recipe.ingredients.take(4).map { it.name }
            )
        }
        return matchByContent(
            title = recipe.title,
            ingredientNames = recipe.ingredients.map { it.name },
            category = recipe.category
        )
    }

    fun matchByContent(
        title: String,
        ingredientNames: List<String>,
        category: RecipeCategory
    ): PhotoMatchResult {
        val normTitle = TurkishText.foldForSearch(title)
        val normIngredients = ingredientNames.map { it to TurkishText.foldForSearch(it) }

        var bestProfile = profiles.first()
        var bestScore = -1
        var bestMatched = emptyList<String>()

        for (profile in profiles) {
            var score = 0
            val matched = mutableListOf<String>()

            if (profile.category == category) score += 2

            for (kw in profile.titleKeywords) {
                val normKw = TurkishText.foldForSearch(kw)
                if (normKw.isNotBlank() && normTitle.contains(normKw)) {
                    score += 5
                }
            }

            for (profileIng in profile.ingredients) {
                val normProfIng = TurkishText.foldForSearch(profileIng)
                val hit = normIngredients.firstOrNull { (_, normIng) ->
                    normIng == normProfIng ||
                        (normIng.length >= 3 && (normProfIng.contains(normIng) || normIng.contains(normProfIng)))
                }
                if (hit != null) {
                    score += 4
                    if (hit.first !in matched) matched += hit.first
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestProfile = profile
                bestMatched = matched
            }
        }

        return PhotoMatchResult(
            key = bestProfile.key,
            matchedTags = bestMatched.ifEmpty { ingredientNames.take(3) }
        )
    }
}
