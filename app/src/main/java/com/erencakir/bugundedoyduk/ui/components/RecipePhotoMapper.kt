package com.erencakir.bugundedoyduk.ui.components

import androidx.annotation.DrawableRes
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.domain.TurkishText

object RecipePhotoMapper {

    @DrawableRes
    fun drawableFor(recipe: Recipe): Int {
        val text = TurkishText.normalize("${recipe.title} ${recipe.ingredients.joinToString(" ") { it.name }}")
        return when {
            text.contains("dondurma") || text.contains("milkshake") || text.contains("affogato") || text.contains("kahve") ->
                R.drawable.food_icecream_shake
            text.contains("pasta") || text.contains("kek") || text.contains("brownie") ||
                text.contains("tiramisu") || text.contains("cheesecake") || text.contains("puding") ||
                text.contains("bisküvi") || text.contains("biskuvi") || text.contains("enerji top") || text.contains("bar") ->
                R.drawable.food_cake_dessert
            text.contains("simit") || text.contains("kahvaltı") || text.contains("kahvalti") ||
                (text.contains("ekmek") && !text.contains("ton")) ->
                R.drawable.food_breakfast_simit
            text.contains("dürüm") || text.contains("durum") || text.contains("lavaş") ||
                text.contains("lavas") || text.contains("çiğ köfte") || text.contains("cig kofte") ->
                R.drawable.food_wrap_durum
            text.contains("noodle") || text.contains("çorba") || text.contains("corba") ||
                text.contains("kuskus") || text.contains("kısır") || text.contains("kisir") ->
                R.drawable.food_noodle_soup
            text.contains("ton bal") || text.contains("nohut") || text.contains("fasulye") ||
                text.contains("mercimek") || text.contains("hindi") ->
                R.drawable.food_tuna_salad
            text.contains("yulaf") || text.contains("yoğurt") || text.contains("yogurt") || text.contains("chia") ->
                R.drawable.food_oats_bowl
            recipe.category == RecipeCategory.KEK_TATLI -> R.drawable.food_cake_dessert
            recipe.category == RecipeCategory.KAHVALTI -> R.drawable.food_breakfast_simit
            recipe.category == RecipeCategory.ATISTIRMALIK -> R.drawable.food_oats_bowl
            else -> R.drawable.food_tuna_salad
        }
    }
}
