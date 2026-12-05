package com.erencakir.bugundedoyduk.data.price

import com.erencakir.bugundedoyduk.data.local.MarketPriceDto
import com.erencakir.bugundedoyduk.data.local.PriceDao
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.local.toEntity
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL

sealed interface PriceSyncResult {
    data class Success(val updatedCount: Int, val label: String) : PriceSyncResult
    data class Error(val message: String) : PriceSyncResult
}

/**
 * Genişletilebilir market fiyat kaynağı arayüzü.
 * Yerel Room önbelleğinden internetsiz okur; çevrimiçi olunduğunda
 * GitHub'da barındırılan güncel BİM/ŞOK/A101 fiyat JSON'u ile eşitlenebilir.
 */
interface PriceSource {
    fun observePrices(): Flow<List<IngredientPrice>>
    suspend fun getPrices(): List<IngredientPrice>
    suspend fun refreshFromRemote(): PriceSyncResult
}

class LocalPriceSource(
    private val priceDao: PriceDao,
    private val remoteFeedUrl: String = DEFAULT_REMOTE_PRICE_URL
) : PriceSource {

    private val json = Json { ignoreUnknownKeys = true }

    override fun observePrices(): Flow<List<IngredientPrice>> =
        priceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getPrices(): List<IngredientPrice> =
        priceDao.getAll().map { it.toDomain() }

    override suspend fun refreshFromRemote(): PriceSyncResult = withContext(Dispatchers.IO) {
        try {
            val connection = (URL(remoteFeedUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/json")
            }
            try {
                val status = connection.responseCode
                if (status !in 200..299) {
                    return@withContext PriceSyncResult.Error("Fiyat sunucusu yanıt vermedi (HTTP $status).")
                }
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val dtos = json.decodeFromString<List<MarketPriceDto>>(body)
                    .filter { it.name.isNotBlank() && it.bimPriceTl > 0.0 && it.sokPriceTl > 0.0 && it.a101PriceTl > 0.0 }

                if (dtos.isEmpty()) {
                    return@withContext PriceSyncResult.Error("Güncel fiyat verisi boş veya geçersiz.")
                }

                priceDao.insertAll(dtos.map { it.toEntity() })
                val label = dtos.first().updatedLabel
                PriceSyncResult.Success(updatedCount = dtos.size, label = label)
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            PriceSyncResult.Error("Market fiyatları güncellenemedi: internet bağlantınızı kontrol edin.")
        }
    }

    companion object {
        const val DEFAULT_REMOTE_PRICE_URL =
            "https://raw.githubusercontent.com/erencakir404/bugun-de-doyduk/main/data/market_prices.json"
    }
}
