package com.erencakir.bugundedoyduk.data.price

import android.content.Context
import com.erencakir.bugundedoyduk.data.local.MarketPriceDto
import com.erencakir.bugundedoyduk.data.local.PriceDao
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

data class PriceAutoSyncState(
    val autoSyncEnabled: Boolean = true,
    val isSyncing: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastStatusText: String = "Henüz kontrol edilmedi"
)

sealed interface PriceSyncResult {
    data class Success(val updatedCount: Int, val label: String, val wasUnchanged: Boolean = false) : PriceSyncResult
    data class Error(val message: String) : PriceSyncResult
}

/**
 * 7 süpermarket fiyat kaynağı arayüzü.
 * Yerel Room önbelleğinden internetsiz okur; açılışta, ağa yeniden bağlanıldığında ve
 * arka planda WorkManager ile (ETag destekli) güncel fiyat değişikliklerini otomatik çeker.
 */
interface PriceSource {
    val syncState: StateFlow<PriceAutoSyncState>
    fun observePrices(): Flow<List<IngredientPrice>>
    suspend fun getPrices(): List<IngredientPrice>
    fun setAutoSyncEnabled(enabled: Boolean)
    suspend fun autoSyncIfStale(maxAgeMs: Long = DEFAULT_AUTO_SYNC_INTERVAL_MS): PriceSyncResult?
    suspend fun refreshFromRemote(force: Boolean = true): PriceSyncResult

    companion object {
        const val DEFAULT_AUTO_SYNC_INTERVAL_MS = 3 * 60 * 60 * 1000L // 3 saat
    }
}

class LocalPriceSource(
    context: Context,
    private val priceDao: PriceDao,
    private val remoteFeedUrl: String = DEFAULT_REMOTE_PRICE_URL
) : PriceSource {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }
    private val syncMutex = Mutex()
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _syncState = MutableStateFlow(loadSyncState())
    override val syncState: StateFlow<PriceAutoSyncState> = _syncState.asStateFlow()

    private fun loadSyncState(): PriceAutoSyncState = PriceAutoSyncState(
        autoSyncEnabled = prefs.getBoolean(KEY_AUTO_SYNC, true),
        isSyncing = false,
        lastSyncEpochMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L),
        lastStatusText = prefs.getString(KEY_LAST_STATUS, "Otomatik kontrol hazır").orEmpty()
    )

    override fun observePrices(): Flow<List<IngredientPrice>> =
        priceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getPrices(): List<IngredientPrice> =
        priceDao.getAll().map { it.toDomain() }

    override fun setAutoSyncEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply()
        _syncState.value = _syncState.value.copy(autoSyncEnabled = enabled)
    }

    override suspend fun autoSyncIfStale(maxAgeMs: Long): PriceSyncResult? {
        val state = _syncState.value
        if (!state.autoSyncEnabled) return null
        val elapsed = System.currentTimeMillis() - state.lastSyncEpochMs
        if (state.lastSyncEpochMs > 0L && elapsed < maxAgeMs) {
            return null
        }
        return refreshFromRemote(force = false)
    }

    override suspend fun refreshFromRemote(force: Boolean): PriceSyncResult = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            _syncState.value = _syncState.value.copy(isSyncing = true)
            try {
                val savedEtag = if (force) null else prefs.getString(KEY_LAST_ETAG, null)
                val connection = (URL(remoteFeedUrl).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    if (!savedEtag.isNullOrBlank()) {
                        setRequestProperty("If-None-Match", savedEtag)
                    }
                }
                try {
                    val status = connection.responseCode
                    val now = System.currentTimeMillis()

                    if (status == HttpURLConnection.HTTP_NOT_MODIFIED) {
                        val existingCount = priceDao.count()
                        val msg = "$existingCount ürün zaten en güncel fiyatlarda"
                        saveSyncResult(now, savedEtag, msg)
                        return@withLock PriceSyncResult.Success(
                            updatedCount = existingCount,
                            label = msg,
                            wasUnchanged = true
                        )
                    }

                    if (status !in 200..299) {
                        val err = "Fiyat sunucusu yanıt vermedi (HTTP $status)."
                        _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
                        return@withLock PriceSyncResult.Error(err)
                    }

                    val body = connection.inputStream.bufferedReader().use { it.readText() }
                    val dtos = json.decodeFromString<List<MarketPriceDto>>(body)
                        .filter { it.name.isNotBlank() && it.bimPriceTl > 0.0 && it.sokPriceTl > 0.0 && it.a101PriceTl > 0.0 }

                    if (dtos.isEmpty()) {
                        val err = "Güncel fiyat verisi boş veya geçersiz."
                        _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
                        return@withLock PriceSyncResult.Error(err)
                    }

                    priceDao.insertAll(dtos.map { it.toEntity() })
                    val newEtag = connection.getHeaderField("ETag")
                    val label = dtos.first().updatedLabel
                    val msg = "${dtos.size} ürünün 7 süpermarket fiyatı güncellendi"
                    saveSyncResult(now, newEtag, msg)
                    PriceSyncResult.Success(updatedCount = dtos.size, label = label, wasUnchanged = false)
                } finally {
                    connection.disconnect()
                }
            } catch (_: Exception) {
                val err = "Otomatik fiyat kontrolü çevrimdışı; yerel fiyatlar kullanılıyor."
                _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
                PriceSyncResult.Error("Market fiyatları güncellenemedi: internet bağlantınızı kontrol edin.")
            }
        }
    }

    private fun saveSyncResult(timestampMs: Long, etag: String?, statusText: String) {
        prefs.edit()
            .putLong(KEY_LAST_SYNC_MS, timestampMs)
            .apply {
                if (!etag.isNullOrBlank()) putString(KEY_LAST_ETAG, etag)
            }
            .putString(KEY_LAST_STATUS, statusText)
            .apply()
        _syncState.value = _syncState.value.copy(
            isSyncing = false,
            lastSyncEpochMs = timestampMs,
            lastStatusText = statusText
        )
    }

    companion object {
        private const val PREFS_NAME = "bugunde_doyduk_price_sync"
        private const val KEY_AUTO_SYNC = "auto_sync_enabled"
        private const val KEY_LAST_SYNC_MS = "last_sync_epoch_ms"
        private const val KEY_LAST_ETAG = "last_sync_etag"
        private const val KEY_LAST_STATUS = "last_sync_status"

        const val DEFAULT_REMOTE_PRICE_URL =
            "https://raw.githubusercontent.com/erencakir404/bugun-de-doyduk/main/data/market_prices.json"
    }
}
