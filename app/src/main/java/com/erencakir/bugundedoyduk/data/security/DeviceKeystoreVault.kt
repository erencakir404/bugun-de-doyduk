package com.erencakir.bugundedoyduk.data.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Donanım Destekli `AndroidKeyStore` (TEE / StrongBox) Cihaza Özel Şifreleme Kasası.
 *
 * İnanç Hoca Güvenlik Direktifi #2 (Anahtar Yönetimi):
 * - Şifreleme anahtarı APK içinde, kaynak kodda veya uygulama belleğinde ASLA tutulmaz.
 * - Anahtar Android cihazın donanım güvenlik modülünde (TEE / StrongBox) üretilir ve dışarı aktarılamaz.
 * - Sunucudan (`requestVaultKey` — App Check zorunlu) alınan oturum/kasa anahtarları veya hassas
 *   yerel veriler bu donanım anahtarıyla mühürlenir; cihaz root'lansa veya `adb pull` ile dosyalar
 *   çekilse bile başka bir cihazda/bilgisayarda çözülemez.
 */
object DeviceKeystoreVault {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "bdd_hw_master_key_v1"
    private const val PREFS_NAME = "bdd_hw_keystore_vault"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val IV_LEN = 12

    @Volatile
    private var cachedHardwareKey: SecretKey? = null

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

    fun sealToDevice(plainBytes: ByteArray, packageName: String): ByteArray {
        val key = getOrCreateHardwareKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        cipher.updateAAD("BDD_HW_V1|$packageName".toByteArray(StandardCharsets.UTF_8))
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainBytes)
        val out = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, out, 0, iv.size)
        System.arraycopy(ciphertext, 0, out, iv.size, ciphertext.size)
        return out
    }

    fun unsealFromDevice(sealedBytes: ByteArray, packageName: String): ByteArray? {
        if (sealedBytes.size <= IV_LEN + 16) return null
        return runCatching {
            val key = getOrCreateHardwareKey()
            val iv = sealedBytes.copyOfRange(0, IV_LEN)
            val ct = sealedBytes.copyOfRange(IV_LEN, sealedBytes.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD("BDD_HW_V1|$packageName".toByteArray(StandardCharsets.UTF_8))
            cipher.doFinal(ct)
        }.getOrNull()
    }

    fun storeSealedSecret(context: Context, keyName: String, plainValue: String): Boolean {
        val appCtx = context.applicationContext
        val bytes = plainValue.toByteArray(StandardCharsets.UTF_8)
        return try {
            val sealed = sealToDevice(bytes, appCtx.packageName)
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
        val plain = unsealFromDevice(sealed, appCtx.packageName) ?: return null
        return try {
            String(plain, StandardCharsets.UTF_8)
        } finally {
            plain.fill(0)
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
