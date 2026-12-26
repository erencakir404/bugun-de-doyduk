package com.erencakir.bugundedoyduk.data.remote

import android.content.Context
import android.util.Log
import com.erencakir.bugundedoyduk.data.security.AppIntegrityGuard
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Firebase başlatma ve yüksek performanslı çevrimdışı önbellek yapılandırması.
 *
 * - google-services.json yoksa veya APK imza bütünlüğü doğrulanamazsa bulut erişimini kapatıp yerel moda geçer.
 * - Cloud Firestore ilk kullanımdan önce 100 MB kalıcı disk önbelleği (PersistentCacheSettings)
 *   ile yapılandırılır; KYK yurdunda zayıf bağlantıda bile topluluk tarifleri ve yorumlar anında açılır.
 */
object FirebaseBootstrap {
    private const val TAG = "FirebaseSetup"
    private const val FIRESTORE_CACHE_BYTES = 100L * 1024L * 1024L

    private val firestoreConfigured = AtomicBoolean(false)
    private val appCheckInstalled = AtomicBoolean(false)

    fun configureIfAvailable(context: Context): Boolean {
        val appContext = context.applicationContext
        if (!AppIntegrityGuard.isAuthenticInstall(appContext)) {
            Log.w(TAG, "Untrusted APK signature/package detected; cloud access disabled.")
            return false
        }
        val app = runCatching {
            FirebaseApp.getApps(appContext).firstOrNull() ?: FirebaseApp.initializeApp(appContext)
        }.getOrNull() ?: return false

        // Play Integrity App Check sağlayıcısını ilk Firestore/Auth isteğinden ÖNCE atomik olarak kur (0 yarış durumu)
        if (appCheckInstalled.compareAndSet(false, true)) {
            runCatching {
                FirebaseAppCheck.getInstance(app).installAppCheckProviderFactory(
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                )
            }
        }

        if (firestoreConfigured.compareAndSet(false, true)) {
            runCatching {
                val firestore = FirebaseFirestore.getInstance(app)
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FIRESTORE_CACHE_BYTES)
                            .build()
                    )
                    .build()
                firestore.firestoreSettings = settings
                Log.i(
                    TAG,
                    "Firebase active: project=${app.options.projectId} appId=${app.options.applicationId} cache=100MB"
                )
            }.onFailure { err ->
                // Firestore instance zaten kullanılmaya başlandıysa mevcut ayarlarla güvenle devam et
                Log.w(TAG, "Firestore cache settings skipped (already active): ${err.message}")
            }
        }
        return true
    }

    fun isAvailable(context: Context): Boolean =
        runCatching {
            val appContext = context.applicationContext
            FirebaseApp.getApps(appContext).isNotEmpty() || FirebaseApp.initializeApp(appContext) != null
        }.getOrDefault(false)
}
