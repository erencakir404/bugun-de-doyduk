package com.erencakir.bugundedoyduk

import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.erencakir.bugundedoyduk.ui.navigation.BugundeDoydukRoot
import com.erencakir.bugundedoyduk.ui.theme.BugundeDoydukTheme
import com.erencakir.bugundedoyduk.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        val appContainer = (application as BugundeDoydukApp).container
        setContent {
            val themeMode by appContainer.themePreferenceManager.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> systemDark
            }
            val view = LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val controller = WindowCompat.getInsetsController(window, view)
                    controller.isAppearanceLightStatusBars = !useDarkTheme
                    controller.isAppearanceLightNavigationBars = !useDarkTheme
                }
            }
            BugundeDoydukTheme(darkTheme = useDarkTheme) {
                BugundeDoydukRoot(container = appContainer)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val appContainer = (application as BugundeDoydukApp).container
        // Uygulama ön plana her döndüğünde (15 dk aralıkla, ETag 304 ile ~0 KB) otomatik fiyat kontrolü
        lifecycleScope.launch(Dispatchers.IO) {
            if (appContainer.connectivityObserver.isCurrentlyOnline()) {
                appContainer.recipeRepository.autoSyncMarketPricesIfStale()
            }
        }
    }
}
