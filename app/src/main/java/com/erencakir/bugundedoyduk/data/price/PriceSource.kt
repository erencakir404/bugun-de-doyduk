package com.erencakir.bugundedoyduk.data.price

import com.erencakir.bugundedoyduk.data.local.PriceDao
import com.erencakir.bugundedoyduk.data.local.toDomain
import com.erencakir.bugundedoyduk.data.model.IngredientPrice
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Genişletilebilir market fiyat kaynağı arayüzü.
 * Şimdilik yerel tahmini tablo (LocalPriceSource) kullanılır;
 * ileride harici JSON veya resmi fiyat API'si üst katmanları değiştirmeden bağlanabilir.
 */
interface PriceSource {
    fun observePrices(): Flow<List<IngredientPrice>>
    suspend fun getPrices(): List<IngredientPrice>
}

class LocalPriceSource(
    private val priceDao: PriceDao
) : PriceSource {
    override fun observePrices(): Flow<List<IngredientPrice>> =
        priceDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getPrices(): List<IngredientPrice> =
        priceDao.getAll().map { it.toDomain() }
}
