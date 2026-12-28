package com.erencakir.bugundedoyduk.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.system.Os
import android.util.Log
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.domain.AppIntegrityPolicy
import com.erencakir.bugundedoyduk.domain.IntegrityReport
import com.erencakir.bugundedoyduk.ui.components.RecipePhotoHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.lang.reflect.Proxy
import java.security.MessageDigest
import java.security.cert.CertificateFactory
import java.util.concurrent.atomic.AtomicBoolean
import java.util.jar.JarFile

/**
 * Çalışma zamanı APK imza, PMS kanca karşıtı disk-APK doğrulaması, anti-debug, anti-Frida/LSPatch
 * doğrulayıcısı + Klon Alarmı (Tamper Canary).
 */
object AppIntegrityGuard {
    private const val TAG = "AppIntegrity"
    private const val PREFS_NAME = "bdd_integrity_canary"
    private const val KEY_LAST_ALERT_MS = "last_alert_epoch_ms"
    private const val ALERT_COOLDOWN_MS = 10L * 60L * 1000L // 10 dk

    @Volatile
    private var cachedFastBootReport: IntegrityReport? = null
    @Volatile
    private var cachedDeepReport: IntegrityReport? = null
    @Volatile
    private var cachedSigningCerts: List<String>? = null
    @Volatile
    private var cachedApkDiskCertsKey: String? = null
    @Volatile
    private var cachedApkDiskCerts: Set<String> = emptySet()
    private val alertDispatched = AtomicBoolean(false)

    fun isAuthenticInstall(context: Context): Boolean {
        val report = evaluateInstall(context)
        if (!report.isAuthentic) {
            dispatchTamperCanaryOnce(context.applicationContext, report)
        }
        return report.isAuthentic
    }

    /**
     * Soğuk açılış için hafif (< 3 ms) ana iş parçacığı doğrulaması:
     * Paket adı, FLAG_DEBUGGABLE, debugger, PackageManager imza SHA-256,
     * ActivityThread.sPackageManager Java Proxy kancası ve imza katili sınıf denetimi.
     * 20 MB base.apk disk-arşiv taraması ve /proc/self/maps derin taraması
     * arka planda (`evaluateInstall`) 0 ms UI gecikmesiyle hemen arkasından çalışır.
     */
    fun evaluateFastBoot(context: Context): IntegrityReport {
        cachedDeepReport?.let { return it }
        cachedFastBootReport?.let { return it }
        val appContext = context.applicationContext
        val report = runCatching {
            val certs = readSigningSha256(appContext)
            val installer = readInstallerPackage(appContext)
            val isDebuggableFlag = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
            val pmsSpoof = detectPmsSignatureSpoofFast(appContext)
            val buildTagsRoot = !BuildConfig.DEBUG && Build.TAGS.orEmpty().contains("test-keys", ignoreCase = true)
            val appLabel = runCatching { appContext.getString(R.string.app_name) }.getOrNull()
            AppIntegrityPolicy.evaluate(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = certs,
                installerPackageName = installer,
                isDebuggableFlagSet = isDebuggableFlag,
                isDebuggerAttached = debuggerAttached,
                isPtraceDetected = false,
                isHookDetected = false,
                isPmsSignatureSpoofDetected = pmsSpoof,
                isFridaThreadDetected = false,
                isRootDetected = buildTagsRoot,
                dataDirPath = appContext.applicationInfo?.dataDir,
                apkSourcePath = appContext.applicationInfo?.sourceDir,
                appLabel = appLabel
            )
        }.getOrElse {
            AppIntegrityPolicy.evaluate(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = emptyList(),
                installerPackageName = null
            )
        }
        if (!report.isAuthentic) {
            Log.w(TAG, "FastBoot integrity failed: status=${report.status} pkg=${report.reportedPackage}")
            purgeSensitiveCaches(appContext)
            dispatchTamperCanaryOnce(appContext, report)
        }
        cachedFastBootReport = report
        return report
    }

    fun evaluateInstall(context: Context, forceRecheck: Boolean = false): IntegrityReport {
        if (!forceRecheck) {
            cachedDeepReport?.let { return it }
        }
        val appContext = context.applicationContext
        val report = runCatching {
            val certs = readSigningSha256(appContext)
            val installer = readInstallerPackage(appContext)
            val isDebuggableFlag = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
            val pmsSpoof = detectPmsSignatureSpoof(appContext, certs)
            val ptraceDetected = detectPtraceTracer()
            val hookDetected = detectRuntimeHooks()
            val fridaThreadDetected = detectFridaThreads()
            val rootDetected = detectRootBinaries()
            val provenanceTampered = !BuildConfig.DEBUG && !verifyManifestProvenance(appContext)
            val appLabel = if (provenanceTampered) "TAMPERED_PROVENANCE" else runCatching { appContext.getString(R.string.app_name) }.getOrNull()
            AppIntegrityPolicy.evaluate(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = certs,
                installerPackageName = installer,
                isDebuggableFlagSet = isDebuggableFlag,
                isDebuggerAttached = debuggerAttached,
                isPtraceDetected = ptraceDetected,
                isHookDetected = hookDetected,
                isPmsSignatureSpoofDetected = pmsSpoof,
                isFridaThreadDetected = fridaThreadDetected,
                isRootDetected = rootDetected,
                dataDirPath = appContext.applicationInfo?.dataDir,
                apkSourcePath = appContext.applicationInfo?.sourceDir,
                appLabel = appLabel
            )
        }.getOrElse {
            AppIntegrityPolicy.evaluate(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = emptyList(),
                installerPackageName = null
            )
        }

        if (!report.isAuthentic) {
            Log.w(TAG, "Integrity verification failed: status=${report.status} pkg=${report.reportedPackage}")
            purgeSensitiveCaches(appContext)
            dispatchTamperCanaryOnce(appContext, report)
        }
        cachedDeepReport = report
        return report
    }

    @Suppress("DEPRECATION")
    private fun verifyManifestProvenance(appContext: Context): Boolean {
        return runCatching {
            val pm = appContext.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(
                    appContext.packageName,
                    PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                )
            } else {
                pm.getApplicationInfo(appContext.packageName, PackageManager.GET_META_DATA)
            }
            val value = appInfo.metaData?.getString("com.erencakir.bugundedoyduk.COPYRIGHT_PROVENANCE")
            AppIntegrityPolicy.isValidCopyrightProvenance(value)
        }.getOrDefault(false)
    }

    private fun purgeSensitiveCaches(appContext: Context) {
        runCatching {
            RecipePhotoHelper.purgeTempCameraFiles(appContext)
            File(appContext.cacheDir, "ai33_tts_cache").listFiles()?.forEach { it.delete() }
            File(appContext.cacheDir, "voice_samples").listFiles()?.forEach { it.delete() }
            File(appContext.filesDir, "voice_samples").listFiles()?.forEach { it.delete() }
            File(appContext.filesDir, "voice_notes").listFiles()?.forEach { it.delete() }
        }
    }

    /**
     * MT Manager / NP Manager / LSPatch / AppCloner rootsuz PMS imza sahteciliği (Signature Killer) tespiti:
     * 1. `ActivityThread.sPackageManager` nesnesinin Java `Proxy` ile sarılıp sarılmadığını denetler.
     * 2. `appComponentFactory` ve `Application` sınıf adını bilinen enjektörlere karşı denetler.
     * 3. Bilinen PMS Killer / LSPatch sınıflarının ClassLoader'da varlığını kontrol eder.
     * 4. Disk üzerindeki gerçek `base.apk` (`sourceDir`) arşiv sertifikasını `PackageManager` yanıtıyla çapraz doğrular.
     */
    private fun detectPmsSignatureSpoofFast(appContext: Context): Boolean {
        return runCatching {
            val appInfo = appContext.applicationInfo
            val factoryName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                appInfo?.appComponentFactory
            } else null
            if (AppIntegrityPolicy.isSuspiciousComponentFactoryOrAppClass(factoryName, appContext.javaClass.name)) {
                return@runCatching true
            }

            // Bilinen rootsuz imza katili / LSPatch sınıfları
            val killerClasses = listOf(
                "bin.mt.signature.KillerApplication",
                "cc.binmt.signature.PmsHookApplication",
                "org.lsposed.lspatch.metaloader.LSPAppComponentFactoryStub",
                "org.lsposed.lspatch.loader.LSPLoader",
                "com.applisto.appcloner.classes.DefaultProvider",
                "np.manager.signature.PmsHook"
            )
            if (killerClasses.any { cls ->
                    runCatching { Class.forName(cls, false, appContext.classLoader); true }.getOrDefault(false)
                }
            ) {
                return@runCatching true
            }

            // ActivityThread.sPackageManager Java Dynamic Proxy kancası kontrolü
            runCatching {
                val atClass = Class.forName("android.app.ActivityThread")
                val pmField = atClass.getDeclaredField("sPackageManager").apply { isAccessible = true }
                val sPm = pmField.get(null)
                sPm != null && Proxy.isProxyClass(sPm.javaClass)
            }.getOrDefault(false)
        }.getOrDefault(false)
    }

    private fun detectPmsSignatureSpoof(appContext: Context, reportedCerts: List<String>): Boolean {
        if (detectPmsSignatureSpoofFast(appContext)) return true
        return runCatching {
            if (BuildConfig.DEBUG) return@runCatching false

            // Diskteki fiziksel APK dosyasının imzasıyla PackageManager'ın bildirdiği imzayı çapraz doğrula
            // (Dosya boyutu + son değişiklik zamanı anahtarıyla önbelleklenir — 20 MB APK her 15 sn'de yeniden açılmaz)
            val sourceApk = appContext.applicationInfo?.sourceDir?.let { File(it) }
            if (sourceApk != null && sourceApk.exists() && sourceApk.canRead() && reportedCerts.isNotEmpty()) {
                val normalizedReported = reportedCerts.map { it.replace(":", "").trim().lowercase() }.toSet()
                val apkKey = "${sourceApk.absolutePath}:${sourceApk.length()}:${sourceApk.lastModified()}"
                val archiveCerts = if (cachedApkDiskCertsKey == apkKey) {
                    cachedApkDiskCerts
                } else {
                    val fresh = readApkArchiveCertsFromDisk(appContext, sourceApk)
                    cachedApkDiskCerts = fresh
                    cachedApkDiskCertsKey = apkKey
                    fresh
                }
                if (archiveCerts.isNotEmpty() && archiveCerts.none { it in normalizedReported }) {
                    return@runCatching true
                }
            }
            false
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun readApkArchiveCertsFromDisk(context: Context, apkFile: File): Set<String> {
        val out = mutableSetOf<String>()
        val sha256 = MessageDigest.getInstance("SHA-256")
        // 1. PackageArchiveInfo ile doğrudan APK dosyasından oku
        runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val si = archiveInfo?.signingInfo
                if (si != null) {
                    if (si.hasMultipleSigners()) si.apkContentsSigners.toList()
                    else si.signingCertificateHistory.toList()
                } else emptyList()
            } else {
                archiveInfo?.signatures?.toList().orEmpty()
            }
            sigs.forEach { s ->
                out += sha256.digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
            }
        }
        // 2. V1 META-INF/*.RSA|DSA|EC varsa doğrudan X.509 sertifika baytlarından oku (PMS'yi tamamen baypas eder)
        runCatching {
            JarFile(apkFile, false).use { jar ->
                val entries = jar.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val upper = entry.name.uppercase()
                    if (upper.startsWith("META-INF/") &&
                        (upper.endsWith(".RSA") || upper.endsWith(".DSA") || upper.endsWith(".EC"))
                    ) {
                        jar.getInputStream(entry).use { stream ->
                            val cf = CertificateFactory.getInstance("X.509")
                            cf.generateCertificates(stream).forEach { cert ->
                                out += sha256.digest(cert.encoded).joinToString("") { "%02x".format(it) }
                            }
                        }
                    }
                }
            }
        }
        return out
    }

    private fun detectRootBinaries(): Boolean {
        if (BuildConfig.DEBUG) return false
        return runCatching {
            val buildTags = Build.TAGS.orEmpty()
            if (buildTags.contains("test-keys", ignoreCase = true)) return@runCatching true
            val suPaths = listOf(
                "/system/xbin/su",
                "/system/bin/su",
                "/sbin/su",
                "/vendor/bin/su",
                "/system/sd/xbin/su",
                "/system/bin/failsafe/su",
                "/data/local/su",
                "/data/local/xbin/su",
                "/data/local/bin/su",
                "/sbin/.magisk",
                "/data/adb/magisk",
                "/data/adb/ksu",
                "/data/adb/ap",
                "/system/bin/magisk"
            )
            suPaths.any { path -> File(path).exists() }
        }.getOrDefault(false)
    }

    private fun detectRuntimeHooks(): Boolean {
        if (BuildConfig.DEBUG) return false
        return runCatching {
            val hookClasses = listOf(
                "de.robv.android.xposed.XposedBridge",
                "de.robv.android.xposed.XposedHelpers",
                "com.saurik.substrate.MS"
            )
            if (hookClasses.any { name ->
                    runCatching { Class.forName(name, false, javaClass.classLoader); true }.getOrDefault(false)
                }
            ) {
                return@runCatching true
            }

            // 1. /proc/self/maps bellek eşlemeleri taraması
            val mapsFile = File("/proc/self/maps")
            if (mapsFile.canRead()) {
                val suspicious = listOf(
                    "frida-agent", "frida-gadget", "libgadget", "libxposed",
                    "lsposed", "lspatch", "libsubstrate", "zygisk", "riru",
                    "libwhale", "libsandhook", "libpine", "dobby"
                )
                val foundInMaps = mapsFile.bufferedReader().useLines { lines ->
                    lines.any { line ->
                        suspicious.any { token -> line.contains(token, ignoreCase = true) }
                    }
                }
                if (foundInMaps) return@runCatching true
            }

            // 2. /proc/self/fd açık dosya tanıtıcı sembolik bağlantı taraması (linjector / frida-agent)
            val fdDir = File("/proc/self/fd")
            val fdEntries = fdDir.listFiles()
            if (fdEntries != null) {
                val targets = fdEntries.take(128).mapNotNull { f ->
                    runCatching { Os.readlink(f.absolutePath) }.getOrNull()
                }
                if (AppIntegrityPolicy.hasSuspiciousFdTargets(targets)) return@runCatching true
            }

            // 3. /proc/net/tcp & tcp6 yerel Frida sunucu portları (27042 / 27043)
            val tcp4 = File("/proc/net/tcp")
            if (tcp4.canRead() && AppIntegrityPolicy.hasFridaListeningPort(tcp4.readText())) {
                return@runCatching true
            }
            val tcp6 = File("/proc/net/tcp6")
            if (tcp6.canRead() && AppIntegrityPolicy.hasFridaListeningPort(tcp6.readText())) {
                return@runCatching true
            }

            false
        }.getOrDefault(false)
    }

    private fun detectPtraceTracer(): Boolean {
        if (BuildConfig.DEBUG) return false
        return runCatching {
            val statusFile = File("/proc/self/status")
            if (statusFile.canRead()) {
                AppIntegrityPolicy.parseTracerPid(statusFile.readText()) != 0
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun detectFridaThreads(): Boolean {
        if (BuildConfig.DEBUG) return false
        return runCatching {
            val taskDir = File("/proc/self/task")
            val children = taskDir.listFiles() ?: return@runCatching false
            val names = children.mapNotNull { tidDir ->
                runCatching {
                    val comm = File(tidDir, "comm")
                    if (comm.canRead()) comm.readText().trim() else null
                }.getOrNull()
            }
            AppIntegrityPolicy.hasFridaThreadName(names)
        }.getOrDefault(false)
    }

    private fun dispatchTamperCanaryOnce(appContext: Context, report: IntegrityReport) {
        if (!alertDispatched.compareAndSet(false, true)) return
        runCatching {
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            val last = prefs.getLong(KEY_LAST_ALERT_MS, 0L)
            if (now - last < ALERT_COOLDOWN_MS) return

            val fbApp = FirebaseApp.getApps(appContext).firstOrNull()
                ?: FirebaseApp.initializeApp(appContext)
                ?: return

            val alertPayload = mapOf(
                "reason" to report.status.name,
                "reportedPackage" to report.reportedPackage.take(80),
                "certPrefix" to report.certPrefix.take(24),
                "installer" to report.installer.take(60),
                "appVersion" to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})".take(30),
                "createdAt" to now
            )

            FirebaseFirestore.getInstance(fbApp)
                .collection("security_alerts")
                .add(alertPayload)
                .addOnSuccessListener {
                    prefs.edit().putLong(KEY_LAST_ALERT_MS, now).apply()
                }
        }
    }

    fun getRuntimeVaultCerts(context: Context): List<String> {
        val liveCerts = runCatching { readSigningSha256(context.applicationContext) }.getOrDefault(emptyList())
        return if (BuildConfig.DEBUG) {
            liveCerts + AppIntegrityPolicy.RELEASE_CERT_SHA256
        } else {
            liveCerts
        }
    }

    @Suppress("DEPRECATION")
    private fun readSigningSha256(context: Context): List<String> {
        cachedSigningCerts?.let { return it }
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            val signingInfo = info.signingInfo ?: return emptyList()
            if (signingInfo.hasMultipleSigners()) {
                signingInfo.apkContentsSigners.toList()
            } else {
                signingInfo.signingCertificateHistory.toList()
            }
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
                .signatures?.toList().orEmpty()
        }
        val sha256 = MessageDigest.getInstance("SHA-256")
        val result = signatures.map { sig ->
            sha256.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
        if (result.isNotEmpty()) {
            cachedSigningCerts = result
        }
        return result
    }

    @Suppress("DEPRECATION")
    private fun readInstallerPackage(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                pm.getInstallerPackageName(context.packageName)
            }
        }.getOrNull()
    }
}
