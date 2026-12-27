package com.erencakir.bugundedoyduk.ui.components

import androidx.annotation.DrawableRes
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.domain.PhotoMatchResult
import com.erencakir.bugundedoyduk.domain.RecipePhotoKey
import com.erencakir.bugundedoyduk.domain.RecipePhotoMatcher

object RecipePhotoMapper {

    @DrawableRes
    fun drawableFor(recipe: Recipe): Int = drawableForKey(RecipePhotoMatcher.match(recipe).key)

    fun matchForDraft(
        title: String,
        ingredientNames: List<String>,
        category: RecipeCategory
    ): Pair<Int, PhotoMatchResult> {
        val result = RecipePhotoMatcher.matchByContent(title, ingredientNames, category)
        return drawableForKey(result.key) to result
    }

    @DrawableRes
    fun drawableForKey(key: RecipePhotoKey): Int = when (key) {
        RecipePhotoKey.SEED_01_BANANA_OATS -> R.drawable.recipe_seed_01
        RecipePhotoKey.SEED_02_TUNA_CHICKPEA -> R.drawable.recipe_seed_02
        RecipePhotoKey.SEED_03_KISIR -> R.drawable.recipe_seed_03
        RecipePhotoKey.SEED_04_LOR_WRAP -> R.drawable.recipe_seed_04
        RecipePhotoKey.SEED_05_OVERNIGHT_OATS -> R.drawable.recipe_seed_05
        RecipePhotoKey.SEED_06_TUNA_SANDWICH -> R.drawable.recipe_seed_06
        RecipePhotoKey.SEED_07_COUSCOUS_YOGURT -> R.drawable.recipe_seed_07
        RecipePhotoKey.SEED_08_LENTIL_WRAP -> R.drawable.recipe_seed_08
        RecipePhotoKey.SEED_09_PROTEIN_SHAKE_BOWL -> R.drawable.recipe_seed_09
        RecipePhotoKey.SEED_10_PB_BANANA_TOAST -> R.drawable.recipe_seed_10
        RecipePhotoKey.SEED_11_KASAR_LAVAS -> R.drawable.recipe_seed_11
        RecipePhotoKey.SEED_12_CORN_CHEESE_NOODLE -> R.drawable.recipe_seed_12
        RecipePhotoKey.SEED_13_MUG_COCOA_CAKE -> R.drawable.recipe_seed_13
        RecipePhotoKey.SEED_14_BEAN_PIYAZ -> R.drawable.recipe_seed_14
        RecipePhotoKey.SEED_15_YOGURT_TURKEY_BOWL -> R.drawable.recipe_seed_15
        RecipePhotoKey.SEED_16_SIMIT_LABNE_OLIVE -> R.drawable.recipe_seed_16
        RecipePhotoKey.SEED_17_SOUP_CROUTON -> R.drawable.recipe_seed_17
        RecipePhotoKey.SEED_18_TAHINI_APPLE_OATS -> R.drawable.recipe_seed_18
        RecipePhotoKey.SEED_19_CHICKPEA_CHEESE_BOWL -> R.drawable.recipe_seed_19
        RecipePhotoKey.SEED_20_YOGURT_ALMOND_BOWL -> R.drawable.recipe_seed_20
        RecipePhotoKey.SEED_21_MUG_BROWNIE -> R.drawable.recipe_seed_21
        RecipePhotoKey.SEED_22_DATE_ENERGY_BALLS -> R.drawable.recipe_seed_22
        RecipePhotoKey.SEED_23_ICED_FROTHY_COFFEE -> R.drawable.recipe_seed_23
        RecipePhotoKey.SEED_24_MOSAIC_CAKE -> R.drawable.recipe_seed_24
        RecipePhotoKey.SEED_25_TIRAMISU -> R.drawable.recipe_seed_25
        RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE -> R.drawable.recipe_seed_26
        RecipePhotoKey.SEED_27_CHOCO_HAZELNUT_CAKE -> R.drawable.recipe_seed_27
        RecipePhotoKey.SEED_28_CIGKOFTE_PLATTER -> R.drawable.recipe_seed_28
        RecipePhotoKey.SEED_29_PROTEIN_BAR -> R.drawable.recipe_seed_29
        RecipePhotoKey.SEED_30_BIRTHDAY_FRUIT_CAKE -> R.drawable.recipe_seed_30
        RecipePhotoKey.SEED_31_MEZE_FEAST -> R.drawable.recipe_seed_31
        RecipePhotoKey.SEED_32_PUDDING_BISCUIT_CUP -> R.drawable.recipe_seed_32
        RecipePhotoKey.SEED_33_ESPRESSO_AFFOGATO -> R.drawable.recipe_seed_33
        RecipePhotoKey.SEED_34_BROWNIE_ICECREAM -> R.drawable.recipe_seed_34
        RecipePhotoKey.SEED_35_ICECREAM_SANDWICH -> R.drawable.recipe_seed_35
        RecipePhotoKey.SEED_36_CHOCO_BANANA_SHAKE -> R.drawable.recipe_seed_36
        RecipePhotoKey.SEED_37_SPICY_TOMATO_NOODLE -> R.drawable.recipe_seed_37
        RecipePhotoKey.SEED_38_SIMIT_VEGGIE_BREAKFAST -> R.drawable.recipe_seed_38
        RecipePhotoKey.SEED_39_WARM_PUDDING -> R.drawable.recipe_seed_39
        RecipePhotoKey.SEED_40_OAT_BISCUIT_MILK_BOWL -> R.drawable.recipe_seed_40
        RecipePhotoKey.SEED_41_CIGKOFTE_WRAP_AYRAN -> R.drawable.recipe_seed_41
        RecipePhotoKey.SEED_42_SIMIT_PEYNIR_AYRAN -> R.drawable.recipe_seed_42
        RecipePhotoKey.SEED_43_CRISPY_CHICKPEA_BOREK -> R.drawable.recipe_seed_43
        RecipePhotoKey.SEED_44_TAHINI_LENTIL_SOUP -> R.drawable.recipe_seed_44
        RecipePhotoKey.SEED_45_COUSCOUS_TURKEY_RISOTTO -> R.drawable.recipe_seed_45
        RecipePhotoKey.SEED_46_CARAMEL_APPLE_PANCAKE -> R.drawable.recipe_seed_46
        RecipePhotoKey.SEED_47_BEAN_SHAKSHUKA -> R.drawable.recipe_seed_47
        RecipePhotoKey.SEED_48_MOLASSES_OAT_HALVA -> R.drawable.recipe_seed_48
        RecipePhotoKey.SEED_49_CHICKPEA_LOR_SALAD -> R.drawable.recipe_seed_49
        RecipePhotoKey.SEED_50_TUNA_BEAN_AVOCADO_BOWL -> R.drawable.recipe_seed_50
        RecipePhotoKey.SEED_51_KEFIR_OAT_RECOVERY_BOWL -> R.drawable.recipe_seed_51
        RecipePhotoKey.SEED_52_AVOCADO_TURKEY_WRAP -> R.drawable.recipe_seed_52
        RecipePhotoKey.SEED_53_CHICKEN_RICE_BULK -> R.drawable.recipe_seed_53
        RecipePhotoKey.SEED_54_CHICKEN_WHOLE_WHEAT_PASTA -> R.drawable.recipe_seed_54
        RecipePhotoKey.SEED_55_LOR_AVOCADO_OMELET -> R.drawable.recipe_seed_55
        RecipePhotoKey.SEED_56_BEAN_CHICKPEA_PROTEIN_BOWL -> R.drawable.recipe_seed_56
        RecipePhotoKey.SEED_57_ITALIAN_PASTA_POMODORO -> R.drawable.recipe_seed_57
        RecipePhotoKey.SEED_58_MEXICAN_QUESADILLA -> R.drawable.recipe_seed_58
        RecipePhotoKey.SEED_59_JAPANESE_TUNA_DONBURI -> R.drawable.recipe_seed_59
        RecipePhotoKey.SEED_60_AUSTRALIAN_SMASHED_AVO -> R.drawable.recipe_seed_60
        RecipePhotoKey.SEED_61_FRENCH_PAIN_PERDU -> R.drawable.recipe_seed_61
        RecipePhotoKey.SEED_62_SWISS_BIRCHER_MUESLI -> R.drawable.recipe_seed_62
        RecipePhotoKey.SEED_63_ITALIAN_MUG_TIRAMISU -> R.drawable.recipe_seed_63
        RecipePhotoKey.SEED_64_BRITISH_BANOFFEE_BOWL -> R.drawable.recipe_seed_64
        RecipePhotoKey.SEED_65_AMERICAN_PB_BROWNIE -> R.drawable.recipe_seed_65
        RecipePhotoKey.SEED_66_LEBANESE_HUMMUS_LAVASH -> R.drawable.recipe_seed_66
        RecipePhotoKey.SEED_67_SPANISH_PAN_CON_TOMATE -> R.drawable.recipe_seed_67
        RecipePhotoKey.SEED_68_GREEK_HONEY_YOGURT_PARFAIT -> R.drawable.recipe_seed_68
        RecipePhotoKey.SEED_69_KOREAN_SPICY_RAMEN -> R.drawable.recipe_seed_69
        RecipePhotoKey.SEED_70_KOREAN_STREET_TOAST -> R.drawable.recipe_seed_70
        RecipePhotoKey.SEED_71_ITALIAN_FRITTATA -> R.drawable.recipe_seed_71
        RecipePhotoKey.SEED_72_ITALIAN_CAPRESE_PLATE -> R.drawable.recipe_seed_72
        RecipePhotoKey.SEED_73_MEXICAN_HUEVOS_RANCHEROS -> R.drawable.recipe_seed_73
        RecipePhotoKey.SEED_74_MEXICAN_GUACAMOLE_CHIPS -> R.drawable.recipe_seed_74
        RecipePhotoKey.SEED_75_FRENCH_CHOCO_BANANA_CREPE -> R.drawable.recipe_seed_75
        RecipePhotoKey.SEED_76_FRENCH_CHICKEN_GALETTE -> R.drawable.recipe_seed_76
        RecipePhotoKey.SEED_77_SPANISH_CHICKEN_PAELLA -> R.drawable.recipe_seed_77
        RecipePhotoKey.SEED_78_GREEK_HORIATIKI_SALAD -> R.drawable.recipe_seed_78
        RecipePhotoKey.SEED_79_AMERICAN_PROTEIN_PANCAKES -> R.drawable.recipe_seed_79
        RecipePhotoKey.SEED_80_JAPANESE_FRUIT_SANDO -> R.drawable.recipe_seed_80
        RecipePhotoKey.SEED_81_BRITISH_BEANS_TOAST -> R.drawable.recipe_seed_81
        RecipePhotoKey.SEED_82_BRITISH_ETON_MESS -> R.drawable.recipe_seed_82
        RecipePhotoKey.SEED_83_AUSTRALIAN_LAMINGTON -> R.drawable.recipe_seed_83
        RecipePhotoKey.SEED_84_AUSTRALIAN_AVO_WRAP -> R.drawable.recipe_seed_84
        RecipePhotoKey.SEED_85_SWISS_CHEESE_FONDUE -> R.drawable.recipe_seed_85
        RecipePhotoKey.SEED_86_SWISS_HOT_CHOCO -> R.drawable.recipe_seed_86
        RecipePhotoKey.SEED_87_LEBANESE_TABBOULEH -> R.drawable.recipe_seed_87
        RecipePhotoKey.SEED_88_LEBANESE_LABNEH_PLATE -> R.drawable.recipe_seed_88
        RecipePhotoKey.SEED_89_KOREAN_KIMBAP_BOWL -> R.drawable.recipe_seed_89
        RecipePhotoKey.SEED_90_JAPANESE_TERIYAKI_BOWL -> R.drawable.recipe_seed_90
        RecipePhotoKey.SEED_91_SPANISH_GAZPACHO -> R.drawable.recipe_seed_91
        RecipePhotoKey.SEED_92_GREEK_TZATZIKI_LAVASH -> R.drawable.recipe_seed_92
        RecipePhotoKey.FOOD_OATS_BOWL -> R.drawable.food_oats_bowl
        RecipePhotoKey.FOOD_WRAP_DURUM -> R.drawable.food_wrap_durum
        RecipePhotoKey.FOOD_NOODLE_SOUP -> R.drawable.food_noodle_soup
        RecipePhotoKey.FOOD_BREAKFAST_SIMIT -> R.drawable.food_breakfast_simit
        RecipePhotoKey.FOOD_CAKE_DESSERT -> R.drawable.food_cake_dessert
        RecipePhotoKey.FOOD_ICECREAM_SHAKE -> R.drawable.food_icecream_shake
        RecipePhotoKey.FOOD_TUNA_SALAD -> R.drawable.food_tuna_salad
    }
}
