package com.erencakir.bugundedoyduk.domain

import com.erencakir.bugundedoyduk.data.model.Recipe

/**
 * Ülke / Dünya Mutfağı sınıflandırması.
 * Mevcut Room v7 şemasını bozmadan her tarifi ID ve başlık/açıklamasına göre deterministik olarak
 * ait olduğu ülke mutfağına eşler.
 */
enum class RecipeCuisine(val label: String, val flag: String) {
    TUMU("Tümü", "🌍"),
    TURKIYE("Türkiye", "🇹🇷"),
    ITALYA("İtalya", "🇮🇹"),
    MEKSIKA("Meksika", "🇲🇽"),
    JAPONYA("Japonya", "🇯🇵"),
    KORE("Güney Kore", "🇰🇷"),
    FRANSA("Fransa", "🇫🇷"),
    ISPANYA("İspanya", "🇪🇸"),
    YUNANISTAN("Yunanistan", "🇬🇷"),
    AMERIKA("Amerika", "🇺🇸"),
    LUBNAN("Lübnan", "🇱🇧"),
    INGILTERE("İngiltere", "🇬🇧"),
    AVUSTRALYA("Avustralya", "🇦🇺"),
    ISVICRE("İsviçre", "🇨🇭");

    val chipLabel: String
        get() = "$flag $label"

    companion object {
        private val exactSeedCuisine: Map<String, RecipeCuisine> = mapOf(
            "seed_25" to ITALYA,
            "seed_33" to ITALYA,
            "seed_45" to ITALYA,
            "seed_50" to MEKSIKA,
            "seed_57" to ITALYA,
            "seed_58" to MEKSIKA,
            "seed_59" to JAPONYA,
            "seed_60" to AVUSTRALYA,
            "seed_61" to FRANSA,
            "seed_62" to ISVICRE,
            "seed_63" to ITALYA,
            "seed_64" to INGILTERE,
            "seed_65" to AMERIKA,
            "seed_66" to LUBNAN,
            "seed_67" to ISPANYA,
            "seed_68" to YUNANISTAN,
            "seed_69" to KORE,
            "seed_70" to KORE,
            "seed_71" to ITALYA,
            "seed_72" to ITALYA,
            "seed_73" to MEKSIKA,
            "seed_74" to MEKSIKA,
            "seed_75" to FRANSA,
            "seed_76" to FRANSA,
            "seed_77" to ISPANYA,
            "seed_78" to YUNANISTAN,
            "seed_79" to AMERIKA,
            "seed_80" to JAPONYA,
            "seed_81" to INGILTERE,
            "seed_82" to INGILTERE,
            "seed_83" to AVUSTRALYA,
            "seed_84" to AVUSTRALYA,
            "seed_85" to ISVICRE,
            "seed_86" to ISVICRE,
            "seed_87" to LUBNAN,
            "seed_88" to LUBNAN,
            "seed_89" to KORE,
            "seed_90" to JAPONYA,
            "seed_91" to ISPANYA,
            "seed_92" to YUNANISTAN
        )

        fun resolveFor(recipe: Recipe): RecipeCuisine {
            exactSeedCuisine[recipe.id]?.let { return it }
            val text = TurkishText.normalize("${recipe.title} ${recipe.description}")
            return when {
                "italyan" in text || "pomodoro" in text || "tiramisu" in text || "affogato" in text ||
                    "frittata" in text || "caprese" in text || "risotto" in text -> ITALYA
                "meksika" in text || "quesadilla" in text || "guacamole" in text || "huevos" in text -> MEKSIKA
                "japon" in text || "donburi" in text || "onigiri" in text || "sando" in text -> JAPONYA
                "kore" in text || "ramen" in text || "gilgeori" in text -> KORE
                "fransiz" in text || "pain perdu" in text || "galette" in text || "krep" in text -> FRANSA
                "ispanyol" in text || "pan con tomate" in text || "paella" in text -> ISPANYA
                "yunan" in text || "horiatiki" in text -> YUNANISTAN
                "amerikan" in text || "brownie" in text || "pankek" in text -> AMERIKA
                "lubnan" in text || "humus" in text -> LUBNAN
                "ingiliz" in text || "banoffee" in text -> INGILTERE
                "avustralya" in text || "smashed avo" in text -> AVUSTRALYA
                "isvicre" in text || "bircher" in text -> ISVICRE
                else -> TURKIYE
            }
        }
    }
}
