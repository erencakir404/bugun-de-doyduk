package com.erencakir.bugundedoyduk.ui.theme

import android.content.Context
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

enum class ThemeMode(val label: String) {
    LIGHT("Açık"),
    DARK("Koyu"),
    SYSTEM("Sistem")
}

class ThemePreferenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _themeMode = MutableStateFlow(loadMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _selectedCity = MutableStateFlow(loadCity())
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    // Küresel bulut ekran görüntüsü/video izni (app_config/security -> allowPublicScreenshots).
    // Varsayılan KAPALI (false): Yönetici (admin) her zaman alabilir; diğer kullanıcılar yalnızca
    // yönetici bu anahtarı AÇIK yaptığında ekran görüntüsü ve video kaydı alabilir.
    private val _adminReportScreenshotsAllowed = MutableStateFlow(loadAdminScreenshotsAllowed())
    val adminReportScreenshotsAllowed: StateFlow<Boolean> = _adminReportScreenshotsAllowed.asStateFlow()

    private var policyListener: ListenerRegistration? = null

    private fun loadAdminScreenshotsAllowed(): Boolean {
        return prefs.getBoolean(KEY_ADMIN_SCREENSHOTS, false)
    }

    fun startObservingGlobalScreenshotPolicy() {
        if (policyListener != null) return
        if (!FirebaseBootstrap.configureIfAvailable(appContext)) return
        runCatching {
            policyListener = FirebaseFirestore.getInstance()
                .collection(COLLECTION_APP_CONFIG)
                .document(DOC_SECURITY)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) return@addSnapshotListener
                    val allowPublic = snapshot.getBoolean(FIELD_ALLOW_PUBLIC_SCREENSHOTS) ?: false
                    prefs.edit().putBoolean(KEY_ADMIN_SCREENSHOTS, allowPublic).apply()
                    _adminReportScreenshotsAllowed.value = allowPublic
                }
        }
    }

    private fun loadMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
        return runCatching { ThemeMode.valueOf(raw ?: ThemeMode.LIGHT.name) }
            .getOrDefault(ThemeMode.LIGHT)
    }

    private fun loadCity(): String {
        val raw = prefs.getString(KEY_SELECTED_CITY, null)
        return com.erencakir.bugundedoyduk.domain.CityMarketCatalog.normalizeCity(raw)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeMode.value = mode
    }

    fun setSelectedCity(city: String) {
        val normalized = com.erencakir.bugundedoyduk.domain.CityMarketCatalog.normalizeCity(city)
        prefs.edit().putString(KEY_SELECTED_CITY, normalized).apply()
        _selectedCity.value = normalized
    }

    fun setAdminReportScreenshotsAllowed(allowed: Boolean) {
        prefs.edit().putBoolean(KEY_ADMIN_SCREENSHOTS, allowed).apply()
        _adminReportScreenshotsAllowed.value = allowed
    }

    suspend fun updateGlobalPublicScreenshots(allowed: Boolean): Result<Unit> {
        setAdminReportScreenshotsAllowed(allowed)
        if (!FirebaseBootstrap.configureIfAvailable(appContext)) {
            return Result.failure(IllegalStateException("Bulut bağlantısı yok."))
        }
        return runCatching {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_APP_CONFIG)
                .document(DOC_SECURITY)
                .set(
                    mapOf(
                        FIELD_ALLOW_PUBLIC_SCREENSHOTS to allowed,
                        "updatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
                .await()
            Unit
        }
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SELECTED_CITY = "selected_city"
        private const val KEY_ADMIN_SCREENSHOTS = "global_public_screenshots_allowed"
        private const val COLLECTION_APP_CONFIG = "app_config"
        private const val DOC_SECURITY = "security"
        private const val FIELD_ALLOW_PUBLIC_SCREENSHOTS = "allowPublicScreenshots"
    }
}
