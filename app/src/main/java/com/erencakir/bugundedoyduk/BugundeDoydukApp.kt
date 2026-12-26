package com.erencakir.bugundedoyduk

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.work.WorkManager
import com.erencakir.bugundedoyduk.data.price.PriceSyncWorker
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoHelper
import com.erencakir.bugundedoyduk.ui.components.UiSoundEngine
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class BugundeDoydukApp : Application() {
    lateinit var container: AppContainer
        private set

    @Volatile
    var isIntegrityLocked: Boolean = false
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 1. Çekirdek süreç başlangıcı hızlı bütünlük kilidi (< 3 ms, sıfır açılış beklemesi)
        val bootIntegrity = AppIntegrityGuard.evaluateFastBoot(this)
        if (!bootIntegrity.isAuthentic) {
            isIntegrityLocked = true
            // Tüm arka plan işçilerini iptal et; veritabanı ve ağ akışlarını HİÇ başlatma
            runCatching { WorkManager.getInstance(this).cancelAllWork() }
            return
        }

        // 2. Hafif lazy container + arka plan ses motoru (< 1 ms, sıfır açılış beklemesi)
        container = AppContainer(this)
        UiSoundEngine.ensureLoaded(this)

        // 3. Derin bütünlük + Firebase Firestore 100 MB önbellek + App Check (Play Integrity)
        //    tamamı arka plan iş parçacığında (Dispatchers.IO) ilk kareden önce başlatılır (ana iş parçacığında 0 ms donma!)
        appScope.launch(Dispatchers.Default) {
            val deepIntegrity = AppIntegrityGuard.evaluateInstall(this@BugundeDoydukApp, forceRecheck = true)
            if (!deepIntegrity.isAuthentic) {
                isIntegrityLocked = true
                runCatching { WorkManager.getInstance(this@BugundeDoydukApp).cancelAllWork() }
            }
        }

        appScope.launch(Dispatchers.IO) {
            // Firestore kalıcı 100 MB disk önbelleğini ilk bulut sorgusundan önce arka planda ayarla
            FirebaseBootstrap.configureIfAvailable(this@BugundeDoydukApp)
            // Firebase App Check (Play Integrity): İstemci bütünlüğünü Google donanım imzasıyla doğrular
            runCatching {
                if (FirebaseApp.getApps(this@BugundeDoydukApp).isNotEmpty()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    )
                }
            }
            // Küresel ekran görüntüsü/video iznini Firestore'dan (app_config/security) arka planda canlı dinle
            container.themePreferenceManager.startObservingGlobalScreenshotPolicy()

            // İlk açılışta marka logosu ve ilk 8 tarif kapağını arka planda ön-ısıt (Keşfet 0 ms takılma)
            RecipePhotoHelper.warmUpDrawables(
                this@BugundeDoydukApp,
                listOf(
                    R.drawable.recipe_seed_01,
                    R.drawable.recipe_seed_02,
                    R.drawable.recipe_seed_42,
                    R.drawable.recipe_seed_49,
                    R.drawable.recipe_seed_50,
                    R.drawable.recipe_seed_57,
                    R.drawable.recipe_seed_58,
                    R.drawable.recipe_seed_59
                )
            )
            // Kalıntı geçici kamera dosyalarını açılışta temizle
            RecipePhotoHelper.purgeTempCameraFiles(this@BugundeDoydukApp)
            // Arka planda 6 saatte bir (internet bağlıyken) otomatik 20 süpermarket fiyat güncellemesi
            PriceSyncWorker.schedule(this@BugundeDoydukApp)
            container.recipeRepository.ensureSeeded()
            // Açılışta gelen fiyat güncellemelerini otomatik kontrol et (ETag destekli)
            container.recipeRepository.autoSyncMarketPricesIfStale()
            // Firebase aktifse ve internet varsa topluluk tariflerini arka planda ön-ısıt
            if (container.recipeRepository.isCommunityConfigured && container.connectivityObserver.isCurrentlyOnline()) {
                container.recipeRepository.refreshCommunityRecipes()
            }
        }

        // İnternet yeniden geldiğinde otomatik fiyat (anlık ETag kontrolü) ve topluluk tarif kontrolü
        appScope.launch {
            var wasOffline = false
            container.connectivityObserver.isOnline
                .distinctUntilChanged()
                .collect { online ->
                    if (!online) {
                        wasOffline = true
                    } else {
                        val maxAge = if (wasOffline) 0L else com.erencakir.bugundedoyduk.data.price.PriceSource.DEFAULT_AUTO_SYNC_INTERVAL_MS
                        wasOffline = false
                        container.recipeRepository.autoSyncMarketPricesIfStale(maxAgeMs = maxAge)
                        if (container.recipeRepository.isCommunityConfigured) {
                            container.recipeRepository.refreshCommunityRecipes()
                        }
                    }
                }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        RecipePhotoHelper.onTrimMemory(level)
    }

    @Suppress("DEPRECATION")
    @Deprecated("Deprecated in Java")
    override fun onLowMemory() {
        super.onLowMemory()
        RecipePhotoHelper.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
    }
}
