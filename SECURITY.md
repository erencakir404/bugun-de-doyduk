# Güvenlik ve Fikri Mülkiyet Politikası – Bugün de Doyduk

## 1. Gizli Anahtar ve İmza Güvenliği
- **Keystore ve İmza Bilgileri:** Release imzalama anahtarı (`*.jks`, `keystore.properties`) hiçbir zaman Git deposuna eklenmez (`.gitignore` ile korunur) ve yalnızca hak sahibinin yerel cihazında saklanır.
- **API Anahtarları:** Harici ses sentezi (`ai33.properties`) ve Firebase (`app/google-services.json`) yapılandırma dosyaları depodan hariç tutulmuştur.
- **Kod Koruma (R8 / ProGuard):** Tüm yayın paketleri (`APK` / `AAB`) R8 kod küçültme, paket düzleştirme (`-repackageclasses`), kaynak temizleme ve debug log temizliği (`isMinifyEnabled = true`, `isShrinkResources = true`) açık olarak üretilir.
- **Çalışma Zamanı Klon / İmza Koruması (`AppIntegrityGuard`):** Yayın sürümünde paket kimliği (`com.erencakir.bugundedoyduk`) ve resmi imza sertifikası SHA-256 parmak izi (veya Google Play App Signing kurulumu) doğrulanır; sahte/yeniden imzalanmış klon APK'ların Firebase bulut erişimi otomatik kesilir.
- **Ağ ve Cihaz Veri Güvenliği:** `android:allowBackup="false"` ile `adb backup` veri çekilmesi engellenir; `network_security_config.xml` + `usesCleartextTraffic="false"` ile tüm trafik %100 şifreli HTTPS/TLS'ye kilitlenir.
- **Veritabanı Güvenliği:** Cloud Firestore kuralları (`firestore.rules`) kimlik doğrulaması, `keys().hasOnly` katı şema beyaz listesi (veri şişirme/spoofing koruması), e-posta gizliliği (`users/{uid}` yalnızca kendine açık) ve değişmez yazar sahipliği uygular.

## 2. Telif Hakkı ve İzinsiz Kullanım Bildirimi
Bu proje açık kaynak değildir; tüm hakları [LICENSE](LICENSE) uyarınca Eren Çakır'a aittir. Depo, ders değerlendirmesi süresince eğitmen erişimi için herkese açık tutulmaktadır. İzinsiz kopyalama, güvenlik açığı veya telif ihlali bildirimi için **ecakir04@gmail.com** adresinden veya GitHub üzerinden `@erencakir404` hesabıyla iletişime geçilebilir.
