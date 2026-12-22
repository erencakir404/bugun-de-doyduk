package com.erencakir.bugundedoyduk.data.price

import android.content.Context
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import com.erencakir.bugundedoyduk.data.model.MarketOption
import com.erencakir.bugundedoyduk.domain.PriceAlertEngine
import com.erencakir.bugundedoyduk.domain.PriceDropEvent
import com.erencakir.bugundedoyduk.domain.ShelfPriceReport
import com.erencakir.bugundedoyduk.domain.TurkishText
import com.erencakir.bugundedoyduk.domain.WatchedProductAlert
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

/**
 * Kullanıcının fiyat alarmı kurduğu favori ürünleri saklar ve WorkManager / manuel
 * fiyat senkronizasyonunda düşüş yakalandığında yerel bildirim tetikler.
 */
class PriceAlertRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val json = Json { ignoreUnknownKeys = true }

    private val _watchedProducts = MutableStateFlow(loadPersisted())
    val watchedProducts: StateFlow<List<WatchedProductAlert>> = _watchedProducts.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _shelfPriceReports = MutableStateFlow(loadShelfReports())
    val shelfPriceReports: StateFlow<List<ShelfPriceReport>> = _shelfPriceReports.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply()
    }

    fun submitShelfPriceReport(
        productName: String,
        marketLabel: String,
        city: String,
        reportedPriceTl: Double
    ): String {
        val cleanProduct = productName.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(80)
        if (cleanProduct.length < 2) return "Lütfen geçerli bir ürün adı girin."
        if (!reportedPriceTl.isFinite() || reportedPriceTl <= 0.5 || reportedPriceTl > 10_000.0) {
            return "Lütfen gerçekçi bir raf fiyatı (₺) girin."
        }
        val report = ShelfPriceReport(
            id = "spr_${System.currentTimeMillis()}",
            productName = cleanProduct,
            marketLabel = marketLabel.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(40),
            city = city.replace(Regex("[\\r\\n\\u0000-\\u001F]"), " ").trim().take(40),
            reportedPriceTl = ((reportedPriceTl * 100.0).roundToInt() / 100.0),
            status = "PENDING",
            createdAt = System.currentTimeMillis()
        )
        saveShelfReports(listOf(report) + _shelfPriceReports.value)
        return "✓ Raf fiyatı bildirildi (${report.marketLabel} • ${TurkishText.formatTl(report.reportedPriceTl)}). Yönetici onayıyla güncellenecek!"
    }

    fun reviewShelfPriceReport(reportId: String, approve: Boolean): String {
        val updated = _shelfPriceReports.value.map { r ->
            if (r.id == reportId) r.copy(status = if (approve) "APPROVED" else "REJECTED") else r
        }
        saveShelfReports(updated)
        return if (approve) "✓ Raf fiyatı onaylandı ve kampanya listesine işlendi." else "Fiyat bildirimi reddedildi."
    }

    fun isWatched(productName: String): Boolean {
        val key = TurkishText.foldForSearch(productName)
        return _watchedProducts.value.any { it.normalizedKey == key }
    }

    /**
     * Ürünü fiyat takibine ekler veya takipten çıkarır.
     * @return true ise yeni eklendi, false ise takipten çıkarıldı.
     */
    fun toggleWatch(price: IngredientPrice): Boolean {
        val key = TurkishText.foldForSearch(price.name)
        val current = _watchedProducts.value
        val exists = current.any { it.normalizedKey == key }
        val updated = if (exists) {
            current.filterNot { it.normalizedKey == key }
        } else {
            val (bestMarket, cheapestPkg, _) = PriceAlertEngine.cheapestPackageOffer(price)
            val entry = WatchedProductAlert(
                normalizedKey = key,
                productName = price.name,
                baselinePriceTl = cheapestPkg,
                baselineMarketName = bestMarket.label,
                createdAt = System.currentTimeMillis()
            )
            listOf(entry) + current
        }
        savePersisted(updated)
        return !exists
    }

    fun removeWatch(normalizedKey: String) {
        val updated = _watchedProducts.value.filterNot { it.normalizedKey == normalizedKey }
        savePersisted(updated)
    }

    /**
     * Yeni fiyat listesi geldiğinde takip edilen ürünlerdeki düşüşleri bulur,
     * Android bildirimi gönderir ve yeni taban fiyatı günceller.
     */
    fun evaluateAndNotify(latestPrices: List<IngredientPrice>): List<PriceDropEvent> {
        val watched = _watchedProducts.value
        if (watched.isEmpty() || latestPrices.isEmpty()) return emptyList()

        val drops = PriceAlertEngine.detectPriceDrops(watched, latestPrices)
        if (drops.isNotEmpty()) {
            if (_notificationsEnabled.value) {
                PriceDropNotifier.notifyPriceDrops(appContext, drops)
            }
            val dropMap = drops.associateBy { it.normalizedKey }
            val refreshed = watched.map { item ->
                val drop = dropMap[item.normalizedKey]
                if (drop != null) {
                    item.copy(
                        baselinePriceTl = drop.newPriceTl,
                        baselineMarketName = drop.cheapestMarket.label
                    )
                } else {
                    item
                }
            }
            savePersisted(refreshed)
        }
        return drops
    }

    /**
     * Bildirim kanalını ve fiyat alarmı deneyimini tek dokunuşla test etmek için
     * takip edilen ilk ürün (veya örnek ürün) üzerinden anlık simülasyon bildirimi gönderir.
     */
    fun triggerDemoDropNotification(latestPrices: List<IngredientPrice>): Pair<Boolean, String> {
        val watchedFirst = _watchedProducts.value.firstOrNull()
        val matchedPrice = if (watchedFirst != null) {
            latestPrices.firstOrNull { TurkishText.foldForSearch(it.name) == watchedFirst.normalizedKey }
        } else {
            latestPrices.firstOrNull()
        }

        val event = if (matchedPrice != null) {
            val (market, currentPkg, brand) = PriceAlertEngine.cheapestPackageOffer(matchedPrice)
            val simulatedOld = ((currentPkg * 1.15) * 100.0).roundToInt() / 100.0
            val dropTl = ((simulatedOld - currentPkg) * 100.0).roundToInt() / 100.0
            PriceDropEvent(
                normalizedKey = TurkishText.foldForSearch(matchedPrice.name),
                productName = matchedPrice.name,
                oldPriceTl = simulatedOld,
                newPriceTl = currentPkg,
                cheapestMarket = market,
                brand = brand,
                dropTl = dropTl,
                dropPercent = 13
            )
        } else {
            PriceDropEvent(
                normalizedKey = "yumurta",
                productName = "Yumurta (15'li)",
                oldPriceTl = 89.0,
                newPriceTl = 76.5,
                cheapestMarket = MarketOption.BIM,
                brand = "BiliBili",
                dropTl = 12.5,
                dropPercent = 14
            )
        }

        if (!_notificationsEnabled.value) {
            return false to "İndirim bildirimleri kapalı. Bildirim almak için üstteki anahtarı aç."
        }
        val sent = PriceDropNotifier.notifyPriceDrops(appContext, listOf(event))
        val msg = if (sent) {
            "Test bildirimi gönderildi: ${event.productName} (${event.cheapestMarket.label} -${TurkishText.formatTl(event.dropTl)})"
        } else {
            "Bildirim izni kapalı; bildirim almak için izin verin."
        }
        return sent to msg
    }

    private fun loadPersisted(): List<WatchedProductAlert> {
        val raw = prefs.getString(KEY_WATCHED_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<WatchedProductAlert>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun savePersisted(items: List<WatchedProductAlert>) {
        _watchedProducts.value = items
        prefs.edit().putString(KEY_WATCHED_JSON, json.encodeToString(items)).apply()
    }

    private fun loadShelfReports(): List<ShelfPriceReport> {
        val raw = prefs.getString(KEY_SHELF_REPORTS_JSON, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<ShelfPriceReport>>(raw) }
            .getOrDefault(emptyList())
    }

    private fun saveShelfReports(items: List<ShelfPriceReport>) {
        val trimmed = items.take(40)
        _shelfPriceReports.value = trimmed
        prefs.edit().putString(KEY_SHELF_REPORTS_JSON, json.encodeToString(trimmed)).apply()
    }

    companion object {
        private const val PREFS_NAME = "bdd_price_alerts"
        private const val KEY_WATCHED_JSON = "watched_products_json"
        private const val KEY_NOTIFICATIONS_ENABLED = "campaign_notifications_enabled"
        private const val KEY_SHELF_REPORTS_JSON = "shelf_price_reports_json"
    }
}
