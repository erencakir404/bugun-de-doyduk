package com.erencakir.bugundedoyduk.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.price.PriceSyncResult
import com.erencakir.bugundedoyduk.data.repository.RecipeRepository
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    private val _selectedMarket = MutableStateFlow(MarketOption.EN_UCUZ)
    val selectedMarket: StateFlow<MarketOption> = _selectedMarket.asStateFlow()

    private val _isSyncingPrices = MutableStateFlow(false)
    val isSyncingPrices: StateFlow<Boolean> = _isSyncingPrices.asStateFlow()

    private val _priceSyncMessage = MutableStateFlow<String?>(null)
    val priceSyncMessage: StateFlow<String?> = _priceSyncMessage.asStateFlow()

    fun onSelectMarket(market: MarketOption) {
        _selectedMarket.value = market
    }

    fun onToggleFavorite() {
        val current = recipeState.value ?: return
        viewModelScope.launch {
            repository.toggleFavorite(recipeId, current.isFavorite)
        }
    }

    fun onRefreshPrices() {
        if (!_isSyncingPrices.compareAndSet(expect = false, update = true)) return
        _priceSyncMessage.value = null
        viewModelScope.launch {
            try {
                when (val result = repository.refreshMarketPrices()) {
                    is PriceSyncResult.Success -> {
                        _priceSyncMessage.value = "${result.updatedCount} ürünün BİM/ŞOK/A101 fiyatı güncellendi."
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

    companion object {
        fun factory(recipeId: String, repository: RecipeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    DetailViewModel(recipeId, repository) as T
            }
    }
}
