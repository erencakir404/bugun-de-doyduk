package com.erencakir.bugundedoyduk

import android.app.Application
import com.erencakir.bugundedoyduk.data.price.PriceSyncWorker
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
        container = AppContainer(this)

        appScope.launch {
            // Arka planda 6 saatte bir (internet bağlıyken) otomatik 7 market fiyat güncellemesi
            PriceSyncWorker.schedule(this@BugundeDoydukApp)
            container.recipeRepository.ensureSeeded()
            // Açılışta gelen fiyat güncellemelerini otomatik kontrol et (ETag destekli)
            container.recipeRepository.autoSyncMarketPricesIfStale()
        }

        // İnternet yeniden geldiğinde otomatik fiyat kontrolü
        appScope.launch {
            container.connectivityObserver.isOnline
                .distinctUntilChanged()
                .collect { online ->
                    if (online) {
                        container.recipeRepository.autoSyncMarketPricesIfStale()
                    }
                }
        }
    }
}
