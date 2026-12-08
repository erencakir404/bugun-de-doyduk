package com.erencakir.bugundedoyduk.data.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.domain.AppIntegrityPolicy
import java.security.MessageDigest

/**
 * Çalışma zamanı APK imza ve paket bütünlüğü doğrulayıcısı.
 * Klonlanmış veya yetkisiz anahtarla yeniden imzalanmış APK'ların
 * bulut Firebase servislerine ve API kotasına erişimini engeller.
 */
object AppIntegrityGuard {
    private const val TAG = "AppIntegrity"

    @Volatile
    private var cachedResult: Boolean? = null

    fun isAuthenticInstall(context: Context): Boolean {
        cachedResult?.let { return it }
        val appContext = context.applicationContext
        val result = runCatching {
            val certs = readSigningSha256(appContext)
            val installer = readInstallerPackage(appContext)
            val isDebuggableFlag = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            AppIntegrityPolicy.isAuthentic(
                packageName = appContext.packageName,
                isDebugBuild = BuildConfig.DEBUG,
                signingCertSha256List = certs,
                installerPackageName = installer,
                isDebuggableFlagSet = isDebuggableFlag
            )
        }.getOrDefault(false)

        if (!result) {
            Log.w(TAG, "Integrity verification failed for package=${appContext.packageName}")
        }
        cachedResult = result
        return result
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
