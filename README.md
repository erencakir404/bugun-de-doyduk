> **⚠️ PROPRIETARY LICENSE & ANTI-AI-CLONING NOTICE (`TDM-Reservation: 1`)**  
> **Copyright © 2026 Bugün de Doyduk (Pala Stüdyo). All Rights Reserved (5846 FSEK / 6769 SMK / EU DSM Art. 4).**  
> This repository is publicly visible **solely for academic course evaluation**. Copying, rebranding, repackaging, or using this source code, architecture, UI, or encrypted datasets (`recipes.enc`, `prices.enc`) to generate identical, similar, or modified applications—manually or via any AI/LLM coding tool—is **strictly prohibited**. See [`LICENSE`](LICENSE).

# Bugün de Doyduk (`v0.14.0`, Build 14)

KYK yurtlarında kalan üniversite öğrencileri için bütçe dostu, yurt kurallarına uygun (yasaklı pişirme cihazı gerektirmeyen), **81 il bölgesel & 12 süpermarket fiyat/marka karşılaştırmalı**, kombinasyonel sepet optimizasyonlu ve **eller serbest sesli asistanlı** yemek tarifi uygulaması.

## Problem Tanımı

Türkiye'deki KYK yurtlarında ikamet eden üniversite öğrencileri, sınırlı aylık bütçeleri ve yurt yemekhanesinin her öğün/saat erişilebilir olmaması nedeniyle sık sık aç kalmakta veya yetersiz beslenmektedir. Yurt odalarında ocak, tost makinesi, elektrikli ızgara ve rezistanslı cihazların yasak olması mevcut yemek tarifi uygulamalarındaki tariflerin çoğunu uygulanamaz hâle getirmektedir. Bugün de Doyduk, öğrencilerin yalnızca yurt şartlarına uygun ekipmanlarla (`Pişirmesiz`, `Kettle` veya `Ortak Mutfak Mikrodalgası`) düşük maliyetli ve besleyici (sporcular dâhil) öğünler hazırlayabilmesini, elleri doluyken bile tarifi **sesli komutlarla** yönetebilmesini ve tarif paylaşabilmesini amaçlar.

## Kişisel Kısıt (4. Hafta) — Eller Serbest Sesli Komut (Hands-Free)

> **Kısıt:** *"Yemek yaparken telefona dokunamıyorsun. Tarif rehberini sesinle yönet: 'sonraki adım' → sonraki adıma geçer, 'tekrarla' → adımı tekrar okur, 'malzemeleri oku' → listeyi sesli söyler. Uygulama artık sadece okumayacak, seni de dinleyecek."*

Uygulama içinde **Adım Adım Yazılı & Sesli Tarif Stüdyosu (`GuidedCookingSheet`)** bu kısıta göre uçtan uca tasarlanmıştır:

- **Sürekli Dinleme ve Yankı Koruması (`HandsFreeVoiceListener`):** Android `SpeechRecognizer` motorunu ana iş parçacığında sürekli çalıştırır. Uygulama sesli okuma yaparken (`isSpeaking || isLoadingAudio`) mikrofonu otomatik askıya alır, kendi sesini komut sanmaz; okuma bittiğinde **500 ms** sonra otomatik yeniden dinlemeye geçer. Sessizlikte kendini kesintisiz yeniler ve ağ hatasında çevrimdışı tanımaya (`EXTRA_PREFER_OFFLINE`) düşer.
- **Doğal Türkçe Komut Ayrıştırıcı (`VoiceCommandParser`):** Türkçe karakter ve ek toleranslı (`TurkishText.foldForSearch`), Android N-best aday destekli saf Kotlin ayrıştırıcı:
  - `"sonraki adım"` / `"sonraki"` / `"devam et"` / `"geç"` → Sonraki adıma geçer ve sesli okur.
  - `"tekrarla"` / `"tekrar oku"` / `"bir daha"` / `"anlamadım"` → Mevcut adımı baştan okur.
  - `"malzemeleri oku"` / `"malzemeler"` / `"neler lazım"` → Mevcut adım sırasını kaybetmeden tüm malzemeleri ölçüsüyle (`RecipeNarrator.buildIngredientsAnnouncement`) sesli okur, ardından tekrar dinlemeye döner.
  - Ek komutlar: `"önceki adım"`, `"durdur"` / `"bekle"`, `"oynat"`, `"zamanlayıcıyı başlat"`, `"dinlemeyi kapat"`.
- **Dokunmasız Stüdyo Deneyimi:** Rehber açıkken ekran kilitlenmez (`keepScreenOn = true`), mikrofon izni verilmişse dinleme otomatik başlar; canlı `● Dinliyor...` / `Okuyor...` durumu, ses düzeyine göre nabız atan mikrofon halkası ve anlık `Duyulan: "..."` önizlemesi gösterilir.

## Özellikler

- **Yurt Dostu 42 Başlangıç Tarifi (Offline Hazır):** İlk açılışta yerel Room (v6) veritabanına yüklenen, ocak/tost makinesi/elektrikli ızgara gerektirmeyen 42 ekonomik KYK tarifi (yemek, kahvaltı, kek & tatlı, atıştırmalık) ve çevrimdışı yüksek çözünürlüklü yemek görselleri.
- **Eller Serbest Sesli Tarif Stüdyosu (AI33 + Android TTS + SpeechRecognizer):** Doğal sesle adım adım okuma, karaoke kelime vurgusu, otomatik zamanlayıcı tespiti ve dokunmasız Türkçe sesli komut yönetimi.
- **7 Süpermarket Karşılaştırması ve Kalori Hesabı (`PriceSource` + `CostCalculator`):** BİM, ŞOK, A101, Migros, Metro, Tarım Kredi ve Mugi için kasa tutarı + tarif payı karşılaştırması, kesin kalori dökümü ve WorkManager/uzak JSON destekli fiyat yenileme.
- **Keşfet, Elimdeki Malzemeler ve Alışveriş Listesi:** Elindeki malzemelerle en yüksek uyumlu tarifleri bulma, bütçe kademeleri (`≤ 50 ₺` – `1.000 ₺`), ekipman/sporcu (`20g+ protein`) filtreleri ve porsiyona göre alışveriş listesi.
- **Favoriler, Açık/Koyu Tema ve Öğrenci Topluluğu (Firebase + Room Önbellek):** Yerel Room önbelleği sayesinde internetsiz erişim, yasaklı cihaz/şema doğrulaması (`RecipeValidator` + `firestore.rules`) ve 28/28 geçen birim testi.

## Teknik Mimari

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3, Navigation Compose, paketli `Plus Jakarta Sans` tipografisi
- **Mimari:** MVVM (`ViewModel` + `StateFlow`), Repository, Manuel DI (`AppContainer`)
- **Alan & Ses Katmanı (Birim Testli):** `CostCalculator`, `RecipeFilter`, `RecipeValidator`, `RecipeTools`, `RecipeNarrator`, `VoiceCommandParser` (28 birim testi) + `HandsFreeVoiceListener` & `VoiceGuideManager`
- **Veri Katmanı:** Room v6 (SQLite, yıkıcı olmayan migrasyonlar) + Firebase Auth & Cloud Firestore + `PriceSource` + WorkManager
- **Ağ İzleme:** `ConnectivityManager.NetworkCallback` tabanlı `ConnectivityObserver`
- Ayrıntılı diyagram, 3 mimari karşılaştırması ve veri modeli: [docs/mimari.md](docs/mimari.md)

## Kurulum ve Çalıştırma

### 1. Temel Kurulum (Firebase Olmadan Offline Çalıştırma)
Uygulama `google-services.json` olmadan da tamamen çalışır (42 tarif, 7 süpermarket maliyet hesabı, eller serbest sesli tarif stüdyosu, filtreler, alışveriş listesi ve favoriler internetsiz aktiftir).

1. Android Studio ile `Bu Günde Doyduk` klasörünü açın (Gradle wrapper ve JDK 17+ / Android Studio JBR kullanılır).
2. `local.properties` dosyasının Android SDK yolunu gösterdiğinden emin olun (Android Studio otomatik oluşturur).
3. Debug derleme ve birim testleri (28 test):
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

## Telif Hakkı, Lisans ve Güvenlik

- **Lisans:** `© 2026 Bugün de Doyduk (Pala Stüdyo) — Tüm Hakları Saklıdır (All Rights Reserved)`. Bu proje açık kaynak **değildir**; eğitmen incelemesi ve ders değerlendirmesi dışında izinsiz kopyalama, dağıtma, AI destekli türev üretme veya ticari kullanım yasaktır. Ayrıntılar için [LICENSE](LICENSE) ve [SECURITY.md](SECURITY.md) dosyalarına bakın.
- **Güvenlik:** Keystore (`*.jks`, `keystore.properties`), AI33 anahtarı (yalnızca sunucu secret'ında, APK'da yok) ve Firebase yapılandırması (`app/google-services.json`) `.gitignore` ile depodan tamamen hariç tutulmuştur; tüm release paketleri 5-geçişli R8 + `BDDV2` çift şifreleme + TLS Pinning + `FLAG_SECURE` korumalı olarak imzalanır.
- **Gizlilik Politikası & Telif:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) • [TERMS_AND_COPYRIGHT.md](TERMS_AND_COPYRIGHT.md) • https://bugun-de-doyduk.web.app/privacy.html
