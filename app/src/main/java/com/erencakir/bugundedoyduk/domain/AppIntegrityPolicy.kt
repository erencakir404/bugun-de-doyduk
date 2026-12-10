package com.erencakir.bugundedoyduk.domain

enum class IntegrityStatus {
    AUTHENTIC,
    CLONED_PACKAGE,
    DEBUGGABLE_MANIFEST,
    DEBUGGER_ATTACHED,
    HOOK_DETECTED,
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
 * Uygulama kimlik, imza bütünlüğü ve anti-tersine mühendislik kural motoru (saf Kotlin).
 *
 * - Paket adı değiştirilmiş (klonlanmış) APK'ları reddeder.
 * - Release derlemelerinde manifest kurcalanmışsa (android:debuggable="true"), canlı hata
 *   ayıklayıcı bağlıysa veya Frida/Xposed/Substrate kancası tespit edildiyse reddeder.
 * - Yalnızca resmi geliştirici yükleme sertifikasını veya resmi Google Play App Signing
 *   SHA-256 sertifikasını kabul eder (paket kurucu adı tek başına yeterli sayılmaz).
 */
object AppIntegrityPolicy {
    const val EXPECTED_PACKAGE_NAME = "com.erencakir.bugundedoyduk"
    const val RELEASE_CERT_SHA256 = "8af246ee57a8da8061cf1bdefccc380704e5beb1a394b67a14c44c2e72a49b87"
    const val PLAY_SIGNING_CERT_SHA256 = "2f3c9bce9f9aea89c532212e2c6c2f8535ab660b33e37f2e8044c28e81e24d6a"
    val TRUSTED_RELEASE_CERTS = setOf(RELEASE_CERT_SHA256, PLAY_SIGNING_CERT_SHA256)
    const val PLAY_STORE_INSTALLER = "com.android.vending"

    fun evaluate(
        packageName: String,
        isDebugBuild: Boolean,
        signingCertSha256List: Collection<String>,
        installerPackageName: String?,
        isDebuggableFlagSet: Boolean = false,
        isDebuggerAttached: Boolean = false,
        isHookDetected: Boolean = false
    ): IntegrityReport {
        val normalizedCerts = signingCertSha256List.map {
            it.replace(":", "").trim().lowercase()
        }
        val certPrefix = normalizedCerts.firstOrNull()?.take(16) ?: "none"
        val installerClean = installerPackageName?.take(60) ?: "sideload"

        val status = when {
            packageName != EXPECTED_PACKAGE_NAME -> IntegrityStatus.CLONED_PACKAGE
            isDebugBuild -> IntegrityStatus.AUTHENTIC
            isDebuggableFlagSet -> IntegrityStatus.DEBUGGABLE_MANIFEST
            isDebuggerAttached -> IntegrityStatus.DEBUGGER_ATTACHED
            isHookDetected -> IntegrityStatus.HOOK_DETECTED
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
        isHookDetected: Boolean = false
    ): Boolean = evaluate(
        packageName = packageName,
        isDebugBuild = isDebugBuild,
        signingCertSha256List = signingCertSha256List,
        installerPackageName = installerPackageName,
        isDebuggableFlagSet = isDebuggableFlagSet,
        isDebuggerAttached = isDebuggerAttached,
        isHookDetected = isHookDetected
    ).isAuthentic
}
