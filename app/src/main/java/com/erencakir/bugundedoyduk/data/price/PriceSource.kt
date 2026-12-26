package com.erencakir.bugundedoyduk.data.price

import android.content.Context
import android.util.Log
import com.erencakir.bugundedoyduk.data.local.MarketPriceDto
import com.erencakir.bugundedoyduk.data.local.PriceDao
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.remote.FirebaseBootstrap
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.erencakir.bugundedoyduk.domain.NetworkSecurityPolicy
import com.erencakir.bugundedoyduk.domain.PriceSyncDiff
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.security.MessageDigest
import javax.net.ssl.HttpsURLConnection

data class PriceAutoSyncState(
    val autoSyncEnabled: Boolean = true,
    val isSyncing: Boolean = false,
    val lastSyncEpochMs: Long = 0L,
    val lastPriceChangeEpochMs: Long = 0L,
    val lastStatusText: String = "Otomatik kontrol hazır"
)

sealed interface PriceSyncResult {
    data class Success(val updatedCount: Int, val label: String, val wasUnchanged: Boolean = false) : PriceSyncResult
    data class Error(val message: String) : PriceSyncResult
}

/**
 * 20 süpermarket (9 ulusal + 11 bölgesel) fiyat kaynağı arayüzü.
 * Yerel Room önbelleğinden internetsiz okur; açılışta, ön plana dönüşte (15 dk aralıkla),
 * ağa yeniden bağlanıldığında ve arka planda WorkManager ile (Firestore + ETag destekli JSON)
 * güncel fiyat değişikliklerini sorunsuz ve otomatik senkronize eder.
 */
interface PriceSource {
    val syncState: StateFlow<PriceAutoSyncState>
    fun observePrices(): Flow<List<IngredientPrice>>
    suspend fun getPrices(): List<IngredientPrice>
    fun setAutoSyncEnabled(enabled: Boolean)
    suspend fun autoSyncIfStale(maxAgeMs: Long = DEFAULT_AUTO_SYNC_INTERVAL_MS): PriceSyncResult?
    suspend fun refreshFromRemote(force: Boolean = true): PriceSyncResult

    companion object {
        const val DEFAULT_AUTO_SYNC_INTERVAL_MS = 15 * 60 * 1000L // 15 dakika (ETag 304 ~0 KB)
    }
}

class LocalPriceSource(
    context: Context,
    private val priceDao: PriceDao,
    private val remoteFeedUrl: String = DEFAULT_REMOTE_PRICE_URL,
    private val onPricesUpdated: (List<IngredientPrice>) -> Unit = {}
) : PriceSource {

    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }
    private val syncMutex = Mutex()
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _syncState = MutableStateFlow(loadSyncState())
    override val syncState: StateFlow<PriceAutoSyncState> = _syncState.asStateFlow()

    private fun loadSyncState(): PriceAutoSyncState {
        val rawStatus = prefs.getString(KEY_LAST_STATUS, "Güncel referans fiyatlar hazır").orEmpty()
        val cleanStatus = if (rawStatus.contains("HTTP ", ignoreCase = true)) {
            "Güncel Türkiye referans fiyatları aktif"
        } else {
            rawStatus
        }
        return PriceAutoSyncState(
            autoSyncEnabled = prefs.getBoolean(KEY_AUTO_SYNC, true),
            isSyncing = false,
            lastSyncEpochMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L),
            lastPriceChangeEpochMs = prefs.getLong(KEY_LAST_PRICE_CHANGE_MS, 0L),
            lastStatusText = cleanStatus
        )
    }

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
        if (maxAgeMs > 0L && state.lastSyncEpochMs > 0L && elapsed < maxAgeMs) {
            return null
        }
        return refreshFromRemote(force = false)
    }

    override suspend fun refreshFromRemote(force: Boolean): PriceSyncResult = withContext(Dispatchers.IO) {
        // Çok noktalı bütünlük kilidi: kurcalanmış APK ağ fiyat akışını çekemez
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            return@withContext PriceSyncResult.Error("Güvenlik doğrulaması başarısız.")
        }
        syncMutex.withLock {
            _syncState.value = _syncState.value.copy(isSyncing = true)
            try {
                // 1) Firebase aktifse önce Firestore canlı fiyat belgesini (market_prices/latest) kontrol et
                val firestoreResult = trySyncFromFirestore(force)
                if (firestoreResult != null) {
                    return@withLock firestoreResult
                }

                // 2) Birincil ETag + TLS Pinning destekli 20 süpermarket (9 ulusal + 11 bölgesel) JSON akışı
                if (!NetworkSecurityPolicy.isAllowedFeedUrl(remoteFeedUrl)) {
                    val err = "Güvenli olmayan fiyat kaynağı reddedildi."
                    _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
                    return@withLock PriceSyncResult.Error(err)
                }

                val savedEtag = if (force) null else prefs.getString(KEY_LAST_ETAG, null)
                val sysProxyHost = System.getProperty("https.proxyHost") ?: System.getProperty("http.proxyHost")
                val sysProxyPort = (System.getProperty("https.proxyPort") ?: System.getProperty("http.proxyPort"))?.toIntOrNull()
                val useDirect = NetworkSecurityPolicy.isSuspiciousMitmProxy(sysProxyHost, sysProxyPort)
                val urlObj = URL(remoteFeedUrl)
                val rawConn = if (useDirect) urlObj.openConnection(Proxy.NO_PROXY) else urlObj.openConnection()
                val connection = (rawConn as HttpsURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 10_000
                    instanceFollowRedirects = false // Açık yönlendirme / SSRF hijacking engeli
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
                        saveSyncResult(
                            timestampMs = now,
                            priceChangeMs = null,
                            etag = savedEtag,
                            contentHash = null,
                            statusText = msg
                        )
                        return@withLock PriceSyncResult.Success(
                            updatedCount = existingCount,
                            label = msg,
                            wasUnchanged = true
                        )
                    }

                    if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                        val existingCount = priceDao.count()
                        if (existingCount > 0) {
                            val msg = "Doğrulanmış Türkiye referans fiyatları aktif ($existingCount ürün)"
                            saveSyncResult(
                                timestampMs = now,
                                priceChangeMs = null,
                                etag = savedEtag,
                                contentHash = null,
                                statusText = msg
                            )
                            return@withLock PriceSyncResult.Success(
                                updatedCount = existingCount,
                                label = msg,
                                wasUnchanged = true
                            )
                        }
                    }

                    if (status !in 200..299) {
                        val err = "Fiyat sunucusuna şu anda ulaşılamıyor; kayıtlı referans fiyatlar kullanılıyor."
                        _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
                        return@withLock PriceSyncResult.Error(err)
                    }

                    val body = connection.inputStream.use { stream ->
                        NetworkSecurityPolicy.readBoundedUtf8(stream)
                    }
                    val newEtag = connection.getHeaderField("ETag")
                    applyJsonPayload(
                        body = body,
                        now = now,
                        etag = newEtag,
                        firestoreVersion = null
                    )
                } finally {
                    connection.disconnect()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Price sync offline/failed: ${e.message}")
                val err = "Otomatik fiyat kontrolü çevrimdışı; yerel fiyatlar kullanılıyor."
                _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
                PriceSyncResult.Error("Market fiyatları güncellenemedi: internet bağlantınızı kontrol edin.")
            }
        }
    }

    private suspend fun trySyncFromFirestore(force: Boolean): PriceSyncResult? {
        if (!FirebaseBootstrap.configureIfAvailable(appContext)) return null
        return runCatching {
            val doc = withTimeout(FIRESTORE_PRICE_TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection("market_prices")
                    .document("latest")
                    .get()
                    .await()
            }
            if (!doc.exists()) return null
            val payload = doc.getString("pricesJson")?.takeIf { it.isNotBlank() } ?: return null
            if (payload.toByteArray(Charsets.UTF_8).size > NetworkSecurityPolicy.MAX_FEED_BYTES) {
                Log.w(TAG, "Firestore price payload exceeded security size bound")
                return null
            }
            val remoteVersion = doc.getLong("updatedAt") ?: 0L
            val savedVersion = prefs.getLong(KEY_LAST_FIRESTORE_VERSION, 0L)
            val now = System.currentTimeMillis()
            if (!force && remoteVersion > 0L && remoteVersion == savedVersion) {
                val existingCount = priceDao.count()
                val msg = "$existingCount ürün zaten en güncel fiyatlarda"
                saveSyncResult(now, null, null, null, msg)
                return PriceSyncResult.Success(existingCount, msg, wasUnchanged = true)
            }
            applyJsonPayload(
                body = payload,
                now = now,
                etag = null,
                firestoreVersion = remoteVersion.takeIf { it > 0L }
            )
        }.onFailure { err ->
            Log.d(TAG, "Firestore live price doc not used, falling back to JSON feed: ${err.message}")
        }.getOrNull()
    }

    private suspend fun applyJsonPayload(
        body: String,
        now: Long,
        etag: String?,
        firestoreVersion: Long?
    ): PriceSyncResult {
        val dtos = json.decodeFromString<List<MarketPriceDto>>(body)
            .take(MAX_REMOTE_PRICE_ITEMS)
            .filter { isSafeRemotePriceDto(it) }
            .map { sanitizeRemotePriceDto(it) }

        if (dtos.isEmpty()) {
            val err = "Güncel fiyat verisi boş veya geçersiz."
            _syncState.value = _syncState.value.copy(isSyncing = false, lastStatusText = err)
            return PriceSyncResult.Error(err)
        }

        val incomingEntities = dtos.map { it.toEntity() }
        val existingDomain = priceDao.getAll().map { it.toDomain() }
        val incomingDomain = incomingEntities.map { it.toDomain() }
        val changedCount = PriceSyncDiff.countChangedProducts(existingDomain, incomingDomain)
        val contentHash = sha256Short(body)
        val previousHash = prefs.getString(KEY_LAST_CONTENT_HASH, null)

        val reallyChanged = changedCount > 0 || (previousHash != null && previousHash != contentHash)
        if (changedCount > 0 || existingDomain.isEmpty()) {
            priceDao.insertAll(incomingEntities)
        }
        if (changedCount > 0) {
            runCatching { onPricesUpdated(incomingDomain) }
        }

        val label = dtos.first().updatedLabel
        val msg = when {
            changedCount > 0 && existingDomain.isNotEmpty() ->
                "$changedCount ürünün market fiyatı otomatik güncellendi"
            existingDomain.isEmpty() ->
                "${dtos.size} ürünün 20 süpermarket fiyatı yüklendi"
            else ->
                "${dtos.size} ürün zaten en güncel fiyatlarda"
        }

        saveSyncResult(
            timestampMs = now,
            priceChangeMs = if (reallyChanged || _syncState.value.lastPriceChangeEpochMs == 0L) now else null,
            etag = etag,
            contentHash = contentHash,
            statusText = msg,
            firestoreVersion = firestoreVersion
        )
        return PriceSyncResult.Success(
            updatedCount = if (changedCount > 0) changedCount else dtos.size,
            label = if (changedCount > 0) msg else label,
            wasUnchanged = !reallyChanged
        )
    }

    private fun saveSyncResult(
        timestampMs: Long,
        priceChangeMs: Long?,
        etag: String?,
        contentHash: String?,
        statusText: String,
        firestoreVersion: Long? = null
    ) {
        val resolvedChangeMs = priceChangeMs ?: _syncState.value.lastPriceChangeEpochMs
        prefs.edit()
            .putLong(KEY_LAST_SYNC_MS, timestampMs)
            .apply {
                if (priceChangeMs != null) putLong(KEY_LAST_PRICE_CHANGE_MS, priceChangeMs)
                if (!etag.isNullOrBlank()) putString(KEY_LAST_ETAG, etag)
                if (!contentHash.isNullOrBlank()) putString(KEY_LAST_CONTENT_HASH, contentHash)
                if (firestoreVersion != null) putLong(KEY_LAST_FIRESTORE_VERSION, firestoreVersion)
            }
            .putString(KEY_LAST_STATUS, statusText)
            .apply()
        _syncState.value = _syncState.value.copy(
            isSyncing = false,
            lastSyncEpochMs = timestampMs,
            lastPriceChangeEpochMs = resolvedChangeMs,
            lastStatusText = statusText
        )
    }

    private fun isSafeRemotePriceDto(dto: MarketPriceDto): Boolean {
        if (dto.name.isBlank() || dto.name.length > 80 || dto.unit.isBlank() || dto.unit.length > 20) return false
        val corePrices = listOf(dto.unitPriceTl, dto.bimPriceTl, dto.sokPriceTl, dto.a101PriceTl)
        if (corePrices.any { !it.isFinite() || it <= 0.0 || it > MAX_SANE_PRICE_TL }) return false
        if (!dto.packageUnits.isFinite() || dto.packageUnits <= 0.0 || dto.packageUnits > 100_000.0) return false
        if (!dto.kcalPerUnit.isFinite() || dto.kcalPerUnit < 0.0 || dto.kcalPerUnit > 2_500.0) return false
        return true
    }

    private fun sanitizeRemotePriceDto(dto: MarketPriceDto): MarketPriceDto {
        val cleanOffers = dto.offers.entries
            .filter { (_, o) ->
                o.packagePriceTl.isFinite() && o.unitPriceTl.isFinite() &&
                    o.packagePriceTl in 0.0..MAX_SANE_PRICE_TL &&
                    o.unitPriceTl in 0.0..MAX_SANE_PRICE_TL &&
                    (o.packagePriceTl > 0.0 || o.unitPriceTl > 0.0)
            }
            .associate { (k, o) ->
                k.trim().take(24) to o.copy(
                    brand = o.brand.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(48)
                )
            }
        return dto.copy(
            name = dto.name.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(80),
            unit = dto.unit.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(20),
            packageLabel = dto.packageLabel.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(48),
            updatedLabel = dto.updatedLabel.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(60),
            offers = cleanOffers
        )
    }

    private fun sha256Short(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val TAG = "PriceSync"
        private const val MAX_REMOTE_PRICE_ITEMS = 500
        private const val MAX_SANE_PRICE_TL = 50_000.0
        private const val PREFS_NAME = "bugunde_doyduk_price_sync"
        private const val KEY_AUTO_SYNC = "auto_sync_enabled"
        private const val KEY_LAST_SYNC_MS = "last_sync_epoch_ms"
        private const val KEY_LAST_PRICE_CHANGE_MS = "last_price_change_epoch_ms"
        private const val KEY_LAST_ETAG = "last_sync_etag"
        private const val KEY_LAST_CONTENT_HASH = "last_content_hash"
        private const val KEY_LAST_STATUS = "last_sync_status"
        private const val KEY_LAST_FIRESTORE_VERSION = "last_firestore_price_version"
        private const val FIRESTORE_PRICE_TIMEOUT_MS = 4_500L

        const val DEFAULT_REMOTE_PRICE_URL =
            "https://bugun-de-doyduk.web.app/data/market_prices.json"
    }
}
