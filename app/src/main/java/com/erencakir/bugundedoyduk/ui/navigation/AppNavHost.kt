package com.erencakir.bugundedoyduk.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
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
import com.erencakir.bugundedoyduk.ui.community.CommunityScreen
import com.erencakir.bugundedoyduk.ui.community.CommunityViewModel
import com.erencakir.bugundedoyduk.ui.detail.DetailScreen
import com.erencakir.bugundedoyduk.ui.detail.DetailViewModel
import com.erencakir.bugundedoyduk.ui.detail.GuidedCookingSheet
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
    const val COMMUNITY = "community"
    const val SHARE = "share"
    const val FAVORITES = "favorites"
    const val PROFILE = "profile"
    const val DETAIL = "detail/{recipeId}"
    fun detailRoute(recipeId: String) = "detail/$recipeId"
}

data class BottomNavItem(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Routes.HOME, R.string.nav_recipes, Icons.AutoMirrored.Rounded.MenuBook),
    BottomNavItem(Routes.COMMUNITY, R.string.nav_community, Icons.Rounded.Groups),
    BottomNavItem(Routes.SHARE, R.string.nav_share, Icons.Rounded.AddCircle),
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

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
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
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        tonalElevation = 0.dp
                    ) {
                        val currentDestination = backStackEntry?.destination
                        bottomNavItems.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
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
                val homeVm: HomeViewModel = viewModel(factory = HomeViewModel.factory(container.recipeRepository))
                HomeScreen(
                    viewModel = homeVm,
                    onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                    onQuickGuideClick = { item -> quickGuideItem = item }
                )
            }
            composable(Routes.COMMUNITY) {
                val communityVm: CommunityViewModel = viewModel(
                    factory = CommunityViewModel.factory(
                        container.recipeRepository,
                        container.connectivityObserver
                    )
                )
                CommunityScreen(
                    viewModel = communityVm,
                    onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                    onQuickGuideClick = { item -> quickGuideItem = item }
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
                    onSharedSuccessfully = { navigateToTab(Routes.COMMUNITY) },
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
                        voiceGuideManager = container.voiceGuideManager
                    )
                )
                ProfileScreen(
                    viewModel = profileVm,
                    onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                    onQuickGuideClick = { item -> quickGuideItem = item }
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
                        authRepository = container.authRepository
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
