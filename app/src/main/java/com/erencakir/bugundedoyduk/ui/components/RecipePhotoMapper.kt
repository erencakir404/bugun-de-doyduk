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
        RecipePhotoKey.SEED_07_COUSCOUS_YOGURT -> R.drawable.recipe_seed_07
        RecipePhotoKey.SEED_08_LENTIL_WRAP -> R.drawable.recipe_seed_08
        RecipePhotoKey.SEED_13_MUG_COCOA_CAKE -> R.drawable.recipe_seed_13
        RecipePhotoKey.SEED_14_BEAN_PIYAZ -> R.drawable.recipe_seed_14
        RecipePhotoKey.SEED_15_YOGURT_TURKEY_BOWL -> R.drawable.recipe_seed_15
        RecipePhotoKey.SEED_19_CHICKPEA_CHEESE_BOWL -> R.drawable.recipe_seed_19
        RecipePhotoKey.SEED_20_YOGURT_ALMOND_BOWL -> R.drawable.recipe_seed_20
        RecipePhotoKey.SEED_25_TIRAMISU -> R.drawable.recipe_seed_25
        RecipePhotoKey.SEED_26_STRAWBERRY_CHEESECAKE -> R.drawable.recipe_seed_26
        RecipePhotoKey.SEED_27_CHOCO_HAZELNUT_CAKE -> R.drawable.recipe_seed_27
        RecipePhotoKey.SEED_31_MEZE_FEAST -> R.drawable.recipe_seed_31
        RecipePhotoKey.SEED_37_SPICY_TOMATO_NOODLE -> R.drawable.recipe_seed_37
        RecipePhotoKey.SEED_38_SIMIT_VEGGIE_BREAKFAST -> R.drawable.recipe_seed_38
        RecipePhotoKey.FOOD_OATS_BOWL -> R.drawable.food_oats_bowl
        RecipePhotoKey.FOOD_WRAP_DURUM -> R.drawable.food_wrap_durum
        RecipePhotoKey.FOOD_NOODLE_SOUP -> R.drawable.food_noodle_soup
        RecipePhotoKey.FOOD_BREAKFAST_SIMIT -> R.drawable.food_breakfast_simit
        RecipePhotoKey.FOOD_CAKE_DESSERT -> R.drawable.food_cake_dessert
        RecipePhotoKey.FOOD_ICECREAM_SHAKE -> R.drawable.food_icecream_shake
        RecipePhotoKey.FOOD_TUNA_SALAD -> R.drawable.food_tuna_salad
    }
}
