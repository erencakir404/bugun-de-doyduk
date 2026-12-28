package com.erencakir.bugundedoyduk.data.price

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.erencakir.bugundedoyduk.BugundeDoydukApp
import com.erencakir.bugundedoyduk.data.remote.AppUpdateNotifier
import java.util.concurrent.TimeUnit

/**
 * Arka planda 6 saatte bir (yalnızca internet bağlıyken) 20 süpermarketin (9 ulusal + 11 bölgesel)
 * güncel fiyatlarını ve markalarını otomatik olarak senkronize eder.
 */
class PriceSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BugundeDoydukApp ?: return Result.success()
        // Arka planda yeni uygulama sürümü yayınlanmışsa kullanıcıya tek seferlik güncelleme bildirimi gönder
        runCatching { AppUpdateNotifier.checkRemoteReleaseAndNotify(applicationContext) }
        val priceSource = app.container.priceSource
        if (!priceSource.syncState.value.autoSyncEnabled) {
            return Result.success()
        }
        return when (priceSource.refreshFromRemote(force = false)) {
            is PriceSyncResult.Success -> Result.success()
            is PriceSyncResult.Error -> Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "bugunde_doyduk_auto_price_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<PriceSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(
                    UNIQUE_WORK_NAME,
                    ExistingPeriodicWorkPolicy.UPDATE,
                    request
                )
        }
    }
}
