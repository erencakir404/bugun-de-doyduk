package com.erencakir.bugundedoyduk.ui.navigation

import android.Manifest
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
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
import androidx.compose.runtime.mutableStateListOf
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
import com.erencakir.bugundedoyduk.data.voice.VoiceBargeInDetector
import com.erencakir.bugundedoyduk.data.voice.VoiceSessionPhase
import com.erencakir.bugundedoyduk.domain.AppVoiceAction
import com.erencakir.bugundedoyduk.domain.AppVoiceAssistantEngine
import com.erencakir.bugundedoyduk.domain.AppVoiceTab
import com.erencakir.bugundedoyduk.domain.DietaryFilter
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
import com.erencakir.bugundedoyduk.domain.VoiceAssistantContext
import com.erencakir.bugundedoyduk.ui.components.AmbientScreenBackground
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoHelper
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoMapper
import com.erencakir.bugundedoyduk.ui.components.UiSoundEngine
import com.erencakir.bugundedoyduk.ui.components.consumedTapSound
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
    BottomNavItem(Routes.HOME, R.string.nav_recipes, Icons.Rounded.Explore, Icons.Outlined.Explore),
    BottomNavItem(Routes.DISCOVER, R.string.nav_community, Icons.Rounded.Storefront, Icons.Outlined.Storefront),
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
    var requestedHomePantry by remember { mutableStateOf(false) }
    var requestedDietaryFilter by remember { mutableStateOf<DietaryFilter?>(null) }
    // Adım adım sekme geçmişi: Geri tuşu uygulamadan çıkmak yerine girilen sekmeleri sırayla geri sarar!
    val tabVisitHistory = remember { mutableStateListOf(Routes.HOME) }

    // Sesli asistan verileri Compose Snapshot yerine hafif arka plan referansında tutulur:
    // Tarif açıldığında (`recordRecentRecipe`), favori değiştiğinde veya sepete ürün eklendiğinde
    // kök `BugundeDoydukRoot` + `Scaffold` + `NavHost` ASLA yeniden çizilmez (0 kök recomposition)!
    class VoiceDataHolder {
        @Volatile var catalog: List<RecipeWithCost> = emptyList()
        @Volatile var community: List<RecipeWithCost> = emptyList()
        @Volatile var prices: List<com.erencakir.bugundedoyduk.data.model.IngredientPrice> = emptyList()
        @Volatile var basket: com.erencakir.bugundedoyduk.data.repository.ShoppingBasketSummary? = null
        @Volatile var city: String = com.erencakir.bugundedoyduk.domain.CityMarketCatalog.ALL_TURKEY
        val allRecipes: List<RecipeWithCost> get() = catalog + community
    }
    val voiceData = remember { VoiceDataHolder() }

    LaunchedEffect(container) {
        var warmedUp = false
        launch(kotlinx.coroutines.Dispatchers.Default) {
            container.recipeRepository.observeCatalogRecipes().collect { list ->
                voiceData.catalog = list
                if (!warmedUp && list.isNotEmpty()) {
                    warmedUp = true
                    val topResIds = list.take(14).map { RecipePhotoMapper.drawableFor(it.recipe) }
                    RecipePhotoHelper.warmUpDrawables(context, topResIds)
                }
            }
        }
        launch(kotlinx.coroutines.Dispatchers.Default) {
            container.recipeRepository.observeCommunityRecipes().collect { voiceData.community = it }
        }
        launch(kotlinx.coroutines.Dispatchers.Default) {
            container.recipeRepository.observePrices().collect { voiceData.prices = it }
        }
        launch(kotlinx.coroutines.Dispatchers.Default) {
            container.shoppingListRepository.observeBasket().collect { voiceData.basket = it }
        }
        launch(kotlinx.coroutines.Dispatchers.Default) {
            container.themePreferenceManager.selectedCity.collect { voiceData.city = it }
        }
    }

    val isSpeaking by container.voiceGuideManager.isSpeaking.collectAsStateWithLifecycle()
    val isLoadingAudio by container.voiceGuideManager.isLoadingAudio.collectAsStateWithLifecycle()

    var lastSuggestedRecipe by remember { mutableStateOf<RecipeWithCost?>(null) }
    var lastAssistantReply by remember { mutableStateOf<String?>(null) }
    var lastHeardText by remember { mutableStateOf<String?>(null) }
    var showAssistantCard by remember { mutableStateOf(false) }

    fun navigateToTab(route: String, recordHistory: Boolean = true) {
        if (recordHistory && tabVisitHistory.lastOrNull() != route) {
            tabVisitHistory.add(route)
            if (tabVisitHistory.size > 16) {
                tabVisitHistory.removeAt(0)
            }
        }
        // Yalnızca sık dönülen ana liste sekmelerinin (HOME & DISCOVER) kaydırma durumunu bellekte tut;
        // ağır form/ayar ekranları (SHARE, PROFILE) kapatıldığında bellekten anında düşsün!
        val keepSaved = route == Routes.HOME || route == Routes.DISCOVER
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = keepSaved
        }
    }

    fun openRecipeDetail(recipeId: String) {
        container.themePreferenceManager.recordRecentRecipe(recipeId)
        navController.navigate(Routes.detailRoute(recipeId))
    }

    fun openDiscover(tab: DiscoverTab) {
        when (tab) {
            DiscoverTab.PANTRY -> {
                requestedHomePantry = true
                navigateToTab(Routes.HOME)
            }
            DiscoverTab.COMMUNITY -> {
                requestedDiscoverTab = DiscoverTab.COMMUNITY
                navigateToTab(Routes.DISCOVER)
            }
            DiscoverTab.SHOPPING -> {
                requestedDiscoverTab = DiscoverTab.SHOPPING
                navigateToTab(Routes.DISCOVER)
            }
        }
    }

    // Adım adım Android Geri Tuşu: Sekmeler arası gezindiysen uygulamadan çıkmaz, bir önceki sekmeye döner!
    BackHandler(enabled = showBottomBar && tabVisitHistory.size > 1) {
        tabVisitHistory.removeAt(tabVisitHistory.lastIndex)
        val previousTab = tabVisitHistory.lastOrNull() ?: Routes.HOME
        navigateToTab(previousTab, recordHistory = false)
    }

    val listenerHolder = remember { arrayOfNulls<GlobalVoiceListener>(1) }

    val handleUtterance by rememberUpdatedState<(List<String>) -> Unit> { candidates ->
        val heard = candidates.firstOrNull().orEmpty()
        lastHeardText = heard
        val currentRecipes = voiceData.allRecipes
        val currentBasket = voiceData.basket
        val activeRec = activeDetailRecipeId?.let { id -> currentRecipes.firstOrNull { it.recipe.id == id } }
        val assistantCtx = VoiceAssistantContext(
            recipes = currentRecipes,
            prices = voiceData.prices,
            selectedCity = voiceData.city,
            activeRecipe = activeRec,
            lastSuggestedRecipe = lastSuggestedRecipe,
            shoppingItemNames = currentBasket?.entries?.map { it.name }.orEmpty(),
            shoppingCheapestMarket = currentBasket?.marketTotals?.cheapestCheckoutMarket,
            shoppingCheapestTotalTl = currentBasket?.marketTotals?.cheapestSingleCheckoutTotalTl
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
                openRecipeDetail(action.recipe.recipe.id)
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
            is AppVoiceAction.AddProductsToShoppingList -> {
                scope.launch {
                    container.shoppingListRepository.addDirectProducts(action.products)
                }
                lastAssistantReply = action.spokenReply
                showAssistantCard = true
                container.voiceGuideManager.speak(action.spokenReply)
            }
            is AppVoiceAction.ApplyDietaryFilter -> {
                requestedDietaryFilter = action.filter
                navigateToTab(Routes.HOME)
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
                if (currentRoute == Routes.DETAIL) {
                    navController.popBackStack()
                } else if (tabVisitHistory.size > 1) {
                    tabVisitHistory.removeAt(tabVisitHistory.lastIndex)
                    navigateToTab(tabVisitHistory.lastOrNull() ?: Routes.HOME, recordHistory = false)
                }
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
        GlobalVoiceListener(
            context = context,
            onUtterance = { candidates ->
                handleUtterance(candidates)
            },
            onSessionFinishedWithoutMatch = { msg ->
                lastAssistantReply = msg
            }
        ).also { listenerHolder[0] = it }
    }
    val globalVoiceEnabled by globalVoiceListener.isEnabled.collectAsStateWithLifecycle()
    val globalVoiceContinuous by globalVoiceListener.isContinuousMode.collectAsStateWithLifecycle()
    val globalVoiceListening by globalVoiceListener.isListening.collectAsStateWithLifecycle()
    val globalVoicePhase by globalVoiceListener.phase.collectAsStateWithLifecycle()

    // Barge-In: Asistan karşılama veya yanıt okurken kullanıcı konuşmaya başlarsa KENDİ SESİNİ ANINDA KESER!
    val bargeInDetector = remember {
        VoiceBargeInDetector(context) {
            container.voiceGuideManager.stop()
            globalVoiceListener.listenOnceNow(delayMs = 90L)
        }
    }

    fun startFreshAssistantSession() {
        container.ambientMusicEngine.setDucked(true)
        showAssistantCard = true
        lastHeardText = null
        val welcome = "Dinliyorum. Tarif, ürün veya market sorabilirsin."
        lastAssistantReply = welcome
        container.voiceGuideManager.speak(welcome) {
            bargeInDetector.stop()
            if (showAssistantCard && !externalMicBusy) {
                globalVoiceListener.listenOnceNow(delayMs = 140L)
            }
        }
    }

    val globalAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startFreshAssistantSession()
        } else {
            lastAssistantReply = "Sesli asistan için mikrofon izni gerekli."
            showAssistantCard = true
        }
    }

    val isGuidedOpen = quickGuideItem != null || detailGuidedSheetOpen

    // GuidedCookingSheet, başka bir mikrofon işlemi veya TTS aktifken global SpeechRecognizer'ı askıya al;
    // asistan paneli açıkken veya konuşurken arka plan müziğini ANINDA TAMAMEN SUSTUR (0 ms sızıntı).
    LaunchedEffect(isSpeaking, isLoadingAudio, isGuidedOpen, externalMicBusy, currentRoute, showAssistantCard, globalVoiceEnabled, globalVoiceListening) {
        globalVoiceListener.setSuspended(
            isSpeaking || isLoadingAudio || isGuidedOpen || externalMicBusy || currentRoute == Routes.SPLASH
        )
        val shouldHardMuteMusic = isSpeaking || isLoadingAudio || showAssistantCard || globalVoiceEnabled || globalVoiceListening || isGuidedOpen || externalMicBusy
        container.ambientMusicEngine.setDucked(shouldHardMuteMusic)
        UiSoundEngine.setMutedForVoice(globalVoiceListening)
    }

    // Barge-in yalnızca asistan kendi sesini okurken aktifleşir (SpeechRecognizer kapalıyken!)
    LaunchedEffect(isSpeaking, showAssistantCard, isGuidedOpen, externalMicBusy, globalVoiceListening) {
        if (isSpeaking && showAssistantCard && !isGuidedOpen && !externalMicBusy && !globalVoiceListening) {
            bargeInDetector.start()
        } else {
            bargeInDetector.stop()
        }
    }

    DisposableEffect(bargeInDetector) {
        onDispose { bargeInDetector.stop() }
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

    // Uygulama açılırken rahatlatıcı müzik otomatik başlar
    LaunchedEffect(Unit) {
        container.ambientMusicEngine.startIfUserEnabled()
    }
    DisposableEffect(Unit) {
        onDispose { container.ambientMusicEngine.release() }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .consumedTapSound(),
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
            // Yalnızca arka arayüzde: opak Detay ekranında veya tam ekran Sesli Rehber açıkken %0 GPU harcaması için duraklatılır
            if (currentRoute != null && currentRoute != Routes.SPLASH) {
                AmbientScreenBackground(
                    modifier = Modifier.fillMaxSize(),
                    paused = currentRoute == Routes.DETAIL || isGuidedOpen
                )
            }
            NavHost(
                navController = navController,
                startDestination = Routes.SPLASH,
                enterTransition = { fadeIn(tween(110)) },
                exitTransition = { fadeOut(tween(90)) },
                popEnterTransition = { fadeIn(tween(120)) },
                popExitTransition = { fadeOut(tween(90)) }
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
                            authRepository = container.authRepository,
                            themePreferenceManager = container.themePreferenceManager
                        )
                    )
                    HomeScreen(
                        viewModel = homeVm,
                        onRecipeClick = { id -> openRecipeDetail(id) },
                        onQuickGuideClick = { item -> quickGuideItem = item },
                        onOpenShoppingList = { openDiscover(DiscoverTab.SHOPPING) },
                        onOpenDiscover = { openDiscover(DiscoverTab.PANTRY) },
                        onOpenCommunity = { openDiscover(DiscoverTab.COMMUNITY) },
                        onOpenProfile = { navigateToTab(Routes.PROFILE) },
                        onOpenShare = { navigateToTab(Routes.SHARE) },
                        requestedPantryOpen = requestedHomePantry,
                        onConsumedPantryOpen = { requestedHomePantry = false },
                        requestedDietaryFilter = requestedDietaryFilter,
                        onConsumedDietaryFilter = { requestedDietaryFilter = null },
                        onExternalMicActive = { busy -> externalMicBusy = busy },
                        onStartVoiceAssistant = {
                            if (showAssistantCard && (isSpeaking || globalVoiceListening || globalVoiceEnabled)) {
                                bargeInDetector.stop()
                                container.voiceGuideManager.stop()
                                globalVoiceListener.setEnabled(false)
                                showAssistantCard = false
                            } else if (globalVoiceListener.hasAudioPermission()) {
                                startFreshAssistantSession()
                            } else {
                                globalAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        isVoiceAssistantActive = showAssistantCard || globalVoiceEnabled || isSpeaking,
                        isVoiceSpeaking = isSpeaking || isLoadingAudio
                    )
                }
                composable(Routes.DISCOVER) {
                    val discoverVm: DiscoverViewModel = viewModel(
                        factory = DiscoverViewModel.factory(
                            recipeRepository = container.recipeRepository,
                            shoppingListRepository = container.shoppingListRepository,
                            connectivityObserver = container.connectivityObserver,
                            priceAlertRepository = container.priceAlertRepository,
                            themePreferenceManager = container.themePreferenceManager,
                            savingsScorecardStore = container.savingsScorecardStore
                        )
                    )
                    DiscoverScreen(
                        viewModel = discoverVm,
                        moderationRepository = container.moderationRepository,
                        requestedTab = requestedDiscoverTab,
                        onRequestedTabConsumed = { requestedDiscoverTab = null },
                        onRecipeClick = { id -> openRecipeDetail(id) },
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
                    val recentIds by container.themePreferenceManager.recentRecipeIds.collectAsStateWithLifecycle()
                    val catList by remember { container.recipeRepository.observeCatalogRecipes() }
                        .collectAsStateWithLifecycle(initialValue = voiceData.catalog)
                    val commList by remember { container.recipeRepository.observeCommunityRecipes() }
                        .collectAsStateWithLifecycle(initialValue = voiceData.community)
                    val localRecent = remember(recentIds, catList, commList) {
                        if (recentIds.isEmpty()) emptyList()
                        else {
                            val byId = (catList + commList).associateBy { it.recipe.id }
                            recentIds.mapNotNull { byId[it] }
                        }
                    }
                    FavoritesScreen(
                        viewModel = favVm,
                        onRecipeClick = { id -> openRecipeDetail(id) },
                        onQuickGuideClick = { item -> quickGuideItem = item },
                        recentRecipes = localRecent,
                        onExploreClick = { navigateToTab(Routes.HOME) }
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
                            moderationRepository = container.moderationRepository,
                            savingsScorecardStore = container.savingsScorecardStore
                        )
                    )
                    ProfileScreen(
                        viewModel = profileVm,
                        onRecipeClick = { id -> openRecipeDetail(id) },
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
                    val detailPrices by remember { container.recipeRepository.observePrices() }
                        .collectAsStateWithLifecycle(initialValue = voiceData.prices)
                    DetailScreen(
                        viewModel = detailVm,
                        voiceGuideManager = container.voiceGuideManager,
                        ai33VoiceClient = container.ai33VoiceClient,
                        moderationRepository = container.moderationRepository,
                        priceAlertRepository = container.priceAlertRepository,
                        allPrices = detailPrices,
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
                    continuousMode = globalVoiceContinuous,
                    listening = globalVoiceListening,
                    phase = globalVoicePhase,
                    speaking = isSpeaking || isLoadingAudio,
                    rmsLevelFlow = globalVoiceListener.rmsLevel,
                    partialTranscriptFlow = globalVoiceListener.partialTranscript,
                    lastHeard = lastHeardText,
                    lastReply = lastAssistantReply,
                    showCard = showAssistantCard,
                    onToggleContinuous = {
                        val next = !globalVoiceContinuous
                        globalVoiceListener.setContinuousMode(next)
                    },
                    onToggleAssistant = {
                        if (isSpeaking || isLoadingAudio) {
                            // Kullanıcı konuşmaya hazır → asistanı anında sustur ve hemen dinlemeye başla!
                            bargeInDetector.stop()
                            container.voiceGuideManager.stop()
                            globalVoiceListener.listenOnceNow(delayMs = 80L)
                        } else if (globalVoiceListening || globalVoiceEnabled) {
                            globalVoiceListener.setEnabled(false)
                        } else if (globalVoiceListener.hasAudioPermission()) {
                            container.ambientMusicEngine.setDucked(true)
                            globalVoiceListener.listenOnceNow(delayMs = 80L)
                        } else {
                            globalAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onDismissCard = {
                        bargeInDetector.stop()
                        globalVoiceListener.setEnabled(false)
                        container.voiceGuideManager.stop()
                        container.ambientMusicEngine.setDucked(false)
                        showAssistantCard = false
                    },
                    onQuickPrompt = { prompt ->
                        bargeInDetector.stop()
                        globalVoiceListener.setEnabled(false)
                        container.voiceGuideManager.stop()
                        handleUtterance(listOf(prompt))
                    },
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
    continuousMode: Boolean,
    listening: Boolean,
    phase: VoiceSessionPhase,
    speaking: Boolean,
    rmsLevelFlow: kotlinx.coroutines.flow.StateFlow<Float>,
    partialTranscriptFlow: kotlinx.coroutines.flow.StateFlow<String>,
    lastHeard: String?,
    lastReply: String?,
    showCard: Boolean,
    onToggleContinuous: () -> Unit,
    onToggleAssistant: () -> Unit,
    onDismissCard: () -> Unit,
    onQuickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rmsLevel by rmsLevelFlow.collectAsStateWithLifecycle()
    val partialTranscript by partialTranscriptFlow.collectAsStateWithLifecycle()
    val pillBg by animateColorAsState(
        targetValue = when {
            speaking -> Terracotta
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
            val statusAccent = when {
                speaking -> Terracotta
                listening -> SuccessGreen
                phase == VoiceSessionPhase.PROCESSING -> MaterialTheme.colorScheme.tertiary
                phase == VoiceSessionPhase.ERROR -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }
            val statusHeadline = when {
                speaking -> "Konuşuyor…"
                listening -> "Dinliyorum…"
                phase == VoiceSessionPhase.PROCESSING -> "Yanıt hazırlanıyor…"
                phase == VoiceSessionPhase.ERROR -> "Tekrar dene"
                else -> "Hazır • Konuş'a dokun"
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (listening || speaking || phase == VoiceSessionPhase.PROCESSING) 1.5.dp else 1.dp,
                    color = statusAccent.copy(alpha = if (listening || speaking) 0.85f else 0.45f)
                ),
                shadowElevation = 10.dp,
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
                            Box(
                                modifier = Modifier
                                    .size(dotSize)
                                    .clip(CircleShape)
                                    .background(statusAccent)
                            )
                            Text(
                                text = statusHeadline,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            onClick = onToggleContinuous,
                            shape = CircleShape,
                            color = if (continuousMode) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            border = BorderStroke(
                                1.dp,
                                if (continuousMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.naturalPressScale(0.94f)
                        ) {
                            Text(
                                text = if (continuousMode) "Sürekli: Açık" else "Bas-Konuş",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (continuousMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismissCard,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Kapat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    val liveHeard = partialTranscript.takeIf { it.isNotBlank() && listening } ?: lastHeard
                    if (!liveHeard.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Duyulan: \"$liveHeard\"",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    if (!lastReply.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 190.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 13.dp, vertical = 11.dp)
                            ) {
                                Text(
                                    text = lastReply,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.5.sp,
                                        lineHeight = 23.sp
                                    ),
                                    fontWeight = FontWeight.Normal,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.naturalPressScale(0.95f)
                            ) {
                                Text(
                                    text = "\"$sample\"",
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val pillContentColor = if (listening || speaking) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onPrimary
        }

        if (showCard || enabled || listening || speaking) {
            Surface(
                onClick = onToggleAssistant,
                shape = CircleShape,
                color = pillBg,
                shadowElevation = 6.dp,
                modifier = Modifier.naturalPressScale(0.94f)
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
                            speaking -> "Sustur & Konuş"
                            listening -> "● Dinliyorum (Bitir)"
                            else -> "Konuş"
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
