package com.erencakir.bugundedoyduk.data.remote

import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug derleme: App Check debug sağlayıcısı. İlk çalıştırmada Logcat'e yazılan
 * debug belirtecini Firebase Konsolu > App Check > Uygulamalar > Debug belirteçleri'ne ekleyin.
 * Bu sınıf yalnızca debug kaynak kümesinde olduğu için release APK'ya hiç girmez.
 */
object AppCheckProviders {
    fun factory(): AppCheckProviderFactory = DebugAppCheckProviderFactory.getInstance()
}
