package com.erencakir.bugundedoyduk

import android.app.Application
import com.erencakir.bugundedoyduk.data.price.PriceSyncWorker
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class BugundeDoydukApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Firestore kalıcı 100 MB disk önbelleğini ilk kullanımdan önce ayarla
        FirebaseBootstrap.configureIfAvailable(this)
        container = AppContainer(this)

        appScope.launch {
            // Arka planda 6 saatte bir (internet bağlıyken) otomatik 7 market fiyat güncellemesi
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
}
