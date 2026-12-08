package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIntegrityPolicyUnitTest {

    @Test
    fun `accepts genuine release certificate`() {
        assertTrue(
            AppIntegrityPolicy.isAuthentic(
                packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                isDebugBuild = false,
                signingCertSha256List = listOf("8A:F2:46:EE:57:A8:DA:80:61:CF:1B:DE:FC:CC:38:07:04:E5:BE:B1:A3:94:B6:7A:14:C4:4C:2E:72:A4:9B:87"),
                installerPackageName = null
            )
        )
    }

    @Test
    fun `accepts official Play Store installation with Play App Signing`() {
        assertTrue(
            AppIntegrityPolicy.isAuthentic(
                packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                isDebugBuild = false,
                signingCertSha256List = listOf("11223344556677889900aabbccddeeff11223344556677889900aabbccddeeff"),
                installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER
            )
        )
    }

    @Test
    fun `rejects cloned package name even in debug`() {
        assertFalse(
            AppIntegrityPolicy.isAuthentic(
                packageName = "com.fake.cloneapp",
                isDebugBuild = true,
                signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
                installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER
            )
        )
    }

    @Test
    fun `rejects tampered sideloaded release APK signed with unauthorized key`() {
        assertFalse(
            AppIntegrityPolicy.isAuthentic(
                packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                isDebugBuild = false,
                signingCertSha256List = listOf("deadbeef00000000000000000000000000000000000000000000000000000000"),
                installerPackageName = null
            )
        )
    }

    @Test
    fun `rejects repackaged release APK with debuggable flag enabled`() {
        assertFalse(
            AppIntegrityPolicy.isAuthentic(
                packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                isDebugBuild = false,
                signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
                installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
                isDebuggableFlagSet = true
            )
        )
    }
}
