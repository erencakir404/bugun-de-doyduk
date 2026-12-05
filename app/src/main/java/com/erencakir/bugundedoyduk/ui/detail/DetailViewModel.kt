package com.erencakir.bugundedoyduk.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(
    private val recipeId: String,
    private val repository: RecipeRepository
) : ViewModel() {

    val recipeState: StateFlow<RecipeWithCost?> = repository.observeRecipeDetail(recipeId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    fun onToggleFavorite() {
        val current = recipeState.value ?: return
        viewModelScope.launch {
            repository.toggleFavorite(recipeId, current.isFavorite)
        }
    }

    companion object {
        fun factory(recipeId: String, repository: RecipeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DetailViewModel(recipeId, repository) as T
            }
    }
}
