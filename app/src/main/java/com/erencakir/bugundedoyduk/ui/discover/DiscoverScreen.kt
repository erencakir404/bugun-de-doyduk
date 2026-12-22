package com.erencakir.bugundedoyduk.ui.discover

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Savings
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.local.SavingsScorecardCalculator
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.price.PriceDropNotifier
import com.erencakir.bugundedoyduk.data.repository.ModerationRepository
import com.erencakir.bugundedoyduk.data.repository.ModerationResult
import com.erencakir.bugundedoyduk.data.repository.ShoppingBasketEntry
import com.erencakir.bugundedoyduk.domain.BasketOptimizationMode
import com.erencakir.bugundedoyduk.domain.BasketOptimizer
import com.erencakir.bugundedoyduk.domain.PantryMatchResult
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.WatchedProductAlert
import com.erencakir.bugundedoyduk.ui.components.RecipeCoverImage
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoMapper
import com.erencakir.bugundedoyduk.ui.components.ReportContentDialog
import com.erencakir.bugundedoyduk.ui.components.SupermarketLogoIcon
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.components.visual
import kotlinx.coroutines.launch
import com.erencakir.bugundedoyduk.ui.theme.DarkPrimary
import com.erencakir.bugundedoyduk.ui.theme.StudioSurfaceHigh
import com.erencakir.bugundedoyduk.ui.theme.tabular
import kotlin.math.abs

@Composable
fun DiscoverScreen(
    viewModel: DiscoverViewModel,
    moderationRepository: ModerationRepository,
    requestedTab: DiscoverTab?,
    onRequestedTabConsumed: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit,
    onShareClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val blockedAuthors by moderationRepository.blockedAuthorUids.collectAsStateWithLifecycle()
    val hiddenContentIds by moderationRepository.hiddenContentIds.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableStateOf(DiscoverTab.SHOPPING) }
    var reportTargetRecipe by remember { mutableStateOf<RecipeWithCost?>(null) }
    var reportBannerMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            activeTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    androidx.activity.compose.BackHandler(enabled = activeTab != DiscoverTab.SHOPPING) {
        activeTab = DiscoverTab.SHOPPING
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        // Temiz Alışveriş & Market Karşılaştırma Başlığı
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (activeTab == DiscoverTab.SHOPPING) "Alışveriş & Market Kıyas" else activeTab.label,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Tek market • En uygun 2 market (yol masrafı dahil) • Karma sepet & İndirimler",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (activeTab != DiscoverTab.SHOPPING) {
            Surface(
                onClick = { activeTab = DiscoverTab.SHOPPING },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .naturalPressScale(0.95f)
            ) {
                Text(
                    text = "← Alışveriş & Market Karşılaştırmaya Dön",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        when (activeTab) {
            DiscoverTab.PANTRY -> PantryTabContent(
                uiState = uiState,
                onSearchChange = viewModel::onIngredientSearchChange,
                onToggleIngredient = viewModel::onToggleIngredient,
                onSelectMaxMissing = viewModel::onSelectPantryMaxMissing,
                onClearIngredients = viewModel::onClearIngredients,
                onAddMissingToShopping = viewModel::onAddMissingToShopping,
                onRecipeClick = onRecipeClick
            )

            DiscoverTab.COMMUNITY -> CommunityTabContent(
                uiState = uiState,
                blockedAuthors = blockedAuthors,
                hiddenContentIds = hiddenContentIds,
                reportBannerMessage = reportBannerMessage,
                onSelectFilter = viewModel::onSelectCommunityFilter,
                onRefresh = viewModel::refreshCommunity,
                onRecipeClick = onRecipeClick,
                onToggleFavorite = viewModel::onToggleFavorite,
                onQuickGuideClick = onQuickGuideClick,
                onReportRecipe = { reportTargetRecipe = it },
                onShareClick = onShareClick
            )

            DiscoverTab.SHOPPING -> ShoppingTabContent(
                uiState = uiState,
                onSelectCity = viewModel::onSelectCity,
                onSelectMarket = viewModel::onSelectBasketMarket,
                onSelectOptimizationMode = viewModel::onSelectBasketOptimizationMode,
                onSelectThreshold = viewModel::onSelectSecondMarketThreshold,
                onToggleItem = viewModel::onToggleBasketItem,
                onRemoveItem = viewModel::onRemoveBasketItem,
                onClearAll = viewModel::onClearBasket,
                onCompleteShopping = viewModel::onCompleteShoppingAndRecordSavings,
                onTogglePriceAlert = viewModel::onTogglePriceAlertByName,
                onRemovePriceAlert = viewModel::onRemovePriceAlert,
                onTriggerDemoAlert = viewModel::onTriggerDemoPriceAlert
            )
        }
    }

    reportTargetRecipe?.let { targetItem ->
        ReportContentDialog(
            targetLabel = targetItem.recipe.title,
            authorName = targetItem.recipe.authorName,
            canBlockAuthor = targetItem.recipe.authorUid.isNotBlank(),
            onDismiss = { reportTargetRecipe = null },
            onSubmit = { reason, blockAuthor ->
                val r = targetItem.recipe
                reportTargetRecipe = null
                coroutineScope.launch {
                    val res = moderationRepository.reportContent(
                        targetType = "RECIPE",
                        targetId = r.id,
                        targetTitle = r.title,
                        targetAuthorUid = r.authorUid,
                        targetAuthorName = r.authorName,
                        reason = reason,
                        alsoBlockAuthor = blockAuthor
                    )
                    reportBannerMessage = when (res) {
                        is ModerationResult.Success -> res.message
                        is ModerationResult.Error -> res.message
                    }
                }
            }
        )
    }
}

// =========================================================================
// TAB 1: ELİMDEKİLER (Matches ke_fet_elimdekiler/code.html)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantryTabContent(
    uiState: DiscoverUiState,
    onSearchChange: (String) -> Unit,
    onToggleIngredient: (String) -> Unit,
    onSelectMaxMissing: (Int?) -> Unit,
    onClearIngredients: () -> Unit,
    onAddMissingToShopping: (PantryMatchResult) -> Unit,
    onRecipeClick: (String) -> Unit
) {
    var showAllChips by rememberSaveable { mutableStateOf(false) }
    // Keep selected ingredients pinned first when collapsed so user always sees active chips
    val sortedForDisplay = if (uiState.ingredientSearch.isNotBlank()) {
        uiState.availableIngredients
    } else {
        val selectedFirst = uiState.availableIngredients.filter { it in uiState.selectedIngredients }
        val unselectedRest = uiState.availableIngredients.filter { it !in uiState.selectedIngredients }
        selectedFirst + unselectedRest
    }
    val displayedIngredients = if (showAllChips || uiState.ingredientSearch.isNotBlank()) {
        sortedForDisplay
    } else {
        sortedForDisplay.take(12)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dolabında Neler Var? Card
        item(key = "pantry_picker_card") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${uiState.selectedIngredients.size} seçili",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                            if (uiState.selectedIngredients.isNotEmpty()) {
                                Text(
                                    text = "Temizle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onClearIngredients)
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    // Pill Search Box (surface-container-low + warm-border)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 12.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (uiState.ingredientSearch.isEmpty()) {
                                    Text(
                                        text = "Malzeme ara (yulaf, ton balığı, yoğurt…)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = uiState.ingredientSearch,
                                    onValueChange = onSearchChange,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (uiState.ingredientSearch.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchChange("") },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Temizle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Clean, evenly spaced pill ingredient chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayedIngredients.forEach { name ->
                            val selected = name in uiState.selectedIngredients
                            val chipBg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                animationSpec = tween(durationMillis = 120),
                                label = "ing_chip_$name"
                            )
                            Surface(
                                onClick = { onToggleIngredient(name) },
                                shape = CircleShape,
                                color = chipBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                    )
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.ingredientSearch.isBlank() && uiState.availableIngredients.size > 12) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showAllChips = !showAllChips }
                                .padding(vertical = 2.dp, horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (showAllChips) {
                                    "Daha az göster"
                                } else {
                                    "Tüm malzemeleri gör (${uiState.availableIngredients.size})"
                                },
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showAllChips) Icons.Rounded.ExpandLess else Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        uiState.pantryFeedback?.let { msg ->
            item(key = "pantry_feedback") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
        }

        if (uiState.selectedIngredients.isEmpty()) {
            item(key = "pantry_hint") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Yukarıdan elindeki 1 veya daha fazla malzemeyi seç; yapabileceğin en uygun yurt tariflerini uyum yüzdesine göre hemen sıralayalım!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else if (uiState.pantryTotalMatchCount == 0) {
            item(key = "pantry_no_match") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "Seçili malzemelerle eşleşen tarif bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    )
                }
            }
        } else {
            item(key = "pantry_results_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Yapabileceğin Tarifler (${uiState.pantryMatches.size})",
                            style = MaterialTheme.typography.titleMedium.tabular(),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Eksik sayısına göre (0→1→2)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val filterOptions = listOf(
                            null to "Tümü (${uiState.pantryTotalMatchCount})",
                            0 to "0 Eksik",
                            1 to "≤1 Eksik",
                            2 to "≤2 Eksik"
                        )
                        filterOptions.forEach { (limit, label) ->
                            val active = uiState.pantryMaxMissing == limit
                            Surface(
                                onClick = { onSelectMaxMissing(limit) },
                                shape = CircleShape,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.pantryMatches.isEmpty()) {
                item(key = "pantry_filtered_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "Bu eksik sınırında tarif yok. \"Tümü\" filtresine dokun veya 1 malzeme daha ekle!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        )
                    }
                }
            } else {
                items(uiState.pantryMatches, key = { "pm_${it.item.recipe.id}" }) { match ->
                    PantryMatchRowCard(
                        match = match,
                        onOpenRecipe = { onRecipeClick(match.item.recipe.id) },
                        onAddMissing = { onAddMissingToShopping(match) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PantryMatchRowCard(
    match: PantryMatchResult,
    onOpenRecipe: () -> Unit,
    onAddMissing: () -> Unit
) {
    val recipe = match.item.recipe
    val isFullMatch = match.missingIngredients.isEmpty()

    Surface(
        onClick = onOpenRecipe,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RecipeCoverImage(
                recipe = recipe,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFullMatch) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        }
                    ) {
                        val badgeText = when {
                            isFullMatch -> "✓ 0 Eksik • Hemen Yap!"
                            match.missingCostTl > 0.0 -> "${match.missingCount} Eksik • +${TurkishText.formatTl(match.missingCostTl)}"
                            else -> "${match.missingCount} Eksik • %${match.matchPercent}"
                        }
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = if (isFullMatch) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = "${recipe.prepMinutes} dk",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isFullMatch) {
                        Text(
                            text = "Eksik malzeme yok",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Tarifi aç",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        val previewMissing = match.missingIngredients.take(2).joinToString(", ")
                        Text(
                            text = "${match.missingIngredients.size} eksik: $previewMissing",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = onAddMissing,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AddShoppingCart,
                                    contentDescription = "Eksikleri alışveriş listesine ekle",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// TAB 2: TOPLULUK (Matches ke_fet_topluluk/code.html)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityTabContent(
    uiState: DiscoverUiState,
    blockedAuthors: Set<String>,
    hiddenContentIds: Set<String>,
    reportBannerMessage: String?,
    onSelectFilter: (CommunityFilter) -> Unit,
    onRefresh: () -> Unit,
    onRecipeClick: (String) -> Unit,
    onToggleFavorite: (RecipeWithCost) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit,
    onReportRecipe: (RecipeWithCost) -> Unit,
    onShareClick: () -> Unit
) {
    val visibleCommunity = remember(uiState.communityRecipes, blockedAuthors, hiddenContentIds) {
        uiState.communityRecipes.filter { entry ->
            entry.recipe.id !in hiddenContentIds &&
                (entry.recipe.authorUid.isBlank() || entry.recipe.authorUid !in blockedAuthors)
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        reportBannerMessage?.let { msg ->
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (!uiState.isOnline) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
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

        // Community Filter Strip + Refresh
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                contentPadding = PaddingValues(start = 16.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(CommunityFilter.entries) { filter ->
                    val selected = uiState.communityFilter == filter
                    Surface(
                        onClick = { onSelectFilter(filter) },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = filter.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onRefresh,
                enabled = !uiState.isRefreshingCommunity,
                modifier = Modifier.padding(end = 6.dp)
            ) {
                if (uiState.isRefreshingCommunity) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Yenile",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (visibleCommunity.isEmpty()) {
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
                    text = if (uiState.communityFilter == CommunityFilter.POPULAR) {
                        "Henüz topluluk tarifi paylaşılmadı"
                    } else {
                        "Bu filtreye uyan topluluk tarifi yok"
                    },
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
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("İlk Tarifi Paylaş")
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(visibleCommunity, key = { "comm_${it.recipe.id}" }) { item ->
                    CommunityPostCard(
                        item = item,
                        onOpen = { onRecipeClick(item.recipe.id) },
                        onToggleFavorite = { onToggleFavorite(item) },
                        onOpenVoiceGuide = { onQuickGuideClick(item) },
                        onReport = { onReportRecipe(item) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CommunityPostCard(
    item: RecipeWithCost,
    onOpen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenVoiceGuide: () -> Unit,
    onReport: () -> Unit
) {
    val recipe = item.recipe
    val visual = recipe.equipment.visual()
    val author = recipe.authorName.ifBlank { "KYK Öğrencisi" }
    val initials = author.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "KÖ" }
    val useSecondaryAvatar = (author.hashCode() and 1) == 1
    val bestMarket = item.cost.marketTotals.cheapestCheckoutMarket
    val checkoutPrice = TurkishText.formatTl(
        item.cost.marketTotals.cheapestSingleCheckoutTotalTl
    )

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Author Header + Cost Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (useSecondaryAvatar) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (useSecondaryAvatar) MaterialTheme.colorScheme.onSecondary
                            else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = author,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Yurt Topluluğu • ${formatRelativeTime(recipe.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$checkoutPrice • ${bestMarket.label}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Dish Photo Banner (custom user photo or ingredient-matched studio photo)
            RecipeCoverImage(
                recipe = recipe,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(16.dp))
            )

            // Title & Description
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = recipe.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (recipe.description.isNotBlank()) {
                    Text(
                        text = recipe.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Metadata Tag Pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = visual.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = "${recipe.prepMinutes} dk",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    onClick = onOpenVoiceGuide,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Sesli Rehberli",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onToggleFavorite)
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Favori",
                            tint = if (item.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (item.isFavorite) "Kayıtlı" else "Kaydet",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (item.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenVoiceGuide)
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = "Dinle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Dinle",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onReport)
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Şikayet et",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = "Bildir",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpen)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Tarifi Aç",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// =========================================================================
// TAB 3: ALIŞVERİŞ LİSTEM (Matches ke_fet_al_veri_listem/code.html)
// =========================================================================

@Composable
private fun ShoppingTabContent(
    uiState: DiscoverUiState,
    onSelectCity: (String) -> Unit,
    onSelectMarket: (MarketOption) -> Unit,
    onSelectOptimizationMode: (BasketOptimizationMode) -> Unit,
    onSelectThreshold: (Double) -> Unit,
    onToggleItem: (String, Boolean) -> Unit,
    onRemoveItem: (String) -> Unit,
    onClearAll: () -> Unit,
    onCompleteShopping: () -> String,
    onTogglePriceAlert: (String) -> Unit,
    onRemovePriceAlert: (String) -> Unit,
    onTriggerDemoAlert: () -> Unit
) {
    val context = LocalContext.current
    val basket = uiState.basket
    val marketTotals = basket.marketTotals
    val plan = uiState.basketPlan
    val watchedKeys = remember(uiState.watchedAlerts) {
        uiState.watchedAlerts.map { it.normalizedKey }.toSet()
    }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingNotificationAction?.invoke()
        pendingNotificationAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !PriceDropNotifier.hasPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    if (basket.entries.isEmpty()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "city_selector_empty_view") {
                com.erencakir.bugundedoyduk.ui.components.CityMarketSelectorCard(
                    selectedCity = uiState.selectedCity,
                    onSelectCity = onSelectCity
                )
            }
            item(key = "empty_strategy_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "3 Akıllı Alışveriş Yöntemi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    ShoppingStrategyInfoCard(
                        title = "🏪 Tek marketten alışveriş",
                        subtitle = "Tüm ürünleri tek marketten al. Daha az yol, daha kolay alışveriş.",
                        selected = uiState.basketOptimizationMode == BasketOptimizationMode.SINGLE_MARKET,
                        priceBadge = null,
                        onClick = { onSelectOptimizationMode(BasketOptimizationMode.SINGLE_MARKET) }
                    )
                    ShoppingStrategyInfoCard(
                        title = "🔀 En uygun 2 market",
                        subtitle = "İki market arasındaki fiyat farkını, yol mesafesini, süreyi ve yol masrafını birlikte karşılaştır.",
                        selected = uiState.basketOptimizationMode == BasketOptimizationMode.BEST_TWO_MARKETS,
                        priceBadge = null,
                        onClick = { onSelectOptimizationMode(BasketOptimizationMode.BEST_TWO_MARKETS) }
                    )
                    ShoppingStrategyInfoCard(
                        title = "🧺 Karma sepet optimizasyonu",
                        subtitle = "Her ürünü en uygun marketten seçerek toplam ürün maliyetini en dibe indir.",
                        selected = uiState.basketOptimizationMode == BasketOptimizationMode.CHEAPEST_ALL_MIX,
                        priceBadge = null,
                        onClick = { onSelectOptimizationMode(BasketOptimizationMode.CHEAPEST_ALL_MIX) }
                    )
                }
            }
            item(key = "empty_basket_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingCart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Alışveriş listen şimdilik boş",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Herhangi bir tarifin detayında \"Eksikleri Alışveriş Listeme Ekle\" butonuna bas; 12 market kombinasyonunu hesaplayıp market market gruplayalım!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            item(key = "price_alerts_empty_view") {
                PriceAlertsPanelCard(
                    watchedAlerts = uiState.watchedAlerts,
                    feedback = uiState.alertFeedback,
                    onRemove = onRemovePriceAlert,
                    onTriggerDemo = { runWithNotificationPermission(onTriggerDemoAlert) }
                )
            }
        }
        return
    }

    val sortedChains = (marketTotals?.availableMarkets ?: uiState.activeCityMarkets)
        .filter { it in uiState.activeCityMarkets }
        .ifEmpty { uiState.activeCityMarkets }
        .sortedBy { marketTotals?.checkoutTotalFor(it) ?: Double.MAX_VALUE }
    val cheapestMarket = plan?.bestSingleMarket ?: sortedChains.firstOrNull() ?: MarketOption.BIM
    val cheapestTotal = plan?.bestSingleTotalTl ?: marketTotals?.cheapestSingleCheckoutTotalTl ?: 0.0
    val effectiveMarket = if (uiState.selectedBasketMarket == MarketOption.EN_UCUZ) {
        cheapestMarket
    } else {
        uiState.selectedBasketMarket
    }
    val checkedCount = basket.entries.count { it.isChecked }
    val entryByKey = remember(basket.entries) { basket.entries.associateBy { it.key } }

    LazyColumn(
        contentPadding = PaddingValues(top = 2.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "city_selector_shopping") {
            com.erencakir.bugundedoyduk.ui.components.CityMarketSelectorCard(
                selectedCity = uiState.selectedCity,
                onSelectCity = onSelectCity,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
        // 1. Akıllı Çok Marketli Kombinasyon & "2 Markete Gitmeye Değer mi?" Karar Kartı
        if (plan != null) {
            item(key = "basket_optimizer_verdict") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = plan.recommendationTitle,
                                    style = MaterialTheme.typography.titleSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = plan.recommendationSubtitle,
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }

                        // 3 Ayrı Alışveriş Yöntemi Kartı (Süpermarket logoları + uyumlu renk kontrastı)
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            BasketOptimizationMode.entries.forEach { mode ->
                                val active = uiState.basketOptimizationMode == mode
                                val (mTitle, mDesc, modePrice) = when (mode) {
                                    BasketOptimizationMode.SINGLE_MARKET -> Triple(
                                        "Tek marketten alışveriş (${plan.bestSingleMarket.label})",
                                        "Tüm ürünleri tek marketten al. Daha az yol, daha kolay alışveriş.",
                                        plan.bestSingleTotalTl
                                    )
                                    BasketOptimizationMode.BEST_TWO_MARKETS -> Triple(
                                        "En uygun 2 market (${plan.bestTwoMarkets.joinToString(" + ") { it.label }})",
                                        "İki market arasındaki fiyat farkını, yol mesafesini ve süreyi karşılaştır.",
                                        plan.bestTwoTotalTl
                                    )
                                    BasketOptimizationMode.CHEAPEST_ALL_MIX -> Triple(
                                        "Karma sepet optimizasyonu",
                                        "Her ürünü en uygun marketten seçerek toplam maliyeti düşür.",
                                        plan.allMixTotalTl
                                    )
                                }
                                Surface(
                                    onClick = { onSelectOptimizationMode(mode) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
                                    },
                                    border = BorderStroke(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .naturalPressScale(0.97f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                when (mode) {
                                                    BasketOptimizationMode.SINGLE_MARKET -> {
                                                        SupermarketLogoIcon(market = plan.bestSingleMarket, size = 20.dp)
                                                    }
                                                    BasketOptimizationMode.BEST_TWO_MARKETS -> {
                                                        plan.bestTwoMarkets.take(2).forEach { m ->
                                                            SupermarketLogoIcon(market = m, size = 20.dp)
                                                        }
                                                    }
                                                    BasketOptimizationMode.CHEAPEST_ALL_MIX -> {
                                                        SupermarketLogoIcon(market = MarketOption.EN_UCUZ, size = 20.dp)
                                                    }
                                                }
                                                Text(
                                                    text = mTitle,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = mDesc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = TurkishText.formatTl(modePrice),
                                            style = MaterialTheme.typography.titleSmall.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // "2. Markete Gitmeye Değer mi?" Eşik Seçici (10 ₺ / 15 ₺ / 25 ₺)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "2. market tasarruf eşiği:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                BasketOptimizer.THRESHOLD_PRESETS_TL.forEach { preset ->
                                    val selected = abs(uiState.secondMarketThresholdTl - preset) < 0.01
                                    Surface(
                                        onClick = { onSelectThreshold(preset) },
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = "${preset.toInt()} ₺",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Yol + Yürüyüş Süresi + YOL MASRAFI DÜŞÜLMÜŞ NET TASARRUF + Ücretsiz Harita Yönlendirmesi
                        var selectedDistance by remember { mutableStateOf(com.erencakir.bugundedoyduk.domain.MarketDistancePreset.MEDIUM) }
                        var travelCostTl by remember { mutableStateOf(0.0) }
                        val tripEstimate = remember(plan, selectedDistance) {
                            BasketOptimizer.estimateTwoMarketTrip(plan, selectedDistance)
                        }
                        val grossTwoMarketSavingTl = (plan.bestSingleTotalTl - plan.bestTwoTotalTl).coerceAtLeast(0.0)
                        val netSavingAfterTravelTl = grossTwoMarketSavingTl - travelCostTl
                        val mapContext = androidx.compose.ui.platform.LocalContext.current

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "2. market mesafesi:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    com.erencakir.bugundedoyduk.domain.MarketDistancePreset.entries.forEach { dpPreset ->
                                        val isDistSel = dpPreset == selectedDistance
                                        Surface(
                                            onClick = { selectedDistance = dpPreset },
                                            shape = CircleShape,
                                            color = if (isDistSel) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = "${dpPreset.roundTripWalkMinutes} dk",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDistSel) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ulaşım maliyeti:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf(0.0 to "🚶 Yürüyüş 0 ₺", 20.0 to "🚌 Otobüs 20 ₺").forEach { (costOpt, costLbl) ->
                                        val sel = abs(travelCostTl - costOpt) < 0.01
                                        Surface(
                                            onClick = { travelCostTl = costOpt },
                                            shape = CircleShape,
                                            color = if (sel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerLow,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = costLbl,
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (sel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (netSavingAfterTravelTl > 0.0) {
                                    "🚶 ${tripEstimate.summaryText} • Yol masrafı düşülmüş net kazanç: +${TurkishText.formatTl(netSavingAfterTravelTl)}"
                                } else {
                                    "⚠ Yol masrafı (${TurkishText.formatTl(travelCostTl)}) fiyat farkını aşıyor — Tek market (${plan.bestSingleMarket.label}) daha ekonomik!"
                                },
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = if (netSavingAfterTravelTl > 0.0) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.secondary
                            )
                            Surface(
                                onClick = {
                                    val query = BasketOptimizer.buildMarketsMapQuery(
                                        markets = plan.bestTwoMarkets.ifEmpty { listOf(plan.bestSingleMarket) },
                                        city = uiState.selectedCity
                                    )
                                    val uri = android.net.Uri.parse("geo:0,0?q=" + android.net.Uri.encode(query))
                                    val mapIntent = android.content.Intent(android.content.Intent.ACTION_VIEW, uri)
                                    runCatching { mapContext.startActivity(mapIntent) }
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier.naturalPressScale(0.95f)
                            ) {
                                Text(
                                    text = "🗺 Haritada Market Konumlarını Gör",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Horizontal 7-Supermarket Single-Stop Basket Total Cards
        if (marketTotals != null) {
            item(key = "basket_market_cards") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "12 Market Tek Durak Toplamı",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "PriceSource • ETag senkronu",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sortedChains, key = { it.name }) { market ->
                            val isSelected = uiState.basketOptimizationMode == BasketOptimizationMode.SINGLE_MARKET &&
                                effectiveMarket == market
                            val isCheapest = market == cheapestMarket
                            val total = marketTotals.checkoutTotalFor(market)
                            val diff = (total - cheapestTotal).coerceAtLeast(0.0)
                            val isExpensiveDiff = diff >= 30.0

                            Surface(
                                onClick = { onSelectMarket(market) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier.width(if (isCheapest || market.label.length > 6) 136.dp else 116.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            SupermarketLogoIcon(market = market, size = 22.dp)
                                            Text(
                                                text = market.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (isCheapest) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiary
                                            ) {
                                                Text(
                                                    text = "★",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column {
                                        Text(
                                            text = TurkishText.formatTl(total),
                                            style = MaterialTheme.typography.titleMedium.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = if (isCheapest) {
                                                "★ Önerilen"
                                            } else {
                                                "+${TurkishText.formatTl(diff)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = when {
                                                isCheapest -> MaterialTheme.colorScheme.onPrimaryContainer
                                                isExpensiveDiff -> MaterialTheme.colorScheme.secondary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Market Market Gruplu Alışveriş Listesi + Doğrulanmış Tasarrufu Karneme İşle
        item(key = "basket_record_savings_card") {
            val verifiedSavingPreview = remember(marketTotals, uiState.activeCityMarkets, uiState.basketActiveTotalTl) {
                SavingsScorecardCalculator.computeVerifiedBasketSaving(
                    marketTotals = marketTotals,
                    activeCityMarkets = uiState.activeCityMarkets,
                    activeTotalTl = uiState.basketActiveTotalTl
                )
            }
            var recordedMessage by remember { mutableStateOf<String?>(null) }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.48f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alışverişi Tamamladın mı?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (verifiedSavingPreview > 0.0) {
                                    "Ortalama markete göre doğrulanmış tasarruf: ${TurkishText.formatTl(verifiedSavingPreview)}"
                                } else {
                                    "Net sepet tutarı (${TurkishText.formatTl(uiState.basketActiveTotalTl)}) aylık bütçene işlenir"
                                },
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            onClick = { recordedMessage = onCompleteShopping() },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.naturalPressScale(0.95f)
                        ) {
                            Text(
                                text = "✓ Karneme İşle",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    recordedMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item(key = "basket_grouped_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Market Market Alışveriş Listesi ($checkedCount/${basket.entries.size})",
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${uiState.basketGroups.size} market • Net toplam ${TurkishText.formatTl(uiState.basketActiveTotalTl)}",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Temizle",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }

        items(uiState.basketGroups, key = { "grp_${it.market.name}_${uiState.basketOptimizationMode.name}" }) { group ->
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Market Grup Başlığı
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SupermarketLogoIcon(
                                    market = group.market,
                                    size = 24.dp
                                )
                                Text(
                                    text = "${group.market.label} (${group.items.size} ürün)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = TurkishText.formatTl(group.subtotalTl),
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    group.items.forEachIndexed { index, assigned ->
                        val entry = entryByKey[assigned.key] ?: return@forEachIndexed
                        val isWatched = TurkishText.foldForSearch(entry.name) in watchedKeys
                        GroupedGroceryRow(
                            entry = entry,
                            selectedMarket = group.market,
                            isAlertWatched = isWatched,
                            onToggle = { onToggleItem(entry.key, !entry.isChecked) },
                            onToggleAlert = {
                                runWithNotificationPermission { onTogglePriceAlert(entry.name) }
                            },
                            onDelete = { onRemoveItem(entry.key) }
                        )
                        if (index < group.items.lastIndex) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }

        // 4. Favori Ürün Fiyat Alarmlarım Kartı (WorkManager ETag + Bildirim)
        item(key = "price_alerts_panel") {
            val alertApp = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.erencakir.bugundedoyduk.BugundeDoydukApp
            val alertRepo = alertApp.container.priceAlertRepository
            val notifEnabled by alertRepo.notificationsEnabled.collectAsStateWithLifecycle()
            val allPriceEntries by remember { alertApp.container.recipeRepository.observePrices() }
                .collectAsStateWithLifecycle(initialValue = emptyList())
            val campaignDeals = remember(allPriceEntries, uiState.activeCityMarkets) {
                com.erencakir.bugundedoyduk.domain.PriceAlertEngine.findTopCampaignDeals(
                    prices = allPriceEntries,
                    markets = uiState.activeCityMarkets.ifEmpty { MarketOption.CHAINS },
                    limit = 5
                )
            }
            var showShelfReportDialog by remember { mutableStateOf(false) }
            var shelfReportFeedback by remember { mutableStateOf<String?>(null) }

            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                PriceAlertsPanelCard(
                    watchedAlerts = uiState.watchedAlerts,
                    feedback = shelfReportFeedback ?: uiState.alertFeedback,
                    notificationsEnabled = notifEnabled,
                    campaignDeals = campaignDeals,
                    onToggleNotifications = { enabled -> alertRepo.setNotificationsEnabled(enabled) },
                    onRemove = onRemovePriceAlert,
                    onTriggerDemo = { runWithNotificationPermission(onTriggerDemoAlert) },
                    onOpenShelfReport = { showShelfReportDialog = true }
                )
            }

            if (showShelfReportDialog) {
                ShelfPriceReportDialog(
                    selectedCity = uiState.selectedCity,
                    availableMarkets = uiState.activeCityMarkets.ifEmpty { MarketOption.CHAINS },
                    onDismiss = { showShelfReportDialog = false },
                    onSubmit = { productName, marketLabel, priceTl ->
                        shelfReportFeedback = alertRepo.submitShelfPriceReport(
                            productName = productName,
                            marketLabel = marketLabel,
                            city = uiState.selectedCity,
                            reportedPriceTl = priceTl
                        )
                        showShelfReportDialog = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PriceAlertsPanelCard(
    watchedAlerts: List<WatchedProductAlert>,
    feedback: String?,
    notificationsEnabled: Boolean = true,
    campaignDeals: List<com.erencakir.bugundedoyduk.domain.CampaignDeal> = emptyList(),
    onToggleNotifications: (Boolean) -> Unit = {},
    onRemove: (String) -> Unit,
    onTriggerDemo: () -> Unit,
    onOpenShelfReport: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "✨ ★ İndirimler & Alarmlarım (${watchedAlerts.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (notificationsEnabled) "İndirim bildirimleri açık (istediğin zaman kapat)" else "İndirim bildirimleri kapalı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                androidx.compose.material3.Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onTriggerDemo,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.naturalPressScale(0.94f)
                ) {
                    Text(
                        text = "🔔 Test Bildirimi",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    onClick = onOpenShelfReport,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.naturalPressScale(0.94f)
                ) {
                    Text(
                        text = "🏷 Rafta Fiyat Bildir",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // ✨ Yıldızlı Kampanya & İndirim Fırsatları Vitrini
            if (campaignDeals.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "✨ ★ Haftanın Yıldızlı İndirim Fırsatları",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        campaignDeals.forEach { deal ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "★ ${deal.productName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        SupermarketLogoIcon(market = deal.bestMarket, size = 16.dp)
                                        Text(
                                            text = "${deal.bestMarket.label}${if (deal.bestBrand.isNotBlank()) " • ${deal.bestBrand}" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = TurkishText.formatTl(deal.dealPriceTl),
                                        style = MaterialTheme.typography.labelLarge.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondary
                                    ) {
                                        Text(
                                            text = "-%${deal.savingsPercent}",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!feedback.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }

            if (watchedAlerts.isEmpty()) {
                Text(
                    text = "Herhangi bir ürünün yanındaki zil simgesine dokun; 12 markette fiyatı düşünce bildirim gelsin.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                watchedAlerts.forEach { alert ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alert.productName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Takip tabanı: ${TurkishText.formatTl(alert.baselinePriceTl)} (${alert.baselineMarketName})",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onRemove(alert.normalizedKey) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Alarmı kaldır",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GroupedGroceryRow(
    entry: ShoppingBasketEntry,
    selectedMarket: MarketOption,
    isAlertWatched: Boolean,
    onToggle: () -> Unit,
    onToggleAlert: () -> Unit,
    onDelete: () -> Unit
) {
    val costLine = entry.costLine
    val brand = costLine?.brandFor(selectedMarket)
    val checkoutPrice = costLine?.checkoutCostFor(selectedMarket)
    val pkg = costLine?.packageLabel?.substringBefore(" (")?.trim()
    val amountText = formatQuantity(entry.amount, entry.unit)
    val recipeTags = entry.sourceRecipeTitle
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }

    val rowBg by animateColorAsState(
        targetValue = if (entry.isChecked) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = tween(durationMillis = 120),
        label = "grocery_row_${entry.key}"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Checkbox(
            checked = entry.isChecked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.outline
            ),
            modifier = Modifier.size(22.dp)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall,
                color = if (entry.isChecked) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (entry.isChecked) TextDecoration.LineThrough else TextDecoration.None
            )
            val metaText = buildString {
                if (!brand.isNullOrBlank()) append(brand)
                val sizeInfo = pkg?.takeIf { it.isNotBlank() } ?: amountText
                if (isNotEmpty()) append(" • ")
                append(sizeInfo)
            }
            Text(
                text = metaText,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (recipeTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    recipeTags.forEachIndexed { tagIdx, tag ->
                        val warmTag = tagIdx % 2 == 1
                        Surface(
                            shape = CircleShape,
                            color = if (warmTag) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (warmTag) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (checkoutPrice != null) {
                Text(
                    text = TurkishText.formatTl(checkoutPrice),
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    color = if (entry.isChecked) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (entry.isChecked) TextDecoration.LineThrough else TextDecoration.None
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = onToggleAlert,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (isAlertWatched) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                        contentDescription = if (isAlertWatched) "Fiyat alarmı açık" else "Fiyat alarmı kur",
                        tint = if (isAlertWatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Sil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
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

private fun formatRelativeTime(epochMs: Long): String {
    if (epochMs <= 0L) return "Yeni"
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = minutes / 60L
    val days = hours / 24L
    return when {
        minutes < 2 -> "Az önce"
        minutes < 60 -> "$minutes dk önce"
        hours < 24 -> "$hours saat önce"
        days < 7 -> "$days gün önce"
        else -> "${days / 7} hafta önce"
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShelfPriceReportDialog(
    selectedCity: String,
    availableMarkets: List<MarketOption>,
    onDismiss: () -> Unit,
    onSubmit: (productName: String, marketLabel: String, priceTl: Double) -> Unit
) {
    var productName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedMarket by remember { mutableStateOf(availableMarkets.firstOrNull() ?: MarketOption.BIM) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
            Text(
                text = "🏷 Rafta Fiyat Bildir",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Şehir: $selectedCity — Market rafında gördüğün güncel fiyatı bildir, yönetici tek tıkla onaylasın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                androidx.compose.material3.OutlinedTextField(
                    value = productName,
                    onValueChange = { productName = it; errorMsg = null },
                    label = { Text("Ürün adı (ör. Süt 1L, Yumurta 15'li)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                androidx.compose.material3.OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; errorMsg = null },
                    label = { Text("Raftaki güncel fiyat (₺, ör. 34,50)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Market seç:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    availableMarkets.forEach { m ->
                        val active = m == selectedMarket
                        Surface(
                            onClick = { selectedMarket = m },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
                errorMsg?.let { err ->
                    Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = {
                    val parsed = priceText.trim().replace(',', '.').toDoubleOrNull()
                    if (productName.trim().length < 2) {
                        errorMsg = "Lütfen ürün adını girin."
                    } else if (parsed == null || parsed <= 0.5) {
                        errorMsg = "Lütfen geçerli bir TL fiyatı girin (ör. 34,50)."
                    } else {
                        onSubmit(productName.trim(), selectedMarket.label, parsed)
                    }
                }
            ) {
                Text("Bildir")
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Vazgeç")
            }
        }
    )
}

@Composable
private fun ShoppingStrategyInfoCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    priceBadge: String?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .naturalPressScale(0.98f)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!priceBadge.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = priceBadge,
                    style = MaterialTheme.typography.titleSmall.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
