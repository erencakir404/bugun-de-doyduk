# Güvenlik ve Fikri Mülkiyet Politikası – Bugün de Doyduk

## 1. Gizli Anahtar, Kriptografi ve İmza Güvenliği
- **Keystore ve İmza Bilgileri:** Release imzalama anahtarı (`*.jks`, `keystore.properties`) hiçbir zaman Git deposuna eklenmez (`.gitignore` ile korunur) ve yalnızca hak sahibinin yerel cihazında saklanır.
- **API Anahtarları:** Harici ses sentezi (`ai33.properties`) ve Firebase (`app/google-services.json`) yapılandırma dosyaları depodan hariç tutulmuştur.
- **Üç Katmanlı İmza-Bağımlı Şifreleme (`BDDV3` — `AssetVault` + `DeviceKeystoreVault` V2):** Tarif ve market fiyat kasaları (`assets/recipes.enc`, `assets/prices.enc`) GZIP + rastgele 256-bit DEK AES-256-GCM AAD + 65.536 turlu PBKDF2-HMAC-SHA256 sertifika sarmalama + dış HMAC-SHA256 mührü ve RAM sıfırlamayla korunur; cihaz sırları donanım `AndroidKeyStore` (StrongBox/TEE) V2 alan-ayrıştırmalı AAD ve donanım `HmacSHA256` ile mühürlenir.
- **Kod Koruma (R8 / ProGuard):** Tüm yayın paketleri (`APK` / `AAB`) 5-geçişli R8 kod karartma (`-repackageclasses 'o'`), kaynak temizleme ve `Log.v/d/i/w` temizliği açık olarak üretilir.
- **Çalışma Zamanı Klon / Tersine Mühendislik Koruması (`AppIntegrityGuard`):** Yayın sürümünde paket kimliği, marka adı SHA-256 özeti (`CLONED_BRAND`), resmi imza sertifikası, `debuggable`, canlı debugger, Linux `TracerPid` (`ptrace`), Frida/Xposed/LSPosed modül ve iş parçacığı taraması yapılır; ihlal tespitinde uygulama anında dondurulur ve otomatik sonlandırılır.
- **Ekran, Ses ve Arayüz Koruması:** Varsayılan `FLAG_SECURE` ekran görüntüsü/kayıt kilidi, `allowAudioPlaybackCapture="false"`, Tapjacking engeli (`filterTouchesWhenObscured=true`) ve şifre alanlarında `autoCorrectEnabled=false` uygulanır.
- **Ağ ve Cihaz Veri Güvenliği:** `allowBackup="false"`, `fullBackupContent="false"`, Android 12+ `dataExtractionRules`, `usesCleartextTraffic="false"` ve `network_security_config.xml` üzerinden 3 canlı SPKI SHA-256 sertifika sabitlemesi (TLS Pinning) etkindir.
- **Veritabanı Güvenliği:** Cloud Firestore kuralları (`firestore.rules`) kimlik doğrulaması, `keys().hasOnly` katı şema beyaz listesi, e-posta gizliliği ve sunucu tarafı kalıcı engelleme uygular.

## 2. Telif Hakkı ve İzinsiz Kullanım Bildirimi
Bu proje gizli ve ticari yazılımdır; tüm hakları [LICENSE](LICENSE) uyarınca **Eren Çakır — Bugün de Doyduk**'a aittir (`TDM-Reservation: 1`, 5846 FSEK / 6769 SMK). İzinsiz kopyalama, tersine mühendislik, güvenlik açığı veya telif ihlali bildirimleri resmi **Google Play Store Geliştirici İletişim Kanalı** üzerinden iletilebilir.
