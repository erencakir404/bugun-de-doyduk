> **⚠️ STRICTLY CONFIDENTIAL & COMMERCIAL PROPRIETARY LICENSE (`TDM-Reservation: 1`)**  
> **Copyright © 2026 Eren Çakır — Bugün de Doyduk. All Rights Reserved (5846 FSEK / 6769 SMK / EU DSM Art. 4).**  
> This repository is **private and confidential commercial property** of Eren Çakır. Copying, rebranding, repackaging, reverse-engineering, or using this source code, architecture, UI, or encrypted datasets (`recipes.enc`, `prices.enc`) to generate identical, similar, or modified applications—manually or via any AI/LLM coding tool—is **strictly prohibited**. See [`LICENSE`](LICENSE).

# Bugün de Doyduk (`v0.19.0`, Build 31)

KYK yurtlarında kalan üniversite öğrencileri başta olmak üzere **öğrenci evi, aile ve bireysel kullanıcılar** için geliştirilmiş; internetsiz çalışabilen, **81 il bölgesel & 20 süpermarket fiyat/marka karşılaştırmalı**, kombinasyonel sepet optimizasyonlu, **Cebimde X ₺ Var günlük menü planlayıcılı**, **doğrulanmış Aylık Tasarruf Karneli**, **13 ülke mutfaklı** ve **eller serbest Türkçe sesli asistanlı** yerli Android yemek ve bütçe uygulaması.

---

## Problem Tanımı

Türkiye'deki KYK yurtlarında ikamet eden üniversite öğrencileri, sınırlı bütçeleri ve yemekhane saatlerinin kısıtlılığı nedeniyle düzenli ve besleyici öğünlere erişmekte zorlanmaktadır. Yurt odalarında ocak, tost makinesi ve rezistanslı cihazların yasak olması mevcut yemek tarifi uygulamalarının büyük kısmını uygulanamaz hâle getirir. Aynı zamanda öğrenci evleri ve aileler için artan gıda maliyetleri karşısında *"Bugün ne yiyeceğim, elimdeki bütçeyle nasıl dengeli menü çıkarırım ve alışverişimi hangi marketten yaparsam daha az öderim?"* soruları her gün tekrarlanmaktadır.

**Bugün de Doyduk**, tek bir çatı altında:
- **KYK Öğrencisi Modunda** yalnızca `Pişirmesiz` ve `Kettle` tarifleriyle yurt kurallarına tam uyum sağlar,
- **Öğrenci Evi / Aile / Bireysel Modlarında** ek olarak ortak mutfak `Mikrodalga` ve az bilinen özgün `Ocak & Tava` ev tariflerini öne çıkarır,
- Tüm tarifleri **75 ürün × 20 süpermarket (9 ulusal + 11 bölgesel = 1.500 raf teklifi)** gerçek paket/marka fiyatlarıyla ve **USDA / TürKomp kesin makro motoruyla** hesaplar; elleri doluyken bile **sesli komutlarla** yönetilmesini sağlar.

---

## Kişisel Kısıt (4. Hafta) — Eller Serbest Sesli Komut (Hands-Free)

> **Kısıt:** *"Yemek yaparken telefona dokunamıyorsun. Tarif rehberini sesinle yönet: 'sonraki adım' → sonraki adıma geçer, 'tekrarla' → adımı tekrar okur, 'malzemeleri oku' → listeyi sesli söyler. Uygulama artık sadece okumayacak, seni de dinleyecek."*

Uygulamada hem adım adım mutfak rehberi (`GuidedCookingSheet`) hem de uygulama geneli sesli asistan (`GlobalVoiceListener` + `AppVoiceAssistantEngine`) bu kısıta göre uçtan uca geliştirilmiştir:

- **Sürekli Dinleme, Barge-In & Yankı Koruması (`HandsFreeVoiceListener`, `GlobalVoiceListener`, `VoiceBargeInDetector`):** Android `SpeechRecognizer` ile sürekli Türkçe dinleme yapar. Asistan konuşurken veya ses yüklenirken arka plan müziği ve mikrofon sızıntısı anında kesilir; `VoiceBargeInDetector` (`AudioRecord` + donanım `AEC`/`NS`/`AGC`) sayesinde kullanıcı asistan konuşurken sözünü kesebilir ve mikrofon kaynağı güvenle serbest bırakıldıktan sonra dinlemeye geçer.
- **Doğal Türkçe Komut Ayrıştırıcı (`VoiceCommandParser` & `AppVoiceAssistantEngine`):** Türkçe karakter ve ek toleranslı (`TurkishText.foldForSearch`), N-best aday destekli saf Kotlin motor:
  - Mutfak rehberi: `"sonraki adım"`, `"önceki adım"`, `"tekrarla"`, `"malzemeleri oku"`, `"zamanlayıcıyı başlat"`, `"durdur"`, `"oynat"`, `"dinlemeyi kapat"`.
  - Uygulama geneli: `"Bursa'da süt, domates, yumurta en ucuz nerede?"`, `"ton balıklı tarif aç"`, `"50 lira altı tarif öner"`, `"alışveriş listesini aç"`.
- **Dokunmasız Stüdyo Deneyimi:** Rehber açıkken ekran kilitlenmez (`keepScreenOn = true`), karaoke kelime vurgulu büyük 22sp adım metni, canlı `● Dinliyorum…` / `Konuşuyor…` göstergesi ve okunaklı kaydırılabilir yanıt kartı sunulur.

---

## Öne Çıkan Özellikler

- **92 Özgün Başlangıç Tarifi, 13 Ülke Mutfağı & 92/92 Benzersiz Yemek Fotoğrafı (Offline Hazır):**
  - Türkiye ve 12 dünya mutfağından (İtalya, Meksika, Japonya, Güney Kore, Fransa, İspanya, Yunanistan, Amerika, Lübnan, İngiltere, Avustralya, İsviçre — her ülkede en az 3 tarif) KYK yurt dostu (`Pişirmesiz`, `Kettle`, `Mikrodalga`) ve Öğrenci Evi / Aile (`Ocak & Tava`) tarifleri; toplam **43 yüksek proteinli `20g+` sporcu tarifi**.
  - Her 92 yerleşik tarif ID bazında kendine ait benzersiz çevrimdışı WebP fotoğrafına bağlıdır; tüm tariflerin kalori, protein, karbonhidrat ve yağ değerleri `NutritionCatalog` (USDA/TürKomp) ile birebir hesaplanır ve `SeedDataIntegrityTest` (`25 test sınıfı | 120 JUnit testi | 0 hata`) ile %100 doğrulanır.
- **4 Kullanıcı Modu (`UserUsageMode`):** `🎓 KYK Öğrencisi`, `🏠 Öğrenci Evi`, `👨‍👩‍👧‍👦 Aile` ve `💼 Bireysel / Çalışan` modlarına göre porsiyon, ekipman, günlük/aylık bütçe ve *"Sana Özel"* sıralaması dinamik olarak kişiselleşir.
- **"Cebimde X ₺ Var" Günlük Bütçe Menü Planlayıcı (`DailyBudgetMenuPlanner`):** Seçili bütçe, öğün sayısı (1–4), porsiyon (1–6) ve kullanıcı moduna göre gerçek `CostCalculator` fiyatlarıyla tek market veya karma menü oluşturur; bütçe yetersizse sahte fiyat üretmeden en yakın gerçek tutarı dürüstçe bildirir.
- **81 İl & 20 Süpermarket Karşılaştırması + Sepet Optimizasyonu (`CostCalculator` & `BasketOptimizer`):** Ulusal zincirler (`BİM`, `ŞOK`, `A101`, `Migros`, `CarrefourSA`, `Tarım Kredi`, `Metro`, `FİLE`, `Hakmar`) ve bölgesel zincirler (`Furpa`, `Özdilek`, `Mugi`, `Yunus`, `Onur`, `Kim Market`, `Happy Center`, `Pehlivanoğlu`, `Groseri`, `Çağdaş`, `Mopaş`) için gerçek marka kimlikli vektörel logolar, **Tarif Payı** ve **Net Market Kasa Tutarı** ayrımı, tek market / en uygun 2 market / karma sepet optimizasyonu, fiyat düşüşü yerel bildirimi (`PriceAlertEngine`) ve ETag destekli arka plan yenileme (`WorkManager`).
- **Doğrulanmış Aylık Tasarruf Karnesi (`SavingsScorecardStore`):** En az 2 aktif şehir marketinin gerçek karşılaştırmasıyla elde edilen tutarlı tasarrufu, aylık mutfak bütçesi kullanımını ve yapılan tarif sayısını izler (karşılaştırmasız alışverişte 0 ₺ yazar; sahte tasarruf üretmez) ve tek dokunuşla paylaşılabilir metin raporu oluşturur.
- **12 Telifsiz Gerçek Stüdyo Kaydı Slow Ambiyans Müziği (`AmbientMusicEngine`):** CC0 1.0 Public Domain (`VSCO-2-CE`) gerçek stüdyo kayıtlarından oluşturulan ve donanım `MediaPlayer` ile sıfır-CPU çalan 12 enstrümantal parça (`res/raw/*.m4a`) — **6 özgün slow solo keman** ile **6 diğer slow akustik parça**; sesli asistan açılınca 1 ms'de susar, arka plana geçince otomatik duraklatılır.
- **120 FPS Kalıcı Akıcılık & Evrensel Buton Sesi:** `128×128` ön-pişirilmiş aurora ışık dokusu, bayt-bütçeli `LruCache` (`640px RGB_565` + `onTrimMemory`), `AppNavHost` kök akış izolasyonu ve `LocalIndication` tabanlı C++ `SoundPool` evrensel buton dokunma sesi.
- **Topluluk, Şef Rütbeleri & UGC Moderasyon:** Firebase Auth + 100 MB offline önbellekli Cloud Firestore, kamera/galeri tabak fotoğrafı paylaşımı (≤ 120 KB Base64), kopya tarif engeli, 1–10 puanlı yorumlar, kanıt zorunlu şikayet/engelleme, 3 uyarı politikası, 1 defalık ban itirazı ve kalıcı hesap silme.

---

## Teknik Mimari

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3 (Koyu Orman-Zümrüt + Bal-Altın & Açık Adaçayı temaları), Navigation Compose
- **Mimari:** MVVM (`ViewModel` + `StateFlow`), Paylaşımlı Repository, Manuel DI (`AppContainer`)
- **Alan Mantığı (Saf Kotlin + 25 Test Sınıfı / 120 JUnit Testi):** `CostCalculator`, `NutritionCatalog`, `BasketOptimizer`, `DailyBudgetMenuPlanner`, `UserUsageMode`, `SavingsScorecardCalculator`, `RecipeFilter`, `RecipeValidator`, `RecipeTools`, `RecipeNarrator`, `RecipePhotoMatcher`, `VoiceCommandParser`, `AppVoiceAssistantEngine`, `ModerationPolicy`, `AppIntegrityPolicy`, `ServerAbusePolicy`, `AssetVault`, `RecipeCuisine`
- **Veri & Güvenlik Katmanı:** Room v7 (`MIGRATION_1_2..6_7`), 3-parçalı split-key `BDDV3` AES-256-GCM AAD + PBKDF2-65536 + RAM sıfırlamalı kasa (`recipes.enc`, `prices.enc`), V2 alan-ayrıştırmalı AAD + donanım `HmacSHA256` destekli `AndroidKeyStore` (`DeviceKeystoreVault`), `ServerCommercialGuard` sunucu oturum köprüsü, `AppUpdateNotifier` + Google Play `AppUpdateManager` otomatik uygulama içi güncelleme & bildirim sistemi, Firebase Auth + Firestore (100 MB disk önbellek, sunucu-yazımlı `security_audit_logs`) + App Check (Play Integrity, `consumeAppCheckToken`) + Cloud Functions (`ttsProxy`, `requestVaultKey`, `adminSecurityAction`, `evaluateCommercialBasket`, `planCommercialDailyBudget` + davranışsal bot savunması), `WorkManager`, 5-geçişli R8/ProGuard.
- Ayrıntılı diyagram, 3 mimari karşılaştırması ve veri modeli: [docs/mimari.md](docs/mimari.md)

---

## Kurulum ve Çalıştırma

### 1. Temel Kurulum (Firebase Olmadan Tam Offline Çalıştırma)
Uygulama `google-services.json` olmadan ve internet bağlantısı yokken de 92 tarif (13 dünya mutfağı), 75 ürün × 20 süpermarket (9 ulusal + 11 bölgesel) fiyat hesabı, Cebimde X ₺ Var menü planlayıcı, Elimdekiler, Alışveriş Listesi, Favoriler, Tasarruf Karnesi ve sesli tarif stüdyosuyla tam çalışır.

1. Android Studio ile `Bu Günde Doyduk` klasörünü açın (Gradle wrapper + JDK 17 / Android Studio JBR).
2. `local.properties` dosyasının Android SDK yolunu gösterdiğinden emin olun.
3. Tüm birim testleri ve debug APK derlemesi:
   ```powershell
   $env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
   .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
   ```

### 2. Firebase Kurulumu (Topluluk, Moderasyon ve Bulut Senkronizasyonu İçin)
1. [Firebase Console](https://console.firebase.google.com/) üzerinde Android uygulaması ekleyin (`com.erencakir.bugundedoyduk`) ve `google-services.json` dosyasını `app/google-services.json` konumuna koyun.
2. **Authentication** altında E-posta/Şifre ve Anonim girişi, **App Check** altında Play Integrity sağlayıcısını etkinleştirin.
3. Depo kökündeki [`firestore.rules`](firestore.rules) kurallarını yayınlayın.

### 3. İmzalı Release (APK / AAB) Üretme
Keystore imzalama, `keystore.properties` (Git'e eklenmez) ve Play Console yükleme adımları için [docs/YAYIN_NOTLARI.md](docs/YAYIN_NOTLARI.md) dosyasına bakın.

---

## Proje Belgeleri (6 Haftalık Final Paketi)

- [docs/personalar_ve_fikirler.md](docs/personalar_ve_fikirler.md) – Hafta 1 problem, 3 persona, 20 fikir ve değişiklik tablosu
- [docs/mimari.md](docs/mimari.md) – Güncel katmanlı mimari diyagramı, 3 mimari karşılaştırması ve veri modeli
- [docs/wireframes/ekran_akisi.md](docs/wireframes/ekran_akisi.md) – Ekran akışı ve 6 SVG wireframe
- [docs/rakip_incelemesi.md](docs/rakip_incelemesi.md) – Play Store rakip analizi
- [docs/YAYIN_NOTLARI.md](docs/YAYIN_NOTLARI.md) – Keystore imzalama, R8 doğrulama ve Play Console İç/Kapalı Test kılavuzu
- [docs/AI_HATALARI.md](docs/AI_HATALARI.md) – AI kodunda tespit edilen gerçek yazılım/performans/güvenlik hataları, önce/sonra kodları ve testler
- [docs/AI_GUNLUGU.md](docs/AI_GUNLUGU.md) – 6 haftalık büyüyen AI kullanım günlüğü
- [docs/HAFTA6_KAPANIS_RAPORU.md](docs/HAFTA6_KAPANIS_RAPORU.md) – Hafta 6 final paketi kontrol listesi, 6 haftalık özet ve savunma notları

---

## Telif Hakkı, Lisans ve Güvenlik

- **Lisans:** `© 2026 Eren Çakır — Bugün de Doyduk — Tüm Hakları Saklıdır (All Rights Reserved)`. Ticari ve gizli yazılımdır; izinsiz kopyalama, dağıtım, tersine mühendislik veya AI klonlama kesinlikle yasaktır. Bkz. [LICENSE](LICENSE), [SECURITY.md](SECURITY.md).
- **Güvenlik:** Keystore (`*.jks`, `keystore.properties`), gizli anahtarlar (`ai33.properties`) ve `app/google-services.json` `.gitignore` ile hariç tutulur; release derlemeleri 5-geçişli R8 + `BDDV3` AES-256-GCM/HMAC-SHA256 kasa + V2 `AndroidKeyStore` AAD/HMAC + SPKI TLS Pinning + Play Integrity App Check + `FLAG_SECURE` korumalıdır.
- **Gizlilik Politikası & Telif:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) • [TERMS_AND_COPYRIGHT.md](TERMS_AND_COPYRIGHT.md) • https://bugun-de-doyduk.web.app/privacy.html
