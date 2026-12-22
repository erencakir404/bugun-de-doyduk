package com.erencakir.bugundedoyduk.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Derleme zamanı gizli dizgilerini ve yerel `SharedPreferences` bütünlük mühürlerini (`active_uid`,
 * `login_lockout`, `public_screenshots`) koruyan imza-bağlı kriptografik kasa (`BDDS1`).
 * Tüm geçici anahtar dizileri işlem sonunda RAM'den sıfırlanır (`zeroize`).
 */
object RuntimeSecretVault {
    private val MAGIC = byteArrayOf(0x42, 0x44, 0x44, 0x53, 0x31) // "BDDS1"
    private const val IV_LEN = 12
    private const val GCM_BITS = 128
    private const val HMAC_LEN = 32
    private const val PBKDF2_ITER = 24_000
    private val rng = SecureRandom()

    private val MASKED_SALT = intArrayOf(
        0x7E, 0x58, 0x58, 0x6F, 0x59, 0x5F, 0x4E, 0x59,
        0x48, 0x6A, 0x5D, 0x49, 0x50, 0x48, 0x63, 0x0E,
        0x0C, 0x0E, 0x0A, 0x63, 0x77, 0x59, 0x45, 0x6F
    )

    private fun zeroize(bytes: ByteArray?) {
        bytes?.fill(0)
    }

    private fun unmaskSalt(): ByteArray =
        ByteArray(MASKED_SALT.size) { i -> (MASKED_SALT[i] xor 0x3C).toByte() }

    private fun deriveSlotKey(packageName: String, certSha256: String): ByteArray {
        val cleanCert = certSha256.replace(":", "").trim().lowercase()
        val salt = unmaskSalt()
        val pw = "${packageName.trim()}#secret#$cleanCert".toCharArray()
        val spec = PBEKeySpec(pw, salt, PBKDF2_ITER, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            pw.fill('\u0000')
            zeroize(salt)
        }
    }

    private fun deriveHmacKey(packageName: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        val salt = unmaskSalt()
        return try {
            md.update(MAGIC)
            md.update(salt)
            md.update(packageName.trim().toByteArray(StandardCharsets.UTF_8))
            md.digest()
        } finally {
            zeroize(salt)
        }
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    fun encryptToHex(
        plaintext: String,
        packageName: String = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
        trustedCerts: Collection<String> = AppIntegrityPolicy.TRUSTED_RELEASE_CERTS
    ): String {
        if (plaintext.isBlank()) return ""
        val dek = ByteArray(32).also { rng.nextBytes(it) }
        val plainBytes = plaintext.toByteArray(StandardCharsets.UTF_8)
        var hmacKey: ByteArray? = null
        try {
            val bodyIv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
            val bodyCipher = Cipher.getInstance("AES/GCM/NoPadding")
            bodyCipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(dek, "AES"), GCMParameterSpec(GCM_BITS, bodyIv))
            val bodyEnc = bodyCipher.doFinal(plainBytes)

            val bos = ByteArrayOutputStream()
            val dos = DataOutputStream(bos)
            dos.write(MAGIC)
            dos.writeByte(trustedCerts.size)
            for (cert in trustedCerts) {
                val slotIv = ByteArray(IV_LEN).also { rng.nextBytes(it) }
                val slotKey = deriveSlotKey(packageName, cert)
                try {
                    val c = Cipher.getInstance("AES/GCM/NoPadding")
                    c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(slotKey, "AES"), GCMParameterSpec(GCM_BITS, slotIv))
                    val wrapped = c.doFinal(dek)
                    dos.write(slotIv)
                    dos.writeShort(wrapped.size)
                    dos.write(wrapped)
                } finally {
                    zeroize(slotKey)
                }
            }
            dos.write(bodyIv)
            dos.writeInt(bodyEnc.size)
            dos.write(bodyEnc)
            dos.flush()

            val payload = bos.toByteArray()
            hmacKey = deriveHmacKey(packageName)
            val tag = hmacSha256(hmacKey, payload)
            return (payload + tag).joinToString("") { "%02x".format(it) }
        } finally {
            zeroize(dek)
            zeroize(plainBytes)
            zeroize(hmacKey)
        }
    }

    fun decryptFromHex(
        hexVault: String,
        runtimePackageName: String,
        runtimeCertSha256List: Collection<String>
    ): String {
        val clean = hexVault.trim()
        if (clean.isEmpty() || clean.length % 2 != 0) return ""
        val all = ByteArray(clean.length / 2) { i ->
            clean.substring(i * 2, i * 2 + 2).toInt(16).toByte()
        }
        if (all.size <= MAGIC.size + 1 + HMAC_LEN) {
            throw SecurityException("Gizli anahtar kasası boyutu geçersiz.")
        }
        val payload = all.copyOfRange(0, all.size - HMAC_LEN)
        val expectedTag = all.copyOfRange(all.size - HMAC_LEN, all.size)
        val hmacKey = deriveHmacKey(runtimePackageName)
        val actualTag = try {
            hmacSha256(hmacKey, payload)
        } finally {
            zeroize(hmacKey)
        }
        if (!MessageDigest.isEqual(expectedTag, actualTag)) {
            throw SecurityException("Gizli anahtar kasası HMAC doğrulaması başarısız.")
        }

        val dis = DataInputStream(ByteArrayInputStream(payload))
        val header = ByteArray(MAGIC.size)
        dis.readFully(header)
        if (!header.contentEquals(MAGIC)) {
            throw SecurityException("Gizli anahtar kasası başlığı geçersiz.")
        }
        val slotCount = dis.readUnsignedByte()
        val slots = (0 until slotCount).map {
            val iv = ByteArray(IV_LEN).also { dis.readFully(it) }
            val len = dis.readUnsignedShort()
            val wrapped = ByteArray(len).also { dis.readFully(it) }
            iv to wrapped
        }
        val bodyIv = ByteArray(IV_LEN).also { dis.readFully(it) }
        val bodyLen = dis.readInt()
        if (bodyLen <= 0 || bodyLen > 16_384) {
            throw SecurityException("Gizli anahtar kasası veri boyutu sınır dışı.")
        }
        val bodyEnc = ByteArray(bodyLen).also { dis.readFully(it) }

        var dek: ByteArray? = null
        var plainOut: ByteArray? = null
        try {
            for (cert in runtimeCertSha256List) {
                val slotKey = runCatching { deriveSlotKey(runtimePackageName, cert) }.getOrNull() ?: continue
                try {
                    for ((iv, wrapped) in slots) {
                        val candidate = runCatching {
                            val c = Cipher.getInstance("AES/GCM/NoPadding")
                            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(slotKey, "AES"), GCMParameterSpec(GCM_BITS, iv))
                            c.doFinal(wrapped)
                        }.getOrNull()
                        if (candidate != null) {
                            dek = candidate
                            break
                        }
                    }
                } finally {
                    zeroize(slotKey)
                }
                if (dek != null) break
            }
            val validDek = dek ?: throw SecurityException("Yetkisiz imza sertifikası: gizli anahtar kasası açılamadı.")
            val bodyCipher = Cipher.getInstance("AES/GCM/NoPadding")
            bodyCipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(validDek, "AES"), GCMParameterSpec(GCM_BITS, bodyIv))
            plainOut = bodyCipher.doFinal(bodyEnc)
            return String(plainOut, StandardCharsets.UTF_8)
        } finally {
            zeroize(dek)
            zeroize(plainOut)
        }
    }

    fun computePreferenceHmac(
        value: String,
        runtimePackageName: String,
        runtimeCertSha256List: Collection<String>
    ): String {
        val certSeed = runtimeCertSha256List.firstOrNull()?.replace(":", "")?.trim()?.lowercase().orEmpty()
        val key = deriveHmacKey("$runtimePackageName|$certSeed")
        return try {
            hmacSha256(key, value.toByteArray(StandardCharsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        } finally {
            zeroize(key)
        }
    }

    fun verifyPreferenceHmac(
        value: String,
        storedHmacHex: String?,
        runtimePackageName: String,
        runtimeCertSha256List: Collection<String>
    ): Boolean {
        if (storedHmacHex.isNullOrBlank()) return false
        val expected = computePreferenceHmac(value, runtimePackageName, runtimeCertSha256List)
        return MessageDigest.isEqual(
            expected.toByteArray(StandardCharsets.UTF_8),
            storedHmacHex.trim().lowercase().toByteArray(StandardCharsets.UTF_8)
        )
    }
}
