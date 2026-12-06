package com.erencakir.bugundedoyduk.data.remote

import androidx.annotation.Keep
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientItem
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.model.RecipeComment
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

sealed interface CommunityResult<out T> {
    data class Success<T>(val data: T) : CommunityResult<T>
    data class Error(val message: String) : CommunityResult<Nothing>
    data object NotConfigured : CommunityResult<Nothing>
}

interface CommunityRecipeDataSource {
    val isConfigured: Boolean
    suspend fun fetchLatestRecipes(): CommunityResult<List<Recipe>>
    suspend fun submitRecipe(recipe: Recipe): CommunityResult<Recipe>
    suspend fun fetchComments(recipeId: String): CommunityResult<List<RecipeComment>>
    suspend fun submitComment(comment: RecipeComment): CommunityResult<RecipeComment>
    suspend fun deleteComment(recipeId: String, commentId: String): CommunityResult<Unit>
}

class DisabledCommunityDataSource : CommunityRecipeDataSource {
    override val isConfigured: Boolean = false

    override suspend fun fetchLatestRecipes(): CommunityResult<List<Recipe>> =
        CommunityResult.NotConfigured

    override suspend fun submitRecipe(recipe: Recipe): CommunityResult<Recipe> =
        CommunityResult.NotConfigured

    override suspend fun fetchComments(recipeId: String): CommunityResult<List<RecipeComment>> =
        CommunityResult.NotConfigured

    override suspend fun submitComment(comment: RecipeComment): CommunityResult<RecipeComment> =
        CommunityResult.NotConfigured

    override suspend fun deleteComment(recipeId: String, commentId: String): CommunityResult<Unit> =
        CommunityResult.NotConfigured
}

@Keep
data class FirestoreIngredientDto(
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = ""
)

@Keep
data class FirestoreRecipeDto(
    val title: String = "",
    val description: String = "",
    val ingredients: List<FirestoreIngredientDto> = emptyList(),
    val steps: List<String> = emptyList(),
    val equipment: String = EquipmentType.PISIRMESIZ.name,
    val category: String = RecipeCategory.YEMEK.name,
    val portions: Int = 1,
    val prepMinutes: Int = 5,
    val proteinGrams: Int = 0,
    val kcal: Int = 0,
    val isSporcu: Boolean = false,
    val authorName: String = "",
    val authorUid: String = "",
    val createdAt: Long = 0L
)

@Keep
data class FirestoreCommentDto(
    val recipeId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val rating: Int = 5,
    val text: String = "",
    val createdAt: Long = 0L
)

class FirestoreCommunityDataSource : CommunityRecipeDataSource {
    override val isConfigured: Boolean = true

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    private suspend fun ensureSignedInUser(): String {
        val current = auth.currentUser
        if (current != null) return current.uid
        val result = auth.signInAnonymously().await()
        return result.user?.uid ?: throw IllegalStateException("Kimlik doğrulanamadı.")
    }

    override suspend fun fetchLatestRecipes(): CommunityResult<List<Recipe>> = try {
        val snapshot = firestore.collection(COLLECTION_RECIPES)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(MAX_FETCH_LIMIT)
            .get()
            .await()

        val recipes = snapshot.documents.mapNotNull { doc ->
            val dto = doc.toObject(FirestoreRecipeDto::class.java) ?: return@mapNotNull null
            Recipe(
                id = "community_${doc.id}",
                title = dto.title,
                description = dto.description,
                ingredients = dto.ingredients.map { IngredientItem(it.name, it.amount, it.unit) },
                steps = dto.steps,
                equipment = runCatching { EquipmentType.valueOf(dto.equipment) }.getOrDefault(EquipmentType.PISIRMESIZ),
                category = runCatching { RecipeCategory.valueOf(dto.category) }.getOrDefault(RecipeCategory.YEMEK),
                portions = dto.portions.coerceAtLeast(1),
                prepMinutes = dto.prepMinutes.coerceAtLeast(1),
                proteinGrams = dto.proteinGrams.coerceAtLeast(0),
                kcal = dto.kcal.coerceAtLeast(0),
                isSporcu = dto.isSporcu || dto.proteinGrams >= 20,
                source = RecipeSource.COMMUNITY,
                authorName = dto.authorName.ifBlank { "KYK Öğrencisi" },
                authorUid = dto.authorUid,
                createdAt = dto.createdAt
            )
        }
        CommunityResult.Success(recipes)
    } catch (e: Exception) {
        CommunityResult.Error("Topluluk tarifleri alınamadı: ${e.localizedMessage ?: "Bağlantı hatası"}")
    }

    override suspend fun submitRecipe(recipe: Recipe): CommunityResult<Recipe> = try {
        val uid = ensureSignedInUser()
        val now = System.currentTimeMillis()
        val dto = FirestoreRecipeDto(
            title = recipe.title.trim(),
            description = recipe.description.trim(),
            ingredients = recipe.ingredients.map {
                FirestoreIngredientDto(it.name.trim(), it.amount, it.unit.trim())
            },
            steps = recipe.steps.map { it.trim() },
            equipment = recipe.equipment.name,
            category = recipe.category.name,
            portions = recipe.portions.coerceAtLeast(1),
            prepMinutes = recipe.prepMinutes.coerceAtLeast(1),
            proteinGrams = recipe.proteinGrams.coerceAtLeast(0),
            kcal = recipe.kcal.coerceAtLeast(0),
            isSporcu = recipe.isSporcu || recipe.proteinGrams >= 20,
            authorName = recipe.authorName.trim().ifBlank { "KYK Öğrencisi" },
            authorUid = uid,
            createdAt = now
        )
        val docRef = firestore.collection(COLLECTION_RECIPES).add(dto).await()
        CommunityResult.Success(
            recipe.copy(
                id = "community_${docRef.id}",
                authorUid = uid,
                source = RecipeSource.COMMUNITY,
                createdAt = now
            )
        )
    } catch (e: Exception) {
        CommunityResult.Error("Tarif paylaşılamadı: ${e.localizedMessage ?: "Bağlantı veya yetki hatası"}")
    }

    override suspend fun fetchComments(recipeId: String): CommunityResult<List<RecipeComment>> = try {
        val snapshot = firestore.collection(COLLECTION_COMMENTS)
            .whereEqualTo("recipeId", recipeId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(MAX_FETCH_LIMIT)
            .get()
            .await()

        val comments = snapshot.documents.mapNotNull { doc ->
            val dto = doc.toObject(FirestoreCommentDto::class.java) ?: return@mapNotNull null
            RecipeComment(
                id = doc.id,
                recipeId = dto.recipeId,
                authorUid = dto.authorUid,
                authorName = dto.authorName.ifBlank { "KYK Öğrencisi" },
                rating = dto.rating.coerceIn(1, 5),
                text = dto.text,
                createdAt = dto.createdAt
            )
        }
        CommunityResult.Success(comments)
    } catch (e: Exception) {
        CommunityResult.Error("Yorumlar alınamadı: ${e.localizedMessage ?: "Bağlantı hatası"}")
    }

    override suspend fun submitComment(comment: RecipeComment): CommunityResult<RecipeComment> = try {
        val uid = ensureSignedInUser()
        val now = System.currentTimeMillis()
        val dto = FirestoreCommentDto(
            recipeId = comment.recipeId,
            authorUid = uid,
            authorName = comment.authorName.trim().ifBlank { "KYK Öğrencisi" },
            rating = comment.rating.coerceIn(1, 5),
            text = comment.text.trim(),
            createdAt = now
        )
        val docRef = firestore.collection(COLLECTION_COMMENTS).add(dto).await()
        CommunityResult.Success(
            comment.copy(
                id = docRef.id,
                authorUid = uid,
                createdAt = now
            )
        )
    } catch (e: Exception) {
        CommunityResult.Error("Yorum gönderilemedi: ${e.localizedMessage ?: "Bağlantı hatası"}")
    }

    override suspend fun deleteComment(recipeId: String, commentId: String): CommunityResult<Unit> = try {
        firestore.collection(COLLECTION_COMMENTS).document(commentId).delete().await()
        CommunityResult.Success(Unit)
    } catch (e: Exception) {
        CommunityResult.Error("Yorum silinemedi: ${e.localizedMessage ?: "Yetki hatası"}")
    }

    companion object {
        private const val COLLECTION_RECIPES = "recipes"
        private const val COLLECTION_COMMENTS = "recipe_comments"
        private const val MAX_FETCH_LIMIT = 50L
    }
}
