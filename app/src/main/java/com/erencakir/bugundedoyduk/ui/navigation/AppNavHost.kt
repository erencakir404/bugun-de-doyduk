package com.erencakir.bugundedoyduk.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.erencakir.bugundedoyduk.domain.RecipeWithCost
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
    val icon: ImageVector,
    val isPrimaryAction: Boolean = false
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, R.string.nav_recipes, Icons.Rounded.Home),
    BottomNavItem(Routes.DISCOVER, R.string.nav_community, Icons.Rounded.Explore),
    BottomNavItem(Routes.SHARE, R.string.nav_share, Icons.Rounded.Add, isPrimaryAction = true),
    BottomNavItem(Routes.FAVORITES, R.string.nav_favorites, Icons.Rounded.Favorite),
    BottomNavItem(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Person)
)

@Composable
fun BugundeDoydukRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavItems.any { it.route == currentRoute }
    var quickGuideItem by remember { mutableStateOf<RecipeWithCost?>(null) }
    var requestedDiscoverTab by remember { mutableStateOf<DiscoverTab?>(null) }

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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        val currentDestination = backStackEntry?.destination
                        bottomNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    if (item.isPrimaryAction) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            },
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = item.icon,
                                                    contentDescription = stringResource(item.labelRes),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected || item.isPrimaryAction) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = if (item.isPrimaryAction) {
                                        Color.Transparent
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    },
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SPLASH,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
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
                    onOpenProfile = { navigateToTab(Routes.PROFILE) }
                )
            }
            composable(Routes.DISCOVER) {
                val discoverVm: DiscoverViewModel = viewModel(
                    factory = DiscoverViewModel.factory(
                        recipeRepository = container.recipeRepository,
                        shoppingListRepository = container.shoppingListRepository,
                        connectivityObserver = container.connectivityObserver
                    )
                )
                DiscoverScreen(
                    viewModel = discoverVm,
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
                    onSharedSuccessfully = { openDiscover(DiscoverTab.COMMUNITY) },
                    onNavigateToProfile = { navigateToTab(Routes.PROFILE) }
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
                        shoppingListRepository = container.shoppingListRepository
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
                    onBack = { navController.popBackStack() },
                    onNavigateToProfile = { navigateToTab(Routes.PROFILE) }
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
