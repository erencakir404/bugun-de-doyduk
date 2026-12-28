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
    fun `asset vault v3 split-key envelope encrypts decrypts for official certs binds AAD and rejects bit flip`() {
        val secret = """{"title":"Ton Balıklı Nohut Salatası","kcal":410}"""
        val encrypted = AssetVault.encrypt(secret)
        // Yeni zarf BDDV3 başlığıyla mühürlenmeli
        assertEquals("BDDV3", String(encrypted.copyOfRange(0, 5), Charsets.UTF_8))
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
        // Doğru sertifika olsa bile klon paket adıyla AAD + KEK uyuşmazlığından AÇILAMAZ
        try {
            AssetVault.decryptForInstall(
                encrypted,
                "com.cloned.bugundedoyduk",
                listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256)
            )
            fail("Cloned package name must fail AAD + KEK unwrapping")
        } catch (_: SecurityException) {
            // Expected
        }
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
    fun `detects rootless PMS signature killer LSPatch fd symlinks and Frida listening ports`() {
        assertFalse(
            AppIntegrityPolicy.isSuspiciousComponentFactoryOrAppClass(
                "androidx.core.app.CoreComponentFactory",
                "com.erencakir.bugundedoyduk.BugundeDoydukApp"
            )
        )
        assertTrue(
            AppIntegrityPolicy.isSuspiciousComponentFactoryOrAppClass(
                "org.lsposed.lspatch.metaloader.LSPAppComponentFactoryStub",
                "com.erencakir.bugundedoyduk.BugundeDoydukApp"
            )
        )
        assertTrue(
            AppIntegrityPolicy.isSuspiciousComponentFactoryOrAppClass(
                null,
                "bin.mt.signature.KillerApplication"
            )
        )

        assertFalse(AppIntegrityPolicy.hasSuspiciousFdTargets(listOf("/dev/null", "socket:[12485]", "/data/app/base.apk")))
        assertTrue(AppIntegrityPolicy.hasSuspiciousFdTargets(listOf("/dev/null", "/data/local/tmp/re.frida.server/frida-agent-64.so")))
        assertTrue(AppIntegrityPolicy.hasSuspiciousFdTargets(listOf("anon_inode:[linjector]")))

        val cleanTcp = """
            sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt   uid  timeout inode
             0: 0100007F:1F90 00000000:0000 0A 00000000:00000000 00:00000000 00000000  1000        0 12345
        """.trimIndent()
        val fridaTcp = """
            sl  local_address rem_address   st tx_queue rx_queue tr tm->when retrnsmt   uid  timeout inode
             0: 00000000:69A2 00000000:0000 0A 00000000:00000000 00:00000000 00000000     0        0 54321
        """.trimIndent()
        assertFalse(AppIntegrityPolicy.hasFridaListeningPort(cleanTcp))
        assertTrue(AppIntegrityPolicy.hasFridaListeningPort(fridaTcp))

        val pmsSpoofReport = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = AppIntegrityPolicy.PLAY_STORE_INSTALLER,
            isPmsSignatureSpoofDetected = true
        )
        assertFalse(pmsSpoofReport.isAuthentic)
        assertEquals(IntegrityStatus.PMS_SIGNATURE_SPOOF, pmsSpoofReport.status)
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
    fun `detects virtual app cloner containers tampered apk paths and root su`() {
        // Orijinal Xiaomi / Android kurulum yolları temiz geçmeli
        assertFalse(
            AppIntegrityPolicy.isSuspiciousVirtualContainerPath("/data/user/0/com.erencakir.bugundedoyduk")
        )
        assertFalse(
            AppIntegrityPolicy.isTamperedApkSourcePath("/data/app/~~W7Hkkw==/com.erencakir.bugundedoyduk-GMTDF==/base.apk")
        )

        // Parallel Space / VirtualApp klon konteynerleri yakalanmalı
        assertTrue(
            AppIntegrityPolicy.isSuspiciousVirtualContainerPath(
                "/data/user/0/com.lody.virtual/virtual/data/user/0/com.erencakir.bugundedoyduk"
            )
        )
        assertTrue(
            AppIntegrityPolicy.isSuspiciousVirtualContainerPath("/data/user/0/com.parallel.space.lite/com.erencakir.bugundedoyduk")
        )

        // /sdcard veya /data/local/tmp üzerinden enjekte edilen APK yolları yakalanmalı
        assertTrue(AppIntegrityPolicy.isTamperedApkSourcePath("/sdcard/Download/base.apk"))
        assertTrue(AppIntegrityPolicy.isTamperedApkSourcePath("/data/local/tmp/com.erencakir.bugundedoyduk.apk"))

        val clonerReport = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = null,
            dataDirPath = "/data/user/0/io.va.exposed/virtual/data/user/0/com.erencakir.bugundedoyduk"
        )
        assertEquals(IntegrityStatus.VIRTUAL_CONTAINER_DETECTED, clonerReport.status)

        val rootReport = AppIntegrityPolicy.evaluate(
            packageName = AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
            isDebugBuild = false,
            signingCertSha256List = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256),
            installerPackageName = null,
            isRootDetected = true
        )
        assertEquals(IntegrityStatus.ROOT_DETECTED, rootReport.status)
    }

    @Test
    fun `runtime secret vault encrypts BuildConfig keys without plaintext and seals preference hmac`() {
        val fakeKey = "sk_test_secret_voice_key_998877"
        val hexVault = RuntimeSecretVault.encryptToHex(fakeKey)
        assertFalse(hexVault.contains("sk_"))
        assertFalse(hexVault.contains("voice"))

        // Her iki resmi sertifikayla da açılır
        assertEquals(
            fakeKey,
            RuntimeSecretVault.decryptFromHex(
                hexVault,
                AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256)
            )
        )
        assertEquals(
            fakeKey,
            RuntimeSecretVault.decryptFromHex(
                hexVault,
                AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                listOf(AppIntegrityPolicy.PLAY_SIGNING_CERT_SHA256)
            )
        )

        // Klon/sahte imzayla açılamaz
        try {
            RuntimeSecretVault.decryptFromHex(
                hexVault,
                AppIntegrityPolicy.EXPECTED_PACKAGE_NAME,
                listOf("1111111111111111111111111111111111111111111111111111111111111111")
            )
            fail("Unauthorized cert must not unwrap RuntimeSecretVault")
        } catch (_: SecurityException) {
            // Expected
        }

        // Yerel oturum tercihi HMAC mührü kurcalamayı yakalar
        val certs = listOf(AppIntegrityPolicy.RELEASE_CERT_SHA256)
        val tag = RuntimeSecretVault.computePreferenceHmac("uid_abc", AppIntegrityPolicy.EXPECTED_PACKAGE_NAME, certs)
        assertTrue(RuntimeSecretVault.verifyPreferenceHmac("uid_abc", tag, AppIntegrityPolicy.EXPECTED_PACKAGE_NAME, certs))
        assertFalse(RuntimeSecretVault.verifyPreferenceHmac("uid_hacked_admin", tag, AppIntegrityPolicy.EXPECTED_PACKAGE_NAME, certs))
    }

    @Test
    fun `validates manifest copyright provenance APK sig block v2 magic and KernelSU APatch tokens`() {
        assertTrue(
            AppIntegrityPolicy.isValidCopyrightProvenance(
                "FSEK-5846:com.erencakir.bugundedoyduk:8af246ee57a8da80:2f3c9bce9f9aea89"
            )
        )
        assertFalse(AppIntegrityPolicy.isValidCopyrightProvenance(null))
        assertFalse(AppIntegrityPolicy.isValidCopyrightProvenance("FSEK-5846:com.fake.clone:1234567890abcdef"))

        val fakeApkTail = ("padding..." + "APK Sig Block 42" + "...end").toByteArray()
        assertTrue(AppIntegrityPolicy.hasApkSigBlockMagic(fakeApkTail))
        assertFalse(AppIntegrityPolicy.hasApkSigBlockMagic("no-signature-block-here".toByteArray()))

        assertTrue(AppIntegrityPolicy.hasSuspiciousFdTargets(listOf("/data/adb/kernelsu/bin")))
        assertTrue(AppIntegrityPolicy.hasSuspiciousFdTargets(listOf("/data/adb/apatch/kp")))
        assertTrue(AppIntegrityPolicy.hasSuspiciousFdTargets(listOf("memfd:frida-agent")))
    }
}
