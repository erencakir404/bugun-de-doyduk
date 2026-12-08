package com.erencakir.bugundedoyduk.data.security

import androidx.annotation.Keep

/**
 * Derlenmiş Release DEX ikili dosyasının içinde R8 tarafından korunan (@Keep)
 * kalıcı telif hakkı ve eser sahipliği damgası.
 * Yetkisiz yeniden paketleme (repackage) veya klonlama incelemelerinde adli kanıt sağlar.
 */
@Keep
object AppCopyrightNotice {
    const val OWNER = "Eren Çakır"
    const val CONTACT_EMAIL = "ecakir04@gmail.com"
    const val PACKAGE_ID = "com.erencakir.bugundedoyduk"
    const val RIGHTS_STATEMENT =
        "© 2026 Eren Çakır (ecakir04@gmail.com) — Bugün de Doyduk. Tüm Hakları Saklıdır (5846 FSEK / 6769 SMK). İzinsiz kopyalama, tersine mühendislik ve yeniden dağıtım yasaktır."
}
