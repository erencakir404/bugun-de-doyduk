package com.erencakir.bugundedoyduk.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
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
    fun `accepts official Play Store installation with exact Play App Signing certificate`() {
        assertTrue(
            AppIntegrityPolicy.isAuthentic(
                packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                isDebugBuild = false,
                signingCertSha256List = listOf(AppIntegrityPolicy.PLAY_SIGNING_CERT_SHA256),
                installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER
            )
        )
    }

    @Test
    fun `rejects unauthorized certificate even if installer claims Play Store`() {
        val report = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf("11223344556677889900aabbccddeeff11223344556677889900aabbccddeeff"),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER
        )
        assertFalse(report.isAuthentic)
        assertEquals(IntegrityStatus.UNAUTHORIZED_SIGNER, report.status)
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
    fun `rejects release build with live debugger attached`() {
        val report = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
            isDebuggerAttached = true
        )
        assertFalse(report.isAuthentic)
        assertEquals(IntegrityStatus.DEBUGGER_ATTACHED, report.status)
    }

    @Test
    fun `rejects release build with Frida or Xposed hook detected`() {
        val report = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
            isHookDetected = true
        )
        assertFalse(report.isAuthentic)
        assertEquals(IntegrityStatus.HOOK_DETECTED, report.status)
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
    fun `rejects renamed cloned app label via SHA-256 brand hash`() {
        val ok = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = null,
            appLabel = "Bugün de Doyduk"
        )
        assertTrue(ok.isAuthentic)

        val cloned = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = null,
            appLabel = "Bugün ne Yesek"
        )
        assertFalse(cloned.isAuthentic)
        assertEquals(IntegrityStatus.CLONED_BRAND, cloned.status)
    }

    @Test
    fun `asset vault v2 envelope encrypts decrypts for both official certs rejects fake cert and bit flip`() {
        val secret = """{"title":"Ton Balıklı Nohut Salatası","kcal":410}"""
        val encrypted = AssetVault.encrypt(secret)
        assertFalse(String(encrypted).contains("Nohut"))

        // Yerel upload sertifikası ile çözülür
        assertEquals(
            secret,
            AssetVault.decryptForInstall(
                encrypted,
                AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256)
            )
        )
        // Google Play App Signing sertifikası ile de çözülür
        assertEquals(
            secret,
            AssetVault.decryptForInstall(
                encrypted,
                AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                listOf(AppIntegrityPolicy.PLAY_SIGNING_CERT_SHA256)
            )
        )
        // Sahte/klon sertifika ile MATEMATİKSEL OLARAK AÇILAMAZ
        try {
            AssetVault.decryptForInstall(
                encrypted,
                AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                listOf("deadbeef00000000000000000000000000000000000000000000000000000000")
            )
            fail("Fake signing cert must never unwrap DEK")
        } catch (_: SecurityException) {
            // Expected
        }
        // Tek bit kurcalanırsa HMAC-SHA256 mührü reddeder
        val tampered = encrypted.copyOf()
        tampered[tampered.size - 40] = (tampered[tampered.size - 40].toInt() xor 0x01).toByte()
        try {
            AssetVault.decrypt(tampered)
            fail("Tampered ciphertext must fail outer HMAC-SHA256 verification")
        } catch (_: SecurityException) {
            // Expected
        }
    }

    @Test
    fun `pbkdf2 v2 password hash uses unique salt and constant time verification`() {
        val h1 = AuthValidator.hashPassword("test@kyk.edu.tr", "gizliSifre123")
        val h2 = AuthValidator.hashPassword("test@kyk.edu.tr", "gizliSifre123")
        assertTrue(h1.startsWith("pbkdf2_v2\$65536\$"))
        assertFalse("Her kayıtta benzersiz tuz üretilmeli", h1 == h2)
        assertTrue(AuthValidator.verifyPassword("test@kyk.edu.tr", "gizliSifre123", h1))
        assertTrue(AuthValidator.verifyPassword("TEST@KYK.EDU.TR", "gizliSifre123", h2))
        assertFalse(AuthValidator.verifyPassword("test@kyk.edu.tr", "yanlisSifre", h1))
    }

    @Test
    fun `detects native ptrace TracerPid and renamed Frida thread names`() {
        assertEquals(0, AppIntegrityPolicy.parseTracerPid("Name:\tbugundedoyduk\nTracerPid:\t0\nUid:\t10245"))
        assertEquals(4215, AppIntegrityPolicy.parseTracerPid("Name:\tbugundedoyduk\nTracerPid:\t4215\nUid:\t10245"))

        assertFalse(AppIntegrityPolicy.hasFridaThreadName(listOf("main", "Binder:1234_1", "RenderThread")))
        assertTrue(AppIntegrityPolicy.hasFridaThreadName(listOf("main", "gum-js-loop", "RenderThread")))
        assertTrue(AppIntegrityPolicy.hasFridaThreadName(listOf("pool-frida")))

        val ptraceReport = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
            isPtraceDetected = true
        )
        assertFalse(ptraceReport.isAuthentic)
        assertEquals(IntegrityStatus.PTRACE_DETECTED, ptraceReport.status)

        val fridaReport = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
            isFridaThreadDetected = true
        )
        assertFalse(fridaReport.isAuthentic)
        assertEquals(IntegrityStatus.FRIDA_THREAD_DETECTED, fridaReport.status)
    }

    @Test
    fun genericGlibThreadNamesAreNotTreatedAsFrida() {
        assertFalse(AppIntegrityPolicy.hasFridaThreadName(listOf("gmain", "gdbus", "main")))
        assertTrue(AppIntegrityPolicy.hasFridaThreadName(listOf("gmain", "frida-helper")))
    }

    @Test
    fun legacySha256PasswordHashNeedsRehash() {
        assertTrue(AuthValidator.needsRehash("ab".repeat(32)))
        assertFalse(AuthValidator.needsRehash(AuthValidator.hashPassword("a@b.co", "guclu123")))
        assertFalse(AuthValidator.needsRehash(""))
    }
}
