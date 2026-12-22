package com.erencakir.bugundedoyduk.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardCalculator
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardStore
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.network.ConnectivityObserver
import com.erencakir.bugundedoyduk.data.price.PriceAlertRepository
import com.erencakir.bugundedoyduk.data.remote.CommunityResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.ShoppingBasketSummary
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.domain.BasketOptimizableItem
import com.erencakir.bugundedoyduk.domain.BasketOptimizationMode
import com.erencakir.bugundedoyduk.domain.BasketOptimizationPlan
import com.erencakir.bugundedoyduk.domain.BasketOptimizer
import com.erencakir.bugundedoyduk.domain.CityMarketCatalog
import com.erencakir.bugundedoyduk.domain.MarketBasketGroup
import com.erencakir.bugundedoyduk.domain.PantryMatchResult
import com.erencakir.bugundedoyduk.domain.RecipeTools
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.WatchedProductAlert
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

enum class DiscoverTab(val label: String) {
    PANTRY("Elimdekiler"),
    COMMUNITY("Topluluk"),
    SHOPPING("Alışveriş Listem")
}

enum class CommunityFilter(val label: String) {
    POPULAR("Popüler"),
    CHEAPEST("En Ekonomik"),
    KETTLE_MICROWAVE("Kettle & Mikrodalga"),
    UNDER_10_MIN("10 dk Altı")
}

data class DiscoverUiState(
    val availableIngredients: List<String> = emptyList(),
    val selectedIngredients: Set<String> = emptySet(),
    val ingredientSearch: String = "",
    val pantryMaxMissing: Int? = null,
    val pantryMatches: List<PantryMatchResult> = emptyList(),
    val pantryTotalMatchCount: Int = 0,
    val pantryFeedback: String? = null,
    val communityRecipes: List<RecipeWithCost> = emptyList(),
    val communityFilter: CommunityFilter = CommunityFilter.POPULAR,
    val isOnline: Boolean = true,
    val isRefreshingCommunity: Boolean = false,
    val communityNotice: String? = null,
    val isCommunityConfigured: Boolean = false,
    val basket: ShoppingBasketSummary = ShoppingBasketSummary(emptyList(), null, 0),
    val selectedBasketMarket: MarketOption = MarketOption.EN_UCUZ,
    val basketOptimizationMode: BasketOptimizationMode = BasketOptimizationMode.BEST_TWO_MARKETS,
    val secondMarketThresholdTl: Double = BasketOptimizer.DEFAULT_SECOND_MARKET_THRESHOLD_TL,
    val basketPlan: BasketOptimizationPlan? = null,
    val basketGroups: List<MarketBasketGroup> = emptyList(),
    val basketActiveTotalTl: Double = 0.0,
    val selectedCity: String = CityMarketCatalog.ALL_TURKEY,
    val activeCityMarkets: List<MarketOption> = MarketOption.CHAINS,
    val watchedAlerts: List<WatchedProductAlert> = emptyList(),
    val alertFeedback: String? = null
)

class DiscoverViewModel(
    private val recipeRepository: RecipeRepository,
    private val shoppingListRepository: ShoppingListRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val priceAlertRepository: PriceAlertRepository,
    private val themePreferenceManager: ThemePreferenceManager,
    private val savingsScorecardStore: SavingsScorecardStore
) : ViewModel() {

    private val selectedIngredientsFlow = MutableStateFlow<Set<String>>(emptySet())
    private val ingredientSearchFlow = MutableStateFlow("")
    private val pantryMaxMissingFlow = MutableStateFlow<Int?>(null)
    private val pantryFeedbackFlow = MutableStateFlow<String?>(null)
    private val communityFilterFlow = MutableStateFlow(CommunityFilter.POPULAR)
    private val refreshingFlow = MutableStateFlow(false)
    private val communityNoticeFlow = MutableStateFlow<String?>(null)
    private val selectedBasketMarketFlow = MutableStateFlow(MarketOption.EN_UCUZ)
    private val basketModeFlow = MutableStateFlow(BasketOptimizationMode.BEST_TWO_MARKETS)
    private val secondMarketThresholdFlow = MutableStateFlow(BasketOptimizer.DEFAULT_SECOND_MARKET_THRESHOLD_TL)
    private val alertFeedbackFlow = MutableStateFlow<String?>(null)
    private var latestPricesCache: List<IngredientPrice> = emptyList()

    private val pantryFlow = combine(
        recipeRepository.observeCatalogRecipes(),
        selectedIngredientsFlow,
        ingredientSearchFlow,
        pantryMaxMissingFlow,
        pantryFeedbackFlow
    ) { catalog, selected, search, maxMissing, feedback ->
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
        val allMatches = if (selected.isEmpty()) {
            emptyList()
        } else {
            RecipeTools.matchRecipesByPantry(catalog, selected)
        }
        val visibleMatches = if (maxMissing == null) {
            allMatches
        } else {
            allMatches.filter { it.missingCount <= maxMissing }
        }
        PantryMeta(filteredIngredients, selected, search, maxMissing, visibleMatches, allMatches.size, feedback)
    }

    private val communityFlow = combine(
        recipeRepository.observeCommunityRecipes(),
        communityFilterFlow,
        connectivityObserver.isOnline,
        refreshingFlow,
        communityNoticeFlow
    ) { community, filter, isOnline, refreshing, notice ->
        val filtered = when (filter) {
            CommunityFilter.POPULAR -> community.sortedWith(
                compareByDescending<RecipeWithCost> { it.isFavorite }
                    .thenByDescending { it.recipe.createdAt }
            )
            CommunityFilter.CHEAPEST -> community.sortedBy {
                it.cost.marketTotals.cheapestSingleCheckoutTotalTl
            }
            CommunityFilter.KETTLE_MICROWAVE -> community.filter {
                it.recipe.equipment == EquipmentType.KETTLE ||
                    it.recipe.equipment == EquipmentType.MIKRODALGA_ORTAK_MUTFAK
            }
            CommunityFilter.UNDER_10_MIN -> community.filter { it.recipe.prepMinutes <= 10 }
        }
        CommunityMeta(filtered, filter, isOnline, refreshing, notice)
    }

    private val basketFlow = combine(
        shoppingListRepository.observeBasket(),
        selectedBasketMarketFlow,
        basketModeFlow,
        secondMarketThresholdFlow,
        themePreferenceManager.selectedCity
    ) { basket, selectedMarket, mode, threshold, selectedCity ->
        val activeCityMarkets = CityMarketCatalog.marketsForCity(selectedCity)
        val effectiveSelectedMarket = if (selectedMarket == MarketOption.EN_UCUZ || selectedMarket in activeCityMarkets) {
            selectedMarket
        } else {
            MarketOption.EN_UCUZ
        }
        val optimizableItems = basket.entries.map { entry ->
            val pricesMap = LinkedHashMap<MarketOption, Double>()
            val brandsMap = LinkedHashMap<MarketOption, String>()
            val line = entry.costLine
            if (line != null) {
                activeCityMarkets.forEach { m ->
                    val p = line.checkoutCostFor(m)
                    if (p != null && p > 0.0) {
                        pricesMap[m] = p
                        brandsMap[m] = line.brandFor(m).orEmpty()
                    }
                }
            }
            BasketOptimizableItem(
                key = entry.key,
                name = entry.name,
                pricesByMarket = pricesMap,
                brandsByMarket = brandsMap
            )
        }
        val plan = BasketOptimizer.optimize(
            items = optimizableItems,
            markets = activeCityMarkets,
            secondMarketThresholdTl = threshold
        )
        val explicitMarket = effectiveSelectedMarket.takeIf { it != MarketOption.EN_UCUZ }
        val groups = plan?.groupedFor(mode, explicitMarket, optimizableItems).orEmpty()
        val activeTotal = plan?.totalFor(mode, explicitMarket, optimizableItems) ?: 0.0
        BasketMeta(
            basket = basket,
            selectedMarket = effectiveSelectedMarket,
            mode = mode,
            threshold = threshold,
            plan = plan,
            groups = groups,
            activeTotal = activeTotal,
            selectedCity = selectedCity,
            activeCityMarkets = activeCityMarkets
        )
    }

    private val alertFlow = combine(
        priceAlertRepository.watchedProducts,
        alertFeedbackFlow,
        recipeRepository.observePrices()
    ) { watched, feedback, prices ->
        latestPricesCache = prices
        AlertMeta(watched, feedback)
    }

    val uiState: StateFlow<DiscoverUiState> = combine(
        pantryFlow,
        communityFlow,
        basketFlow,
        alertFlow
    ) { pantry, communityMeta, basketMeta, alertMeta ->
        DiscoverUiState(
            availableIngredients = pantry.ingredients,
            selectedIngredients = pantry.selected,
            ingredientSearch = pantry.search,
            pantryMaxMissing = pantry.maxMissing,
            pantryMatches = pantry.matches,
            pantryTotalMatchCount = pantry.totalMatches,
            pantryFeedback = pantry.feedback,
            communityRecipes = communityMeta.recipes,
            communityFilter = communityMeta.filter,
            isOnline = communityMeta.isOnline,
            isRefreshingCommunity = communityMeta.refreshing,
            communityNotice = communityMeta.notice,
            isCommunityConfigured = recipeRepository.isCommunityConfigured,
            basket = basketMeta.basket,
            selectedBasketMarket = basketMeta.selectedMarket,
            basketOptimizationMode = basketMeta.mode,
            secondMarketThresholdTl = basketMeta.threshold,
            basketPlan = basketMeta.plan,
            basketGroups = basketMeta.groups,
            basketActiveTotalTl = basketMeta.activeTotal,
            selectedCity = basketMeta.selectedCity,
            activeCityMarkets = basketMeta.activeCityMarkets,
            watchedAlerts = alertMeta.watched,
            alertFeedback = alertMeta.feedback
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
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
        pantryFeedbackFlow.value = null
        selectedIngredientsFlow.update { current ->
            if (name in current) current - name else current + name
        }
    }

    fun onSelectPantryMaxMissing(maxMissing: Int?) {
        pantryMaxMissingFlow.value = maxMissing
    }

    fun onClearIngredients() {
        pantryFeedbackFlow.value = null
        pantryMaxMissingFlow.value = null
        selectedIngredientsFlow.value = emptySet()
    }

    fun onAddMissingToShopping(match: PantryMatchResult) {
        viewModelScope.launch {
            val count = shoppingListRepository.addMissingIngredients(
                recipe = match.item.recipe,
                missingNames = match.missingIngredients.toSet()
            )
            pantryFeedbackFlow.value = "$count eksik malzeme Alışveriş Listene eklendi."
        }
    }

    fun clearPantryFeedback() {
        pantryFeedbackFlow.value = null
    }

    fun onSelectCommunityFilter(filter: CommunityFilter) {
        communityFilterFlow.value = filter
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
        basketModeFlow.value = BasketOptimizationMode.SINGLE_MARKET
    }

    fun onSelectBasketOptimizationMode(mode: BasketOptimizationMode) {
        basketModeFlow.value = mode
        if (mode != BasketOptimizationMode.SINGLE_MARKET) {
            selectedBasketMarketFlow.value = MarketOption.EN_UCUZ
        }
    }

    fun onSelectSecondMarketThreshold(thresholdTl: Double) {
        secondMarketThresholdFlow.value = thresholdTl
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

    /**
     * Mevcut sepetteki doğrulanmış gerçek market karşılaştırmasını Aylık Tasarruf Karnesine işler
     * (sahte tasarruf üretmez — en az 2 market kıyası yoksa 0 TL kaydeder).
     */
    fun onCompleteShoppingAndRecordSavings(): String {
        val state = uiState.value
        if (state.basket.entries.isEmpty() || state.basketActiveTotalTl <= 0.0) {
            val msg = "Önce alışveriş listene ürün ekle."
            alertFeedbackFlow.value = msg
            return msg
        }
        val verifiedSaving = SavingsScorecardCalculator.computeVerifiedBasketSaving(
            marketTotals = state.basket.marketTotals,
            activeCityMarkets = state.activeCityMarkets,
            activeTotalTl = state.basketActiveTotalTl
        )
        val marketLabel = when {
            state.basketGroups.size == 1 -> state.basketGroups.first().market.label
            state.basketGroups.size == 2 -> state.basketGroups.joinToString(" + ") { it.market.label }
            state.basketGroups.size > 2 -> "Karma Sepet (${state.basketGroups.size} market)"
            else -> null
        }
        savingsScorecardStore.recordCompletedBasket(
            spentTl = state.basketActiveTotalTl,
            verifiedSavingsTl = verifiedSaving,
            chosenMarketLabel = marketLabel
        )
        val msg = if (verifiedSaving > 0.0) {
            "✓ Alışveriş kaydedildi! Ortalama markete göre ${TurkishText.formatTl(verifiedSaving)} doğrulanmış tasarruf Tasarruf Karnene işlendi."
        } else {
            "✓ Alışveriş (${TurkishText.formatTl(state.basketActiveTotalTl)}) Tasarruf Karnene işlendi."
        }
        alertFeedbackFlow.value = msg
        return msg
    }

    fun onTogglePriceAlertByName(productName: String) {
        val norm = TurkishText.foldForSearch(productName)
        val matched = latestPricesCache.firstOrNull { TurkishText.foldForSearch(it.name) == norm }
        if (matched == null) {
            alertFeedbackFlow.value = "$productName için market fiyat kaydı bulunamadı."
            return
        }
        val added = priceAlertRepository.toggleWatch(matched)
        alertFeedbackFlow.value = if (added) {
            "🔔 ${matched.name} fiyat alarmına eklendi — fiyatı düşünce bildirim gelecek!"
        } else {
            "${matched.name} fiyat alarmından çıkarıldı."
        }
    }

    fun onRemovePriceAlert(normalizedKey: String) {
        priceAlertRepository.removeWatch(normalizedKey)
        alertFeedbackFlow.value = "Ürün fiyat takibinden çıkarıldı."
    }

    fun onTriggerDemoPriceAlert() {
        val (_, msg) = priceAlertRepository.triggerDemoDropNotification(latestPricesCache)
        alertFeedbackFlow.value = msg
    }

    fun onSelectCity(city: String) {
        themePreferenceManager.setSelectedCity(city)
        selectedBasketMarketFlow.value = MarketOption.EN_UCUZ
    }

    private data class PantryMeta(
        val ingredients: List<String>,
        val selected: Set<String>,
        val search: String,
        val maxMissing: Int?,
        val matches: List<PantryMatchResult>,
        val totalMatches: Int,
        val feedback: String?
    )

    private data class CommunityMeta(
        val recipes: List<RecipeWithCost>,
        val filter: CommunityFilter,
        val isOnline: Boolean,
        val refreshing: Boolean,
        val notice: String?
    )

    private data class BasketMeta(
        val basket: ShoppingBasketSummary,
        val selectedMarket: MarketOption,
        val mode: BasketOptimizationMode,
        val threshold: Double,
        val plan: BasketOptimizationPlan?,
        val groups: List<MarketBasketGroup>,
        val activeTotal: Double,
        val selectedCity: String,
        val activeCityMarkets: List<MarketOption>
    )

    private data class AlertMeta(
        val watched: List<WatchedProductAlert>,
        val feedback: String?
    )

    companion object {
        fun factory(
            recipeRepository: RecipeRepository,
            shoppingListRepository: ShoppingListRepository,
            connectivityObserver: ConnectivityObserver,
            priceAlertRepository: PriceAlertRepository,
            themePreferenceManager: ThemePreferenceManager,
            savingsScorecardStore: SavingsScorecardStore
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DiscoverViewModel(
                    recipeRepository = recipeRepository,
                    shoppingListRepository = shoppingListRepository,
                    connectivityObserver = connectivityObserver,
                    priceAlertRepository = priceAlertRepository,
                    themePreferenceManager = themePreferenceManager,
                    savingsScorecardStore = savingsScorecardStore
                ) as T
        }
    }
}
