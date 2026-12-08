package com.erencakir.bugundedoyduk.data.repository

import com.erencakir.bugundedoyduk.data.local.CommentDao
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.RecipeComment
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.remote.CommunityRecipeDataSource
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import com.erencakir.bugundedoyduk.domain.AuthValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

sealed interface CommentSubmitResult {
    data class Success(val comment: RecipeComment) : CommentSubmitResult
    data class Error(val message: String) : CommentSubmitResult
}

class CommentRepository(
    private val commentDao: CommentDao,
    private val communityDataSource: CommunityRecipeDataSource
) {
    fun observeComments(recipeId: String): Flow<List<RecipeComment>> =
        commentDao.observeForRecipe(recipeId).map { list -> list.map { it.toDomain() } }

    fun observeCommentCountByUser(uid: String): Flow<Int> =
        commentDao.observeCountByAuthorUid(uid)

    suspend fun refreshComments(recipeId: String) {
        if (!communityDataSource.isConfigured) return
        val result = communityDataSource.fetchComments(recipeId)
        if (result is CommunityResult.Success) {
            commentDao.replaceForRecipe(recipeId, result.data.map { it.toEntity() })
        }
    }

    suspend fun addComment(
        recipeId: String,
        rating: Int,
        textRaw: String,
        author: UserProfile
    ): CommentSubmitResult {
        AuthValidator.validateComment(textRaw)?.let { return CommentSubmitResult.Error(it) }
        val now = System.currentTimeMillis()
        val draft = RecipeComment(
            id = "cmt_${UUID.randomUUID().toString().take(12)}",
            recipeId = recipeId,
            authorUid = author.uid,
            authorName = author.displayName,
            rating = rating.coerceIn(1, 10),
            text = textRaw.trim(),
            createdAt = now
        )
        return when (val remote = communityDataSource.submitComment(draft)) {
            is CommunityResult.Success -> {
                commentDao.insert(remote.data.toEntity())
                CommentSubmitResult.Success(remote.data)
            }
            CommunityResult.NotConfigured -> {
                commentDao.insert(draft.toEntity())
                CommentSubmitResult.Success(draft)
            }
            is CommunityResult.Error -> CommentSubmitResult.Error(remote.message)
        }
    }

    suspend fun deleteComment(recipeId: String, commentId: String) {
        commentDao.deleteById(commentId)
        if (communityDataSource.isConfigured) {
            communityDataSource.deleteComment(recipeId, commentId)
        }
    }
}
