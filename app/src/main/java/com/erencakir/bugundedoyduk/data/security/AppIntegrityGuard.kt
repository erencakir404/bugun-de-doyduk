package com.erencakir.bugundedoyduk.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.domain.AppIntegrityPolicy
import com.erencakir.bugundedoyduk.domain.IntegrityReport
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Çalışma zamanı APK imza, paket ve anti-debug bütünlük doğrulayıcısı + Klon Alarmı (Tamper Canary).
 *
 * - Klonlanmış, paket adı değiştirilmiş veya yetkisiz anahtarla yeniden imzalanmış APK'ların
 *   bulut Firebase servislerine erişimini engeller.
 * - İhlal tespit edildiğinde kişisel veri TOPLAMADAN (sıfır PII; KVKK/Play Store uyumlu)
 *   24 saatte en fazla 1 kez yalnızca teknik ihbarı Firestore `security_alerts` koleksiyonuna
 *   gönderir; yalnızca proje sahibi Firebase Console'dan okuyabilir.
 */
object AppIntegrityGuard {
    private const val TAG = "AppIntegrity"
    private const val PREFS_NAME = "bdd_integrity_canary"
    private const val KEY_LAST_ALERT_MS = "last_alert_epoch_ms"
    private const val ALERT_COOLDOWN_MS = 24L * 60L * 60L * 1000L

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

    fun evaluateInstall(context: Context): IntegrityReport {
        cachedReport?.let { return it }
        val appContext = context.applicationContext
        val report = runCatching {
            val certs = readSigningSha256(appContext)
            val installer = readInstallerPackage(appContext)
            val isDebuggableFlag = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            AppIntegrityPolicy.evaluate(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = certs,
                installerPackageName = installer,
                isDebuggableFlagSet = isDebuggableFlag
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
        }
        cachedReport = report
        return report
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
