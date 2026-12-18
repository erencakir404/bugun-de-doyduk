package com.erencakir.bugundedoyduk.ui.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.erencakir.bugundedoyduk.AppContainer
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.data.voice.GlobalVoiceListener
import com.erencakir.bugundedoyduk.domain.AppVoiceAction
import com.erencakir.bugundedoyduk.domain.AppVoiceAssistantEngine
import com.erencakir.bugundedoyduk.domain.AppVoiceTab
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.VoiceAssistantContext
import com.erencakir.bugundedoyduk.ui.components.AmbientScreenBackground
import com.erencakir.bugundedoyduk.ui.components.gentleButtonWave
import com.erencakir.bugundedoyduk.ui.components.naturalPressScale
import com.erencakir.bugundedoyduk.ui.theme.SuccessGreen
import com.erencakir.bugundedoyduk.ui.theme.Terracotta
import kotlinx.coroutines.launch
import com.erencakir.bugundedoyduk.ui.detail.DetailScreen
import com.erencakir.bugundedoyduk.ui.detail.DetailViewModel
import com.erencakir.bugundedoyduk.ui.detail.GuidedCookingSheet
import com.erencakir.bugundedoyduk.ui.discover.DiscoverScreen
import com.erencakir.bugundedoyduk.ui.discover.DiscoverTab
import com.erencakir.bugundedoyduk.ui.discover.DiscoverViewModel
import com.erencakir.bugundedoyduk.ui.favorites.FavoritesScreen
import com.erencakir.bugundedoyduk.ui.favorites.FavoritesViewModel
import com.erencakir.bugundedoyduk.ui.home.HomeScreen
import com.erencakir.bugundedoyduk.ui.home.HomeViewModel
import com.erencakir.bugundedoyduk.ui.profile.ProfileScreen
import com.erencakir.bugundedoyduk.ui.profile.ProfileViewModel
import com.erencakir.bugundedoyduk.ui.share.ShareScreen
import com.erencakir.bugundedoyduk.ui.share.ShareViewModel
import com.erencakir.bugundedoyduk.ui.splash.SplashScreen

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val DISCOVER = "discover"
    const val SHARE = "share"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val DETAIL = "detail/{recipeId}"
    fun detailRoute(recipeId: String) = "detail/$recipeId"
}

data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isPrimaryAction: Boolean = false
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, R.string.nav_recipes, Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavItem(Routes.DISCOVER, R.string.nav_community, Icons.Rounded.Explore, Icons.Outlined.Explore),
    BottomNavItem(Routes.SHARE, R.string.nav_share, Icons.Rounded.Add, Icons.Rounded.Add, isPrimaryAction = true),
    BottomNavItem(Routes.FAVORITES, R.string.nav_favorites, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    BottomNavItem(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.PersonOutline)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BugundeDoydukRoot(container: AppContainer) {
    val context = LocalContext.current
    val hostView = LocalView.current
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val activeDetailRecipeId = if (currentRoute == Routes.DETAIL) {
        backStackEntry?.arguments?.getString("recipeId")
    } else null
    val showBottomBar = bottomNavItems.any { it.route == currentRoute }
    var quickGuideItem by remember { mutableStateOf<RecipeWithCost?>(null) }
    var detailGuidedSheetOpen by remember { mutableStateOf(false) }
    var externalMicBusy by remember { mutableStateOf(false) }
    var requestedDiscoverTab by remember { mutableStateOf<DiscoverTab?>(null) }

    // Uygulama geneli eller serbest sesli asistan verileri (42 tarif, 66 ürün × 7 market, sepet)
    val catalogRecipes by remember { container.recipeRepository.observeCatalogRecipes() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val communityRecipes by remember { container.recipeRepository.observeCommunityRecipes() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val allRecipes = remember(catalogRecipes, communityRecipes) { catalogRecipes + communityRecipes }
    val allPrices by remember { container.recipeRepository.observePrices() }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val basketSummary by remember { container.shoppingListRepository.observeBasket() }
        .collectAsStateWithLifecycle(initialValue = null)
    val selectedCity by container.themePreferenceManager.selectedCity.collectAsStateWithLifecycle()
    val isSpeaking by container.voiceGuideManager.isSpeaking.collectAsStateWithLifecycle()
    val isLoadingAudio by container.voiceGuideManager.isLoadingAudio.collectAsStateWithLifecycle()

    var lastSuggestedRecipe by remember { mutableStateOf<RecipeWithCost?>(null) }
    var lastAssistantReply by remember { mutableStateOf<String?>(null) }
    var lastHeardText by remember { mutableStateOf<String?>(null) }
    var showAssistantCard by remember { mutableStateOf(false) }

    val activeRecipe = remember(activeDetailRecipeId, allRecipes) {
        activeDetailRecipeId?.let { id -> allRecipes.firstOrNull { it.recipe.id == id } }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openDiscover(tab: DiscoverTab) {
        requestedDiscoverTab = tab
        navigateToTab(Routes.DISCOVER)
    }

    val listenerHolder = remember { arrayOfNulls<GlobalVoiceListener>(1) }

    val handleUtterance by rememberUpdatedState<(List<String>) -> Unit> { candidates ->
        val heard = candidates.firstOrNull().orEmpty()
        lastHeardText = heard
        val assistantCtx = VoiceAssistantContext(
            recipes = allRecipes,
            prices = allPrices,
            selectedCity = selectedCity,
            activeRecipe = activeRecipe,
            lastSuggestedRecipe = lastSuggestedRecipe,
            shoppingItemNames = basketSummary?.entries?.map { it.name }.orEmpty(),
            shoppingCheapestMarket = basketSummary?.marketTotals?.cheapestCheckoutMarket,
            shoppingCheapestTotalTl = basketSummary?.marketTotals?.cheapestSingleCheckoutTotalTl
        )
        val action = AppVoiceAssistantEngine.resolve(candidates, assistantCtx)
        if (action == null) {
            val fallback = "Anlayamadım. Örneğin ton balıklı tarif aç, ayran en ucuz hangi markette veya elli lira altı tarif öner diyebilirsin."
            lastAssistantReply = fallback
            showAssistantCard = true
            container.voiceGuideManager.speak(fallback)
            return@rememberUpdatedState
        }

        when (action) {
            is AppVoiceAction.ChangeCity -> {
                container.themePreferenceManager.setSelectedCity(action.city)
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.NavigateTab -> {
                when (action.tab) {
                    AppVoiceTab.HOME -> navigateToTab(Routes.HOME)
                    AppVoiceTab.DISCOVER_PANTRY -> openDiscover(DiscoverTab.PANTRY)
                    AppVoiceTab.DISCOVER_COMMUNITY -> openDiscover(DiscoverTab.COMMUNITY)
                    AppVoiceTab.DISCOVER_SHOPPING -> openDiscover(DiscoverTab.SHOPPING)
                    AppVoiceTab.SHARE -> navigateToTab(Routes.SHARE)
                    AppVoiceTab.FAVORITES -> navigateToTab(Routes.FAVORITES)
                    AppVoiceTab.PROFILE -> navigateToTab(Routes.PROFILE)
                }
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.OpenRecipe -> {
                lastSuggestedRecipe = action.recipe
                navController.navigate(Routes.detailRoute(action.recipe.recipe.id))
                if (action.startGuideImmediately) {
                    lastAssistantReply = action.spokenReply
                    showAssistantCard = false
                    quickGuideItem = action.recipe
                } else {
                    lastAssistantReply = action.spokenReply
                    showAssistantCard = true
                    container.voiceGuideManager.speak(action.spokenReply)
                }
            }
            is AppVoiceAction.StartGuidedCooking -> {
                lastSuggestedRecipe = action.recipe
                showAssistantCard = false
                quickGuideItem = action.recipe
            }
            is AppVoiceAction.AddToShoppingList -> {
                lastSuggestedRecipe = action.recipe
                scope.launch {
                    container.shoppingListRepository.addRecipeIngredients(action.recipe.recipe)
                }
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.ToggleFavorite -> {
                lastSuggestedRecipe = action.recipe
                scope.launch {
                    val currentlyFav = action.recipe.isFavorite
                    if (currentlyFav != action.wantFavorite) {
                        container.recipeRepository.toggleFavorite(action.recipe.recipe.id, currentlyFav)
                    }
                }
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.SpeakAnswer -> {
                if (action.highlightRecipe != null) {
                    lastSuggestedRecipe = action.highlightRecipe
                }
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.GoBack -> {
                navController.popBackStack()
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.StopListening -> {
                listenerHolder[0]?.setEnabled(false)
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            AppVoiceAction.StopSpeaking -> {
                container.voiceGuideManager.stop()
                lastAssistantReply = "Durduruldu. Seni dinliyorum."
                showAssistantCard = true
            }
        }
    }

    val globalVoiceListener = remember {
        GlobalVoiceListener(context) { candidates ->
            handleUtterance(candidates)
        }.also { listenerHolder[0] = it }
    }
    val globalVoiceEnabled by globalVoiceListener.isEnabled.collectAsStateWithLifecycle()
    val globalVoiceListening by globalVoiceListener.isListening.collectAsStateWithLifecycle()
    val globalVoiceRms by globalVoiceListener.rmsLevel.collectAsStateWithLifecycle()
    val globalVoicePartial by globalVoiceListener.partialTranscript.collectAsStateWithLifecycle()

    val globalAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            globalVoiceListener.setEnabled(true)
            showAssistantCard = true
            val welcome = "Seni dinliyorum. Tarif açabilir, ürün ve market fiyatı sorabilir ya da sesli rehberi başlatabilirsin."
            lastAssistantReply = welcome
            container.voiceGuideManager.speak(welcome)
        } else {
            lastAssistantReply = "Sesli asistan için mikrofon izni gerekli."
            showAssistantCard = true
        }
    }

    val isGuidedOpen = quickGuideItem != null || detailGuidedSheetOpen

    // GuidedCookingSheet, başka bir mikrofon işlemi veya konuşma aktifken global mikrofonu askıya al;
    // sesli rehber konuşurken arka plan doğa müziğini otomatik kıs (audio ducking)
    LaunchedEffect(isSpeaking, isLoadingAudio, isGuidedOpen, externalMicBusy, currentRoute) {
        globalVoiceListener.setSuspended(
            isSpeaking || isLoadingAudio || isGuidedOpen || externalMicBusy || currentRoute == Routes.SPLASH
        )
        container.ambientMusicEngine.setDucked(isSpeaking || isLoadingAudio || globalVoiceListening)
    }

    // Sesli asistan açıkken ekran kilitlenmesin
    DisposableEffect(hostView, globalVoiceEnabled) {
        val prev = hostView.keepScreenOn
        if (globalVoiceEnabled) {
            hostView.keepScreenOn = true
        }
        onDispose {
            if (globalVoiceEnabled) {
                hostView.keepScreenOn = prev
            }
        }
    }

    DisposableEffect(globalVoiceListener) {
        onDispose { globalVoiceListener.release() }
    }

    // Uygulama açılırken rahatlatıcı müzik otomatik başlar (kullanıcı Profil'den kapatmadıysa)
    LaunchedEffect(Unit) {
        container.ambientMusicEngine.startIfUserEnabled()
    }
    DisposableEffect(Unit) {
        onDispose { container.ambientMusicEngine.release() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                StitchBottomNavigationBar(
                    currentRoute = currentRoute,
                    isSelected = { item ->
                        backStackEntry?.destination?.hierarchy?.any { it.route == item.route } == true
                    },
                    onSelect = { item -> navigateToTab(item.route) }
                )
            } else if (currentRoute != null && currentRoute != Routes.SPLASH) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        CopyrightAttributionStrip(applyNavBarPadding = true)
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Yalnızca arka arayüzde (kartların ve butonların arkasında) harlanan ince çizgi ateş animasyonu
            if (currentRoute != null && currentRoute != Routes.SPLASH) {
                AmbientScreenBackground(modifier = Modifier.fillMaxSize())
            }
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH
            ) {
                composable(Routes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Routes.HOME) {
                                popUpTo(Routes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.HOME) {
                    val homeVm: HomeViewModel = viewModel(
                        factory = HomeViewModel.factory(
                            repository = container.recipeRepository,
                            shoppingListRepository = container.shoppingListRepository,
                            authRepository = container.authRepository
                        )
                    )
                    HomeScreen(
                        viewModel = homeVm,
                        onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                        onQuickGuideClick = { item -> quickGuideItem = item },
                        onOpenShoppingList = { openDiscover(DiscoverTab.SHOPPING) },
                        onOpenDiscover = { openDiscover(DiscoverTab.PANTRY) },
                        onOpenCommunity = { openDiscover(DiscoverTab.COMMUNITY) },
                        onOpenProfile = { navigateToTab(Routes.PROFILE) },
                        onExternalMicActive = { busy -> externalMicBusy = busy },
                        onStartVoiceAssistant = {
                            if (globalVoiceEnabled) {
                                if (isSpeaking) {
                                    container.voiceGuideManager.stop()
                                } else {
                                    globalVoiceListener.setEnabled(false)
                                    showAssistantCard = false
                                }
                            } else if (globalVoiceListener.hasAudioPermission()) {
                                globalVoiceListener.setEnabled(true)
                                showAssistantCard = true
                                val welcome = "Seni dinliyorum. Tarif açabilir, ürün ve market fiyatı sorabilir ya da sesli rehberi başlatabilirsin."
                                lastAssistantReply = welcome
                                container.voiceGuideManager.speak(welcome)
                            } else {
                                globalAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        isVoiceAssistantActive = globalVoiceEnabled || isSpeaking
                    )
                }
                composable(Routes.DISCOVER) {
                    val discoverVm: DiscoverViewModel = viewModel(
                        factory = DiscoverViewModel.factory(
                            recipeRepository = container.recipeRepository,
                            shoppingListRepository = container.shoppingListRepository,
                            connectivityObserver = container.connectivityObserver,
                            priceAlertRepository = container.priceAlertRepository,
                            themePreferenceManager = container.themePreferenceManager
                        )
                    )
                    DiscoverScreen(
                        viewModel = discoverVm,
                        moderationRepository = container.moderationRepository,
                        requestedTab = requestedDiscoverTab,
                        onRequestedTabConsumed = { requestedDiscoverTab = null },
                        onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                        onQuickGuideClick = { item -> quickGuideItem = item },
                        onShareClick = { navigateToTab(Routes.SHARE) }
                    )
                }
                composable(Routes.SHARE) {
                    val shareVm: ShareViewModel = viewModel(
                        factory = ShareViewModel.factory(
                            container.recipeRepository,
                            container.connectivityObserver,
                            container.authRepository
                        )
                    )
                    ShareScreen(
                        viewModel = shareVm,
                        voiceGuideManager = container.voiceGuideManager,
                        ai33VoiceClient = container.ai33VoiceClient,
                        onBack = { navigateToTab(Routes.HOME) },
                        onSharedSuccessfully = { openDiscover(DiscoverTab.COMMUNITY) },
                        onNavigateToProfile = { navigateToTab(Routes.PROFILE) },
                        onExternalMicActive = { busy -> externalMicBusy = busy }
                    )
                }
                composable(Routes.FAVORITES) {
                    val favVm: FavoritesViewModel = viewModel(
                        factory = FavoritesViewModel.factory(container.recipeRepository)
                    )
                    FavoritesScreen(
                        viewModel = favVm,
                        onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                        onQuickGuideClick = { item -> quickGuideItem = item }
                    )
                }
                composable(Routes.PROFILE) {
                    val profileVm: ProfileViewModel = viewModel(
                        factory = ProfileViewModel.factory(
                            authRepository = container.authRepository,
                            recipeRepository = container.recipeRepository,
                            commentRepository = container.commentRepository,
                            ai33VoiceClient = container.ai33VoiceClient,
                            voiceGuideManager = container.voiceGuideManager,
                            themePreferenceManager = container.themePreferenceManager,
                            shoppingListRepository = container.shoppingListRepository,
                            moderationRepository = container.moderationRepository
                        )
                    )
                    ProfileScreen(
                        viewModel = profileVm,
                        onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                        onQuickGuideClick = { item -> quickGuideItem = item },
                        onOpenShoppingList = { openDiscover(DiscoverTab.SHOPPING) }
                    )
                }
                composable(
                    route = Routes.DETAIL,
                    arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
                ) { entry ->
                    val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                    val detailVm: DetailViewModel = viewModel(
                        factory = DetailViewModel.factory(
                            recipeId = recipeId,
                            repository = container.recipeRepository,
                            commentRepository = container.commentRepository,
                            authRepository = container.authRepository,
                            shoppingListRepository = container.shoppingListRepository
                        )
                    )
                    DetailScreen(
                        viewModel = detailVm,
                        voiceGuideManager = container.voiceGuideManager,
                        ai33VoiceClient = container.ai33VoiceClient,
                        moderationRepository = container.moderationRepository,
                        priceAlertRepository = container.priceAlertRepository,
                        allPrices = allPrices,
                        onBack = { navController.popBackStack() },
                        onNavigateToProfile = { navigateToTab(Routes.PROFILE) },
                        onGuidedSheetVisibleChange = { visible -> detailGuidedSheetOpen = visible }
                    )
                }
            }

            // SESLİ ASİSTAN YANIT KARTI (Yüzen yuvarlak mikrofon kaldırıldı; yalnızca arama çubuğundaki
            // mikrofondan başlatıldığında şık kapatılabilir panel olarak görünür, arayüzü kaplamaz.)
            if (currentRoute != null && currentRoute != Routes.SPLASH && !isGuidedOpen && (showAssistantCard || globalVoiceEnabled)) {
                GlobalVoiceAssistantOverlay(
                    enabled = globalVoiceEnabled,
                    listening = globalVoiceListening || (globalVoiceEnabled && !(isSpeaking || isLoadingAudio)),
                    speaking = isSpeaking || isLoadingAudio,
                    rmsLevel = globalVoiceRms,
                    partialTranscript = globalVoicePartial,
                    lastHeard = lastHeardText,
                    lastReply = lastAssistantReply,
                    showCard = showAssistantCard,
                    onToggleAssistant = {
                        if (globalVoiceEnabled) {
                            if (isSpeaking) {
                                container.voiceGuideManager.stop()
                            } else {
                                globalVoiceListener.setEnabled(false)
                                showAssistantCard = false
                            }
                        } else if (globalVoiceListener.hasAudioPermission()) {
                            globalVoiceListener.setEnabled(true)
                            showAssistantCard = true
                            val welcome = "Seni dinliyorum. Tarif açabilir, ürün ve market fiyatı sorabilir ya da sesli rehberi başlatabilirsin."
                            lastAssistantReply = welcome
                            container.voiceGuideManager.speak(welcome)
                        } else {
                            globalAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onDismissCard = {
                        globalVoiceListener.setEnabled(false)
                        container.voiceGuideManager.stop()
                        showAssistantCard = false
                    },
                    onQuickPrompt = { prompt -> handleUtterance(listOf(prompt)) },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .let { mod -> if (!showBottomBar) mod.navigationBarsPadding() else mod }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                )
            }
        }
    }

    quickGuideItem?.let { item ->
        GuidedCookingSheet(
            recipe = item.recipe,
            perPortionKcal = item.cost.perPortionKcal,
            voiceGuideManager = container.voiceGuideManager,
            ai33VoiceClient = container.ai33VoiceClient,
            onDismiss = { quickGuideItem = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GlobalVoiceAssistantOverlay(
    enabled: Boolean,
    listening: Boolean,
    speaking: Boolean,
    rmsLevel: Float,
    partialTranscript: String,
    lastHeard: String?,
    lastReply: String?,
    showCard: Boolean,
    onToggleAssistant: () -> Unit,
    onDismissCard: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBg by animateColorAsState(
        targetValue = when {
            enabled && speaking -> Terracotta
            listening -> SuccessGreen
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(180),
        label = "global_voice_pill_bg"
    )
    val dotSize by animateDpAsState(
        targetValue = if (listening) (10.dp + (rmsLevel * 6f).dp) else 8.dp,
        animationSpec = tween(90),
        label = "global_voice_rms_dot"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = showCard && (enabled || lastReply != null),
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150))
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (listening) 1.5.dp else 1.dp,
                    color = if (listening) SuccessGreen else MaterialTheme.colorScheme.outlineVariant
                ),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(if (speaking) Terracotta else if (listening) SuccessGreen else MaterialTheme.colorScheme.primary)
                            )
                            Text(
                                text = when {
                                    speaking -> "Yanıtlıyor..."
                                    listening -> "Dinliyor..."
                                    else -> "Sesli Asistan"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = onDismissCard,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Kapat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    val liveHeard = partialTranscript.takeIf { it.isNotBlank() && listening } ?: lastHeard
                    if (!liveHeard.isNullOrBlank()) {
                        Text(
                            text = "Duyulan: \"$liveHeard\"",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!lastReply.isNullOrBlank()) {
                        Text(
                            text = lastReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Ayran en ucuz hangi markette",
                            "Ton balıklı tarif aç",
                            "50 lira altı tarif öner",
                            "Alışveriş listesini aç"
                        ).forEach { sample ->
                            Surface(
                                onClick = { onQuickPrompt(sample) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = "\"$sample\"",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val pillContentColor = if (listening || (enabled && speaking)) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onPrimary
        }

        // Yalnızca aktif dinleme veya konuşma sırasında canlı durum hapını göster;
        // bekleme modunda ekranda hiçbir yüzen yuvarlak buton bırakma.
        if (enabled || listening || speaking) {
            Surface(
                onClick = onToggleAssistant,
                shape = CircleShape,
                color = pillBg,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (speaking) Icons.Rounded.GraphicEq else Icons.Rounded.Mic,
                        contentDescription = "Sesli Asistan",
                        tint = pillContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            enabled && speaking -> "Yanıtlıyor..."
                            listening -> "● Dinliyor..."
                            else -> "Sesli Asistan"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = pillContentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun StitchBottomNavigationBar(
    currentRoute: String?,
    isSelected: (BottomNavItem) -> Boolean,
    onSelect: (BottomNavItem) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 10.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                bottomNavItems.forEach { item ->
                    val selected = currentRoute != null && isSelected(item)
                    val label = stringResource(item.labelRes)
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 140),
                        label = "nav_color_${item.route}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .naturalPressScale(0.93f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onSelect(item) }
                            )
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.isPrimaryAction) {
                            val fabColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                animationSpec = tween(durationMillis = 140),
                                label = "nav_fab_color"
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = fabColor,
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(width = 46.dp, height = 34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.selectedIcon,
                                        contentDescription = label,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.onSecondary
                                        } else {
                                            MaterialTheme.colorScheme.onPrimary
                                        },
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        } else {
                            val pillBg by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 140),
                                label = "nav_pill_${item.route}"
                            )
                            Box(
                                modifier = Modifier
                                    .size(width = 48.dp, height = 34.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(pillBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label,
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (item.isPrimaryAction && selected) {
                                MaterialTheme.colorScheme.secondary
                            } else if (item.isPrimaryAction) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                contentColor
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            CopyrightAttributionStrip(applyNavBarPadding = true)
        }
    }
}

@Composable
private fun CopyrightAttributionStrip(applyNavBarPadding: Boolean) {
    val mod = if (applyNavBarPadding) {
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 3.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 3.dp)
    }
    Text(
        text = "© 2026 Bugün de Doyduk — Tüm Hakları Saklıdır • İzinsiz kopyalanamaz (5846 FSEK)",
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 9.sp,
            lineHeight = 11.sp,
            letterSpacing = 0.1.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = mod
    )
}
