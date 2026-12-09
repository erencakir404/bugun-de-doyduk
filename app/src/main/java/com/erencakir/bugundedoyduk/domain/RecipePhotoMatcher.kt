package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory

enum class RecipePhotoKey {
    SEED_01_BANANA_OATS,
    SEED_02_TUNA_CHICKPEA,
    SEED_07_COUSCOUS_YOGURT,
    SEED_08_LENTIL_WRAP,
    SEED_13_MUG_COCOA_CAKE,
    SEED_14_BEAN_PIYAZ,
    SEED_15_YOGURT_TURKEY_BOWL,
    SEED_19_CHICKPEA_CHEESE_BOWL,
    SEED_20_YOGURT_ALMOND_BOWL,
    SEED_25_TIRAMISU,
    SEED_26_STRAWBERRY_CHEESECAKE,
    SEED_27_CHOCO_HAZELNUT_CAKE,
    SEED_31_MEZE_FEAST,
    SEED_37_SPICY_TOMATO_NOODLE,
    SEED_38_SIMIT_VEGGIE_BREAKFAST,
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

    private val exactSeedMap: Map<String, RecipePhotoKey> = mapOf(
        "seed_01" to RecipePhotoKey.SEED_01_BANANA_OATS,
        "seed_02" to RecipePhotoKey.SEED_02_TUNA_CHICKPEA,
        "seed_04" to RecipePhotoKey.FOOD_WRAP_DURUM,
        "seed_05" to RecipePhotoKey.FOOD_OATS_BOWL,
        "seed_06" to RecipePhotoKey.FOOD_TUNA_SALAD,
        "seed_07" to RecipePhotoKey.SEED_07_COUSCOUS_YOGURT,
        "seed_08" to RecipePhotoKey.SEED_08_LENTIL_WRAP,
        "seed_12" to RecipePhotoKey.FOOD_NOODLE_SOUP,
        "seed_13" to RecipePhotoKey.SEED_13_MUG_COCOA_CAKE,
        "seed_14" to RecipePhotoKey.SEED_14_BEAN_PIYAZ,
        "seed_15" to RecipePhotoKey.SEED_15_YOGURT_TURKEY_BOWL,
        "seed_16" to RecipePhotoKey.FOOD_BREAKFAST_SIMIT,
        "seed_19" to RecipePhotoKey.SEED_19_CHICKPEA_CHEESE_BOWL,
        "seed_20" to RecipePhotoKey.SEED_20_YOGURT_ALMOND_BOWL,
        "seed_24" to RecipePhotoKey.FOOD_CAKE_DESSERT,
        "seed_25" to RecipePhotoKey.SEED_25_TIRAMISU,
        "seed_26" to RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE,
        "seed_27" to RecipePhotoKey.SEED_27_CHOCO_HAZELNUT_CAKE,
        "seed_31" to RecipePhotoKey.SEED_31_MEZE_FEAST,
        "seed_36" to RecipePhotoKey.FOOD_ICECREAM_SHAKE,
        "seed_37" to RecipePhotoKey.SEED_37_SPICY_TOMATO_NOODLE,
        "seed_38" to RecipePhotoKey.SEED_38_SIMIT_VEGGIE_BREAKFAST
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
