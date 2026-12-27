package com.erencakir.bugundedoyduk.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.EquipmentType
import com.erencakir.bugundedoyduk.data.model.RecipeCategory
import com.erencakir.bugundedoyduk.domain.BudgetTier
import com.erencakir.bugundedoyduk.domain.DietaryFilter
import com.erencakir.bugundedoyduk.domain.PantryMatchResult
import com.erencakir.bugundedoyduk.domain.RecipeCuisine
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.SearchScope
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.erencakir.bugundedoyduk.ui.components.CompactPhotoRecipeCard
import com.erencakir.bugundedoyduk.ui.components.RecipeCard
import com.erencakir.bugundedoyduk.ui.components.RecipeCoverImage
import com.erencakir.bugundedoyduk.ui.components.UiSoundEngine
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onRecipeClick: (String) -> Unit,
    onQuickGuideClick: (RecipeWithCost) -> Unit,
    onOpenShoppingList: () -> Unit,
    onOpenDiscover: () -> Unit = {},
    onOpenCommunity: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onOpenShare: () -> Unit = {},
    requestedPantryOpen: Boolean = false,
    onConsumedPantryOpen: () -> Unit = {},
    requestedDietaryFilter: DietaryFilter? = null,
    onConsumedDietaryFilter: () -> Unit = {},
    onExternalMicActive: (Boolean) -> Unit = {},
    onStartVoiceAssistant: () -> Unit = {},
    isVoiceAssistantActive: Boolean = false,
    isVoiceSpeaking: Boolean = false
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val criteria = uiState.criteria
    var showBudgetSheet by remember { mutableStateOf(false) }
    var showModeSheet by remember { mutableStateOf(false) }
    var showCuisineSheet by remember { mutableStateOf(false) }
    var showPantrySubScreen by rememberSaveable { mutableStateOf(false) }
    var showAllCatalog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(requestedPantryOpen) {
        if (requestedPantryOpen) {
            showPantrySubScreen = true
            onConsumedPantryOpen()
        }
    }

    LaunchedEffect(requestedDietaryFilter) {
        if (requestedDietaryFilter != null) {
            showPantrySubScreen = false
            viewModel.applySingleDietaryFilter(requestedDietaryFilter)
            onConsumedDietaryFilter()
        }
    }

    val selectedBudgetTier = BudgetTier.entries.firstOrNull { it.maxTotalTl == criteria.maxTotalPriceTl }
    val hasActiveFilters = criteria.category != null ||
        criteria.equipment != null ||
        criteria.onlySporcu ||
        criteria.maxPrepMinutes != null ||
        criteria.dietaryFilters.isNotEmpty() ||
        criteria.onlyCommunity ||
        criteria.maxTotalPriceTl != null ||
        criteria.cuisine != RecipeCuisine.TUMU

    val isBrowsingDefault = !hasActiveFilters && criteria.query.isBlank() && !showAllCatalog

    // Adım adım Geri Tuşu: Önce Elimdekiler alt görünümünden, sonra filtre/arama görünümünden Keşfet ana görünümüne döner
    BackHandler(enabled = showPantrySubScreen || !isBrowsingDefault) {
        when {
            showPantrySubScreen -> showPantrySubScreen = false
            showAllCatalog -> showAllCatalog = false
            else -> viewModel.onClearFilters()
        }
    }

    if (showPantrySubScreen) {
        PantryDiscoverySubScreen(
            uiState = uiState,
            onBack = { showPantrySubScreen = false },
            onQueryChange = viewModel::onPantryQueryChange,
            onToggleIngredient = viewModel::onTogglePantryIngredient,
            onSelectMaxMissing = viewModel::onSelectPantryMaxMissing,
            onClearAll = viewModel::onClearPantry,
            onAddMissingToShopping = viewModel::onAddMissingToShopping,
            onRecipeClick = onRecipeClick
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        // 1. Sade Üst Başlık: "Bugün ne yesek?" + Sağda yalnızca Sepet kısayolu (karışıklık yok!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier.weight(1f)
            ) {
                com.erencakir.bugundedoyduk.ui.components.BrandLogoAvatar(
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bugün ne yesek?",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = uiState.userDisplayName?.let { "Merhaba $it • Yurt dostu tarifler" }
                            ?: "Pratik ve yurt dostu tarifler",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bas-Konuş Sesli Asistan hapı (belirsiz mikrofon ikonu yerine net etiketli kontrol)
                Surface(
                    onClick = onStartVoiceAssistant,
                    shape = CircleShape,
                    color = if (isVoiceAssistantActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isVoiceAssistantActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.naturalPressScale(0.94f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Sesli Asistan",
                            tint = if (isVoiceAssistantActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = when {
                                isVoiceSpeaking -> "Konuşuyor"
                                isVoiceAssistantActive -> "Dinliyor"
                                else -> "Sesli"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isVoiceAssistantActive) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }

                // Sepet butonu
                Box {
                    Surface(
                        onClick = onOpenShoppingList,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(38.dp)
                            .naturalPressScale(0.93f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ShoppingBasket,
                                contentDescription = "Alışveriş listem",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    if (uiState.shoppingCount > 0) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(18.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = if (uiState.shoppingCount > 9) "9+" else uiState.shoppingCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.tabular().copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Temiz Arama Çubuğu (sağ üstte yanlış mikrofon yok; yalnızca arama ve temizle)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (criteria.query.isEmpty()) {
                        Text(
                            text = "Tarif veya malzeme ara...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val keyContext = LocalContext.current
                    BasicTextField(
                        value = criteria.query,
                        onValueChange = {
                            if (it != criteria.query) UiSoundEngine.playKeyTap(keyContext)
                            viewModel.onQueryChange(it)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (criteria.query.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.onQueryChange("") },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Temizle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        // Arama yazıldığında: Tarif Adı / Malzeme ayrımı hapları
        if (criteria.query.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchScope.entries.forEach { scope ->
                    val selected = criteria.searchScope == scope
                    Surface(
                        onClick = { viewModel.onSearchScopeSelect(scope) },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Text(
                            text = scope.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 2.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 3. İki Ölçülü Yatay Hızlı Aksiyon Kartı: Bütçeme Göre (Bal-Altın Cüzdan) & Elimdekiler (Mint Dolap)
                item(key = "quick_discovery_cards") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val budgetActive = selectedBudgetTier != null
                        val pantryActive = uiState.selectedPantryIngredients.isNotEmpty()

                        // Sol Kart: Bütçeme Göre (Ölçülü yatay kart • Sıcak bal-altın cüzdan vurgusu)
                        Surface(
                            onClick = { showBudgetSheet = true },
                            shape = RoundedCornerShape(16.dp),
                            color = if (budgetActive) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (budgetActive) 1.3.dp else 1.dp,
                                color = if (budgetActive) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .naturalPressScale(0.96f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (budgetActive) MaterialTheme.colorScheme.tertiary
                                            else MaterialTheme.colorScheme.tertiaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = if (budgetActive) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = selectedBudgetTier?.chipLabel ?: "Bütçeme Göre",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (budgetActive) "Bütçe filtresi" else "Cebimde X ₺ / Menü",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (budgetActive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Sağ Kart: Elimdekiler (Ölçülü yatay kart • Mint zümrüt dolap vurgusu)
                        Surface(
                            onClick = { showPantrySubScreen = true },
                            shape = RoundedCornerShape(16.dp),
                            color = if (pantryActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                width = if (pantryActive) 1.3.dp else 1.dp,
                                color = if (pantryActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .naturalPressScale(0.96f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (pantryActive) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Kitchen,
                                        contentDescription = null,
                                        tint = if (pantryActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = if (pantryActive) {
                                            "Elimdekiler (${uiState.selectedPantryIngredients.size})"
                                        } else {
                                            "Elimdekiler"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Dolabındakilerle bul",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (pantryActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. İki Farklı Görsel Hiyerarşiye Sahip Yatay Filtre Grubu
                //    Grup 1: Yükseltilmiş yuvarlak-köşeli Kategori Kartları (Öğün & Tür)
                //    Grup 2: İnce hap biçimli Ekipman & Alerjen Filtreleri (farklı buton dili & sıcak bal/altın vurgu)
                item(key = "separated_filter_rows") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tarif kategorileri",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val isCuisineFiltered = criteria.cuisine != RecipeCuisine.TUMU
                            Surface(
                                onClick = { showCuisineSheet = true },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isCuisineFiltered) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isCuisineFiltered) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                )
                            ) {
                                Text(
                                    text = if (isCuisineFiltered) {
                                        "${criteria.cuisine.chipLabel} ▾"
                                    } else {
                                        "🌍 Ülke Mutfağı ▾"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCuisineFiltered) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Grup 1: Öğün & Tarif Türü Kartları (Yuvarlatılmış dikey ikonlu kart tasarımı)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            item(key = "cat_all") {
                                CategoryTileCard(
                                    emoji = "✨",
                                    label = "Tümü",
                                    accent = MaterialTheme.colorScheme.primary,
                                    accentBg = MaterialTheme.colorScheme.primaryContainer,
                                    selected = criteria.category == null && !criteria.onlyCommunity,
                                    onClick = {
                                        if (criteria.category != null) viewModel.onCategorySelect(null)
                                        if (criteria.onlyCommunity) viewModel.onToggleCommunityOnly()
                                    }
                                )
                            }
                            item(key = "cat_yemek") {
                                CategoryTileCard(
                                    emoji = "🍲",
                                    label = "Yemek",
                                    accent = MaterialTheme.colorScheme.primary,
                                    accentBg = MaterialTheme.colorScheme.primaryContainer,
                                    selected = criteria.category == RecipeCategory.YEMEK,
                                    onClick = { viewModel.onCategorySelect(RecipeCategory.YEMEK) }
                                )
                            }
                            item(key = "cat_kahvalti") {
                                CategoryTileCard(
                                    emoji = "🥐",
                                    label = "Kahvaltı",
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    accentBg = MaterialTheme.colorScheme.tertiaryContainer,
                                    selected = criteria.category == RecipeCategory.KAHVALTI,
                                    onClick = { viewModel.onCategorySelect(RecipeCategory.KAHVALTI) }
                                )
                            }
                            item(key = "cat_tatli") {
                                CategoryTileCard(
                                    emoji = "🍰",
                                    label = "Kek & Tatlı",
                                    accent = MaterialTheme.colorScheme.secondary,
                                    accentBg = MaterialTheme.colorScheme.secondaryContainer,
                                    selected = criteria.category == RecipeCategory.KEK_TATLI,
                                    onClick = { viewModel.onCategorySelect(RecipeCategory.KEK_TATLI) }
                                )
                            }
                            item(key = "cat_atistirmalik") {
                                CategoryTileCard(
                                    emoji = "🥪",
                                    label = "Atıştırmalık",
                                    accent = MaterialTheme.colorScheme.tertiary,
                                    accentBg = MaterialTheme.colorScheme.tertiaryContainer,
                                    selected = criteria.category == RecipeCategory.ATISTIRMALIK,
                                    onClick = { viewModel.onCategorySelect(RecipeCategory.ATISTIRMALIK) }
                                )
                            }
                            item(key = "cat_community") {
                                CategoryTileCard(
                                    emoji = "👥",
                                    label = "Topluluk",
                                    accent = MaterialTheme.colorScheme.secondary,
                                    accentBg = MaterialTheme.colorScheme.secondaryContainer,
                                    selected = criteria.onlyCommunity,
                                    onClick = viewModel::onToggleCommunityOnly
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary)
                            )
                            Text(
                                text = "Hazırlama, ekipman & alerjen",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        // Grup 2: Ekipman & Alerjen Geniş Kapsül Hapları (Grup 1 kartlarından tamamen ayrı şekil ve sıcak bal-altın vurgu)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            item(key = "eq_nocook") {
                                PrepFilterPillChip(
                                    label = "🌿 Pişirmesiz",
                                    selected = criteria.equipment == EquipmentType.PISIRMESIZ,
                                    isWarmAccent = false,
                                    onClick = { viewModel.onEquipmentSelect(EquipmentType.PISIRMESIZ) }
                                )
                            }
                            item(key = "eq_kettle") {
                                PrepFilterPillChip(
                                    label = "☕ Kettle",
                                    selected = criteria.equipment == EquipmentType.KETTLE,
                                    isWarmAccent = true,
                                    onClick = { viewModel.onEquipmentSelect(EquipmentType.KETTLE) }
                                )
                            }
                            item(key = "eq_microwave") {
                                PrepFilterPillChip(
                                    label = "♨️ Mikrodalga",
                                    selected = criteria.equipment == EquipmentType.MIKRODALGA_ORTAK_MUTFAK,
                                    isWarmAccent = true,
                                    onClick = { viewModel.onEquipmentSelect(EquipmentType.MIKRODALGA_ORTAK_MUTFAK) }
                                )
                            }
                            item(key = "eq_stove") {
                                PrepFilterPillChip(
                                    label = "🍳 Ocak & Tava",
                                    selected = criteria.equipment == EquipmentType.OCAK_TAVA,
                                    isWarmAccent = true,
                                    onClick = { viewModel.onEquipmentSelect(EquipmentType.OCAK_TAVA) }
                                )
                            }
                            item(key = "feat_sporcu") {
                                PrepFilterPillChip(
                                    label = "💪 Sporcu 20g+",
                                    selected = criteria.onlySporcu,
                                    isWarmAccent = true,
                                    onClick = viewModel::onToggleSporcu
                                )
                            }
                            item(key = "feat_10min") {
                                PrepFilterPillChip(
                                    label = "⏱ 10 dk altı",
                                    selected = criteria.maxPrepMinutes == 10,
                                    isWarmAccent = true,
                                    onClick = viewModel::onToggleQuick10Min
                                )
                            }
                            DietaryFilter.entries.forEach { df ->
                                item(key = "diet_${df.name}") {
                                    PrepFilterPillChip(
                                        label = df.badge,
                                        selected = df in criteria.dietaryFilters,
                                        isWarmAccent = df != DietaryFilter.GLUTEN_FREE,
                                        onClick = { viewModel.onToggleDietaryFilter(df) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isBrowsingDefault) {
                    // 5. Sana Özel Tarifler (Kullanıcı moduna göre kişiselleştirilmiş başlık + hızlı mod seçici)
                    if (uiState.forYouRecipes.isNotEmpty()) {
                        item(key = "section_for_you_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "Sana Özel",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Surface(
                                        onClick = { showModeSheet = true },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.50f)),
                                        modifier = Modifier.naturalPressScale(0.95f)
                                    ) {
                                        Text(
                                            text = "${uiState.usageMode.emoji} ${uiState.usageMode.shortLabel} ▾",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Tümü (${uiState.totalCatalogCount}) →",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { showAllCatalog = true }
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val heroItem = uiState.forYouRecipes.first()
                        item(key = "hero_featured_card") {
                            RecipeCard(
                                item = heroItem,
                                onClick = { onRecipeClick(heroItem.recipe.id) },
                                onToggleFavorite = { viewModel.onToggleFavorite(heroItem) },
                                onQuickGuideClick = { onQuickGuideClick(heroItem) },
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        if (uiState.forYouRecipes.size > 1) {
                            item(key = "section_for_you_carousel") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = uiState.forYouRecipes.drop(1),
                                        key = { "fy_${it.recipe.id}" },
                                        contentType = { "compact_recipe_card" }
                                    ) { item ->
                                        CompactPhotoRecipeCard(
                                            item = item,
                                            onClick = { onRecipeClick(item.recipe.id) },
                                            onToggleFavorite = { viewModel.onToggleFavorite(item) },
                                            onQuickGuideClick = { onQuickGuideClick(item) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6. En Ekonomik Tarifler + Hızlı & Topluluk Kısayol Kartları
                    if (uiState.cheapestRecipes.isNotEmpty()) {
                        item(key = "section_cheapest_header") {
                            SectionHeaderWithAction(
                                title = "En Ekonomik Tarifler",
                                actionLabel = "50 ₺ altı →",
                                actionColor = MaterialTheme.colorScheme.tertiary,
                                onActionClick = { viewModel.onMaxTotalPriceSelect(50.0) }
                            )
                        }
                        item(key = "section_cheapest_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.cheapestRecipes,
                                    key = { "ch_${it.recipe.id}" },
                                    contentType = { "compact_recipe_card" }
                                ) { item ->
                                    CompactPhotoRecipeCard(
                                        item = item,
                                        onClick = { onRecipeClick(item.recipe.id) },
                                        onToggleFavorite = { viewModel.onToggleFavorite(item) },
                                        onQuickGuideClick = { onQuickGuideClick(item) }
                                    )
                                }
                            }
                        }
                    }

                    // Hızlı Tarifler & Topluluk Tarifleri Kartları (Ölçülü yatay ikon-rozet stili)
                    item(key = "quick_and_community_shortcuts") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = viewModel::onToggleQuick10Min,
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .naturalPressScale(0.96f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Bolt,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "Hızlı tarifler",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "10 dk altında hazır",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = viewModel::onToggleCommunityOnly,
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.36f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .naturalPressScale(0.96f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            text = "Topluluk",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${uiState.communityRecipes.size} öğrenci tarifi",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Tüm Tarifler Akışı Başlığı
                    item(key = "all_recipes_divider") {
                        SectionHeaderWithAction(
                            title = "Tüm Yurt Tarifleri (${uiState.recipes.size})",
                            actionLabel = "Sırala: Ekonomik",
                            actionColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onActionClick = { showAllCatalog = true }
                        )
                    }
                    items(
                        items = uiState.recipes,
                        key = { "all_${it.recipe.id}" },
                        contentType = { "full_recipe_card" }
                    ) { item ->
                        RecipeCard(
                            item = item,
                            onClick = { onRecipeClick(item.recipe.id) },
                            onToggleFavorite = { viewModel.onToggleFavorite(item) },
                            onQuickGuideClick = { onQuickGuideClick(item) },
                            showAuthor = item.recipe.authorName.isNotBlank() && item.recipe.id.startsWith("community"),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    // Filtrelenmiş veya "Tümünü Gör" sonuç görünümü
                    item(key = "filtered_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (criteria.onlyCommunity) {
                                    "Topluluk Tarifleri (${uiState.recipes.size})"
                                } else {
                                    "Bulunan Tarifler (${uiState.recipes.size})"
                                },
                                style = MaterialTheme.typography.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            TextButton(
                                onClick = {
                                    showAllCatalog = false
                                    viewModel.onClearFilters()
                                }
                            ) {
                                Text("Filtreyi Temizle", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    if (uiState.recipes.isEmpty()) {
                        item(key = "empty_filtered") {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = if (criteria.onlyCommunity) {
                                            "Henüz bu filtrede topluluk tarifi paylaşılmadı"
                                        } else {
                                            "Bu filtreye uyan tarif bulunamadı"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (criteria.onlyCommunity) {
                                            "Alt menüdeki + Paylaş butonuyla ilk özgün yurt tarifini sen paylaş ve Şef rozeti kazan!"
                                        } else {
                                            "Filtreleri sıfırlayarak tüm ${uiState.totalCatalogCount} yemek, kahvaltı ve tatlı tarifine göz atabilirsin."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                    Surface(
                                        onClick = {
                                            if (criteria.onlyCommunity) {
                                                onOpenShare()
                                            } else {
                                                showAllCatalog = false
                                                viewModel.onClearFilters()
                                            }
                                        },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.naturalPressScale(0.95f)
                                    ) {
                                        Text(
                                            text = if (criteria.onlyCommunity) "+ İlk Tarifi Paylaş" else "Tüm Tarifleri Göster",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.recipes,
                            key = { "flt_${it.recipe.id}" },
                            contentType = { "full_recipe_card" }
                        ) { item ->
                            RecipeCard(
                                item = item,
                                onClick = { onRecipeClick(item.recipe.id) },
                                onToggleFavorite = { viewModel.onToggleFavorite(item) },
                                onQuickGuideClick = { onQuickGuideClick(item) },
                                showAuthor = criteria.onlyCommunity,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBudgetSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBudgetSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
            Box(modifier = Modifier.navigationBarsPadding()) {
                BudgetAndMenuPlannerSheetContent(
                    allRecipes = uiState.allCatalogRecipes,
                    usageMode = uiState.usageMode,
                    selectedCity = uiState.selectedCity,
                    selectedMaxTotalTl = criteria.maxTotalPriceTl,
                    onSelectMaxTotalTl = viewModel::onMaxTotalPriceSelect,
                    onOpenRecipe = onRecipeClick,
                    onAddMenuToShopping = viewModel::onAddMenuRecipesToShopping,
                    onDismiss = { showBudgetSheet = false }
                )
            }
        }
    }

    if (showCuisineSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCuisineSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
            val cuisineCounts = remember(uiState.allCatalogRecipes) {
                val map = mutableMapOf<RecipeCuisine, Int>()
                map[RecipeCuisine.TUMU] = uiState.allCatalogRecipes.size
                uiState.allCatalogRecipes.forEach { item ->
                    val c = RecipeCuisine.resolveFor(item.recipe)
                    map[c] = (map[c] ?: 0) + 1
                }
                map
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ülke & Dünya Mutfağı",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Türkiye ve 12 dünya mutfağından seçkin, yurt & ev dostu tarifler",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (criteria.cuisine != RecipeCuisine.TUMU) {
                        TextButton(onClick = {
                            viewModel.onCuisineSelect(RecipeCuisine.TUMU)
                            showCuisineSheet = false
                        }) {
                            Text("Sıfırla")
                        }
                    }
                }
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(RecipeCuisine.entries, key = { it.name }) { cuisine ->
                        val count = cuisineCounts[cuisine] ?: 0
                        val selected = criteria.cuisine == cuisine
                        Surface(
                            onClick = {
                                viewModel.onCuisineSelect(cuisine)
                                showCuisineSheet = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = cuisine.chipLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    }
                                ) {
                                    Text(
                                        text = "$count tarif",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ) {
            com.erencakir.bugundedoyduk.ui.security.SecureChildWindowEffect()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Kullanıcı Modunu Seç",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Porsiyon, bütçe önerileri ve \"Sana Özel\" tarif sıralaması seçtiğin moda göre kişiselleşir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                UserUsageMode.entries.forEach { mode ->
                    BudgetOptionRow(
                        title = "${mode.emoji} ${mode.label}",
                        subtitle = mode.subtitle,
                        selected = uiState.usageMode == mode,
                        onClick = {
                            viewModel.onSelectUsageMode(mode)
                            showModeSheet = false
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CategoryTileCard(
    emoji: String,
    label: String,
    accent: Color,
    accentBg: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accent else accent.copy(alpha = 0.28f)
        ),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = Modifier
            .widthIn(min = 78.dp)
            .naturalPressScale(0.95f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (selected) Color.Black.copy(alpha = 0.16f) else accentBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emoji,
                    fontSize = 15.sp
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) {
                    if (accent == MaterialTheme.colorScheme.primary) MaterialTheme.colorScheme.onPrimary
                    else if (accent == MaterialTheme.colorScheme.secondary) MaterialTheme.colorScheme.onSecondary
                    else MaterialTheme.colorScheme.onTertiary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PrepFilterPillChip(
    label: String,
    selected: Boolean,
    isWarmAccent: Boolean = false,
    onClick: () -> Unit
) {
    val activeBg = if (isWarmAccent) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val activeFg = if (isWarmAccent) {
        MaterialTheme.colorScheme.onTertiary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val restingBorder = if (isWarmAccent) {
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.36f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    }
    val restingBg = if (isWarmAccent) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) activeBg else restingBg,
        border = BorderStroke(
            width = if (selected) 1.25.dp else 1.dp,
            color = if (selected) activeBg else restingBorder
        ),
        modifier = Modifier
            .widthIn(min = 104.dp)
            .naturalPressScale(0.95f)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) {
                    activeFg
                } else if (isWarmAccent) {
                    MaterialTheme.colorScheme.onTertiaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SectionHeaderWithAction(
    title: String,
    actionLabel: String,
    actionColor: Color,
    onActionClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = actionColor,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onActionClick)
                .padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun BudgetOptionRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .naturalPressScale(0.97f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

// =========================================================================
// YENİDEN TASARLANAN ELİMDEKİ MALZEMELER EKRANI (66 malzeme karmaşası yok!)
// Sık kullanılan 14 malzeme üstte + Kategori/Arama + Seçili/Seçilmemiş net ayrımı
// =========================================================================

private enum class PantryGroup(val label: String, val keywords: List<String>) {
    POPULAR("Sık Kullanılan", emptyList()),
    DAIRY("Süt & Peynir", listOf("sut", "yogurt", "peynir", "labne", "ayran", "tereyag", "krema", "krem santi")),
    PANTRY("Tahıl & Konserve", listOf("yulaf", "lavas", "simit", "ekmek", "noodle", "bulgur", "kuskus", "ton", "nohut", "mercimek", "fasulye", "misir", "corba", "cig kofte")),
    PRODUCE("Meyve & Sebze", listOf("muz", "elma", "cilek", "hurma", "domates", "salatalik", "biber", "marul", "limon", "zeytin")),
    SWEET("Tatlı & Sos", listOf("kakao", "cikolata", "biskuvi", "kedi dili", "puding", "fistik", "findik", "tahin", "pekmez", "bal", "kahve", "dondurma", "ceviz", "badem"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PantryDiscoverySubScreen(
    uiState: HomeUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleIngredient: (String) -> Unit,
    onSelectMaxMissing: (Int?) -> Unit,
    onClearAll: () -> Unit,
    onAddMissingToShopping: (PantryMatchResult) -> Unit,
    onRecipeClick: (String) -> Unit
) {
    var activeGroup by rememberSaveable { mutableStateOf(PantryGroup.POPULAR) }
    val selected = uiState.selectedPantryIngredients
    val queryNorm = TurkishText.foldForSearch(uiState.pantrySearchQuery)

    val visibleUnselected = remember(uiState.allAvailableIngredients, selected, queryNorm, activeGroup) {
        val pool = uiState.allAvailableIngredients.filter { it !in selected }
        when {
            queryNorm.isNotBlank() -> pool.filter { TurkishText.foldForSearch(it).contains(queryNorm) }
            activeGroup == PantryGroup.POPULAR -> pool.take(14)
            else -> pool.filter { name ->
                val folded = TurkishText.foldForSearch(name)
                activeGroup.keywords.any { kw -> folded.contains(kw) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .statusBarsPadding()
    ) {
        // Üst Geri & Başlık
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Keşfet'e dön",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Column {
                    Text(
                        text = "Elimdeki Malzemeler",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Dolabında bulunan malzemelerle tarif keşfet",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected.isNotEmpty()) {
                TextButton(onClick = onClearAll) {
                    Text("Temizle", color = MaterialTheme.colorScheme.secondary)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Ana Malzeme Seçim Kartı (Mockup ile birebir düzenli hiyerarşi)
            item(key = "pantry_selector_card") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Malzeme Arama
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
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
                                    if (uiState.pantrySearchQuery.isEmpty()) {
                                        Text(
                                            text = "Malzeme ara... (süt, yulaf, ton balığı)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.pantrySearchQuery,
                                        onValueChange = onQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (uiState.pantrySearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(28.dp)) {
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

                        // Kategori sekmeleri (66 malzemeyi dağınık göstermek yerine düzenli gruplar)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PantryGroup.entries, key = { it.name }) { grp ->
                                val active = activeGroup == grp && queryNorm.isBlank()
                                Surface(
                                    onClick = {
                                        onQueryChange("")
                                        activeGroup = grp
                                    },
                                    shape = CircleShape,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.naturalPressScale(0.95f)
                                ) {
                                    Text(
                                        text = grp.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        // Seçili malzemeler başlığı + rozet
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Seçili & Önerilen Malzemeler",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${selected.size} seçili",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Sabit boşluklu düzenli haplar: önce ✓ Seçililer, sonra + Seçilmemişler
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            selected.forEach { name ->
                                Surface(
                                    onClick = { onToggleIngredient(name) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.naturalPressScale(0.94f)
                                ) {
                                    Text(
                                        text = "✓ $name",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            visibleUnselected.forEach { name ->
                                Surface(
                                    onClick = { onToggleIngredient(name) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.naturalPressScale(0.94f)
                                ) {
                                    Text(
                                        text = "$name +",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)

                        // Eksik malzeme sayısı filtresi
                        Text(
                            text = "Eksik malzeme sayısı",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val options = listOf(
                                null to "Hepsi",
                                0 to "0 eksik",
                                1 to "1 eksik",
                                2 to "2 eksik"
                            )
                            options.forEach { (limit, label) ->
                                val active = uiState.pantryMaxMissing == limit
                                Surface(
                                    onClick = { onSelectMaxMissing(limit) },
                                    shape = RoundedCornerShape(11.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .weight(1f)
                                        .naturalPressScale(0.95f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bulunan Tarifler Sonuç Başlığı
            if (selected.isEmpty()) {
                item(key = "pantry_prompt") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Yukarıdan dolabındaki malzemelere dokun",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Eksik malzemelerin isimlerini ve yaklaşık satın alma maliyetini hesaplayıp en uygun tarifleri sıralayalım.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item(key = "pantry_results_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Bulunan tarifler",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${uiState.pantryMatches.size} tarif",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                items(uiState.pantryMatches, key = { "pm_${it.item.recipe.id}" }) { match ->
                    PantryRecipeMatchRow(
                        match = match,
                        onOpen = { onRecipeClick(match.item.recipe.id) },
                        onAddMissing = { onAddMissingToShopping(match) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PantryRecipeMatchRow(
    match: PantryMatchResult,
    onOpen: () -> Unit,
    onAddMissing: () -> Unit
) {
    val recipe = match.item.recipe
    val zeroMissing = match.missingCount == 0

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (zeroMissing) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .naturalPressScale(0.98f)
    ) {
        Column(
            modifier = Modifier.padding(13.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                RecipeCoverImage(
                    recipe = recipe,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(13.dp))
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = recipe.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (zeroMissing) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Tüm malzemeler mevcut",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Text(
                            text = "${match.missingCount} malzeme eksik: ${match.missingIngredients.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (zeroMissing) "0 ₺" else TurkishText.formatTl(match.missingCostTl),
                        style = MaterialTheme.typography.titleSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = if (zeroMissing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = if (zeroMissing) "Ek masraf yok" else "Eksik tutarı",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!zeroMissing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onAddMissing,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddShoppingCart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Eksikleri Sepete Ekle",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(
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
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
