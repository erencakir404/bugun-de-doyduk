package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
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
        val report = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
            isDebuggableFlagSet = true
        )
        assertFalse(report.isAuthentic)
        assertEquals(IntegrityStatus.DEBUGGABLE_MANIFEST, report.status)
    }

    @Test
    fun `reports cloned package reason and truncated cert prefix for tamper canary`() {
        val report = AppIntegrityPolicy.evaluate(
            packageName = "com.stealer.clonedapp",
            isDebugBuild = false,
            signingCertSha256List = listOf("AA:BB:CC:DD:EE:FF:00:11:22:33:44:55:66:77:88:99"),
            installerPackageName = null
        )
        assertFalse(report.isAuthentic)
        assertEquals(IntegrityStatus.CLONED_PACKAGE, report.status)
        assertEquals("aabbccddeeff0011", report.certPrefix)
        assertEquals("sideload", report.installer)
    }

    @Test
    fun `reports unauthorized signer reason on tampered APK`() {
        val report = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf("deadbeef1234567890abcdef"),
            installerPackageName = null
        )
        assertFalse(report.isAuthentic)
        assertEquals(IntegrityStatus.UNAUTHORIZED_SIGNER, report.status)
    }
}
