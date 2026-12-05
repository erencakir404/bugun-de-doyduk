package com.erencakir.bugundedoyduk.ui.community

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CommunityUiState(
    val recipes: List<RecipeWithCost> = emptyList(),
    val isOnline: Boolean = true,
    val isConfigured: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null
)

class CommunityViewModel(
    private val repository: RecipeRepository,
    private val connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val isRefreshingFlow = MutableStateFlow(false)
    private val errorMessageFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<CommunityUiState> = combine(
        repository.observeCommunityRecipes(),
        connectivityObserver.isOnline,
        isRefreshingFlow,
        errorMessageFlow
    ) { recipes, isOnline, isRefreshing, errorMessage ->
        CommunityUiState(
            recipes = recipes,
            isOnline = isOnline,
            isConfigured = repository.isCommunityConfigured,
            isRefreshing = isRefreshing,
            errorMessage = errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CommunityUiState(isConfigured = repository.isCommunityConfigured)
    )

    init {
        refresh()
    }

    fun refresh() {
        if (!repository.isCommunityConfigured) {
            errorMessageFlow.value = null
            return
        }
        if (!connectivityObserver.isCurrentlyOnline()) {
            errorMessageFlow.value = null
            return
        }
        viewModelScope.launch {
            isRefreshingFlow.value = true
            errorMessageFlow.value = null
            when (val result = repository.refreshCommunityRecipes()) {
                is CommunityResult.Success -> errorMessageFlow.value = null
                is CommunityResult.Error -> errorMessageFlow.value = result.message
                CommunityResult.NotConfigured -> errorMessageFlow.value = null
            }
            isRefreshingFlow.value = false
        }
    }

    fun clearError() {
        errorMessageFlow.value = null
    }

    fun onToggleFavorite(item: RecipeWithCost) {
        viewModelScope.launch {
            repository.toggleFavorite(item.recipe.id, item.isFavorite)
        }
    }

    companion object {
        fun factory(
            repository: RecipeRepository,
            connectivityObserver: ConnectivityObserver
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CommunityViewModel(repository, connectivityObserver) as T
        }
    }
}
