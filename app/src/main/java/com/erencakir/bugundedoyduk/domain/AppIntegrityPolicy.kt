package com.erencakir.bugundedoyduk.domain

enum class IntegrityStatus {
    AUTHENTIC,
    CLONED_PACKAGE,
    DEBUGGABLE_MANIFEST,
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
 * Uygulama kimlik ve imza bütünlüğü kural motoru (saf Kotlin, JVM test edilebilir).
 *
 * - Paket adı değiştirilmiş (klonlanmış) APK'ları reddeder.
 * - Release derlemelerinde manifest kurcalanmışsa (android:debuggable="true") reddeder.
 * - Yalnızca resmi geliştirici imza sertifikasını (SHA-256) veya resmi Google Play Store
 *   (Play App Signing) kurulumunu kabul eder.
 */
object AppIntegrityPolicy {
    const val EXPECTED_PACKAGE_NAME = "com.erencakir.bugundedoyduk"
    const val RELEASE_CERT_SHA256 = "8af246ee57a8da8061cf1bdefccc380704e5beb1a394b67a14c44c2e72a49b87"
    const val PLAY_STORE_INSTALLER = "com.android.vending"

    fun evaluate(
        packageName: String,
        isDebugBuild: Boolean,
        signingCertSha256List: Collection<String>,
        installerPackageName: String?,
        isDebuggableFlagSet: Boolean = false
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
            RELEASE_CERT_SHA256 in normalizedCerts -> IntegrityStatus.AUTHENTIC
            installerPackageName == PLAY_STORE_INSTALLER && normalizedCerts.isNotEmpty() ->
                IntegrityStatus.AUTHENTIC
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
        isDebuggableFlagSet: Boolean = false
    ): Boolean = evaluate(
        packageName = packageName,
        isDebugBuild = isDebugBuild,
        signingCertSha256List = signingCertSha256List,
        installerPackageName = installerPackageName,
        isDebuggableFlagSet = isDebuggableFlagSet
    ).isAuthentic
}
