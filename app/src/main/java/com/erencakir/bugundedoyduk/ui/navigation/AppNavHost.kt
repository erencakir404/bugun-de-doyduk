package com.erencakir.bugundedoyduk.ui.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.ui.community.CommunityScreen
import com.erencakir.bugundedoyduk.ui.community.CommunityViewModel
import com.erencakir.bugundedoyduk.ui.detail.DetailScreen
import com.erencakir.bugundedoyduk.ui.detail.DetailViewModel
import com.erencakir.bugundedoyduk.ui.favorites.FavoritesScreen
import com.erencakir.bugundedoyduk.ui.favorites.FavoritesViewModel
import com.erencakir.bugundedoyduk.ui.home.HomeScreen
import com.erencakir.bugundedoyduk.ui.home.HomeViewModel
import com.erencakir.bugundedoyduk.ui.share.ShareScreen
import com.erencakir.bugundedoyduk.ui.share.ShareViewModel
import com.erencakir.bugundedoyduk.ui.splash.SplashScreen
import com.erencakir.bugundedoyduk.ui.theme.EquipKettleStart
import com.erencakir.bugundedoyduk.ui.theme.EquipMicrowaveStart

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
    BottomNavItem(Routes.PROFILE, R.string.nav_profile, Icons.Rounded.Info)
)

@Composable
fun BugundeDoydukRoot(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavItems.any { it.route == currentRoute }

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
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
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
                    onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) }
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
                    onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) }
                )
            }
            composable(Routes.SHARE) {
                val shareVm: ShareViewModel = viewModel(
                    factory = ShareViewModel.factory(
                        container.recipeRepository,
                        container.connectivityObserver
                    )
                )
                ShareScreen(
                    viewModel = shareVm,
                    onSharedSuccessfully = {
                        navController.navigate(Routes.COMMUNITY) {
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Routes.FAVORITES) {
                val favVm: FavoritesViewModel = viewModel(
                    factory = FavoritesViewModel.factory(container.recipeRepository)
                )
                FavoritesScreen(
                    viewModel = favVm,
                    onRecipeClick = { id -> navController.navigate(Routes.detailRoute(id)) }
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen()
            }
            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument("recipeId") { type = NavType.StringType })
            ) { entry ->
                val recipeId = entry.arguments?.getString("recipeId").orEmpty()
                val detailVm: DetailViewModel = viewModel(
                    factory = DetailViewModel.factory(recipeId, container.recipeRepository)
                )
                DetailScreen(
                    viewModel = detailVm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}

@Composable
private fun ProfileScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Marka kartı
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EquipMicrowaveStart, EquipKettleStart)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Sürüm ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        InfoFeatureCard(
            icon = Icons.Rounded.Shield,
            iconBg = MaterialTheme.colorScheme.primaryContainer,
            iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
            title = "Yurtta Yasak Cihazlar",
            body = "Uygulamadaki hiçbir tarif odada ocak, rezistanslı ısıtıcı, tost makinesi veya elektrikli ızgara gerektirmez. " +
                stringResource(R.string.dorm_rule_disclaimer)
        )

        InfoFeatureCard(
            icon = Icons.Rounded.LocalOffer,
            iconBg = MaterialTheme.colorScheme.secondaryContainer,
            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
            title = "Tahmini Fiyat Bilgilendirmesi",
            body = stringResource(R.string.price_disclaimer) +
                " Genişletilebilir PriceSource arayüzü sayesinde ileride güncel market fiyatları bağlanabilir."
        )

        InfoFeatureCard(
            icon = Icons.Rounded.WifiOff,
            iconBg = MaterialTheme.colorScheme.tertiaryContainer,
            iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
            title = "Çevrimdışı Kullanım",
            body = "20 temel KYK tarifi, 42 malzeme tahmini fiyatı, favorilerin ve önceden yüklenen topluluk tarifleri cihazda (Room) saklanır; internet kesilse bile erişilebilir."
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun InfoFeatureCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    body: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
