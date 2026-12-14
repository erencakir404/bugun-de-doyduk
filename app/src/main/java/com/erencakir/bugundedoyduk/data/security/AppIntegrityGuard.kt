package com.erencakir.bugundedoyduk.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import android.util.Log
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.R
import com.erencakir.bugundedoyduk.domain.AppIntegrityPolicy
import com.erencakir.bugundedoyduk.domain.IntegrityReport
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Çalışma zamanı APK imza, paket, anti-debug ve anti-hook doğrulayıcısı + Klon Alarmı (Tamper Canary).
 *
 * - Klonlanmış, paket adı değiştirilmiş, debuggable yapılmış, Frida/Xposed enjekte edilmiş
 *   veya yetkisiz anahtarla yeniden imzalanmış APK'ları tespit eder.
 * - MainActivity açılışında tam kilit (Kill-Switch) uygular ve bulut erişimini keser.
 * - İhlal tespit edildiğinde kişisel veri TOPLAMADAN (sıfır PII) teknik ihbarı Firestore
 *   `security_alerts` koleksiyonuna gönderir; yalnızca yetkili yönetici hesabı okuyabilir.
 */
object AppIntegrityGuard {
    private const val TAG = "AppIntegrity"
    private const val PREFS_NAME = "bdd_integrity_canary"
    private const val KEY_LAST_ALERT_MS = "last_alert_epoch_ms"
    private const val ALERT_COOLDOWN_MS = 10L * 60L * 1000L // 10 dk

    @Volatile
    private var cachedReport: IntegrityReport? = null
    private val alertDispatched = AtomicBoolean(false)

    fun isAuthenticInstall(context: Context): Boolean {
        val report = evaluateInstall(context)
        if (!report.isAuthentic) {
            dispatchTamperCanaryOnce(context.applicationContext, report)
        }
        return report.isAuthentic
    }

    fun evaluateInstall(context: Context, forceRecheck: Boolean = false): IntegrityReport {
        if (!forceRecheck) {
            cachedReport?.let { return it }
        }
        val appContext = context.applicationContext
        val report = runCatching {
            val certs = readSigningSha256(appContext)
            val installer = readInstallerPackage(appContext)
            val isDebuggableFlag = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            val debuggerAttached = Debug.isDebuggerConnected() || Debug.waitingForDebugger()
            val ptraceDetected = detectPtraceTracer()
            val hookDetected = detectRuntimeHooks()
            val fridaThreadDetected = detectFridaThreads()
            val rootDetected = detectRootBinaries()
            val appLabel = runCatching { appContext.getString(R.string.app_name) }.getOrNull()
            AppIntegrityPolicy.evaluate(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = certs,
                installerPackageName = installer,
                isDebuggableFlagSet = isDebuggableFlag,
                isDebuggerAttached = debuggerAttached,
                isPtraceDetected = ptraceDetected,
                isHookDetected = hookDetected,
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
        cachedReport = report
        return report
    }

    private fun purgeSensitiveCaches(appContext: Context) {
        runCatching {
            File(appContext.cacheDir, "ai33_tts_cache").listFiles()?.forEach { it.delete() }
            File(appContext.cacheDir, "camera_photos").listFiles()?.forEach { it.delete() }
        }
    }

    private fun detectRootBinaries(): Boolean {
        if (BuildConfig.DEBUG) return false
        return runCatching {
            val suPaths = listOf(
                "/system/xbin/su",
                "/system/bin/su",
                "/sbin/su",
                "/system/sd/xbin/su",
                "/system/bin/failsafe/su",
                "/data/local/su",
                "/data/local/xbin/su",
                "/data/local/bin/su"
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

            val mapsFile = File("/proc/self/maps")
            if (mapsFile.canRead()) {
                val suspicious = listOf("frida-agent", "frida-gadget", "libxposed", "lsposed", "libsubstrate")
                mapsFile.bufferedReader().useLines { lines ->
                    lines.any { line ->
                        val lower = line.lowercase()
                        suspicious.any { token -> lower.contains(token) }
                    }
                }
            } else {
                false
            }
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

    /**
     * Çalışma zamanı kasa (AssetVault) çözümü için gerçek Android OS imza sertifikalarını döndürür.
     * Release derlemelerinde yalnızca OS'tan okunan gerçek sertifikalar kullanılır; klon/sahte
     * imzalı APK'da şifreli zarf matematiksel olarak açılamaz.
     */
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
        return signatures.map { sig ->
            sha256.digest(sig.toByteArray()).joinToString("") { "%02x".format(it) }
        }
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
