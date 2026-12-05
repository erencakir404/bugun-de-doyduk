package com.erencakir.bugundedoyduk.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val ingredientsJson: String,
    val stepsJson: String,
    val equipment: String,
    @ColumnInfo(defaultValue = "YEMEK")
    val category: String = RecipeCategory.YEMEK.name,
    val portions: Int,
    val prepMinutes: Int,
    val proteinGrams: Int,
    val kcal: Int,
    val isSporcu: Boolean,
    val source: String,
    val authorName: String,
    val createdAt: Long
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val recipeId: String,
    val addedAt: Long
)

@Entity(tableName = "ingredient_prices")
data class IngredientPriceEntity(
    @PrimaryKey val name: String,
    val unit: String,
    val unitPriceTl: Double,
    @ColumnInfo(defaultValue = "0.0")
    val bimPriceTl: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val sokPriceTl: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val a101PriceTl: Double = 0.0,
    @ColumnInfo(defaultValue = "")
    val packageLabel: String = "",
    @ColumnInfo(defaultValue = "1.0")
    val packageUnits: Double = 1.0,
    @ColumnInfo(defaultValue = "0.0")
    val bimPackagePriceTl: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val sokPackagePriceTl: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val a101PackagePriceTl: Double = 0.0,
    @ColumnInfo(defaultValue = "0.0")
    val kcalPerUnit: Double = 0.0,
    val updatedLabel: String
)

private val localJson = Json { ignoreUnknownKeys = true }

fun RecipeEntity.toDomain(): Recipe {
    val ingredients = runCatching {
        localJson.decodeFromString<List<IngredientItem>>(ingredientsJson)
    }.getOrDefault(emptyList())
    val steps = runCatching {
        localJson.decodeFromString<List<String>>(stepsJson)
    }.getOrDefault(emptyList())
    val equip = runCatching { EquipmentType.valueOf(equipment) }.getOrDefault(EquipmentType.PISIRMESIZ)
    val cat = runCatching { RecipeCategory.valueOf(category) }.getOrDefault(RecipeCategory.YEMEK)
    val src = runCatching { RecipeSource.valueOf(source) }.getOrDefault(RecipeSource.SEED)
    return Recipe(
        id = id,
        title = title,
        description = description,
        ingredients = ingredients,
        steps = steps,
        equipment = equip,
        category = cat,
        portions = portions.coerceAtLeast(1),
        prepMinutes = prepMinutes.coerceAtLeast(1),
        proteinGrams = proteinGrams.coerceAtLeast(0),
        kcal = kcal.coerceAtLeast(0),
        isSporcu = isSporcu,
        source = src,
        authorName = authorName,
        createdAt = createdAt
    )
}

fun Recipe.toEntity(): RecipeEntity = RecipeEntity(
    id = id,
    title = title,
    description = description,
    ingredientsJson = localJson.encodeToString(ingredients),
    stepsJson = localJson.encodeToString(steps),
    equipment = equipment.name,
    category = category.name,
    portions = portions,
    prepMinutes = prepMinutes,
    proteinGrams = proteinGrams,
    kcal = kcal,
    isSporcu = isSporcu,
    source = source.name,
    authorName = authorName,
    createdAt = createdAt
)

fun IngredientPriceEntity.toDomain(): IngredientPrice {
    val bim = if (bimPriceTl > 0.0) bimPriceTl else unitPriceTl
    val sok = if (sokPriceTl > 0.0) sokPriceTl else unitPriceTl
    val a101 = if (a101PriceTl > 0.0) a101PriceTl else unitPriceTl
    val safeUnits = if (packageUnits > 0.0) packageUnits else 1.0
    val bimPkg = if (bimPackagePriceTl > 0.0) bimPackagePriceTl else bim * safeUnits
    val sokPkg = if (sokPackagePriceTl > 0.0) sokPackagePriceTl else sok * safeUnits
    val a101Pkg = if (a101PackagePriceTl > 0.0) a101PackagePriceTl else a101 * safeUnits
    return IngredientPrice(
        name = name,
        unit = unit,
        unitPriceTl = minOf(bim, sok, a101),
        bimPriceTl = bim,
        sokPriceTl = sok,
        a101PriceTl = a101,
        packageLabel = packageLabel,
        packageUnits = safeUnits,
        bimPackagePriceTl = bimPkg,
        sokPackagePriceTl = sokPkg,
        a101PackagePriceTl = a101Pkg,
        kcalPerUnit = kcalPerUnit.coerceAtLeast(0.0),
        updatedLabel = updatedLabel
    )
}
