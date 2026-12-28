package com.erencakir.bugundedoyduk.data.remote

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.erencakir.bugundedoyduk.BuildConfig
import com.erencakir.bugundedoyduk.R
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

data class RemoteReleaseNotice(
    val versionCode: Int,
    val versionName: String,
    val releaseNotes: String,
    val mandatory: Boolean
)

/**
 * Yeni sürüm yayınlandığında hem arka planda (6 saatlik `PriceSyncWorker`) sistem bildirimi gönderen
 * hem de uygulama içinde (`MainActivity`) güncelleme penceresini tetikleyen birleşik güncelleme motoru.
 *
 * - Google Play `AppUpdateManager` ve Firestore `app_config/release` belgesini birlikte kontrol eder.
 * - Her yeni `versionCode` için kullanıcıya yalnızca 1 kez bildirim gönderir (spam yapmaz).
 * - Tüm `PendingIntent` çağrıları `FLAG_IMMUTABLE` ile kilitlidir.
 */
object AppUpdateNotifier {
    const val CHANNEL_ID = "bdd_app_updates"
    private const val CHANNEL_NAME = "Uygulama Güncellemeleri"
    private const val CHANNEL_DESC = "Yeni tarifler, özellikler ve güvenlik güncellemeleri yayınlandığında haber verir."
    private const val PREFS_NAME = "bdd_app_update_notifier"
    private const val KEY_LAST_NOTIFIED_VC = "last_notified_version_code"
    private const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.erencakir.bugundedoyduk"
    private const val CHECK_TIMEOUT_MS = 5_000L

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = CHANNEL_DESC
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.createNotificationChannel(channel)
        }
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun buildPlayStoreIntent(context: Context): Intent {
        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=${context.packageName}")
        ).apply {
            setPackage("com.android.vending")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (marketIntent.resolveActivity(context.packageManager) != null) {
            marketIntent
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    suspend fun checkRemoteReleaseAndNotify(context: Context): RemoteReleaseNotice? {
        val appCtx = context.applicationContext
        val currentVc = BuildConfig.VERSION_CODE

        // 1) Firestore app_config/release kontrolü (sürüm notu ve zorunlu güncelleme bayrağı)
        val firestoreNotice = runCatching {
            if (!FirebaseBootstrap.configureIfAvailable(appCtx)) return@runCatching null
            val doc = withTimeout(CHECK_TIMEOUT_MS) {
                FirebaseFirestore.getInstance()
                    .collection("app_config")
                    .document("release")
                    .get()
                    .await()
            }
            if (!doc.exists()) return@runCatching null
            val vc = (doc.getLong("latestVersionCode") ?: 0L).toInt()
            if (vc <= currentVc) return@runCatching null
            val vn = doc.getString("latestVersionName")?.trim()?.take(24).orEmpty().ifBlank { "Yeni Sürüm" }
            val notes = doc.getString("releaseNotes")?.trim()?.take(280).orEmpty()
                .ifBlank { "Yeni tarifler, güncel 20 süpermarket fiyatları ve güvenlik iyileştirmeleri hazır." }
            val mandatory = doc.getBoolean("mandatory") ?: false
            RemoteReleaseNotice(
                versionCode = vc,
                versionName = vn,
                releaseNotes = notes,
                mandatory = mandatory
            )
        }.getOrNull()

        // 2) Google Play AppUpdateManager kontrolü (Firestore belgesi girilmemiş olsa bile Play Store'dan algılar)
        val playNotice = if (firestoreNotice == null && !BuildConfig.DEBUG) {
            runCatching {
                val info = withTimeout(CHECK_TIMEOUT_MS) {
                    AppUpdateManagerFactory.create(appCtx).appUpdateInfo.await()
                }
                val availVc = info.availableVersionCode()
                if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE && availVc > currentVc) {
                    RemoteReleaseNotice(
                        versionCode = availVc,
                        versionName = "Kod $availVc",
                        releaseNotes = "Google Play'de Bugün de Doyduk için yeni özellik ve güvenlik güncellemesi yayınlandı.",
                        mandatory = false
                    )
                } else null
            }.getOrNull()
        } else null

        val notice = firestoreNotice ?: playNotice ?: return null
        postNewVersionNotificationOnce(appCtx, notice)
        return notice
    }

    private fun postNewVersionNotificationOnce(context: Context, notice: RemoteReleaseNotice) {
        if (!hasNotificationPermission(context)) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastNotified = prefs.getInt(KEY_LAST_NOTIFIED_VC, 0)
        if (lastNotified >= notice.versionCode) return

        ensureChannel(context)
        val pendingIntent = PendingIntent.getActivity(
            context,
            1902,
            buildPlayStoreIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = "🚀 Bugün de Doyduk Güncellemesi (${notice.versionName})"
        val body = "${notice.releaseNotes} Dokunup Google Play'den hemen güncelleyin."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(1902, notification)
            prefs.edit().putInt(KEY_LAST_NOTIFIED_VC, notice.versionCode).apply()
        }
    }

    fun notifyUpdateDownloadedReady(context: Context) {
        val appCtx = context.applicationContext
        if (!hasNotificationPermission(appCtx)) return
        ensureChannel(appCtx)
        val openAppIntent = Intent(appCtx, com.erencakir.bugundedoyduk.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            appCtx,
            1903,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val body = "Yeni sürüm arka planda indirildi. Uygulamaya dokunarak güncellemeyi tamamlayın."
        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("✅ Güncelleme Kuruluma Hazır")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        runCatching {
            NotificationManagerCompat.from(appCtx).notify(1903, notification)
        }
    }
}
