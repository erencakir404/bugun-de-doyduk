package com.erencakir.bugundedoyduk.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.erencakir.bugundedoyduk.data.model.Recipe
import com.erencakir.bugundedoyduk.domain.BudgetMenuResult
import com.erencakir.bugundedoyduk.domain.BudgetTier
import com.erencakir.bugundedoyduk.domain.CityMarketCatalog
import com.erencakir.bugundedoyduk.domain.DailyBudgetMenuPlanner
import com.erencakir.bugundedoyduk.domain.MealPlanScope
import com.erencakir.bugundedoyduk.domain.PlannedMeal
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.erencakir.bugundedoyduk.ui.components.RecipeCoverImage
import com.erencakir.bugundedoyduk.ui.components.SupermarketLogoIcon
import com.erencakir.bugundedoyduk.ui.components.UiSoundEngine
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.theme.tabular
import kotlin.math.ceil

/**
 * Bütçe Alt Sayfası:
 * 1) "Cebimde X TL Var" — gerçek 20 market fiyatlarına göre 1–4 öğünlük günlük menü planlar,
 *    yetersiz bütçede sahte rakam üretmez, ulaşılabilir gerçek minimum tutarı dürüstçe gösterir.
 * 2) "Tek Tarif Bütçesi" — mevcut kasa bütçe filtresi (50/100/300/500/750/1000 ₺).
 */
@Composable
fun BudgetAndMenuPlannerSheetContent(
    allRecipes: List<RecipeWithCost>,
    usageMode: UserUsageMode,
    selectedCity: String,
    selectedMaxTotalTl: Double?,
    onSelectMaxTotalTl: (Double?) -> Unit,
    onOpenRecipe: (String) -> Unit,
    onAddMenuToShopping: (List<Recipe>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Cebimde X TL Var, 1 = Tek Tarif Filtresi
    var budgetText by rememberSaveable(usageMode.name) {
        mutableStateOf(usageMode.defaultDailyBudgetTl.toInt().toString())
    }
    var selectedScope by rememberSaveable { mutableStateOf(MealPlanScope.TWO_MEALS) }
    var selectedPortions by rememberSaveable(usageMode.name) {
        mutableIntStateOf(usageMode.defaultPortions)
    }
    var respectModeEquipment by rememberSaveable(usageMode.name) { mutableStateOf(true) }
    var variantIndex by rememberSaveable { mutableIntStateOf(0) }
    var addedMenuFeedback by remember { mutableStateOf<String?>(null) }

    val parsedBudgetTl = budgetText.replace(",", ".").toDoubleOrNull()?.coerceIn(0.0, 20_000.0) ?: 0.0
    val activeCityMarkets = remember(selectedCity) { CityMarketCatalog.marketsForCity(selectedCity) }

    val menuResult = remember(
        allRecipes,
        parsedBudgetTl,
        selectedScope,
        usageMode,
        selectedPortions,
        respectModeEquipment,
        activeCityMarkets,
        variantIndex
    ) {
        DailyBudgetMenuPlanner.plan(
            allRecipes = allRecipes,
            budgetTl = parsedBudgetTl,
            scope = selectedScope,
            mode = usageMode,
            portions = selectedPortions,
            respectModeEquipment = respectModeEquipment,
            activeCityMarkets = activeCityMarkets,
            variantIndex = variantIndex
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Üst Başlık + 2 Sekmeli Geçiş
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.tertiaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Bütçe & Günlük Menü Planlayıcı",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${usageMode.emoji} ${usageMode.label} • Gerçek 20 market fiyatlarıyla",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Sekme Geçişi: Cebimde X TL Var | Tek Tarif Filtresi
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Cebimde X ₺ Var" to 0, "Tek Tarif Bütçesi" to 1).forEach { (label, idx) ->
                    val selected = activeTab == idx
                    Surface(
                        onClick = { activeTab = idx },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .naturalPressScale(0.96f)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (activeTab == 0) {
            // 1. Bütçe Girişi + Hızlı Tutar Hapları (500 / 750 / 1000 ₺ dahil)
            val quickAmounts = when (usageMode) {
                UserUsageMode.AILE -> listOf(200, 300, 400, 500, 750, 1000)
                else -> listOf(75, 100, 150, 200, 300, 500, 750, 1000)
            }
            OutlinedTextField(
                value = budgetText,
                onValueChange = { raw ->
                    val cleaned = raw.filter { it.isDigit() }.take(5)
                    if (cleaned != budgetText) {
                        UiSoundEngine.playKeyTap(context)
                        budgetText = cleaned
                        variantIndex = 0
                        addedMenuFeedback = null
                    }
                },
                label = { Text("Cebindeki Günlük Bütçe (₺)") },
                suffix = {
                    Text(
                        text = "₺",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                quickAmounts.forEach { amt ->
                    val selected = parsedBudgetTl.toInt() == amt
                    Surface(
                        onClick = {
                            budgetText = amt.toString()
                            variantIndex = 0
                            addedMenuFeedback = null
                        },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Text(
                            text = "$amt ₺",
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // 2. Öğün Sayısı + Kişi Sayısı + Mod Ekipman Kısıtı
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                MealPlanScope.entries.forEach { scope ->
                    val selected = selectedScope == scope
                    Surface(
                        onClick = {
                            selectedScope = scope
                            variantIndex = 0
                            addedMenuFeedback = null
                        },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(
                            1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Text(
                            text = scope.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 2, 4, 6).forEach { p ->
                        val selected = selectedPortions == p
                        Surface(
                            onClick = {
                                selectedPortions = p
                                variantIndex = 0
                                addedMenuFeedback = null
                            },
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.naturalPressScale(0.94f)
                        ) {
                            Text(
                                text = "$p kişi",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (usageMode == UserUsageMode.KYK_YURT) {
                    Surface(
                        onClick = {
                            respectModeEquipment = !respectModeEquipment
                            variantIndex = 0
                        },
                        shape = CircleShape,
                        color = if (respectModeEquipment) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                        modifier = Modifier.naturalPressScale(0.95f)
                    ) {
                        Text(
                            text = if (respectModeEquipment) "🎓 Yalnızca KYK" else "Tüm cihazlar",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (respectModeEquipment) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Gerçek Sonuç Kartı
            when (menuResult) {
                is BudgetMenuResult.Success -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Bütçeye Uygun Gerçek Menü",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = TurkishText.formatTl(menuResult.totalCostTl),
                                        style = MaterialTheme.typography.headlineSmall.tabular(),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = "Cebinde kalır: ${TurkishText.formatTl(menuResult.remainingTl)}",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${menuResult.totalKcal} kcal • ${menuResult.totalProteinGrams} g protein",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            menuResult.cheapestSingleMarket?.let { market ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SupermarketLogoIcon(market = market, size = 18.dp)
                                    Text(
                                        text = "Tarif payı toplamı baz alındı • Tek market en uygun: ${market.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            menuResult.meals.forEach { meal ->
                                PlannedMealRow(
                                    meal = meal,
                                    onClick = {
                                        onDismiss()
                                        onOpenRecipe(meal.item.recipe.id)
                                    }
                                )
                            }

                            addedMenuFeedback?.let { fb ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = fb,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        variantIndex += 1
                                        addedMenuFeedback = null
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .naturalPressScale(0.95f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Alternatif", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        onAddMenuToShopping(menuResult.meals.map { it.item.recipe })
                                        addedMenuFeedback = "✓ ${menuResult.meals.size} öğünün malzemeleri alışveriş listene eklendi!"
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .naturalPressScale(0.95f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AddShoppingCart,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Listeme Ekle", maxLines = 1)
                                }
                            }
                        }
                    }
                }

                is BudgetMenuResult.InsufficientBudget -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Bu Bütçeyle Gerçek Menü Kurulamıyor",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Text(
                                text = menuResult.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            val suggestedRounded = ceil(menuResult.minimumAchievableTl).toInt()
                            Button(
                                onClick = {
                                    budgetText = suggestedRounded.toString()
                                    variantIndex = 0
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .naturalPressScale(0.96f)
                            ) {
                                Text(
                                    text = "En Ekonomik Gerçek Tutara Ayarla ($suggestedRounded ₺)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                is BudgetMenuResult.NoEligibleRecipes -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Text(
                            text = menuResult.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }
        } else {
            // SEKME 2: Mevcut Tek Tarif Bütçe Filtresi (Tam Korundu)
            Text(
                text = "Seçtiğin kasa bütçesine sığan tek tarifleri Keşfet akışında filtreler.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            BudgetFilterOptionCard(
                title = "Tüm Bütçeler",
                subtitle = "Bütçe filtresini kaldır",
                selected = selectedMaxTotalTl == null,
                onClick = {
                    onSelectMaxTotalTl(null)
                    onDismiss()
                }
            )
            BudgetTier.entries.forEach { tier ->
                BudgetFilterOptionCard(
                    title = tier.menuLabel,
                    subtitle = tier.subtitle,
                    selected = selectedMaxTotalTl == tier.maxTotalTl,
                    onClick = {
                        onSelectMaxTotalTl(tier.maxTotalTl)
                        onDismiss()
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun PlannedMealRow(
    meal: PlannedMeal,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .naturalPressScale(0.97f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RecipeCoverImage(
                recipe = meal.item.recipe,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(11.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${meal.slot.emoji} ${meal.slot.label}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = meal.item.recipe.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${meal.scaledPortions} kişi • ${meal.scaledKcal} kcal • ${meal.scaledProteinGrams} g protein",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = TurkishText.formatTl(meal.scaledCostTl),
                style = MaterialTheme.typography.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BudgetFilterOptionCard(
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
