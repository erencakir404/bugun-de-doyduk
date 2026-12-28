package com.erencakir.bugundedoyduk.data.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Donanım Destekli `AndroidKeyStore` (TEE / StrongBox) Cihaza Özel Şifreleme & Bütünlük Kasası.
 *
 * Ticari IP & Anahtar Yönetimi Korumaları:
 * - Şifreleme ve HMAC anahtarları APK içinde, kaynak kodda veya RAM'de ASLA tutulmaz;
 *   doğrudan Android donanım güvenlik modülünde (StrongBox HSM / TEE) üretilir ve dışarı aktarılamaz.
 * - V2 Alan-Ayrıştırmalı AAD (`BDD_HW_V2|<paket>|<anahtarAdı>`): Bir SharedPreferences anahtarından
 *   çalınan şifreli metin başka bir anahtarın yerine konulamaz (ciphertext-substitution engeli).
 * - Donanım destekli `HmacSHA256` (`bdd_hw_hmac_key_v1`) + sabit zamanlı `MessageDigest.isEqual`
 *   ile yerel önbellek ve fiyat akışlarının bütünlüğü doğrulanır.
 */
object DeviceKeystoreVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "bdd_hw_master_key_v1"
    private const val HMAC_KEY_ALIAS = "bdd_hw_hmac_key_v1"
    private const val PREFS_NAME = "bdd_hw_keystore_vault"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val HMAC_ALGO = "HmacSHA256"
    private const val GCM_TAG_BITS = 128
    private const val IV_LEN = 12

    @Volatile
    private var cachedHardwareKey: SecretKey? = null
    @Volatile
    private var cachedHmacKey: SecretKey? = null

    @Synchronized
    private fun getOrCreateHardwareKey(): SecretKey {
        cachedHardwareKey?.let { return it }
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) {
            cachedHardwareKey = existing
            return existing
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        fun buildSpec(useStrongBox: Boolean): KeyGenParameterSpec =
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .apply {
                    if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        setIsStrongBoxBacked(true)
                    }
                }
                .build()

        // Önce StrongBox HSM dene, donanım desteklemiyorsa standart TEE AndroidKeyStore'a düş
        val generated = runCatching {
            generator.init(buildSpec(useStrongBox = true))
            generator.generateKey()
        }.getOrElse {
            generator.init(buildSpec(useStrongBox = false))
            generator.generateKey()
        }
        cachedHardwareKey = generated
        return generated
    }

    @Synchronized
    private fun getOrCreateHmacKey(): SecretKey {
        cachedHmacKey?.let { return it }
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(HMAC_KEY_ALIAS, null) as? SecretKey
        if (existing != null) {
            cachedHmacKey = existing
            return existing
        }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, ANDROID_KEYSTORE)
        fun buildSpec(useStrongBox: Boolean): KeyGenParameterSpec =
            KeyGenParameterSpec.Builder(
                HMAC_KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            )
                .setDigests(KeyProperties.DIGEST_SHA256)
                .apply {
                    if (useStrongBox && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        setIsStrongBoxBacked(true)
                    }
                }
                .build()

        val generated = runCatching {
            generator.init(buildSpec(useStrongBox = true))
            generator.generateKey()
        }.getOrElse {
            generator.init(buildSpec(useStrongBox = false))
            generator.generateKey()
        }
        cachedHmacKey = generated
        return generated
    }

    private fun buildAad(packageName: String, keyName: String?): ByteArray =
        if (keyName.isNullOrBlank()) {
            "BDD_HW_V1|$packageName".toByteArray(StandardCharsets.UTF_8)
        } else {
            "BDD_HW_V2|$packageName|$keyName".toByteArray(StandardCharsets.UTF_8)
        }

    fun sealToDevice(plainBytes: ByteArray, packageName: String, keyName: String? = null): ByteArray {
        val key = getOrCreateHardwareKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD(buildAad(packageName, keyName))
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainBytes)
        val out = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, out, 0, iv.size)
        System.arraycopy(ciphertext, 0, out, iv.size, ciphertext.size)
        return out
    }

    fun unsealFromDevice(sealedBytes: ByteArray, packageName: String, keyName: String? = null): ByteArray? {
        if (sealedBytes.size <= IV_LEN + 16) return null
        return runCatching {
            val key = getOrCreateHardwareKey()
            val iv = sealedBytes.copyOfRange(0, IV_LEN)
            val ct = sealedBytes.copyOfRange(IV_LEN, sealedBytes.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(buildAad(packageName, keyName))
            cipher.doFinal(ct)
        }.getOrNull()
    }

    /**
     * Donanım AndroidKeyStore HMAC-SHA256 mührü üretir (yerel önbellek/veri bütünlüğü doğrulaması).
     */
    fun computeDeviceHmac(domain: String, payload: ByteArray): ByteArray? = runCatching {
        val mac = Mac.getInstance(HMAC_ALGO)
        mac.init(getOrCreateHmacKey())
        mac.update("BDD_MAC_V1|$domain|".toByteArray(StandardCharsets.UTF_8))
        mac.doFinal(payload)
    }.getOrNull()

    fun verifyDeviceHmac(domain: String, payload: ByteArray, expectedMac: ByteArray): Boolean {
        val actual = computeDeviceHmac(domain, payload) ?: return false
        return try {
            MessageDigest.isEqual(actual, expectedMac)
        } finally {
            actual.fill(0)
        }
    }

    fun storeSealedSecret(context: Context, keyName: String, plainValue: String): Boolean {
        val appCtx = context.applicationContext
        val bytes = plainValue.toByteArray(StandardCharsets.UTF_8)
        return try {
            val sealed = sealToDevice(bytes, appCtx.packageName, keyName)
            val b64 = Base64.encodeToString(sealed, Base64.NO_WRAP)
            appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(keyName, b64)
                .apply()
            true
        } catch (_: Throwable) {
            false
        } finally {
            bytes.fill(0)
        }
    }

    fun readSealedSecret(context: Context, keyName: String): String? {
        val appCtx = context.applicationContext
        val b64 = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(keyName, null)
            ?.takeIf { it.isNotBlank() }
            ?: return null
        val sealed = runCatching { Base64.decode(b64, Base64.NO_WRAP) }.getOrNull() ?: return null
        // Önce V2 alan-ayrıştırmalı AAD ile aç; eski V1 kayıt varsa geriye dönük açıp V2'ye yükselt
        val v2Plain = unsealFromDevice(sealed, appCtx.packageName, keyName)
        if (v2Plain != null) {
            return try {
                String(v2Plain, StandardCharsets.UTF_8)
            } finally {
                v2Plain.fill(0)
            }
        }
        val legacyPlain = unsealFromDevice(sealed, appCtx.packageName, null) ?: return null
        return try {
            val value = String(legacyPlain, StandardCharsets.UTF_8)
            storeSealedSecret(appCtx, keyName, value)
            value
        } finally {
            legacyPlain.fill(0)
        }
    }

    fun clearSealedSecret(context: Context, keyName: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(keyName)
            .apply()
    }
}
