# Bugün de Doyduk

KYK yurtlarında kalan üniversite öğrencileri için bütçe dostu, yurt kurallarına uygun (yasaklı pişirme cihazı gerektirmeyen) yemek tarifleri ve öğrenci tarif paylaşım uygulaması.

## Problem Tanımı

Türkiye'deki KYK yurtlarında ikamet eden üniversite öğrencileri, sınırlı aylık bütçeleri ve yurt yemekhanesinin her öğün/saat erişilebilir olmaması nedeniyle sık sık aç kalmakta veya yetersiz beslenmektedir. Yurt odalarında ocak, tost makinesi, elektrikli ızgara ve rezistanslı cihazların yasak olması mevcut yemek tarifi uygulamalarındaki tariflerin çoğunu uygulanamaz hâle getirmektedir. Bugün de Doyduk, öğrencilerin yalnızca yurt şartlarına uygun ekipmanlarla (`Pişirmesiz`, `Kettle` veya `Ortak Mutfak Mikrodalgası`) düşük maliyetli ve besleyici (sporcular dâhil) öğünler hazırlayabilmesini ve tarif paylaşabilmesini amaçlar.

## Özellikler

- **Yurt Dostu 20 Başlangıç Tarifi (Offline Hazır):** İlk açılışta yerel Room veritabanına yüklenen, ocak/tost makinesi/elektrikli ızgara gerektirmeyen 20 ekonomik KYK tarifi.
- **Arama ve Çoklu Filtreleme:** Başlık, açıklama ve malzeme içinde Türkçe karakter duyarlı arama; `Pişirmesiz`, `Kettle`, `Mikrodalga`, `Sporcu (20g+ protein)` ve `≤ 50 ₺` filtre çipleri.
- **Tahmini Maliyet Hesaplama (`PriceSource` + `CostCalculator`):** 42 temel market ürünü için Aralık 2026 tahmini fiyatlarıyla toplam ve porsiyon başına maliyet dökümü. Değiştirilebilir `PriceSource` arayüzü sayesinde ileride resmi veya harici JSON fiyat kaynağı üst katmanlar değişmeden bağlanabilir.
- **Favoriler (Room):** Beğenilen tarifleri internetsiz erişim için cihazda saklama.
- **Öğrenci Topluluğu ve Tarif Paylaşımı (Firebase + Room Önbellek):** Anonim kimlik doğrulama ve Firestore üzerinden yeni yurt tarifleri paylaşma, yasaklı cihaz/şema doğrulaması (`RecipeValidator` + `firestore.rules`), internet yokken kayıtlı topluluk tariflerini gösterme.
- **Yurt Kuralları ve Fiyat Bilgilendirmesi:** Profil ekranında yasak cihazlar uyarısı ("Yurt kuralları yurda göre değişebilir") ve tahmini fiyat açıklaması.

## Teknik Mimari

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Mimari:** MVVM (`ViewModel` + `StateFlow`), Repository, Manuel DI (`AppContainer`)
- **Veri Katmanı:** Room (SQLite) + Firebase Auth (Anonim) & Cloud Firestore + `PriceSource` arayüzü
- **Ağ İzleme:** `ConnectivityManager.NetworkCallback` tabanlı `ConnectivityObserver`
- Ayrıntılı diyagram, 3 mimari karşılaştırması ve veri modeli: [docs/mimari.md](docs/mimari.md)

## Kurulum ve Çalıştırma

### 1. Temel Kurulum (Firebase Olmadan Offline Çalıştırma)
Uygulama `google-services.json` olmadan da tamamen çalışır (temel 20 tarif, maliyet hesabı, filtreler ve favoriler internetsiz aktiftir; topluluk ekranı yapılandırma beklendiğini bildirir).

1. Android Studio ile `Bu Günde Doyduk` klasörünü açın (Gradle 9.9.3 wrapper ve JDK 17+ / Android Studio JBR kullanılır).
2. `local.properties` dosyasının Android SDK yolunu gösterdiğinden emin olun (Android Studio otomatik oluşturur).
3. Debug derleme ve birim testleri:
   ```powershell
   $env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```

### 2. Firebase Kurulumu (Topluluk ve Tarif Paylaşımı İçin)
1. [Firebase Console](https://console.firebase.google.com/) üzerinde yeni bir proje oluşturun.
2. **Android uygulaması ekle** adımında paket adını **`com.erencakir.bugundedoyduk`** olarak girin.
3. İndirilen **`google-services.json`** dosyasını **`app/google-services.json`** konumuna kopyalayın (`app/build.gradle.kts` dosya mevcut olduğunda `com.google.gms.google-services` eklentisini otomatik etkinleştirir).
4. **Authentication > Sign-in method** bölümünden **Anonymous (Anonim)** girişi etkinleştirin.
5. **Firestore Database** oluşturun ve depo kökündeki [`firestore.rules`](firestore.rules) kurallarını Firestore Rules sekmesine yapıştırıp yayınlayın.

### 3. İmzalı Release (APK / AAB) Üretme
Keystore oluşturma, `keystore.properties` (Git'e eklenmez) ve Google Play Console İç Test yükleme adımları için [docs/YAYIN_NOTLARI.md](docs/YAYIN_NOTLARI.md) dosyasına bakın.

## Proje Belgeleri

- [docs/personalar_ve_fikirler.md](docs/personalar_ve_fikirler.md) – Hafta 1 problem, 3 persona, 20 fikir ve değişiklik tablosu
- [docs/mimari.md](docs/mimari.md) – Katmanlı mimari diyagramı, 3 mimari karşılaştırması ve veri modeli
- [docs/wireframes/ekran_akisi.md](docs/wireframes/ekran_akisi.md) – Ekran akışı ve 6 SVG wireframe
- [docs/rakip_incelemesi.md](docs/rakip_incelemesi.md) – Play Store rakip analizi
- [docs/YAYIN_NOTLARI.md](docs/YAYIN_NOTLARI.md) – Keystore imzalama ve Play Console İç Test kılavuzu
- [docs/AI_HATALARI.md](docs/AI_HATALARI.md) – AI kodunda tespit edilen 4 gerçek hata, önce/sonra kodları ve testler
- [docs/AI_GUNLUGU.md](docs/AI_GUNLUGU.md) – 6 haftalık büyüyen AI kullanım günlüğü
