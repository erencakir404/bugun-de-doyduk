package com.erencakir.bugundedoyduk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.domain.RecipeFilter
import com.erencakir.bugundedoyduk.domain.RecipeFilterCriteria
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val recipes: List<RecipeWithCost> = emptyList(),
    val totalCatalogCount: Int = 0,
    val criteria: RecipeFilterCriteria = RecipeFilterCriteria(),
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val repository: RecipeRepository
) : ViewModel() {

    private val criteriaFlow = MutableStateFlow(RecipeFilterCriteria())

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeCatalogRecipes(),
        criteriaFlow
    ) { allRecipes, criteria ->
        HomeUiState(
            recipes = RecipeFilter.apply(allRecipes, criteria),
            totalCatalogCount = allRecipes.size,
            criteria = criteria,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun onQueryChange(query: String) {
        criteriaFlow.update { it.copy(query = query) }
    }

    fun onCategorySelect(category: RecipeCategory?) {
        criteriaFlow.update { current ->
            current.copy(category = if (current.category == category) null else category)
        }
    }

    fun onEquipmentSelect(equipment: EquipmentType?) {
        criteriaFlow.update { current ->
            current.copy(equipment = if (current.equipment == equipment) null else equipment)
        }
    }

    fun onToggleSporcu() {
        criteriaFlow.update { it.copy(onlySporcu = !it.onlySporcu) }
    }

    fun onMaxTotalPriceSelect(maxTotalTl: Double?) {
        criteriaFlow.update { it.copy(maxTotalPriceTl = maxTotalTl) }
    }

    fun onClearFilters() {
        criteriaFlow.value = RecipeFilterCriteria()
    }

    fun onToggleFavorite(item: RecipeWithCost) {
        viewModelScope.launch {
            repository.toggleFavorite(item.recipe.id, item.isFavorite)
        }
    }

    companion object {
        fun factory(repository: RecipeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    HomeViewModel(repository) as T
            }
    }
}
