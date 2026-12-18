package com.erencakir.bugundedoyduk.ui.theme

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    LIGHT("Açık"),
    DARK("Koyu"),
    SYSTEM("Sistem")
}

class ThemePreferenceManager(context: Context) {
    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _themeMode = MutableStateFlow(loadMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _selectedCity = MutableStateFlow(loadCity())
    val selectedCity: StateFlow<String> = _selectedCity.asStateFlow()

    // Varsayılan olarak KAPALI: Release sürümünde FLAG_SECURE tüm harici kullanıcılar için aktiftir.
    // Yalnızca doğrulanmış yönetici oturumunda açık bırakılırsa tercih saklanır; yönetici kapatınca
    // veya oturumdan çıkınca FLAG_SECURE anında yeniden kilitlenir.
    private val _adminReportScreenshotsAllowed = MutableStateFlow(loadAdminScreenshotsAllowed())
    val adminReportScreenshotsAllowed: StateFlow<Boolean> = _adminReportScreenshotsAllowed.asStateFlow()

    private fun loadAdminScreenshotsAllowed(): Boolean {
        return prefs.getBoolean(KEY_ADMIN_SCREENSHOTS, false)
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

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_SELECTED_CITY = "selected_city"
        private const val KEY_ADMIN_SCREENSHOTS = "admin_presentation_screenshots_allowed"
    }
}
