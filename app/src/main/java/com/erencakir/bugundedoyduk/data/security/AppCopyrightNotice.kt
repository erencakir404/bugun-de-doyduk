package com.erencakir.bugundedoyduk.data.security

import androidx.annotation.Keep

/**
 * Derlenmiş Release DEX ikili dosyasının içinde R8 tarafından korunan (@Keep)
 * kurumsal telif hakkı ve yapay zeka klonlama yasağı damgası.
 * Uygulama içinde hiçbir kişisel ad-soyad veya kişisel e-posta adresi barındırmaz.
 */
@Keep
object AppCopyrightNotice {
    const val BRAND = "Bugün de Doyduk"
    const val STUDIO = "Pala Stüdyo"
    const val PACKAGE_ID = "com.erencakir.bugundedoyduk"
    const val RIGHTS_STATEMENT =
        "© 2026 Bugün de Doyduk (Pala Stüdyo). Tüm Hakları Saklıdır (5846 FSEK / 6769 SMK). İzinsiz kopyalama, yeniden markalama, tersine mühendislik ve yapay zeka destekli benzer/türev uygulama üretimi kesinlikle yasaktır."
}
