package com.erencakir.bugundedoyduk.ui.theme

import android.content.Context
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.data.security.DeviceKeystoreVault
import com.erencakir.bugundedoyduk.domain.RuntimeSecretVault
import com.erencakir.bugundedoyduk.domain.UserUsageMode
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class ThemeMode(val label: String) {
    LIGHT("Açık"),
    DARK("Koyu"),
    SYSTEM("Sistem")
}

class ThemePreferenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _themeMode = MutableStateFlow(loadMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _selectedCity = MutableStateFlow(loadCity())
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    private val _recentRecipeIds = MutableStateFlow(loadRecentRecipeIds())
    val recentRecipeIds: StateFlow<List<String>> = _recentRecipeIds.asStateFlow()

    private val _usageMode = MutableStateFlow(loadUsageMode())
    val usageMode: StateFlow<UserUsageMode> = _usageMode.asStateFlow()

    // Küresel bulut ekran görüntüsü/video izni (app_config/security -> allowPublicScreenshots).
    // Varsayılan KAPALI (false, fail-closed): Donanım AndroidKeyStore (TEE/StrongBox) doğrulaması
    // ana iş parçacığını 1 ms bile kilitlemeden Dispatchers.IO üzerinde asenkron yüklenir.
    private val _adminReportScreenshotsAllowed = MutableStateFlow(false)
    val adminReportScreenshotsAllowed: StateFlow<Boolean> = _adminReportScreenshotsAllowed.asStateFlow()

    private var policyListener: ListenerRegistration? = null

    init {
        ioScope.launch {
            val verified = loadAdminScreenshotsAllowed()
            _adminReportScreenshotsAllowed.value = verified
        }
    }

    private fun loadAdminScreenshotsAllowed(): Boolean {
        // Önce donanım AndroidKeyStore (TEE/StrongBox) mühürlü bayrağı kontrol et
        val hwSealed = DeviceKeystoreVault.readSealedSecret(appContext, KEY_ADMIN_SCREENSHOTS)
        if (hwSealed == "public_screenshots=true") return true
        val raw = prefs.getBoolean(KEY_ADMIN_SCREENSHOTS, false)
        if (!raw) return false
        val storedHmac = prefs.getString(KEY_ADMIN_SCREENSHOTS_HMAC, null)
        val certs = AppIntegrityGuard.getRuntimeVaultCerts(appContext)
        val valid = RuntimeSecretVault.verifyPreferenceHmac(
            value = "public_screenshots=true",
            storedHmacHex = storedHmac,
            runtimePackageName = appContext.packageName,
            runtimeCertSha256List = certs
        )
        if (!valid) {
            prefs.edit().remove(KEY_ADMIN_SCREENSHOTS).remove(KEY_ADMIN_SCREENSHOTS_HMAC).apply()
            return false
        }
        DeviceKeystoreVault.storeSealedSecret(appContext, KEY_ADMIN_SCREENSHOTS, "public_screenshots=true")
        return true
    }

    private fun saveSignedScreenshotFlag(allowed: Boolean) {
        if (allowed) {
            DeviceKeystoreVault.storeSealedSecret(appContext, KEY_ADMIN_SCREENSHOTS, "public_screenshots=true")
            val certs = AppIntegrityGuard.getRuntimeVaultCerts(appContext)
            val hmac = RuntimeSecretVault.computePreferenceHmac(
                value = "public_screenshots=true",
                runtimePackageName = appContext.packageName,
                runtimeCertSha256List = certs
            )
            prefs.edit()
                .putBoolean(KEY_ADMIN_SCREENSHOTS, true)
                .putString(KEY_ADMIN_SCREENSHOTS_HMAC, hmac)
                .apply()
        } else {
            DeviceKeystoreVault.clearSealedSecret(appContext, KEY_ADMIN_SCREENSHOTS)
            prefs.edit()
                .putBoolean(KEY_ADMIN_SCREENSHOTS, false)
                .remove(KEY_ADMIN_SCREENSHOTS_HMAC)
                .apply()
        }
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
                    _adminReportScreenshotsAllowed.value = allowPublic
                    ioScope.launch { saveSignedScreenshotFlag(allowPublic) }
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

    private fun loadRecentRecipeIds(): List<String> {
        val raw = prefs.getString(KEY_RECENT_RECIPES, "").orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(6)
    }

    private fun loadUsageMode(): UserUsageMode {
        return UserUsageMode.fromKey(prefs.getString(KEY_USAGE_MODE, null))
    }

    fun setUsageMode(mode: UserUsageMode) {
        prefs.edit().putString(KEY_USAGE_MODE, mode.name).apply()
        _usageMode.value = mode
    }

    fun recordRecentRecipe(recipeId: String) {
        if (recipeId.isBlank()) return
        val updated = (listOf(recipeId) + _recentRecipeIds.value.filter { it != recipeId }).take(6)
        prefs.edit().putString(KEY_RECENT_RECIPES, updated.joinToString(",")).apply()
        _recentRecipeIds.value = updated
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
        _adminReportScreenshotsAllowed.value = allowed
        ioScope.launch { saveSignedScreenshotFlag(allowed) }
    }

    suspend fun updateGlobalPublicScreenshots(allowed: Boolean): Result<Unit> {
        _adminReportScreenshotsAllowed.value = allowed
        withContext(Dispatchers.IO) { saveSignedScreenshotFlag(allowed) }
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
        }.map { }
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SELECTED_CITY = "selected_city"
        private const val KEY_RECENT_RECIPES = "recent_recipe_ids"
        private const val KEY_USAGE_MODE = "user_usage_mode"
        private const val KEY_ADMIN_SCREENSHOTS = "global_public_screenshots_allowed"
        private const val KEY_ADMIN_SCREENSHOTS_HMAC = "global_public_screenshots_hmac"
        private const val COLLECTION_APP_CONFIG = "app_config"
        private const val DOC_SECURITY = "security"
        private const val FIELD_ALLOW_PUBLIC_SCREENSHOTS = "allowPublicScreenshots"
    }
}
