package com.erencakir.bugundedoyduk.ui.detail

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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.domain.CityMarketCatalog
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.data.price.PriceAlertRepository
import com.erencakir.bugundedoyduk.data.price.PriceDropNotifier
import com.erencakir.bugundedoyduk.data.voice.Ai33VoiceClient
import com.erencakir.bugundedoyduk.data.voice.VoiceGuideManager
import com.erencakir.bugundedoyduk.domain.RecipeNarrator
import com.erencakir.bugundedoyduk.data.model.RecipeSource
import com.erencakir.bugundedoyduk.data.repository.ModerationRepository
import com.erencakir.bugundedoyduk.data.repository.ModerationResult
import com.erencakir.bugundedoyduk.domain.RecipeTools
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.ui.components.RecipeCoverImage
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoMapper
import com.erencakir.bugundedoyduk.ui.components.ReportContentDialog
import com.erencakir.bugundedoyduk.ui.components.SupermarketLogoIcon
import com.erencakir.bugundedoyduk.ui.components.gentleButtonWave
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.components.visual
import kotlinx.coroutines.launch
import com.erencakir.bugundedoyduk.ui.theme.DarkPrimary
import com.erencakir.bugundedoyduk.ui.theme.StudioEnd
import com.erencakir.bugundedoyduk.ui.theme.StudioSurfaceHigh
import com.erencakir.bugundedoyduk.ui.theme.tabular
import java.text.SimpleDateFormat
import java.util.Date

private data class ReportTargetInfo(
    val targetType: String,
    val targetId: String,
    val targetTitle: String,
    val targetAuthorUid: String,
    val targetAuthorName: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailScreen(
    viewModel: DetailViewModel,
    voiceGuideManager: VoiceGuideManager,
    ai33VoiceClient: Ai33VoiceClient,
    moderationRepository: ModerationRepository,
    priceAlertRepository: PriceAlertRepository,
    allPrices: List<IngredientPrice>,
    onBack: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onGuidedSheetVisibleChange: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val detail by viewModel.recipeState.collectAsStateWithLifecycle()
    val comments by viewModel.comments.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val blockedAuthors by moderationRepository.blockedAuthorUids.collectAsStateWithLifecycle()
    val hiddenContentIds by moderationRepository.hiddenContentIds.collectAsStateWithLifecycle()
    val watchedAlerts by priceAlertRepository.watchedProducts.collectAsStateWithLifecycle()
    val watchedKeys = remember(watchedAlerts) { watchedAlerts.map { it.normalizedKey }.toSet() }
    val priceByKey = remember(allPrices) { allPrices.associateBy { TurkishText.foldForSearch(it.name) } }
    var alertBannerMessage by remember { mutableStateOf<String?>(null) }
    var pendingAlertAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        pendingAlertAction?.invoke()
        pendingAlertAction = null
    }
    fun toggleIngredientAlert(ingredientName: String) {
        val matched = priceByKey[TurkishText.foldForSearch(ingredientName)]
        if (matched == null) {
            alertBannerMessage = "$ingredientName için fiyat kaydı bulunamadı."
            return
        }
        val runToggle = {
            val added = priceAlertRepository.toggleWatch(matched)
            alertBannerMessage = if (added) {
                "🔔 ${matched.name} fiyat alarmına eklendi — fiyatı düşünce bildirim gelecek!"
            } else {
                "${matched.name} fiyat alarmından çıkarıldı."
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PriceDropNotifier.hasPermission(context)) {
            pendingAlertAction = runToggle
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runToggle()
        }
    }
    val coroutineScope = rememberCoroutineScope()
    var reportFeedback by remember { mutableStateOf<String?>(null) }
    var pendingReportTarget by remember { mutableStateOf<ReportTargetInfo?>(null) }
    val priceSyncState by viewModel.priceSyncState.collectAsStateWithLifecycle()
    val selectedMarket by viewModel.selectedMarket.collectAsStateWithLifecycle()
    val detailApp = LocalContext.current.applicationContext as com.erencakir.bugundedoyduk.BugundeDoydukApp
    val selectedCity by detailApp.container.themePreferenceManager.selectedCity.collectAsStateWithLifecycle()
    val isSyncingPrices by viewModel.isSyncingPrices.collectAsStateWithLifecycle()
    val priceSyncMessage by viewModel.priceSyncMessage.collectAsStateWithLifecycle()
    val shoppingFeedback by viewModel.shoppingFeedback.collectAsStateWithLifecycle()
    val isSubmittingComment by viewModel.isSubmittingComment.collectAsStateWithLifecycle()
    val commentFeedback by viewModel.commentFeedback.collectAsStateWithLifecycle()
    val isSpeaking by voiceGuideManager.isSpeaking.collectAsStateWithLifecycle()
    val trLocale = TurkishText.LOCALE

    var checkedIndices by rememberSaveable { mutableStateOf(emptySet<Int>()) }
    var showGuidedSheet by remember { mutableStateOf(false) }
    var commentText by rememberSaveable { mutableStateOf("") }
    var commentRating by rememberSaveable { mutableIntStateOf(10) }
    var selectedDetailTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(showGuidedSheet) {
        onGuidedSheetVisibleChange(showGuidedSheet)
    }

    DisposableEffect(Unit) {
        onDispose {
            onGuidedSheetVisibleChange(false)
        }
    }

    val item = detail
    if (item == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Text("Tarif yükleniyor veya bulunamadı.", color = MaterialTheme.colorScheme.onBackground)
        }
        return
    }

    val recipe = item.recipe
    val cost = item.cost
    val visual = recipe.equipment.visual()
    val macros = remember(recipe.id, recipe.portions, recipe.ingredients, cost.perPortionKcal, recipe.proteinGrams) {
        RecipeTools.estimateMacros(recipe, cost.perPortionKcal)
    }
    val activeCheckoutTl = cost.checkoutTotalFor(selectedMarket)
    val displayMarketLabel = if (selectedMarket == MarketOption.EN_UCUZ) {
        "En Ucuz Karma"
    } else {
        selectedMarket.label
    }

    val regionMarkets = remember(currentUser, selectedCity) {
        if (currentUser != null && selectedCity != CityMarketCatalog.ALL_TURKEY) {
            CityMarketCatalog.marketsForCity(selectedCity).toSet()
        } else {
            MarketOption.CHAINS.toSet()
        }
    }
    val sortedMarkets = remember(cost.marketTotals, regionMarkets) {
        cost.marketTotals.availableMarkets
            .filter { it in regionMarkets }
            .sortedBy { cost.marketTotals.checkoutTotalFor(it) }
    }
    val guidedPreviewSteps = remember(recipe.id, recipe.steps, recipe.ingredients, cost.perPortionKcal) {
        RecipeNarrator.buildGuidedSteps(recipe, cost.perPortionKcal)
    }
    val dateFormatter = remember { SimpleDateFormat("dd.MM.yyyy • HH:mm", trLocale) }
    val avgRating = if (comments.isNotEmpty()) comments.map { it.rating }.average() else 9.5

    val detailScrollState = rememberScrollState()
    val scrimBaseColor = MaterialTheme.colorScheme.background
    val allergenSummary = remember(recipe.id, recipe.ingredients, recipe.description) {
        RecipeTools.detectAllergensAndSafety(recipe)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(detailScrollState)
    ) {
        // =========================================================================
        // TOP HERO PHOTO WITH OVERLAY ACTIONS (Stitch: h-60 = 240dp)
        // =========================================================================
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
        ) {
            RecipeCoverImage(
                recipe = recipe,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                StudioEnd.copy(alpha = 0.72f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = StudioEnd.copy(alpha = 0.80f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri dön",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Surface(
                    onClick = viewModel::onToggleFavorite,
                    shape = CircleShape,
                    color = if (item.isFavorite) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        Color.White.copy(alpha = 0.95f)
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (item.isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (item.isFavorite) "Favorilerden çıkar" else "Favorilere ekle",
                            tint = if (item.isFavorite) MaterialTheme.colorScheme.onSecondary else Color(0xFF1C1917),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // =========================================================================
        // OVERLAPPING WARM CREAM CONTENT SHEET (-20dp, rounded-t-xl = 24dp)
        // =========================================================================
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-20).dp),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Meta Chips + Title + Description
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${visual.shortLabel} • ${recipe.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (comments.isNotEmpty()) {
                                        String.format(trLocale, "%.1f/10 (%d)", avgRating, comments.size)
                                    } else {
                                        "Yurt Onaylı"
                                    },
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${recipe.prepMinutes} dk",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${cost.perPortionKcal} kcal",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = recipe.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val cleanDescription = remember(recipe.description) {
                        RecipeTools.stripSafetyFooter(recipe.description)
                    }
                    if (cleanDescription.isNotBlank()) {
                        Text(
                            text = cleanDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Alerjen & Gıda Güvenliği Kartı (Doğrulanmış Glutensiz, Soğuk Zincir ve Çapraz Bulaşma dahil)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Alerjen & Gıda Güvenliği",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (allergenSummary.isVerifiedGlutenFree) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = "🌾 Doğrulanmış Glutensiz İçerik",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                allergenSummary.tags.forEach { tag ->
                                    val isSafe = tag == "Alerjen İçermez"
                                    val label = when (tag) {
                                        "Gluten" -> "⚠ Gluten içerir"
                                        "Süt / Laktoz" -> "⚠ Süt ürünü içerir"
                                        "Kuruyemiş / Fıstık" -> "⚠ Kuruyemiş / Fıstık içerir"
                                        "Yumurta" -> "⚠ Yumurta içerir"
                                        "Balık / Ton Balığı" -> "⚠ Balık içerir"
                                        "Soya / Susam" -> "⚠ Susam / Soya içerir"
                                        "Alerjen İçermez" -> "✓ Bilinen ana alerjen içermez"
                                        else -> "⚠ $tag"
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isSafe) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSafe) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            },
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (allergenSummary.requiresColdChain) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Text(
                                            text = "❄ Soğuk zincir (+4°C) gerektirir",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (allergenSummary.crossContaminationNote.isNotBlank()) {
                                Text(
                                    text = allergenSummary.crossContaminationNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = allergenSummary.cookingRiskNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                // 2. Canlı Porsiyon Ölçekleyici + Yatay, Kesin 4'lü Besin Özeti (1 Porsiyon & Toplam)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp, horizontal = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "1 Porsiyon Besin Değeri",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    onClick = { viewModel.onAdjustPortions(-1) },
                                    enabled = recipe.portions > 1,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "−",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (recipe.portions > 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                        )
                                    }
                                }
                                Text(
                                    text = "${recipe.portions} Kişilik",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Surface(
                                    onClick = { viewModel.onAdjustPortions(+1) },
                                    enabled = recipe.portions < 12,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "+",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MacroTile(
                                value = "${cost.perPortionKcal} kcal",
                                label = "Kalori",
                                accent = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            MacroTile(
                                value = "${macros.proteinGrams} g",
                                label = "Protein",
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            MacroTile(
                                value = "${macros.carbGrams} g",
                                label = "Karbonhidrat",
                                accent = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            MacroTile(
                                value = "${macros.fatGrams} g",
                                label = "Yağ",
                                accent = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (recipe.portions > 1) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Text(
                                text = "Toplam (${recipe.portions} porsiyon): ${cost.totalKcal} kcal • ${macros.totalProteinGrams} g protein • ${macros.totalCarbGrams} g karb • ${macros.totalFatGrams} g yağ",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 3. Ferah Sesli Rehber Başlatma Çubuğu
                Surface(
                    onClick = { showGuidedSheet = true },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .naturalPressScale(0.97f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(StudioSurfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = DarkPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Sesli Rehberi Başlat",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = "Adım adım eller serbest mutfak rehberi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Headphones,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // 3.5 Modern 3 Sekmeli Detay Gezintisi (Göz yormayan temiz bilgi mimarisi)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            0 to "Malzemeler",
                            1 to "Yapılış (${recipe.steps.size})",
                            2 to "Yorumlar (${comments.size})"
                        ).forEach { (tabIdx, tabLabel) ->
                            val active = selectedDetailTab == tabIdx
                            val tabBg by animateColorAsState(
                                targetValue = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                                animationSpec = tween(140),
                                label = "detail_tab_bg_$tabIdx"
                            )
                            Surface(
                                onClick = { selectedDetailTab = tabIdx },
                                shape = RoundedCornerShape(12.dp),
                                color = tabBg,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .naturalPressScale(0.95f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Author's own recorded voice note (when present)
                if (recipe.voiceNotePath.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Tarif Sahibinin Ses Kaydı", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${recipe.authorName} tarafından kaydedildi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    if (isSpeaking) voiceGuideManager.stop()
                                    else voiceGuideManager.playLocalFile(recipe.voiceNotePath)
                                },
                                shape = CircleShape
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isSpeaking) "Durdur" else "Dinle")
                            }
                        }
                    }
                }

                if (selectedDetailTab == 0) {
                // 4. Market Karşılaştırması Card (Stitch: Per-Person vs Full Basket + Pill Selector + Terracotta CTA)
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
                                    imageVector = Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Market Karşılaştırması",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Surface(
                                onClick = viewModel::onRefreshPrices,
                                enabled = !isSyncingPrices,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSyncingPrices) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.8.dp)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Güncelle",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = "Güncelle",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Yan Yana Net Ayrım: Tarif Maliyeti (Kullanılan Pay) vs Market Kasa Toplamı (Tam Paketler)
                        val activePortionShareTl = cost.totalCostFor(selectedMarket)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Tarif Maliyeti",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = TurkishText.formatTl(activePortionShareTl),
                                        style = MaterialTheme.typography.titleLarge.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Kullanılan miktar payı",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "Market Kasa",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = TurkishText.formatTl(activeCheckoutTl),
                                        style = MaterialTheme.typography.titleLarge.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Tam paket ($displayMarketLabel)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Crisp Supermarket Selector Pills (Stitch rounded-full pill strip)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item(key = MarketOption.EN_UCUZ.name) {
                                MarketSelectorPill(
                                    market = MarketOption.EN_UCUZ,
                                    label = "En Ucuz",
                                    selected = selectedMarket == MarketOption.EN_UCUZ,
                                    onClick = { viewModel.onSelectMarket(MarketOption.EN_UCUZ) }
                                )
                            }
                            items(sortedMarkets, key = { it.name }) { market ->
                                val isBest = cost.marketTotals.cheapestCheckoutMarket == market
                                MarketSelectorPill(
                                    market = market,
                                    label = if (isBest) "${market.label} ★" else market.label,
                                    selected = selectedMarket == market,
                                    onClick = { viewModel.onSelectMarket(market) }
                                )
                            }
                        }

                        val unpricedNames = remember(cost.lines) {
                            cost.lines.filter { it.estimatedCostTl == null }.map { it.ingredient.name }
                        }
                        val freshnessBadge = if (priceSyncState.lastSyncEpochMs > 0L &&
                            (System.currentTimeMillis() - priceSyncState.lastSyncEpochMs) <= 24L * 3600_000L
                        ) {
                            "✓ Güncel"
                        } else {
                            "✓ Doğrulanmış Referans"
                        }
                        val syncStamp = if (priceSyncState.lastSyncEpochMs > 0L) {
                            "Son kontrol: ${dateFormatter.format(Date(priceSyncState.lastSyncEpochMs))} • Durum: $freshnessBadge"
                        } else {
                            "Referans veri seti: ${cost.priceLabel} • Durum: $freshnessBadge"
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SupermarketLogoIcon(
                                        market = cost.marketTotals.cheapestCheckoutMarket,
                                        size = 18.dp
                                    )
                                    Text(
                                        text = "Kaynak: ${sortedMarkets.size} Süpermarket • En ucuz: ${cost.marketTotals.cheapestCheckoutMarket.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = syncStamp,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (unpricedNames.isNotEmpty()) {
                                    Text(
                                        text = "⚠ Fiyatı bulunamayan malzeme: ${unpricedNames.joinToString(", ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }

                        priceSyncMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Ana Alışveriş Aksiyonu (Kontrollü yeşil CTA)
                        Button(
                            onClick = viewModel::onAddToShoppingList,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .naturalPressScale(0.97f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddShoppingCart,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Alışveriş listeme ekle",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        shoppingFeedback?.let { fb ->
                            Text(
                                text = fb,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // =========================================================================
                // INGREDIENTS CHECKLIST (Matching Stitch card & typography)
                // =========================================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Malzemeler",
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${checkedIndices.size}/${cost.lines.size} hazır",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                alertBannerMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        cost.lines.forEachIndexed { index, line ->
                            val isChecked = index in checkedIndices
                            val amountFormatted = if (line.ingredient.amount % 1.0 == 0.0) {
                                line.ingredient.amount.toInt().toString()
                            } else {
                                line.ingredient.amount.toString().replace('.', ',')
                            }
                            val linePrice = line.costFor(selectedMarket)
                            val shelfPrice = line.shelfPriceFor(selectedMarket)
                            val checkoutCost = line.checkoutCostFor(selectedMarket)
                            val displayBoxPrice = checkoutCost ?: shelfPrice ?: linePrice
                            val brandName = line.brandFor(selectedMarket)
                            val ingPriceObj = priceByKey[TurkishText.foldForSearch(line.ingredient.name)]
                            val unitPriceTag = ingPriceObj?.let {
                                com.erencakir.bugundedoyduk.domain.NutritionCatalog.formatStandardUnitPrice(it, selectedMarket)
                            }
                            val kcalSuffix = buildString {
                                line.estimatedKcal?.let { append(" • $it kcal") }
                                if (unitPriceTag != null) append(" • $unitPriceTag")
                            }
                            val marketTag = if (selectedMarket == MarketOption.EN_UCUZ) {
                                line.cheapestMarket?.label
                            } else {
                                selectedMarket.label
                            }
                            val shortPkg = line.packageLabel
                                ?.substringBefore(" (")
                                ?.trim()
                                ?.ifBlank { line.packageLabel }
                            val rightSubLabel = buildString {
                                if (shortPkg != null) {
                                    if (line.neededPackages > 1) append("${line.neededPackages}× $shortPkg")
                                    else append(shortPkg)
                                }
                                if (marketTag != null) {
                                    if (isNotEmpty()) append(" • ")
                                    append(marketTag)
                                }
                            }.ifBlank { null }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        checkedIndices = if (isChecked) checkedIndices - index else checkedIndices + index
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = line.ingredient.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isChecked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!brandName.isNullOrBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    text = brandName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "$amountFormatted ${line.ingredient.unit}$kcalSuffix",
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                val rowMarketOption = if (selectedMarket == MarketOption.EN_UCUZ) {
                                    line.cheapestMarket
                                } else {
                                    selectedMarket
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = displayBoxPrice?.let { TurkishText.formatTl(it) } ?: "—",
                                        style = MaterialTheme.typography.titleSmall.tabular(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    if (rightSubLabel != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (rowMarketOption != null) {
                                                SupermarketLogoIcon(market = rowMarketOption, size = 15.dp)
                                            }
                                            Text(
                                                text = rightSubLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                val ingNormKey = TurkishText.foldForSearch(line.ingredient.name)
                                val hasPriceEntry = ingNormKey in priceByKey
                                if (hasPriceEntry) {
                                    val isWatched = ingNormKey in watchedKeys
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { toggleIngredientAlert(line.ingredient.name) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isWatched) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                            contentDescription = if (isWatched) "Fiyat alarmı aktif" else "Fiyat alarmı kur",
                                            tint = if (isWatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (index < cost.lines.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Toplam Kalori (${recipe.portions} pors • ${cost.perPortionKcal}/pors)",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${cost.totalKcal} kcal",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }

                } // end selectedDetailTab == 0

                if (selectedDetailTab == 1) {
                // =========================================================================
                // STEP-BY-STEP PREPARATION
                // =========================================================================
                var loggedCookedHere by remember(recipe.id) { mutableStateOf(false) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Adım Adım Hazırlanış",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = {
                                if (!loggedCookedHere) {
                                    (context.applicationContext as? com.erencakir.bugundedoyduk.BugundeDoydukApp)
                                        ?.container?.savingsScorecardStore?.recordRecipeCooked(recipe.id)
                                    loggedCookedHere = true
                                }
                            },
                            shape = CircleShape,
                            color = if (loggedCookedHere) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
                            modifier = Modifier.naturalPressScale(0.94f)
                        ) {
                            Text(
                                text = if (loggedCookedHere) "✓ İşlendi" else "✓ Yaptım",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (loggedCookedHere) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = { showGuidedSheet = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.naturalPressScale(0.94f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Headphones,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Sesli Rehber",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        recipe.steps.forEachIndexed { idx, step ->
                            val enriched = guidedPreviewSteps.getOrNull(idx + 1)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = enriched?.writtenText ?: step,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        voiceGuideManager.speak(enriched?.spokenText ?: "Adım ${idx + 1}. $step")
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Sesli dinle",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            if (idx < recipe.steps.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
                    }
                }

                // PÜF NOKTALARI & ÜRÜN SAKLAMA ŞEKLİ (KYK Yurt Uyumlu)
                val guidance = remember(recipe.id, recipe.ingredients, recipe.equipment, recipe.category) {
                    RecipeTools.buildTipsAndStorage(recipe)
                }
                val safetyNote = allergenSummary.cookingRiskNote
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "💡 Püf Noktaları",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        guidance.tips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🧊 Ürün Saklama Şekli",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.42f))
                            ) {
                                Text(
                                    text = guidance.shelfLifeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = guidance.storageAdvice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "⚠ Gıda & Pişirme Güvenliği: $safetyNote",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                } // end selectedDetailTab == 1

                if (selectedDetailTab == 2) {
                // =========================================================================
                // COMMENTS & RATINGS
                // =========================================================================
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Yorumlar (${comments.size})",
                        style = MaterialTheme.typography.titleLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (comments.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = String.format(trLocale, "%.1f / 10", avgRating),
                                style = MaterialTheme.typography.labelLarge.tabular(),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (currentUser == null) {
                            Text(
                                text = "Bu tarifi denedin mi? Puan verip yorum yazmak için e-posta ile giriş yap.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onNavigateToProfile,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Profil'den E-posta ile Giriş Yap")
                            }
                        } else {
                            Text(
                                text = "${currentUser!!.displayName} olarak puanla ve yorum yap",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Puanın (1–10)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "★ $commentRating / 10",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items((1..10).toList(), key = { "rate_$it" }) { score ->
                                    val selected = score == commentRating
                                    Surface(
                                        onClick = { commentRating = score },
                                        shape = CircleShape,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.secondary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = score.toString(),
                                                style = MaterialTheme.typography.labelMedium.tabular(),
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.onSecondary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = commentText,
                                onValueChange = { if (it.length <= 1000) commentText = it },
                                placeholder = { Text("Yurtta denedin mi? Kıvamı veya ipuçlarını paylaş…") },
                                supportingText = {
                                    Text(
                                        text = "${commentText.length} / 1000 karakter",
                                        style = MaterialTheme.typography.labelSmall.tabular()
                                    )
                                },
                                minLines = 2,
                                maxLines = 6,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    viewModel.onSubmitComment(commentRating, commentText) {
                                        commentText = ""
                                        commentRating = 10
                                    }
                                },
                                enabled = !isSubmittingComment && commentText.trim().length >= 2,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isSubmittingComment) "Gönderiliyor…" else "Yorum Gönder")
                            }
                        }

                        commentFeedback?.let { fb ->
                            Text(fb, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        reportFeedback?.let { rf ->
                            Text(rf, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        if (recipe.source == RecipeSource.COMMUNITY && currentUser?.uid != recipe.authorUid) {
                            OutlinedButton(
                                onClick = {
                                    pendingReportTarget = ReportTargetInfo(
                                        targetType = "RECIPE",
                                        targetId = recipe.id,
                                        targetTitle = recipe.title,
                                        targetAuthorUid = recipe.authorUid,
                                        targetAuthorName = recipe.authorName
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Bu Topluluk Tarifini Şikayet Et / Bildir")
                            }
                        }

                        val visibleComments = remember(comments, blockedAuthors, hiddenContentIds) {
                            comments.filter { cmt ->
                                cmt.id !in hiddenContentIds &&
                                    (cmt.authorUid.isBlank() || cmt.authorUid !in blockedAuthors)
                            }
                        }
                        if (visibleComments.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            visibleComments.forEachIndexed { idx, cmt ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = cmt.authorName.take(1).uppercase(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Column {
                                                Text(cmt.authorName, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = "★ ${cmt.rating}/10 • ${dateFormatter.format(Date(cmt.createdAt))}",
                                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                        if (currentUser?.uid == cmt.authorUid) {
                                            IconButton(
                                                onClick = { viewModel.onDeleteComment(cmt.id) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Sil", modifier = Modifier.size(18.dp))
                                            }
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    pendingReportTarget = ReportTargetInfo(
                                                        targetType = "COMMENT",
                                                        targetId = cmt.id,
                                                        targetTitle = cmt.text.take(80),
                                                        targetAuthorUid = cmt.authorUid,
                                                        targetAuthorName = cmt.authorName
                                                    )
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Flag,
                                                    contentDescription = "Yorumu bildir",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(cmt.text, style = MaterialTheme.typography.bodyMedium)
                                }
                                if (idx < visibleComments.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
                } // end selectedDetailTab == 2

                // Dorm Rule Info Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.dorm_rule_disclaimer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.navigationBarsPadding().height(76.dp))
            }
        }
    }

    // Sayfa kaydırılırken `detailScrollState.value` yalnızca `drawBehind` çizim fazında okunur:
    // 1.800 satırlık DetailScreen kaydırma sırasında SIFIR kez recompose olur (sabit 120 FPS)!
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val alpha = ((detailScrollState.value - 180f) / 140f).coerceIn(0f, 0.94f)
                if (alpha > 0.01f) {
                    drawRect(color = scrimBaseColor.copy(alpha = alpha))
                }
            }
            .statusBarsPadding()
            .height(4.dp)
            .align(Alignment.TopCenter)
    )
    }

    pendingReportTarget?.let { target ->
        ReportContentDialog(
            targetLabel = if (target.targetType == "COMMENT") "Yorum" else "Topluluk Tarifi",
            authorName = target.targetAuthorName,
            canBlockAuthor = target.targetAuthorUid.isNotBlank(),
            onDismiss = { pendingReportTarget = null },
            onSubmit = { reason, blockAuthor ->
                val activeTarget = target
                pendingReportTarget = null
                coroutineScope.launch {
                    val res = moderationRepository.reportContent(
                        targetType = activeTarget.targetType,
                        targetId = activeTarget.targetId,
                        targetTitle = activeTarget.targetTitle,
                        targetAuthorUid = activeTarget.targetAuthorUid,
                        targetAuthorName = activeTarget.targetAuthorName,
                        reason = reason,
                        alsoBlockAuthor = blockAuthor
                    )
                    reportFeedback = when (res) {
                        is ModerationResult.Success -> res.message
                        is ModerationResult.Error -> res.message
                    }
                }
            }
        )
    }

    if (showGuidedSheet) {
        GuidedCookingSheet(
            recipe = recipe,
            perPortionKcal = cost.perPortionKcal,
            voiceGuideManager = voiceGuideManager,
            ai33VoiceClient = ai33VoiceClient,
            onDismiss = { showGuidedSheet = false }
        )
    }
}

@Composable
private fun MacroTile(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            fontWeight = FontWeight.Bold,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MarketSelectorPill(
    market: MarketOption,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 120),
        label = "market_pill_$label"
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.naturalPressScale(0.94f)
    ) {
        Row(
            modifier = Modifier.padding(start = 6.dp, end = 11.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SupermarketLogoIcon(market = market, size = 19.dp)
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
