package com.erencakir.bugundedoyduk.data.remote

import android.content.Context
import android.util.Base64
import com.erencakir.bugundedoyduk.data.security.DeviceKeystoreVault
import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.nio.charset.StandardCharsets

/**
 * Ticari IP & Sunucu Yönetimli Anahtar Köprüsü (`v0.19.0`).
 *
 * - Yalnızca Google Play Integrity (App Check) doğrulamasından geçen orijinal kurulumlar
 *   `europe-west3` Cloud Functions v2 üzerinden 24 saatlik sunucu kasa oturum anahtarını
 *   (`requestVaultKey`) alabilir.
 * - Alınan anahtar RAM'de tutulmaz; anında donanım `AndroidKeyStore` (StrongBox/TEE) V2
 *   alan-ayrıştırmalı AAD ve donanım `HmacSHA256` bütünlük mührüyle cihaza kilitlenir.
 * - Ayrıca sunucu taraflı ticari sepet (`evaluateCommercialBasket`) ve günlük bütçe
 *   (`planCommercialDailyBudget`) motorlarına güvenli bağlantı sağlar; çevrimdışı modda
 *   uygulamanın yerel akışı 0 ms gecikmeyle kesintisiz devam eder.
 */
object ServerCommercialGuard {
    private const val FUNCTIONS_REGION = "europe-west3"
    private const val KEY_SEALED_SESSION = "bdd_server_vault_session_v1"
    private const val KEY_SEALED_EXPIRES = "bdd_server_vault_expires_v1"
    private const val KEY_SEALED_MAC = "bdd_server_vault_hmac_v1"
    private const val CALL_TIMEOUT_MS = 6_500L

    suspend fun refreshHardwareSealedVaultSessionIfNeeded(context: Context): Boolean {
        val appCtx = context.applicationContext
        if (!FirebaseBootstrap.configureIfAvailable(appCtx)) return false

        // Mevcut donanım mühürlü oturum hala geçerliyse ve HMAC sağlam ise ağ isteği harcama
        if (hasValidHardwareSealedSession(appCtx)) return true

        return runCatching {
            val result = withTimeout(CALL_TIMEOUT_MS) {
                FirebaseFunctions.getInstance(FUNCTIONS_REGION)
                    .getHttpsCallable("requestVaultKey")
                    .call(emptyMap<String, Any>())
                    .await()
            }
            val map = result.getData() as? Map<*, *> ?: return@runCatching false
            val sessionKey = (map["vaultSessionKey"] as? String)?.takeIf { it.length >= 24 } ?: return@runCatching false
            val expiresAt = (map["expiresAt"] as? Number)?.toLong() ?: return@runCatching false
            if (expiresAt <= System.currentTimeMillis()) return@runCatching false

            val savedKey = DeviceKeystoreVault.storeSealedSecret(appCtx, KEY_SEALED_SESSION, sessionKey)
            val savedExp = DeviceKeystoreVault.storeSealedSecret(appCtx, KEY_SEALED_EXPIRES, expiresAt.toString())
            val macBytes = DeviceKeystoreVault.computeDeviceHmac(
                domain = "SERVER_VAULT_SESSION",
                payload = "$sessionKey|$expiresAt".toByteArray(StandardCharsets.UTF_8)
            )
            val savedMac = if (macBytes != null) {
                val b64 = Base64.encodeToString(macBytes, Base64.NO_WRAP)
                macBytes.fill(0)
                DeviceKeystoreVault.storeSealedSecret(appCtx, KEY_SEALED_MAC, b64)
            } else false

            savedKey && savedExp && savedMac
        }.getOrDefault(false)
    }

    fun hasValidHardwareSealedSession(context: Context): Boolean {
        val appCtx = context.applicationContext
        val expRaw = DeviceKeystoreVault.readSealedSecret(appCtx, KEY_SEALED_EXPIRES)?.toLongOrNull() ?: return false
        if (expRaw <= System.currentTimeMillis() + 60_000L) return false
        val session = DeviceKeystoreVault.readSealedSecret(appCtx, KEY_SEALED_SESSION) ?: return false
        val macB64 = DeviceKeystoreVault.readSealedSecret(appCtx, KEY_SEALED_MAC) ?: return false
        val expectedMac = runCatching { Base64.decode(macB64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val payload = "$session|$expRaw".toByteArray(StandardCharsets.UTF_8)
        return try {
            DeviceKeystoreVault.verifyDeviceHmac("SERVER_VAULT_SESSION", payload, expectedMac)
        } finally {
            payload.fill(0)
            expectedMac.fill(0)
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun evaluateBasketOnServerOrNull(
        context: Context,
        itemsPayload: List<Map<String, Any>>,
        travelCostTl: Double
    ): Map<String, Any?>? {
        val appCtx = context.applicationContext
        if (!FirebaseBootstrap.configureIfAvailable(appCtx)) return null
        return runCatching {
            val res = withTimeout(CALL_TIMEOUT_MS) {
                FirebaseFunctions.getInstance(FUNCTIONS_REGION)
                    .getHttpsCallable("evaluateCommercialBasket")
                    .call(
                        mapOf(
                            "items" to itemsPayload,
                            "travelCostTl" to travelCostTl
                        )
                    )
                    .await()
            }
            res.getData() as? Map<String, Any?>
        }.getOrNull()
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun planDailyBudgetOnServerOrNull(
        context: Context,
        budgetTl: Double,
        slots: List<String>,
        candidates: List<Map<String, Any>>
    ): Map<String, Any?>? {
        val appCtx = context.applicationContext
        if (!FirebaseBootstrap.configureIfAvailable(appCtx)) return null
        return runCatching {
            val res = withTimeout(CALL_TIMEOUT_MS) {
                FirebaseFunctions.getInstance(FUNCTIONS_REGION)
                    .getHttpsCallable("planCommercialDailyBudget")
                    .call(
                        mapOf(
                            "budgetTl" to budgetTl,
                            "slots" to slots,
                            "candidates" to candidates
                        )
                    )
                    .await()
            }
            res.getData() as? Map<String, Any?>
        }.getOrNull()
    }
}
