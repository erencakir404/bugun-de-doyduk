# Güvenlik ve Fikri Mülkiyet Politikası – Bugün de Doyduk

## 1. Gizli Anahtar ve İmza Güvenliği
- **Keystore ve İmza Bilgileri:** Release imzalama anahtarı (`*.jks`, `keystore.properties`) hiçbir zaman Git deposuna eklenmez (`.gitignore` ile korunur) ve yalnızca hak sahibinin yerel cihazında saklanır.
- **API Anahtarları:** Harici ses sentezi (`ai33.properties`) ve Firebase (`app/google-services.json`) yapılandırma dosyaları depodan hariç tutulmuştur.
- **Kod Koruma (R8 / ProGuard):** Tüm yayın paketleri (`APK` / `AAB`) R8 kod küçültme, kaynak temizleme ve karmaşıklaştırma (`isMinifyEnabled = true`, `isShrinkResources = true`) açık olarak üretilir.
- **Veritabanı Güvenliği:** Cloud Firestore kuralları (`firestore.rules`) kimlik doğrulaması, şema doğrulaması ve yalnızca yazarın kendi kaydını düzenleme/silme ilkesini uygular.

## 2. Telif Hakkı ve İzinsiz Kullanım Bildirimi
Bu proje açık kaynak değildir; tüm hakları [LICENSE](LICENSE) uyarınca Eren Çakır'a aittir. Depo, ders değerlendirmesi süresince eğitmen erişimi için herkese açık tutulmaktadır. İzinsiz kopyalama, güvenlik açığı veya telif ihlali bildirimi için **ecakir04@gmail.com** adresinden veya GitHub üzerinden `@erencakir404` hesabıyla iletişime geçilebilir.
