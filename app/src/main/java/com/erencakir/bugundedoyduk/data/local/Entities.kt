package com.erencakir.bugundedoyduk.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOffer
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeComment
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.model.UserProfile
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
    @ColumnInfo(defaultValue = "")
    val authorUid: String = "",
    @ColumnInfo(defaultValue = "")
    val voiceNotePath: String = "",
    @ColumnInfo(defaultValue = "")
    val photoBase64: String = "",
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
    @ColumnInfo(defaultValue = "")
    val marketOffersJson: String = "",
    @ColumnInfo(defaultValue = "0.0")
    val kcalPerUnit: Double = 0.0,
    val updatedLabel: String
)

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val uid: String,
    val email: String,
    val passwordHash: String,
    val displayName: String,
    val username: String,
    val university: String = "",
    val bio: String = "",
    val avatarColorIndex: Int = 0,
    val isEmailVerified: Boolean = false,
    val createdAt: Long
)

@Entity(
    tableName = "recipe_comments",
    indices = [Index(value = ["recipeId"])]
)
data class RecipeCommentEntity(
    @PrimaryKey val id: String,
    val recipeId: String,
    val authorUid: String,
    val authorName: String,
    val rating: Int,
    val text: String,
    val createdAt: Long
)

@Entity(tableName = "shopping_list_items")
data class ShoppingListItemEntity(
    @PrimaryKey val normalizedKey: String,
    val name: String,
    val amount: Double,
    val unit: String,
    val isChecked: Boolean = false,
    val sourceRecipeTitle: String = "",
    val updatedAt: Long = System.currentTimeMillis()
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
        authorUid = authorUid,
        voiceNotePath = voiceNotePath,
        photoBase64 = photoBase64,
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
    authorUid = authorUid,
    voiceNotePath = voiceNotePath,
    photoBase64 = photoBase64,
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

    val parsedOffers: Map<MarketOption, MarketOffer> = if (marketOffersJson.isNotBlank()) {
        runCatching {
            localJson.decodeFromString<Map<String, MarketOffer>>(marketOffersJson)
                .mapNotNull { (k, v) -> MarketOption.fromKey(k)?.let { it to v } }
                .toMap()
        }.getOrDefault(emptyMap())
    } else {
        emptyMap()
    }

    val minUnit = if (parsedOffers.isNotEmpty()) {
        parsedOffers.values.mapNotNull { o ->
            when {
                o.unitPriceTl > 0.0 -> o.unitPriceTl
                o.packagePriceTl > 0.0 -> o.packagePriceTl / safeUnits
                else -> null
            }
        }.minOrNull() ?: minOf(bim, sok, a101)
    } else {
        minOf(bim, sok, a101)
    }

    return IngredientPrice(
        name = name,
        unit = unit,
        unitPriceTl = minUnit,
        bimPriceTl = bim,
        sokPriceTl = sok,
        a101PriceTl = a101,
        packageLabel = packageLabel,
        packageUnits = safeUnits,
        bimPackagePriceTl = bimPkg,
        sokPackagePriceTl = sokPkg,
        a101PackagePriceTl = a101Pkg,
        offers = parsedOffers,
        kcalPerUnit = kcalPerUnit.coerceAtLeast(0.0),
        updatedLabel = updatedLabel
    )
}

fun UserAccountEntity.toDomain(isCloudBacked: Boolean = false): UserProfile = UserProfile(
    uid = uid,
    email = email,
    displayName = displayName,
    username = username,
    university = university,
    bio = bio,
    avatarColorIndex = avatarColorIndex,
    isEmailVerified = isEmailVerified,
    isCloudBacked = isCloudBacked,
    createdAt = createdAt
)

fun RecipeCommentEntity.toDomain(): RecipeComment = RecipeComment(
    id = id,
    recipeId = recipeId,
    authorUid = authorUid,
    authorName = authorName,
    rating = rating.coerceIn(1, 10),
    text = text,
    createdAt = createdAt
)

fun RecipeComment.toEntity(): RecipeCommentEntity = RecipeCommentEntity(
    id = id,
    recipeId = recipeId,
    authorUid = authorUid,
    authorName = authorName,
    rating = rating.coerceIn(1, 10),
    text = text,
    createdAt = createdAt
)
