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
 * Çift Katmanlı, İmza Sertifikasına Bağlı Kriptografik Veri Kasası (`BDDV2`).
 *
 * Katman 1 — GZIP + AES-256-GCM (Rastgele 256-bit DEK):
 *   JSON verisi önce GZIP ile sıkıştırılır, ardından her dosya için taze rastgele
 *   256-bit DEK (Data Encryption Key) ile AES-256-GCM şifrelenir.
 *
 * Katman 2 — Çift Zarf Anahtar Sarmalama (PBKDF2-HMAC-SHA256, 20.000 iterasyon):
 *   DEK anahtarı, uygulamanın paket kimliği + çalışma zamanında Android OS (`PackageManager`)
 *   tarafından okunan gerçek SHA-256 imza sertifikasından türetilen KEK ile iki ayrı zarf
 *   hâlinde (yerel yükleme sertifikası + Google Play App Signing sertifikası) şifrelenir.
 *   Saldırgan Kill-Switch'i yamayarak geçse bile kendi sertifikasıyla imzaladığı APK'da
 *   zarflar matematiksel olarak AÇILAMAZ.
 *
 * Katman 3 — Dış HMAC-SHA256 Bütünlük Mührü:
 *   Tüm kasa zarfı sabit zamanlı (`MessageDigest.isEqual`) HMAC-SHA256 mührüyle doğrulanır;
 *   dosyada tek bit kurcalanırsa şifre çözücüye bile geçmeden reddedilir.
 */
object AssetVault {
    private val MAGIC_V2 = byteArrayOf(0x42, 0x44, 0x44, 0x56, 0x32) // "BDDV2"
    private const val IV_LENGTH = 12
    private const val DEK_LENGTH = 32
    private const val GCM_TAG_BITS = 128
    private const val HMAC_LENGTH = 32
    private const val PBKDF2_ITERATIONS = 20_000
    private val secureRandom = SecureRandom()

    // Karartılmış dahili tuz (XOR 0x5A maskeli — düz metin string olarak DEX'te yer almaz)
    private val MASKED_PEPPER = intArrayOf(
        0x1F, 0x28, 0x3F, 0x34, 0x7A, 0x19, 0x3B, 0x31,
        0x33, 0x28, 0x77, 0x68, 0x6A, 0x68, 0x6C, 0x77,
        0x18, 0x1E, 0x1E, 0x77, 0x0C, 0x1B, 0x0F, 0x16,
        0x0E, 0x77, 0x63, 0x6F, 0x6E, 0x6C, 0x1C, 0x09
    )

    private fun unmaskPepper(): ByteArray =
        ByteArray(MASKED_PEPPER.size) { i -> (MASKED_PEPPER[i] xor 0x5A).toByte() }

    private fun deriveWrapKey(packageName: String, certSha256: String): ByteArray {
        val normalizedCert = certSha256.replace(":", "").trim().lowercase()
        val password = "${packageName.trim()}::$normalizedCert".toCharArray()
        val spec = PBEKeySpec(password, unmaskPepper(), PBKDF2_ITERATIONS, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
    }

    private fun deriveOuterMacKey(): ByteArray {
        val d = MessageDigest.getInstance("SHA-256")
        d.update(MAGIC_V2)
        d.update(unmaskPepper())
        d.update(AppIntegrityPolicy.EXPECTED_PACKAGE_NAME.toByteArray(StandardCharsets.UTF_8))
        return d.digest()
    }

    private fun computeHmac(data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(deriveOuterMacKey(), "HmacSHA256"))
        return mac.doFinal(data)
    }

    private fun gzipCompress(plain: ByteArray): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(plain) }
        return bos.toByteArray()
    }

    private fun gzipDecompress(compressed: ByteArray): ByteArray =
        GZIPInputStream(ByteArrayInputStream(compressed)).use { it.readBytes() }

    private fun aesGcmEncrypt(key: ByteArray, plaintext: ByteArray): Pair<ByteArray, ByteArray> {
        val iv = ByteArray(IV_LENGTH).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        return iv to cipher.doFinal(plaintext)
    }

    private fun aesGcmDecrypt(key: ByteArray, iv: ByteArray, ciphertext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    /**
     * Düz metin UTF-8 JSON verisini çift zarflı + HMAC mühürlü `BDDV2` kasasına şifreler.
     */
    fun encrypt(
        plainUtf8: String,
        packageName: String = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
        trustedCerts: Collection<String> = AppIntegrityPolicy.TRUSTED_RELEASE_CERTS
    ): ByteArray {
        require(trustedCerts.isNotEmpty()) { "En az bir güvenilir sertifika gereklidir" }
        val dek = ByteArray(DEK_LENGTH).also { secureRandom.nextBytes(it) }
        val compressed = gzipCompress(plainUtf8.toByteArray(StandardCharsets.UTF_8))
        val (dataIv, dataCiphertext) = aesGcmEncrypt(dek, compressed)

        val bodyOut = ByteArrayOutputStream()
        DataOutputStream(bodyOut).use { dos ->
            dos.write(MAGIC_V2)
            dos.writeByte(trustedCerts.size)
            for (cert in trustedCerts) {
                val kek = deriveWrapKey(packageName, cert)
                val (wrapIv, wrappedDek) = aesGcmEncrypt(kek, dek)
                dos.write(wrapIv)
                dos.writeShort(wrappedDek.size)
                dos.write(wrappedDek)
            }
            dos.write(dataIv)
            dos.writeInt(dataCiphertext.size)
            dos.write(dataCiphertext)
        }
        val bodyBytes = bodyOut.toByteArray()
        val hmac = computeHmac(bodyBytes)

        val full = ByteArray(bodyBytes.size + hmac.size)
        System.arraycopy(bodyBytes, 0, full, 0, bodyBytes.size)
        System.arraycopy(hmac, 0, full, bodyBytes.size, hmac.size)
        return full
    }

    /**
     * Çalışma zamanındaki gerçek paket adı ve Android OS imzalama sertifikalarıyla kasayı çözer.
     * İmza veya paket adı sahteyse hiçbir zarf açılamaz ve SecurityException fırlatılır.
     */
    fun decryptForInstall(
        vaultBytes: ByteArray,
        runtimePackageName: String,
        runtimeCertSha256List: Collection<String>
    ): String {
        require(vaultBytes.size > MAGIC_V2.size + HMAC_LENGTH + 32) { "Geçersiz şifreli veri boyutu" }
        val bodyLength = vaultBytes.size - HMAC_LENGTH
        val bodyBytes = vaultBytes.copyOfRange(0, bodyLength)
        val providedMac = vaultBytes.copyOfRange(bodyLength, vaultBytes.size)
        val expectedMac = computeHmac(bodyBytes)
        if (!MessageDigest.isEqual(providedMac, expectedMac)) {
            throw SecurityException("Kasa HMAC-SHA256 bütünlük doğrulaması başarısız")
        }

        val dis = DataInputStream(ByteArrayInputStream(bodyBytes))
        val header = ByteArray(MAGIC_V2.size)
        dis.readFully(header)
        if (!MessageDigest.isEqual(header, MAGIC_V2)) {
            throw SecurityException("Geçersiz şifreli kasa başlığı")
        }

        val slotCount = dis.readUnsignedByte()
        val slots = ArrayList<Pair<ByteArray, ByteArray>>(slotCount)
        repeat(slotCount) {
            val wrapIv = ByteArray(IV_LENGTH)
            dis.readFully(wrapIv)
            val wrappedLen = dis.readUnsignedShort()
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

        var unwrappedDek: ByteArray? = null
        outer@ for (cert in runtimeCertSha256List) {
            val kek = deriveWrapKey(runtimePackageName, cert)
            for ((wrapIv, wrappedDek) in slots) {
                val candidate = runCatching { aesGcmDecrypt(kek, wrapIv, wrappedDek) }.getOrNull()
                if (candidate != null && candidate.size == DEK_LENGTH) {
                    unwrappedDek = candidate
                    break@outer
                }
            }
        }

        val dek = unwrappedDek
            ?: throw SecurityException("Yetkisiz imza veya paket: veri şifresi çözülemedi")

        val compressed = aesGcmDecrypt(dek, dataIv, dataCiphertext)
        val plainBytes = gzipDecompress(compressed)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    /**
     * Birim testleri ve varsayılan güvenilir sertifika doğrulaması için yardımcı kısayol.
     */
    fun decrypt(vaultBytes: ByteArray): String = decryptForInstall(
        vaultBytes = vaultBytes,
        runtimePackageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
        runtimeCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256)
    )
}
