package com.erencakir.bugundedoyduk.ui.discover

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.repository.ShoppingBasketEntry
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.ui.components.RecipeCard
import kotlin.math.abs

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    requestedTab: DiscoverTab?,
    onRequestedTabConsumed: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit,
    onShareClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(DiscoverTab.PANTRY) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            activeTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        // Üst başlık
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Keşfet & Alışveriş",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Elindeki malzemeler • Topluluk tarifleri • 7 market sepeti",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (activeTab == DiscoverTab.COMMUNITY) {
                Surface(
                    onClick = onShareClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Paylaş",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 3 Sekmeli Şık Segment Kontrolü
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DiscoverTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val label = if (tab == DiscoverTab.SHOPPING && uiState.basket.uncheckedCount > 0) {
                        "Liste (${uiState.basket.uncheckedCount})"
                    } else {
                        tab.label
                    }
                    Surface(
                        onClick = { activeTab = tab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when (activeTab) {
            DiscoverTab.PANTRY -> PantryTabContent(
                uiState = uiState,
                onSearchChange = viewModel::onIngredientSearchChange,
                onToggleIngredient = viewModel::onToggleIngredient,
                onClearIngredients = viewModel::onClearIngredients,
                onRecipeClick = onRecipeClick,
                onToggleFavorite = viewModel::onToggleFavorite,
                onQuickGuideClick = onQuickGuideClick
            )

            DiscoverTab.COMMUNITY -> CommunityTabContent(
                uiState = uiState,
                onRefresh = viewModel::refreshCommunity,
                onRecipeClick = onRecipeClick,
                onToggleFavorite = viewModel::onToggleFavorite,
                onQuickGuideClick = onQuickGuideClick,
                onShareClick = onShareClick
            )

            DiscoverTab.SHOPPING -> ShoppingTabContent(
                uiState = uiState,
                onSelectMarket = viewModel::onSelectBasketMarket,
                onToggleItem = viewModel::onToggleBasketItem,
                onRemoveItem = viewModel::onRemoveBasketItem,
                onClearAll = viewModel::onClearBasket
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantryTabContent(
    uiState: DiscoverUiState,
    onSearchChange: (String) -> Unit,
    onToggleIngredient: (String) -> Unit,
    onClearIngredients: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onToggleFavorite: (RecipeWithCost) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit
) {
    var showAllChips by rememberSaveable { mutableStateOf(false) }
    val displayedIngredients = if (showAllChips || uiState.ingredientSearch.isNotBlank()) {
        uiState.availableIngredients
    } else {
        uiState.availableIngredients.take(18)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pantry_picker_card") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Kitchen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Dolabında Neler Var?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (uiState.selectedIngredients.isNotEmpty()) {
                            TextButton(
                                onClick = onClearIngredients,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Temizle (${uiState.selectedIngredients.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }

                    // Malzeme arama
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (uiState.ingredientSearch.isEmpty()) {
                                    Text(
                                        text = "Malzeme ara (yulaf, ton balığı, yoğurt…)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                BasicTextField(
                                    value = uiState.ingredientSearch,
                                    onValueChange = onSearchChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (uiState.ingredientSearch.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Temizle",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        displayedIngredients.forEach { name ->
                            val selected = name in uiState.selectedIngredients
                            Surface(
                                onClick = { onToggleIngredient(name) },
                                shape = CircleShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                },
                                border = if (selected) null else BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.ingredientSearch.isBlank() && uiState.availableIngredients.size > 18) {
                        TextButton(
                            onClick = { showAllChips = !showAllChips },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                        ) {
                            Text(
                                text = if (showAllChips) "Daha az göster" else "Tüm malzemeleri gör (${uiState.availableIngredients.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (uiState.selectedIngredients.isEmpty()) {
            item(key = "pantry_hint") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = "Yukarıdan elindeki 1 veya daha fazla malzemeyi seç; uygulama bunlarla yapabileceğin en uygun yurt tariflerini eşleşme yüzdesine göre hemen sıralasın!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (uiState.pantryMatches.isEmpty()) {
            item(key = "pantry_no_match") {
                Text(
                    text = "Seçili malzemelerle eşleşen tarif bulunamadı.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            item(key = "pantry_results_header") {
                Text(
                    text = "${uiState.pantryMatches.size} uygun tarif bulundu",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(uiState.pantryMatches, key = { "pm_${it.item.recipe.id}" }) { match ->
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    RecipeCard(
                        item = match.item,
                        onClick = { onRecipeClick(match.item.recipe.id) },
                        onToggleFavorite = { onToggleFavorite(match.item) },
                        badgeText = "${match.matchedIngredients.size}/${match.matchedIngredients.size + match.missingIngredients.size} malzeme elinde (%${match.matchPercent})",
                        onQuickGuideClick = { onQuickGuideClick(match.item) }
                    )
                    if (match.missingIngredients.isNotEmpty()) {
                        Text(
                            text = "Eksikler: ${match.missingIngredients.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommunityTabContent(
    uiState: DiscoverUiState,
    onRefresh: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onToggleFavorite: (RecipeWithCost) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit,
    onShareClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (!uiState.isOnline) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.offline_banner),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${uiState.communityRecipes.size} topluluk tarifi",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            IconButton(
                onClick = onRefresh,
                enabled = !uiState.isRefreshingCommunity
            ) {
                if (uiState.isRefreshingCommunity) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Yenile",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (uiState.communityRecipes.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Henüz topluluk tarifi paylaşılmadı",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "İlk pratik yurt tarifini paylaş; diğer öğrenciler de tarifini adım adım sesli dinleyebilsin!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onShareClick,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("İlk Tarifi Paylaş")
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.communityRecipes, key = { "comm_${it.recipe.id}" }) { item ->
                    RecipeCard(
                        item = item,
                        onClick = { onRecipeClick(item.recipe.id) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        showAuthor = true,
                        onQuickGuideClick = { onQuickGuideClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ShoppingTabContent(
    uiState: DiscoverUiState,
    onSelectMarket: (MarketOption) -> Unit,
    onToggleItem: (String, Boolean) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val basket = uiState.basket
    val marketTotals = basket.marketTotals

    if (basket.entries.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Alışveriş listen şimdilik boş",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Herhangi bir tarifin detay ekranında \"Alışveriş Listeme Ekle\" butonuna bas; birden fazla tarifin malzemeleri burada otomatik birleşsin ve 7 marketteki toplam kasa tutarı kıyaslansın!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val chainOptions = marketTotals?.availableMarkets ?: MarketOption.CHAINS
    val cheapestMarket = marketTotals?.cheapestCheckoutMarket ?: MarketOption.BIM
    val cheapestTotal = marketTotals?.cheapestSingleCheckoutTotalTl ?: 0.0
    val maxTotal = chainOptions.maxOfOrNull { marketTotals?.checkoutTotalFor(it) ?: 0.0 } ?: cheapestTotal
    val savingsTl = (maxTotal - cheapestTotal).coerceAtLeast(0.0)

    LazyColumn(
        contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tasarruf ve En Ucuz Market Özet Kartı
        if (marketTotals != null) {
            item(key = "basket_savings_banner") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "En Uygun Sepet: ${cheapestMarket.label} ★",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = String.format(TurkishText.LOCALE, "%.2f ₺", cheapestTotal),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }
                        if (savingsTl >= 1.0) {
                            Text(
                                text = "${cheapestMarket.label} seçerek bu alışverişte en pahalı markete göre ${String.format(TurkishText.LOCALE, "%.2f ₺", savingsTl)} tasarruf ediyorsun!",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.90f)
                            )
                        }
                        Text(
                            text = "${basket.entries.size} birleştirilmiş malzeme • ${basket.uncheckedCount} alınacak",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                }
            }

            // 7 Süpermarket Sepet Kıyaslama Kartları
            item(key = "basket_market_cards") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allChoices = listOf(MarketOption.EN_UCUZ) + chainOptions
                    items(allChoices, key = { it.name }) { market ->
                        val selected = uiState.selectedBasketMarket == market
                        val isCheapest = market == cheapestMarket
                        val total = marketTotals.checkoutTotalFor(market)
                        Surface(
                            onClick = { onSelectMarket(market) },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                isCheapest -> MaterialTheme.colorScheme.tertiaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (selected || isCheapest) 1.5.dp else 1.dp,
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    isCheapest -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = if (selected) Color.White else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isCheapest) "${market.label} ★" else market.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = String.format(TurkishText.LOCALE, "%.2f ₺", total),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Liste başlığı + temizle
        item(key = "basket_list_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alınacak Ürünler (${uiState.selectedBasketMarket.label})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                OutlinedButton(
                    onClick = onClearAll,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text("Temizle", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Ürün satırları
        items(basket.entries, key = { it.key }) { entry ->
            ShoppingListRow(
                entry = entry,
                selectedMarket = uiState.selectedBasketMarket,
                onToggle = { onToggleItem(entry.key, !entry.isChecked) },
                onDelete = { onRemoveItem(entry.key) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}

@Composable
private fun ShoppingListRow(
    entry: ShoppingBasketEntry,
    selectedMarket: MarketOption,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val costLine = entry.costLine
    val brand = costLine?.brandFor(selectedMarket)
    val checkoutPrice = costLine?.checkoutCostFor(selectedMarket)
    val pkg = costLine?.packageLabel
    val amountText = formatQuantity(entry.amount, entry.unit)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (entry.isChecked) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = entry.isChecked,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary
                )
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${entry.name} • $amountText",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (entry.isChecked) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (entry.isChecked) TextDecoration.LineThrough else TextDecoration.None
                )
                val sub = buildString {
                    if (!brand.isNullOrBlank()) append(brand)
                    if (!pkg.isNullOrBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append("Paket: $pkg")
                    }
                    if (entry.sourceRecipeTitle.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(entry.sourceRecipeTitle)
                    }
                }
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (checkoutPrice != null) {
                Text(
                    text = String.format(TurkishText.LOCALE, "%.2f ₺", checkoutPrice),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Sil",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun formatQuantity(amount: Double, unit: String): String {
    val num = if (abs(amount - amount.toInt()) < 0.01) {
        amount.toInt().toString()
    } else {
        String.format(TurkishText.LOCALE, "%.1f", amount)
    }
    return "$num $unit"
}
