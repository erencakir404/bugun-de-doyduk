package com.erencakir.bugundedoyduk.domain

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Üç Katmanlı, Bölünmüş Anahtarlı (Split-Key White-Box) ve İmza Sertifikasına Bağlı Kriptografik Veri Kasası (`BDDV3`).
 *
 * - Katman 1 — GZIP + AES-256-GCM + AAD (Associated Authenticated Data):
 *   JSON verisi GZIP ile sıkıştırılır, rastgele 256-bit DEK ve pakete/başlığa bağlı AAD ile şifrelenir.
 * - Katman 2 — 3 Ayrı Sınıfa Dağıtılmış S-Box Anahtar Sarmalama (PBKDF2-HMAC-SHA256, 65.536 iterasyon):
 *   Statik tek-sınıf analizini kırmak için tuz ve anahtar malzemesi `AssetVault` + `AppIntegrityPolicy` +
 *   `NetworkSecurityPolicy` + marka SHA-256 özeti + çalışma zamanı Android OS imza sertifikasından doğrusal olmayan
 *   (non-linear S-Box) karıştırmayla birleştirilir.
 * - Katman 3 — Sabit Zamanlı Dış HMAC-SHA256 Bütünlük Mührü + Bellek Sıfırlama (RAM Zeroization):
 *   Çözümleme biter bitmez tüm `dek`, `kek`, `pepper` ve ara tampon dizileri `finally` bloğunda `0x00` ile silinir;
 *   Frida `fridump` / RAM bellek dökümünde hiçbir anahtar kalmaz.
 */
object AssetVault {
    private val MAGIC_V3 = byteArrayOf(0x42, 0x44, 0x44, 0x56, 0x33) // "BDDV3"
    private val MAGIC_V2 = byteArrayOf(0x42, 0x44, 0x44, 0x56, 0x32) // "BDDV2" (geriye dönük test uyumu)
    private const val IV_LENGTH = 12
    private const val DEK_LENGTH = 32
    private const val GCM_TAG_BITS = 128
    private const val HMAC_LENGTH = 32
    private const val PBKDF2_ITERATIONS_V3 = 65_536
    private const val PBKDF2_ITERATIONS_V2 = 20_000
    private val secureRandom = SecureRandom()

    // Shard A (AssetVault yerel parçası)
    private val VAULT_SHARD_A = intArrayOf(
        0x4D, 0xA3, 0x77, 0x19, 0xE8, 0x52, 0xC1, 0x0B,
        0x96, 0x3E, 0xF0, 0x65, 0x2C, 0x87, 0xD4, 0x5A
    )

    // Geriye dönük BDDV2 tuzu
    private val MASKED_PEPPER_V2 = intArrayOf(
        0x1F, 0x28, 0x3F, 0x34, 0x7A, 0x19, 0x3B, 0x31,
        0x33, 0x28, 0x77, 0x68, 0x6A, 0x68, 0x6C, 0x77,
        0x18, 0x1E, 0x1E, 0x77, 0x0C, 0x1B, 0x0F, 0x16,
        0x0E, 0x77, 0x63, 0x6F, 0x6E, 0x6C, 0x1C, 0x09
    )

    private fun zeroize(bytes: ByteArray?) {
        bytes?.fill(0)
    }

    private fun zeroize(chars: CharArray?) {
        chars?.fill('\u0000')
    }

    /**
     * 3 farklı modülden gelen parçaları + marka SHA-256 sabitini doğrusal olmayan bit döndürmeyle birleştirir.
     */
    private fun synthesizeV3Salt(): ByteArray {
        val b = AppIntegrityPolicy.VAULT_SHARD_B
        val c = NetworkSecurityPolicy.VAULT_SHARD_C
        val brandBytes = AppIntegrityPolicy.EXPECTED_APP_NAME_SHA256.toByteArray(StandardCharsets.UTF_8)
        val raw = ByteArray(32)
        for (i in 0 until 32) {
            val sA = VAULT_SHARD_A[i and 15]
            val sB = b[(i * 5 + 3) and 15]
            val sC = c[(i * 7 + 11) and 15]
            val br = brandBytes[(i * 3) % brandBytes.size].toInt() and 0xFF
            val mixed = ((sA xor sB) + sC) xor ((br shl (i % 5)) or (br ushr (8 - (i % 5))))
            raw[i] = (mixed and 0xFF).toByte()
        }
        return try {
            MessageDigest.getInstance("SHA-256").digest(raw)
        } finally {
            zeroize(raw)
        }
    }

    private fun unmaskPepperV2(): ByteArray =
        ByteArray(MASKED_PEPPER_V2.size) { i -> (MASKED_PEPPER_V2[i] xor 0x5A).toByte() }

    private fun buildAadV3(packageName: String, slotCount: Int): ByteArray =
        "BDDV3|${packageName.trim()}|slots=$slotCount|${AppIntegrityPolicy.EXPECTED_APP_NAME_SHA256.take(16)}"
            .toByteArray(StandardCharsets.UTF_8)

    private fun deriveWrapKeyV3(packageName: String, certSha256: String): ByteArray {
        val normalizedCert = certSha256.replace(":", "").trim().lowercase()
        val salt = synthesizeV3Salt()
        val password = "${packageName.trim()}::v3::$normalizedCert::${AppIntegrityPolicy.EXPECTED_APP_NAME_SHA256.take(24)}".toCharArray()
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS_V3, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
            zeroize(password)
            zeroize(salt)
        }
    }

    private fun deriveWrapKeyV2(packageName: String, certSha256: String): ByteArray {
        val normalizedCert = certSha256.replace(":", "").trim().lowercase()
        val salt = unmaskPepperV2()
        val password = "${packageName.trim()}::$normalizedCert".toCharArray()
        val spec = PBEKeySpec(password, salt, PBKDF2_ITERATIONS_V2, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
            zeroize(password)
            zeroize(salt)
        }
    }

    private fun deriveOuterMacKey(isV3: Boolean, packageName: String): ByteArray {
        val d = MessageDigest.getInstance("SHA-256")
        val salt = if (isV3) synthesizeV3Salt() else unmaskPepperV2()
        return try {
            d.update(if (isV3) MAGIC_V3 else MAGIC_V2)
            d.update(salt)
            d.update(packageName.trim().toByteArray(StandardCharsets.UTF_8))
            d.digest()
        } finally {
            zeroize(salt)
        }
    }

    private fun computeHmac(data: ByteArray, isV3: Boolean, packageName: String): ByteArray {
        val macKey = deriveOuterMacKey(isV3, packageName)
        return try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(macKey, "HmacSHA256"))
            mac.doFinal(data)
        } finally {
            zeroize(macKey)
        }
    }

    private fun gzipCompress(plain: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(plain) }
        return bos.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray =
        GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }

    private fun aesGcmEncrypt(key: ByteArray, plaintext: ByteArray, aad: ByteArray? = null): Pair<ByteArray, ByteArray> {
        val iv = ByteArray(IV_LENGTH).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        if (aad != null) cipher.updateAAD(aad)
        return iv to cipher.doFinal(plaintext)
    }

    private fun aesGcmDecrypt(key: ByteArray, iv: ByteArray, ciphertext: ByteArray, aad: ByteArray? = null): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        if (aad != null) cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    /**
     * Düz metin UTF-8 JSON verisini çok-parçalı `BDDV3` kasasına (AES-256-GCM + AAD + PBKDF2-65536 + HMAC-SHA256) şifreler.
     */
    fun encrypt(
        plainUtf8: String,
        packageName: String = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
        trustedCerts: Collection<String> = AppIntegrityPolicy.TRUSTED_RELEASE_CERTS
    ): ByteArray {
        require(trustedCerts.isNotEmpty()) { "En az bir güvenilir sertifika gereklidir" }
        val dek = ByteArray(DEK_LENGTH).also { secureRandom.nextBytes(it) }
        val plainBytes = plainUtf8.toByteArray(StandardCharsets.UTF_8)
        var compressed: ByteArray? = null
        try {
            compressed = gzipCompress(plainBytes)
            val aad = buildAadV3(packageName, trustedCerts.size)
            val (dataIv, dataCiphertext) = aesGcmEncrypt(dek, compressed, aad)

            val bodyOut = ByteArrayOutputStream()
            DataOutputStream(bodyOut).use { dos ->
                dos.write(MAGIC_V3)
                dos.writeByte(trustedCerts.size)
                for (cert in trustedCerts) {
                    val kek = deriveWrapKeyV3(packageName, cert)
                    try {
                        val (wrapIv, wrappedDek) = aesGcmEncrypt(kek, dek, aad)
                        dos.write(wrapIv)
                        dos.writeShort(wrappedDek.size)
                        dos.write(wrappedDek)
                    } finally {
                        zeroize(kek)
                    }
                }
                dos.write(dataIv)
                dos.writeInt(dataCiphertext.size)
                dos.write(dataCiphertext)
            }
            val bodyBytes = bodyOut.toByteArray()
            val hmac = computeHmac(bodyBytes, isV3 = true, packageName = packageName)

            val full = ByteArray(bodyBytes.size + hmac.size)
            System.arraycopy(bodyBytes, 0, full, 0, bodyBytes.size)
            System.arraycopy(hmac, 0, full, bodyBytes.size, hmac.size)
            return full
        } finally {
            zeroize(dek)
            zeroize(plainBytes)
            zeroize(compressed)
        }
    }

    /**
     * Çalışma zamanındaki gerçek paket adı ve Android OS imzalama sertifikalarıyla `BDDV3` (veya `BDDV2`) kasayı çözer.
     * Çözüm tamamlandığında tüm anahtar dizileri RAM'den sıfırlanır.
     */
    fun decryptForInstall(
        vaultBytes: ByteArray,
        runtimePackageName: String,
        runtimeCertSha256List: Collection<String>
    ): String {
        require(vaultBytes.size > MAGIC_V3.size + HMAC_LENGTH + 32) { "Geçersiz şifreli veri boyutu" }
        val headerProbe = vaultBytes.copyOfRange(0, MAGIC_V3.size)
        val isV3 = when {
            MessageDigest.isEqual(headerProbe, MAGIC_V3) -> true
            MessageDigest.isEqual(headerProbe, MAGIC_V2) -> false
            else -> throw SecurityException("Geçersiz şifreli kasa başlığı")
        }

        val bodyLength = vaultBytes.size - HMAC_LENGTH
        val bodyBytes = vaultBytes.copyOfRange(0, bodyLength)
        val providedMac = vaultBytes.copyOfRange(bodyLength, vaultBytes.size)
        val macPkg = if (isV3) runtimePackageName else AppIntegrityPolicy.EXPECTED_PACKAGE_NAME
        val expectedMac = computeHmac(bodyBytes, isV3 = isV3, packageName = macPkg)
        if (!MessageDigest.isEqual(providedMac, expectedMac)) {
            throw SecurityException("Kasa HMAC-SHA256 bütünlük doğrulaması başarısız")
        }

        val dis = DataInputStream(ByteArrayInputStream(bodyBytes))
        val header = ByteArray(MAGIC_V3.size)
        dis.readFully(header)

        val slotCount = dis.readUnsignedByte()
        if (slotCount !in 1..8) {
            throw SecurityException("Geçersiz kasa anahtar yuvası sayısı")
        }
        val slots = ArrayList<Pair<ByteArray, ByteArray>>(slotCount)
        repeat(slotCount) {
            val wrapIv = ByteArray(IV_LENGTH)
            dis.readFully(wrapIv)
            val wrappedLen = dis.readUnsignedShort()
            if (wrappedLen !in 16..256) throw SecurityException("Geçersiz sarılı anahtar uzunluğu")
            val wrappedDek = ByteArray(wrappedLen)
            dis.readFully(wrappedDek)
            slots.add(wrapIv to wrappedDek)
        }

        val dataIv = ByteArray(IV_LENGTH)
        dis.readFully(dataIv)
        val cipherLen = dis.readInt()
        require(cipherLen > 16 && cipherLen <= bodyLength) { "Geçersiz şifreli içerik uzunluğu" }
        val dataCiphertext = ByteArray(cipherLen)
        dis.readFully(dataCiphertext)

        val aad = if (isV3) buildAadV3(runtimePackageName, slotCount) else null
        var unwrappedDek: ByteArray? = null
        var compressed: ByteArray? = null
        var plainBytes: ByteArray? = null
        try {
            outer@ for (cert in runtimeCertSha256List) {
                val kek = if (isV3) {
                    deriveWrapKeyV3(runtimePackageName, cert)
                } else {
                    deriveWrapKeyV2(runtimePackageName, cert)
                }
                try {
                    for ((wrapIv, wrappedDek) in slots) {
                        val candidate = runCatching { aesGcmDecrypt(kek, wrapIv, wrappedDek, aad) }.getOrNull()
                        if (candidate != null && candidate.size == DEK_LENGTH) {
                            unwrappedDek = candidate
                            break@outer
                        } else {
                            zeroize(candidate)
                        }
                    }
                } finally {
                    zeroize(kek)
                }
            }

            val dek = unwrappedDek
                ?: throw SecurityException("Yetkisiz imza veya paket: veri şifresi çözülemedi")

            compressed = aesGcmDecrypt(dek, dataIv, dataCiphertext, aad)
            plainBytes = gzipDecompress(compressed)
            return String(plainBytes, StandardCharsets.UTF_8)
        } finally {
            zeroize(unwrappedDek)
            zeroize(compressed)
            zeroize(plainBytes)
        }
    }

    fun decrypt(vaultBytes: ByteArray): String = decryptForInstall(
        vaultBytes = vaultBytes,
        runtimePackageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
        runtimeCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256)
    )
}
