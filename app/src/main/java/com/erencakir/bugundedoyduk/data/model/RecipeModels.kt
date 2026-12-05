package com.erencakir.bugundedoyduk.data.model

import androidx.annotation.Keep
import kotlinx.serialization.Serializable

@Keep
enum class EquipmentType(val label: String) {
    PISIRMESIZ("Pişirmesiz"),
    KETTLE("Kettle"),
    MIKRODALGA_ORTAK_MUTFAK("Mikrodalga (Ortak Mutfak)")
}

@Keep
enum class RecipeCategory(val label: String) {
    YEMEK("Yemek"),
    KAHVALTI("Kahvaltı"),
    KEK_TATLI("Kek & Tatlı"),
    ATISTIRMALIK("Atıştırmalık")
}

@Keep
enum class RecipeSource {
    SEED,
    COMMUNITY
}

@Keep
@Serializable
data class IngredientItem(
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = ""
)

@Keep
data class Recipe(
    val id: String,
    val title: String,
    val description: String,
    val ingredients: List<IngredientItem>,
    val steps: List<String>,
    val equipment: EquipmentType,
    val category: RecipeCategory = RecipeCategory.YEMEK,
    val portions: Int,
    val prepMinutes: Int,
    val proteinGrams: Int,
    val kcal: Int,
    val isSporcu: Boolean,
    val source: RecipeSource,
    val authorName: String,
    val createdAt: Long
)

@Keep
data class IngredientPrice(
    val name: String,
    val unit: String,
    val unitPriceTl: Double,
    val updatedLabel: String
)
