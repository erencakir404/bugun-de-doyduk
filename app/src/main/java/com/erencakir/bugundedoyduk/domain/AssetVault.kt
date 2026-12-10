package com.erencakir.bugundedoyduk.domain

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * APK içindeki yerel tarif ve 7 süpermarket fiyat verilerini AES-256-GCM ile
 * şifreleyen / çalışma zamanında doğrulayarak çözen kriptografik kasa.
 *
 * - Düz metin JSON dosyaları APK içinde barındırılmaz (`recipes.enc`, `prices.enc`).
 * - Anahtar, uygulama paket kimliği + resmi geliştirici SHA-256 sertifikası + karartılmış
 *   tuz baytlarından SHA-256 ile çalışma zamanında türetilir (DEX içinde düz anahtar yoktur).
 * - GCM 128-bit kimlik doğrulama etiketi sayesinde şifreli dosyada tek bit değiştirilse bile
 *   çözümleme reddedilir.
 */
object AssetVault {
    private val MAGIC = byteArrayOf(0x42, 0x44, 0x44, 0x56, 0x31) // "BDDV1"
    private const val IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128

    // Karartılmış dahili tuz (XOR 0x5A maskeli — düz metin string olarak DEX'te yer almaz)
    private val MASKED_PEPPER = intArrayOf(
        0x1F, 0x28, 0x3F, 0x34, 0x7A, 0x19, 0x3B, 0x31,
        0x33, 0x28, 0x77, 0x68, 0x6A, 0x68, 0x6C, 0x77,
        0x18, 0x1E, 0x1E, 0x77, 0x0C, 0x1B, 0x0F, 0x16,
        0x0E, 0x77, 0x63, 0x6F, 0x6E, 0x6C, 0x1C, 0x09
    )

    private fun deriveKeyBytes(
        packageName: String = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
        certSha256: String = AppIntegrityPolicy.RELEASE_CERT_SHA256
    ): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(packageName.toByteArray(StandardCharsets.UTF_8))
        digest.update(0x2F)
        digest.update(certSha256.lowercase().toByteArray(StandardCharsets.UTF_8))
        digest.update(0x3A)
        val unmasked = ByteArray(MASKED_PEPPER.size) { i -> (MASKED_PEPPER[i] xor 0x5A).toByte() }
        digest.update(unmasked)
        return digest.digest()
    }

    fun encrypt(plainUtf8: String): ByteArray {
        val iv = ByteArray(IV_LENGTH).also { SecureRandom().nextBytes(it) }
        val keySpec = SecretKeySpec(deriveKeyBytes(), "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plainUtf8.toByteArray(StandardCharsets.UTF_8))
        val out = ByteArray(MAGIC.size + iv.size + ciphertext.size)
        System.arraycopy(MAGIC, 0, out, 0, MAGIC.size)
        System.arraycopy(iv, 0, out, MAGIC.size, iv.size)
        System.arraycopy(ciphertext, 0, out, MAGIC.size + iv.size, ciphertext.size)
        return out
    }

    fun decrypt(vaultBytes: ByteArray): String {
        require(vaultBytes.size > MAGIC.size + IV_LENGTH + 16) { "Geçersiz şifreli veri boyutu" }
        for (i in MAGIC.indices) {
            require(vaultBytes[i] == MAGIC[i]) { "Geçersiz şifreli dosya başlığı" }
        }
        val iv = vaultBytes.copyOfRange(MAGIC.size, MAGIC.size + IV_LENGTH)
        val cipherBytes = vaultBytes.copyOfRange(MAGIC.size + IV_LENGTH, vaultBytes.size)
        val keySpec = SecretKeySpec(deriveKeyBytes(), "AES")
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val plain = cipher.doFinal(cipherBytes)
        return String(plain, StandardCharsets.UTF_8)
    }
}
