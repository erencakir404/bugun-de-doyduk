package com.erencakir.bugundedoyduk.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.domain.CityMarketCatalog
import com.erencakir.bugundedoyduk.domain.DietaryFilter
import com.erencakir.bugundedoyduk.domain.PantryMatchResult
import com.erencakir.bugundedoyduk.domain.RecipeCuisine
import com.erencakir.bugundedoyduk.domain.RecipeFilter
import com.erencakir.bugundedoyduk.domain.RecipeFilterCriteria
import com.erencakir.bugundedoyduk.domain.RecipeTools
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.SearchScope
import com.erencakir.bugundedoyduk.domain.UserModePersonalizer
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.erencakir.bugundedoyduk.ui.theme.ThemePreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val recipes: List<RecipeWithCost> = emptyList(),
    val allCatalogRecipes: List<RecipeWithCost> = emptyList(),
    val forYouRecipes: List<RecipeWithCost> = emptyList(),
    val cheapestRecipes: List<RecipeWithCost> = emptyList(),
    val quickRecipes: List<RecipeWithCost> = emptyList(),
    val communityRecipes: List<RecipeWithCost> = emptyList(),
    val allAvailableIngredients: List<String> = emptyList(),
    val selectedPantryIngredients: Set<String> = emptySet(),
    val pantrySearchQuery: String = "",
    val pantryMaxMissing: Int? = null,
    val pantryMatches: List<PantryMatchResult> = emptyList(),
    val totalCatalogCount: Int = 0,
    val shoppingCount: Int = 0,
    val userInitials: String? = null,
    val userDisplayName: String? = null,
    val usageMode: UserUsageMode = UserUsageMode.KYK_YURT,
    val selectedCity: String = CityMarketCatalog.ALL_TURKEY,
    val criteria: RecipeFilterCriteria = RecipeFilterCriteria(),
    val isLoading: Boolean = true
)

class HomeViewModel(
    private val repository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val authRepository: AuthRepository,
    private val themePreferenceManager: ThemePreferenceManager
) : ViewModel() {

    private val criteriaFlow = MutableStateFlow(RecipeFilterCriteria())
    private val pantrySelectionFlow = MutableStateFlow<Set<String>>(emptySet())
    private val pantryQueryFlow = MutableStateFlow("")
    private val pantryMaxMissingFlow = MutableStateFlow<Int?>(null)

    private data class PantryInput(
        val selected: Set<String>,
        val query: String,
        val maxMissing: Int?
    )

    private val pantryInputFlow = combine(
        pantrySelectionFlow,
        pantryQueryFlow,
        pantryMaxMissingFlow
    ) { sel, q, maxMiss -> PantryInput(sel, q, maxMiss) }

    private data class CatalogShelves(
        val allRecipes: List<RecipeWithCost>,
        val forYou: List<RecipeWithCost>,
        val cheapest: List<RecipeWithCost>,
        val quick: List<RecipeWithCost>,
        val sortedIngredients: List<String>
    )

    // Raflar ve 67 malzemelik frekans tablosu yalnızca katalog veya kullanıcı modu değiştiğinde hesaplanır;
    // arama kutusuna harf yazıldığında veya sepete ürün eklendiğinde tekrar hesaplanmaz!
    private val catalogShelvesFlow = combine(
        repository.observeCatalogRecipes(),
        themePreferenceManager.usageMode
    ) { allRecipes, usageMode ->
        val cheapest = allRecipes
            .sortedBy { it.cost.totalCostTl }
            .take(8)
        val quick = allRecipes
            .filter { it.recipe.prepMinutes <= 10 }
            .sortedBy { it.recipe.prepMinutes }
            .take(8)
        val forYou = UserModePersonalizer.rankForYou(allRecipes, usageMode, limit = 8)

        val ingredientFreq = linkedMapOf<String, Int>()
        allRecipes.forEach { r ->
            r.recipe.ingredients.forEach { ing ->
                ingredientFreq[ing.name] = (ingredientFreq[ing.name] ?: 0) + 1
            }
        }
        val sortedIngredients = ingredientFreq.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { it.key }

        CatalogShelves(
            allRecipes = allRecipes,
            forYou = forYou,
            cheapest = cheapest,
            quick = quick,
            sortedIngredients = sortedIngredients
        )
    }.flowOn(Dispatchers.Default)

    private val catalogAndCommunityFlow = combine(
        catalogShelvesFlow,
        repository.observeCommunityRecipes(),
        criteriaFlow,
        pantryInputFlow
    ) { shelves, community, criteria, pantry ->
        arrayOf(shelves, community, criteria, pantry)
    }

    private val userMetaFlow = combine(
        shoppingListRepository.observeUncheckedCount(),
        authRepository.currentUser,
        themePreferenceManager.usageMode,
        themePreferenceManager.selectedCity
    ) { shoppingCount, user, usageMode, selectedCity ->
        arrayOf(shoppingCount, user, usageMode, selectedCity)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        catalogAndCommunityFlow,
        userMetaFlow
    ) { arr, meta ->
        val shelves = arr[0] as CatalogShelves
        val allRecipes = shelves.allRecipes
        @Suppress("UNCHECKED_CAST")
        val community = arr[1] as List<RecipeWithCost>
        val criteria = arr[2] as RecipeFilterCriteria
        val pantry = arr[3] as PantryInput
        val shoppingCount = meta[0] as Int
        val user = meta[1] as com.erencakir.bugundedoyduk.data.model.UserProfile?
        val usageMode = meta[2] as UserUsageMode
        val selectedCity = meta[3] as String

        val combinedPool = if (criteria.onlyCommunity) community else if (community.isEmpty()) allRecipes else (allRecipes + community).distinctBy { it.recipe.id }
        val filtered = RecipeFilter.apply(combinedPool, criteria)

        val rawMatches = if (pantry.selected.isEmpty()) {
            emptyList()
        } else {
            RecipeTools.matchRecipesByPantry(combinedPool, pantry.selected)
        }
        val filteredMatches = if (pantry.maxMissing == null) {
            rawMatches
        } else {
            rawMatches.filter { it.missingCount <= pantry.maxMissing }
        }

        HomeUiState(
            recipes = filtered,
            allCatalogRecipes = allRecipes,
            forYouRecipes = shelves.forYou,
            cheapestRecipes = shelves.cheapest,
            quickRecipes = shelves.quick,
            communityRecipes = community,
            allAvailableIngredients = shelves.sortedIngredients,
            selectedPantryIngredients = pantry.selected,
            pantrySearchQuery = pantry.query,
            pantryMaxMissing = pantry.maxMissing,
            pantryMatches = filteredMatches,
            totalCatalogCount = allRecipes.size,
            shoppingCount = shoppingCount,
            userInitials = user?.initials,
            userDisplayName = user?.displayName,
            usageMode = usageMode,
            selectedCity = selectedCity,
            criteria = criteria,
            isLoading = false
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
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

    fun onSearchScopeSelect(scope: SearchScope) {
        criteriaFlow.update { it.copy(searchScope = scope) }
    }

    fun onCategorySelect(category: RecipeCategory?) {
        criteriaFlow.update { current ->
            current.copy(
                category = if (current.category == category) null else category,
                onlyCommunity = false
            )
        }
    }

    fun onToggleCommunityOnly() {
        criteriaFlow.update { current ->
            current.copy(
                onlyCommunity = !current.onlyCommunity,
                category = if (!current.onlyCommunity) null else current.category
            )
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

    fun onToggleQuick10Min() {
        criteriaFlow.update { cur ->
            cur.copy(maxPrepMinutes = if (cur.maxPrepMinutes == 10) null else 10)
        }
    }

    fun onToggleDietaryFilter(filter: DietaryFilter) {
        criteriaFlow.update { cur ->
            val next = if (filter in cur.dietaryFilters) cur.dietaryFilters - filter else cur.dietaryFilters + filter
            cur.copy(dietaryFilters = next)
        }
    }

    fun applySingleDietaryFilter(filter: DietaryFilter) {
        criteriaFlow.update { cur ->
            cur.copy(dietaryFilters = setOf(filter))
        }
    }

    fun onMaxTotalPriceSelect(maxTotalTl: Double?) {
        criteriaFlow.update { it.copy(maxTotalPriceTl = maxTotalTl) }
    }

    fun onCuisineSelect(cuisine: RecipeCuisine) {
        criteriaFlow.update { cur ->
            val next = if (cur.cuisine == cuisine && cuisine != RecipeCuisine.TUMU) {
                RecipeCuisine.TUMU
            } else {
                cuisine
            }
            cur.copy(cuisine = next)
        }
    }

    fun onClearFilters() {
        criteriaFlow.value = RecipeFilterCriteria()
    }

    fun onPantryQueryChange(query: String) {
        pantryQueryFlow.value = query
    }

    fun onTogglePantryIngredient(name: String) {
        pantrySelectionFlow.update { cur ->
            if (name in cur) cur - name else cur + name
        }
    }

    fun onSelectPantryMaxMissing(maxMissing: Int?) {
        pantryMaxMissingFlow.value = maxMissing
    }

    fun onClearPantry() {
        pantrySelectionFlow.value = emptySet()
        pantryQueryFlow.value = ""
        pantryMaxMissingFlow.value = null
    }

    fun onAddMissingToShopping(match: PantryMatchResult) {
        viewModelScope.launch {
            shoppingListRepository.addMissingIngredients(match.item.recipe, match.missingIngredients.toSet())
        }
    }

    fun onToggleFavorite(item: RecipeWithCost) {
        viewModelScope.launch {
            repository.toggleFavorite(item.recipe.id, item.isFavorite)
        }
    }

    fun onSelectUsageMode(mode: UserUsageMode) {
        themePreferenceManager.setUsageMode(mode)
    }

    fun onAddMenuRecipesToShopping(recipes: List<Recipe>) {
        viewModelScope.launch {
            recipes.forEach { recipe ->
                shoppingListRepository.addRecipeIngredients(recipe)
            }
        }
    }

    companion object {
        fun factory(
            repository: RecipeRepository,
            shoppingListRepository: ShoppingListRepository,
            authRepository: AuthRepository,
            themePreferenceManager: ThemePreferenceManager
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    HomeViewModel(
                        repository = repository,
                        shoppingListRepository = shoppingListRepository,
                        authRepository = authRepository,
                        themePreferenceManager = themePreferenceManager
                    ) as T
            }
    }
}
