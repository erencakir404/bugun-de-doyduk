package com.erencakir.bugundedoyduk.domain

/**
 * Uygulama kimlik ve imza bütünlüğü kural motoru (saf Kotlin, JVM test edilebilir).
 *
 * - Paket adı değiştirilmiş (klonlanmış) APK'ları reddeder.
 * - Release derlemelerinde yalnızca resmi geliştirici imza sertifikasını (SHA-256)
 *   veya resmi Google Play Store (Play App Signing) kurulumunu kabul eder.
 */
object AppIntegrityPolicy {
    const val EXPECTED_PACKAGE_NAME = "com.erencakir.bugundedoyduk"
    const val RELEASE_CERT_SHA256 = "8af246ee57a8da8061cf1bdefccc380704e5beb1a394b67a14c44c2e72a49b87"
    const val PLAY_STORE_INSTALLER = "com.android.vending"

    fun isAuthentic(
        packageName: String,
        isDebugBuild: Boolean,
        signingCertSha256List: Collection<String>,
        installerPackageName: String?,
        isDebuggableFlagSet: Boolean = false
    ): Boolean {
        if (packageName != EXPECTED_PACKAGE_NAME) return false
        if (isDebugBuild) return true
        // Yayın paketinde manifest kurcalanıp android:debuggable="true" yapıldıysa reddet
        if (isDebuggableFlagSet) return false

        val normalizedCerts = signingCertSha256List.map {
            it.replace(":", "").trim().lowercase()
        }
        if (RELEASE_CERT_SHA256 in normalizedCerts) return true
        // Google Play Store Play App Signing ile yeniden imzalanan resmi mağaza kurulumu
        if (installerPackageName == PLAY_STORE_INSTALLER && normalizedCerts.isNotEmpty()) return true
        return false
    }
}
