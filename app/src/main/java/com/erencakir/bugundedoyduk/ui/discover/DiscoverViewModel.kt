package com.erencakir.bugundedoyduk.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.ShoppingBasketSummary
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.domain.PantryMatchResult
import com.erencakir.bugundedoyduk.domain.RecipeTools
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DiscoverTab(val label: String) {
    PANTRY("Elimdekiler"),
    COMMUNITY("Topluluk"),
    SHOPPING("Alışveriş Listem")
}

data class DiscoverUiState(
    val availableIngredients: List<String> = emptyList(),
    val selectedIngredients: Set<String> = emptySet(),
    val ingredientSearch: String = "",
    val pantryMatches: List<PantryMatchResult> = emptyList(),
    val communityRecipes: List<RecipeWithCost> = emptyList(),
    val isOnline: Boolean = true,
    val isRefreshingCommunity: Boolean = false,
    val communityNotice: String? = null,
    val isCommunityConfigured: Boolean = false,
    val basket: ShoppingBasketSummary = ShoppingBasketSummary(emptyList(), null, 0),
    val selectedBasketMarket: MarketOption = MarketOption.EN_UCUZ
)

class DiscoverViewModel(
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val connectivityObserver: ConnectivityObserver
) : ViewModel() {

    private val selectedIngredientsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val ingredientSearchFlow = MutableStateFlow("")
    private val refreshingFlow = MutableStateFlow(false)
    private val communityNoticeFlow = MutableStateFlow<String?>(null)
    private val selectedBasketMarketFlow = MutableStateFlow(MarketOption.EN_UCUZ)

    private val pantryFlow = combine(
        recipeRepository.observeCatalogRecipes(),
        selectedIngredientsFlow,
        ingredientSearchFlow
    ) { catalog, selected, search ->
        // Malzemeleri tariflerde geçme sıklığına göre sırala (en kullanışlı yurt malzemeleri başta)
        val freq = LinkedHashMap<String, Pair<String, Int>>()
        catalog.forEach { entry ->
            entry.recipe.ingredients.forEach { ing ->
                val norm = TurkishText.normalize(ing.name)
                if (norm.isNotBlank()) {
                    val prev = freq[norm]
                    freq[norm] = (prev?.first ?: ing.name) to ((prev?.second ?: 0) + 1)
                }
            }
        }
        val sortedAll = freq.values
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
            .map { it.first }

        val queryNorm = TurkishText.foldForSearch(search)
        val filteredIngredients = if (queryNorm.isBlank()) {
            sortedAll
        } else {
            sortedAll.filter { TurkishText.foldForSearch(it).contains(queryNorm) }
        }
        val matches = RecipeTools.matchRecipesByPantry(catalog, selected)
        Triple(filteredIngredients, selected, matches)
    }

    private val communityFlow = combine(
        recipeRepository.observeCommunityRecipes(),
        connectivityObserver.isOnline,
        refreshingFlow,
        communityNoticeFlow
    ) { community, isOnline, refreshing, notice ->
        CommunityMeta(community, isOnline, refreshing, notice)
    }

    val uiState: StateFlow<DiscoverUiState> = combine(
        pantryFlow,
        ingredientSearchFlow,
        communityFlow,
        shoppingListRepository.observeBasket(),
        selectedBasketMarketFlow
    ) { (ingredients, selected, matches), search, communityMeta, basket, selectedMarket ->
        DiscoverUiState(
            availableIngredients = ingredients,
            selectedIngredients = selected,
            ingredientSearch = search,
            pantryMatches = matches,
            communityRecipes = communityMeta.recipes,
            isOnline = communityMeta.isOnline,
            isRefreshingCommunity = communityMeta.refreshing,
            communityNotice = communityMeta.notice,
            isCommunityConfigured = recipeRepository.isCommunityConfigured,
            basket = basket,
            selectedBasketMarket = selectedMarket
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiscoverUiState()
    )

    init {
        refreshCommunity()
    }

    fun onIngredientSearchChange(value: String) {
        ingredientSearchFlow.value = value
    }

    fun onToggleIngredient(name: String) {
        selectedIngredientsFlow.update { current ->
            if (name in current) current - name else current + name
        }
    }

    fun onClearIngredients() {
        selectedIngredientsFlow.value = emptySet()
    }

    fun refreshCommunity() {
        if (!recipeRepository.isCommunityConfigured || !connectivityObserver.isCurrentlyOnline()) {
            communityNoticeFlow.value = null
            return
        }
        viewModelScope.launch {
            refreshingFlow.value = true
            when (val res = recipeRepository.refreshCommunityRecipes()) {
                is CommunityResult.Success -> communityNoticeFlow.value = null
                is CommunityResult.Error -> communityNoticeFlow.value = res.message
                CommunityResult.NotConfigured -> communityNoticeFlow.value = null
            }
            refreshingFlow.value = false
        }
    }

    fun onToggleFavorite(item: RecipeWithCost) {
        viewModelScope.launch {
            recipeRepository.toggleFavorite(item.recipe.id, item.isFavorite)
        }
    }

    fun onSelectBasketMarket(market: MarketOption) {
        selectedBasketMarketFlow.value = market
    }

    fun onToggleBasketItem(key: String, checked: Boolean) {
        viewModelScope.launch {
            shoppingListRepository.toggleChecked(key, checked)
        }
    }

    fun onRemoveBasketItem(key: String) {
        viewModelScope.launch {
            shoppingListRepository.removeItem(key)
        }
    }

    fun onClearBasket() {
        viewModelScope.launch {
            shoppingListRepository.clearAll()
        }
    }

    private data class CommunityMeta(
        val recipes: List<RecipeWithCost>,
        val isOnline: Boolean,
        val refreshing: Boolean,
        val notice: String?
    )

    companion object {
        fun factory(
            recipeRepository: RecipeRepository,
            shoppingListRepository: ShoppingListRepository,
            connectivityObserver: ConnectivityObserver
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DiscoverViewModel(
                    recipeRepository = recipeRepository,
                    shoppingListRepository = shoppingListRepository,
                    connectivityObserver = connectivityObserver
                ) as T
        }
    }
}
