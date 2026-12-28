package com.erencakir.bugundedoyduk.domain

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

enum class IntegrityStatus {
    AUTHENTIC,
    CLONED_PACKAGE,
    CLONED_BRAND,
    VIRTUAL_CONTAINER_DETECTED,
    APK_PATH_TAMPERED,
    DEBUGGABLE_MANIFEST,
    DEBUGGER_ATTACHED,
    PTRACE_DETECTED,
    HOOK_DETECTED,
    PMS_SIGNATURE_SPOOF,
    FRIDA_THREAD_DETECTED,
    ROOT_DETECTED,
    UNAUTHORIZED_SIGNER
}

data class IntegrityReport(
    val status: IntegrityStatus,
    val reportedPackage: String,
    val certPrefix: String,
    val installer: String
) {
    val isAuthentic: Boolean get() = status == IntegrityStatus.AUTHENTIC
}

/**
 * Uygulama kimlik, marka adı SHA-256 hash, imza bütünlüğü ve anti-tersine mühendislik kural motoru.
 *
 * - Paket adı değiştirilmiş (klonlanmış) APK'ları reddeder.
 * - `strings.xml` içindeki uygulama adı (`Bugün de Doyduk`) değiştirilmişse SHA-256 hash
 *   uyuşmazlığıyla (`CLONED_BRAND`) anında reddeder.
 * - MT Manager / NP Manager / LSPatch gibi rootsuz PMS imza sahteciliği (`PMS_SIGNATURE_SPOOF`),
 *   `appComponentFactory` enjeksiyonu, `/proc/self/fd` Frida/linjector bağlantıları ve yerel Frida
 *   sunucu portlarını (`27042`/`27043`) yakalar.
 * - Yalnızca resmi geliştirici yükleme sertifikasını veya resmi Google Play App Signing
 *   SHA-256 sertifikasını kabul eder.
 */
object AppIntegrityPolicy {
    const val EXPECTED_PACKAGE_NAME = "com.erencakir.bugundedoyduk"
    const val EXPECTED_APP_NAME_SHA256 = "8f7f2aa3b0da78a627b6766fb3be733fc0cb98e14c200ee64d81d4622d5fd1ac"
    const val EXPECTED_PROVENANCE_PREFIX = "FSEK-5846:com.erencakir.bugundedoyduk:"
    const val RELEASE_CERT_SHA256 = "8af246ee57a8da8061cf1bdefccc380704e5beb1a394b67a14c44c2e72a49b87"
    const val PLAY_SIGNING_CERT_SHA256 = "5b01217e8cf0bde6c6fec5be01b9c353dce60ca1cfb3b7b435a93200ce95121d"
    const val PLAY_SIGNING_CERT_LEGACY_SHA256 = "2f3c9bce9f9aea89c532212e2c6c2f8535ab660b33e37f2e8044c28e81e24d6a"
    val TRUSTED_RELEASE_CERTS = setOf(
        RELEASE_CERT_SHA256,
        PLAY_SIGNING_CERT_SHA256,
        PLAY_SIGNING_CERT_LEGACY_SHA256
    )
    const val PLAY_STORE_INSTALLER = "com.android.vending"

    // BDDV3 kriptografik kasa anahtar türetimi için bölünmüş parça B (Split-Key Shard B)
    internal val VAULT_SHARD_B = intArrayOf(
        0x63, 0x14, 0x9E, 0x4B, 0xD2, 0x71, 0x3C, 0xA8,
        0x59, 0xE7, 0x20, 0x8D, 0xF4, 0x1B, 0x6A, 0xC5
    )

    private val FRIDA_THREAD_TOKENS = setOf(
        "gmain",
        "gum-js-loop",
        "pool-frida",
        "frida-agent",
        "gdbus",
        "linjector"
    )

    private val CLONER_CONTAINER_TOKENS = listOf(
        "com.lody.virtual",
        "io.va.exposed",
        "parallel",
        "dualspace",
        "multispace",
        "gspace",
        "appcloner",
        "virtualapp",
        "dkplugin",
        "xposed",
        "lsposed",
        "lspatch",
        "cloneapp",
        "dualapp",
        "2accounts",
        "multiaccount",
        "gomultiple",
        "octopus",
        "shelter",
        "island"
    )

    private val PMS_KILLER_TOKENS = listOf(
        "killerapplication",
        "pmshook",
        "bin.mt",
        "binmt",
        "npmanager",
        "lspatch",
        "lsposed",
        "appcloner",
        "sandhook",
        "pine",
        "epic",
        "whale",
        "luckypatcher"
    )

    private val SUSPICIOUS_FD_TOKENS = listOf(
        "frida",
        "linjector",
        "gum-js",
        "lspatch",
        "lsposed",
        "magisk",
        "zygisk",
        "kernelsu",
        "apatch",
        "riru",
        "objection",
        "drozer",
        "libgadget",
        "libsubstrate",
        "memfd:frida"
    )

    private val APK_SIG_BLOCK_MAGIC = "APK Sig Block 42".toByteArray(StandardCharsets.US_ASCII)

    fun isValidCopyrightProvenance(provenanceValue: String?): Boolean {
        val raw = provenanceValue?.trim().orEmpty()
        return raw.startsWith(EXPECTED_PROVENANCE_PREFIX) && raw.length >= EXPECTED_PROVENANCE_PREFIX.length + 16
    }

    /**
     * Ham APK bayt dilimi içinde Android APK İmza Şeması v2/v3 sihirli başlığını (`APK Sig Block 42`)
     * PackageManager'dan bağımsız olarak doğrular.
     */
    fun hasApkSigBlockMagic(bytes: ByteArray): Boolean {
        if (bytes.size < APK_SIG_BLOCK_MAGIC.size) return false
        val limit = bytes.size - APK_SIG_BLOCK_MAGIC.size
        outer@ for (i in 0..limit) {
            for (j in APK_SIG_BLOCK_MAGIC.indices) {
                if (bytes[i + j] != APK_SIG_BLOCK_MAGIC[j]) continue@outer
            }
            return true
        }
        return false
    }

    // Frida varsayılan sunucu portları: 27042 (0x69A2) ve 27043 (0x69A3)
    private val FRIDA_HEX_PORTS = setOf("69A2", "69A3")

    fun isSuspiciousVirtualContainerPath(
        dataDirPath: String?,
        expectedPackage: String = EXPECTED_PACKAGE_NAME
    ): Boolean {
        val raw = dataDirPath?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val normalized = raw.replace('\\', '/').trimEnd('/').lowercase()
        val expectedLower = expectedPackage.lowercase()
        if (!normalized.endsWith("/$expectedLower")) return true
        val prefixBeforePkg = normalized.removeSuffix("/$expectedLower")
        if (CLONER_CONTAINER_TOKENS.any { token -> prefixBeforePkg.contains(token) }) return true
        if (prefixBeforePkg.count { it == '.' } >= 2) return true
        return false
    }

    fun isTamperedApkSourcePath(
        sourceDirPath: String?,
        expectedPackage: String = EXPECTED_PACKAGE_NAME
    ): Boolean {
        val raw = sourceDirPath?.trim().orEmpty()
        if (raw.isEmpty()) return false
        val normalized = raw.replace('\\', '/').lowercase()
        if (!normalized.endsWith(".apk")) return true
        if (normalized.contains("/sdcard/") || normalized.contains("/data/local/tmp/") || normalized.contains("/storage/emulated/")) {
            return true
        }
        val validInstallRoot = normalized.startsWith("/data/app/") || normalized.startsWith("/mnt/expand/")
        if (!validInstallRoot) return true
        return !normalized.contains(expectedPackage.lowercase())
    }

    /**
     * Rootsuz APK imza sahteciliği (MT Manager / NP Manager Signature Killer, LSPatch, AppCloner)
     * araçlarının `appComponentFactory` veya `Application` sınıfı enjeksiyonlarını yakalar.
     */
    fun isSuspiciousComponentFactoryOrAppClass(
        appComponentFactory: String?,
        applicationClassName: String?
    ): Boolean {
        val factory = appComponentFactory?.trim()?.lowercase().orEmpty()
        val appCls = applicationClassName?.trim()?.lowercase().orEmpty()
        if (factory.isNotEmpty() && PMS_KILLER_TOKENS.any { factory.contains(it) }) return true
        if (appCls.isNotEmpty() && PMS_KILLER_TOKENS.any { appCls.contains(it) }) return true
        return false
    }

    /**
     * `/proc/self/fd/<fd>` sembolik bağlantı hedeflerinde enjekte edilmiş Frida/LSPatch/Magisk ajanlarını tespit eder.
     */
    fun hasSuspiciousFdTargets(fdTargets: Collection<String>): Boolean =
        fdTargets.any { target ->
            val lower = target.trim().lowercase()
            lower.isNotEmpty() && SUSPICIOUS_FD_TOKENS.any { token -> lower.contains(token) }
        }

    /**
     * `/proc/net/tcp` veya `/proc/net/tcp6` çıktısında dinlemede (`st == 0A`) olan Frida sunucu portlarını tespit eder.
     */
    fun hasFridaListeningPort(procNetTcpContent: String): Boolean {
        procNetTcpContent.lineSequence().drop(1).forEach { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size >= 4) {
                val localAddr = parts[1]
                val stateHex = parts[3].uppercase()
                val portHex = localAddr.substringAfter(':', "").uppercase()
                if (stateHex == "0A" && portHex in FRIDA_HEX_PORTS) {
                    return true
                }
            }
        }
        return false
    }

    fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.trim().toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun parseTracerPid(procStatusContent: String): Int {
        procStatusContent.lineSequence().forEach { line ->
            if (line.startsWith("TracerPid:")) {
                return line.substringAfter("TracerPid:").trim().toIntOrNull() ?: 0
            }
        }
        return 0
    }

    fun hasFridaThreadName(threadNames: Collection<String>): Boolean =
        threadNames.any { raw ->
            val lower = raw.trim().lowercase()
            FRIDA_THREAD_TOKENS.any { token ->
                lower == token || lower.contains("frida") || lower.contains("gum-js") || lower.contains("linjector")
            }
        }

    fun evaluate(
        packageName: String,
        isDebugBuild: Boolean,
        signingCertSha256List: Collection<String>,
        installerPackageName: String?,
        isDebuggableFlagSet: Boolean = false,
        isDebuggerAttached: Boolean = false,
        isPtraceDetected: Boolean = false,
        isHookDetected: Boolean = false,
        isPmsSignatureSpoofDetected: Boolean = false,
        isFridaThreadDetected: Boolean = false,
        isRootDetected: Boolean = false,
        dataDirPath: String? = null,
        apkSourcePath: String? = null,
        appLabel: String? = null
    ): IntegrityReport {
        val normalizedCerts = signingCertSha256List.map {
            it.replace(":", "").trim().lowercase()
        }
        val certPrefix = normalizedCerts.firstOrNull()?.take(16) ?: "none"
        val installerClean = installerPackageName?.take(60) ?: "sideload"
        val brandMismatch = appLabel != null && sha256Hex(appLabel) != EXPECTED_APP_NAME_SHA256
        val virtualContainer = isSuspiciousVirtualContainerPath(dataDirPath, EXPECTED_PACKAGE_NAME)
        val tamperedApkPath = !isDebugBuild && isTamperedApkSourcePath(apkSourcePath, EXPECTED_PACKAGE_NAME)

        val status = when {
            packageName != EXPECTED_PACKAGE_NAME -> IntegrityStatus.CLONED_PACKAGE
            brandMismatch -> IntegrityStatus.CLONED_BRAND
            virtualContainer -> IntegrityStatus.VIRTUAL_CONTAINER_DETECTED
            tamperedApkPath -> IntegrityStatus.APK_PATH_TAMPERED
            isPmsSignatureSpoofDetected -> IntegrityStatus.PMS_SIGNATURE_SPOOF
            isDebugBuild -> IntegrityStatus.AUTHENTIC
            isDebuggableFlagSet -> IntegrityStatus.DEBUGGABLE_MANIFEST
            isDebuggerAttached -> IntegrityStatus.DEBUGGER_ATTACHED
            isPtraceDetected -> IntegrityStatus.PTRACE_DETECTED
            isHookDetected -> IntegrityStatus.HOOK_DETECTED
            isFridaThreadDetected -> IntegrityStatus.FRIDA_THREAD_DETECTED
            isRootDetected -> IntegrityStatus.ROOT_DETECTED
            normalizedCerts.any { it in TRUSTED_RELEASE_CERTS } -> IntegrityStatus.AUTHENTIC
            else -> IntegrityStatus.UNAUTHORIZED_SIGNER
        }

        return IntegrityReport(
            status = status,
            reportedPackage = packageName.take(80),
            certPrefix = certPrefix,
            installer = installerClean
        )
    }

    fun isAuthentic(
        packageName: String,
        isDebugBuild: Boolean,
        signingCertSha256List: Collection<String>,
        installerPackageName: String?,
        isDebuggableFlagSet: Boolean = false,
        isDebuggerAttached: Boolean = false,
        isPtraceDetected: Boolean = false,
        isHookDetected: Boolean = false,
        isPmsSignatureSpoofDetected: Boolean = false,
        isFridaThreadDetected: Boolean = false,
        isRootDetected: Boolean = false,
        dataDirPath: String? = null,
        apkSourcePath: String? = null,
        appLabel: String? = null
    ): Boolean = evaluate(
        packageName = packageName,
        isDebugBuild = isDebugBuild,
        signingCertSha256List = signingCertSha256List,
        installerPackageName = installerPackageName,
        isDebuggableFlagSet = isDebuggableFlagSet,
        isDebuggerAttached = isDebuggerAttached,
        isPtraceDetected = isPtraceDetected,
        isHookDetected = isHookDetected,
        isPmsSignatureSpoofDetected = isPmsSignatureSpoofDetected,
        isFridaThreadDetected = isFridaThreadDetected,
        isRootDetected = isRootDetected,
        dataDirPath = dataDirPath,
        apkSourcePath = apkSourcePath,
        appLabel = appLabel
    ).isAuthentic
}
