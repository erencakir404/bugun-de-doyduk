package com.erencakir.bugundedoyduk.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.auth.AuthRepository
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.model.RecipeComment
import com.erencakir.bugundedoyduk.data.model.UserProfile
import com.erencakir.bugundedoyduk.data.price.PriceAutoSyncState
import com.erencakir.bugundedoyduk.data.price.PriceSyncResult
import com.erencakir.bugundedoyduk.data.repository.CommentRepository
import com.erencakir.bugundedoyduk.data.repository.CommentSubmitResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.data.repository.ShoppingListRepository
import com.erencakir.bugundedoyduk.domain.CostCalculator
import com.erencakir.bugundedoyduk.domain.RecipeTools
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DetailViewModel(
    private val recipeId: String,
    private val repository: RecipeRepository,
    private val commentRepository: CommentRepository,
    private val authRepository: AuthRepository,
    private val shoppingListRepository: ShoppingListRepository
) : ViewModel() {

    private val _selectedPortions = MutableStateFlow<Int?>(null)

    val recipeState: StateFlow<RecipeWithCost?> = combine(
        repository.observeRecipeDetail(recipeId),
        repository.observePrices(),
        _selectedPortions
    ) { baseDetail, prices, customPortions ->
        if (baseDetail == null) return@combine null
        val target = customPortions ?: baseDetail.recipe.portions
        if (target == baseDetail.recipe.portions) {
            baseDetail
        } else {
            val scaled = RecipeTools.scaleRecipeForPortions(baseDetail.recipe, target)
            baseDetail.copy(
                recipe = scaled,
                cost = CostCalculator.calculate(scaled, prices)
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val comments: StateFlow<List<RecipeComment>> = commentRepository.observeComments(recipeId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val currentUser: StateFlow<UserProfile?> = authRepository.currentUser
    val priceSyncState: StateFlow<PriceAutoSyncState> = repository.priceSyncState

    private val _selectedMarket = MutableStateFlow(MarketOption.EN_UCUZ)
    val selectedMarket: StateFlow<MarketOption> = _selectedMarket.asStateFlow()

    private val _isSyncingPrices = MutableStateFlow(false)
    val isSyncingPrices: StateFlow<Boolean> = _isSyncingPrices.asStateFlow()

    private val _priceSyncMessage = MutableStateFlow<String?>(null)
    val priceSyncMessage: StateFlow<String?> = _priceSyncMessage.asStateFlow()

    private val _shoppingFeedback = MutableStateFlow<String?>(null)
    val shoppingFeedback: StateFlow<String?> = _shoppingFeedback.asStateFlow()

    private val _isSubmittingComment = MutableStateFlow(false)
    val isSubmittingComment: StateFlow<Boolean> = _isSubmittingComment.asStateFlow()

    private val _commentFeedback = MutableStateFlow<String?>(null)
    val commentFeedback: StateFlow<String?> = _commentFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            commentRepository.refreshComments(recipeId)
        }
    }

    fun onSelectMarket(market: MarketOption) {
        _selectedMarket.value = market
    }

    fun onAdjustPortions(delta: Int) {
        val current = recipeState.value?.recipe?.portions ?: 1
        _selectedPortions.value = (current + delta).coerceIn(1, 12)
    }

    fun onToggleFavorite() {
        val current = recipeState.value ?: return
        viewModelScope.launch {
            repository.toggleFavorite(recipeId, current.isFavorite)
        }
    }

    fun onAddToShoppingList() {
        val current = recipeState.value?.recipe ?: return
        viewModelScope.launch {
            val count = shoppingListRepository.addRecipeIngredients(current)
            _shoppingFeedback.value = "$count malzeme (${current.portions} porsiyon) Alışveriş Listene eklendi!"
        }
    }

    fun onRefreshPrices() {
        if (!_isSyncingPrices.compareAndSet(expect = false, update = true)) return
        _priceSyncMessage.value = null
        viewModelScope.launch {
            try {
                when (val result = repository.refreshMarketPrices()) {
                    is PriceSyncResult.Success -> {
                        _priceSyncMessage.value = "${result.updatedCount} ürünün 7 süpermarket (marka + fiyat) verisi güncellendi."
                    }
                    is PriceSyncResult.Error -> {
                        _priceSyncMessage.value = result.message
                    }
                }
            } finally {
                _isSyncingPrices.value = false
            }
        }
    }

    fun onSubmitComment(rating: Int, text: String, onSuccess: () -> Unit) {
        val user = currentUser.value
        if (user == null) {
            _commentFeedback.value = "Yorum yazmak için önce Profil sekmesinden e-posta ile giriş yapın."
            return
        }
        if (!_isSubmittingComment.compareAndSet(false, true)) return
        _commentFeedback.value = null
        viewModelScope.launch {
            try {
                when (val res = commentRepository.addComment(recipeId, rating, text, user)) {
                    is CommentSubmitResult.Success -> {
                        _commentFeedback.value = "Yorumun eklendi!"
                        onSuccess()
                    }
                    is CommentSubmitResult.Error -> {
                        _commentFeedback.value = res.message
                    }
                }
            } finally {
                _isSubmittingComment.value = false
            }
        }
    }

    fun onDeleteComment(commentId: String) {
        viewModelScope.launch {
            commentRepository.deleteComment(recipeId, commentId)
        }
    }

    companion object {
        fun factory(
            recipeId: String,
            repository: RecipeRepository,
            commentRepository: CommentRepository,
            authRepository: AuthRepository,
            shoppingListRepository: ShoppingListRepository
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DetailViewModel(
                        recipeId = recipeId,
                        repository = repository,
                        commentRepository = commentRepository,
                        authRepository = authRepository,
                        shoppingListRepository = shoppingListRepository
                    ) as T
            }
    }
}
