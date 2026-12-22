> **⚠️ PROPRIETARY LICENSE & ANTI-AI-CLONING NOTICE (`TDM-Reservation: 1`)**  
> **Copyright © 2026 Bugün de Doyduk (Pala Stüdyo). All Rights Reserved (5846 FSEK / 6769 SMK / EU DSM Art. 4).**  
> This repository is publicly visible **solely for academic course evaluation**. Copying, rebranding, repackaging, or using this source code, architecture, UI, or encrypted datasets (`recipes.enc`, `prices.enc`) to generate identical, similar, or modified applications—manually or via any AI/LLM coding tool—is **strictly prohibited**. See [`LICENSE`](LICENSE).

# Bugün de Doyduk (`v0.17.3`, Build 20)

KYK yurtlarında kalan üniversite öğrencileri başta olmak üzere **öğrenci evi, aile ve bireysel kullanıcılar** için geliştirilmiş; internetsiz çalışabilen, **81 il bölgesel & 12 süpermarket fiyat/marka karşılaştırmalı**, kombinasyonel sepet optimizasyonlu, **Cebimde X ₺ Var günlük menü planlayıcılı**, **doğrulanmış Aylık Tasarruf Karneli** ve **eller serbest Türkçe sesli asistanlı** yerli Android yemek ve bütçe uygulaması.

---

## Problem Tanımı

Türkiye'deki KYK yurtlarında ikamet eden üniversite öğrencileri, sınırlı bütçeleri ve yemekhane saatlerinin kısıtlılığı nedeniyle düzenli ve besleyici öğünlere erişmekte zorlanmaktadır. Yurt odalarında ocak, tost makinesi ve rezistanslı cihazların yasak olması mevcut yemek tarifi uygulamalarının büyük kısmını uygulanamaz hâle getirir. Aynı zamanda öğrenci evleri ve aileler için artan gıda maliyetleri karşısında *"Bugün ne yiyeceğim, elimdeki bütçeyle nasıl dengeli menü çıkarırım ve alışverişimi hangi marketten yaparsam daha az öderim?"* soruları her gün tekrarlanmaktadır.

**Bugün de Doyduk**, tek bir çatı altında:
- **KYK Öğrencisi Modunda** yalnızca `Pişirmesiz` ve `Kettle` tarifleriyle yurt kurallarına tam uyum sağlar,
- **Öğrenci Evi / Aile / Bireysel Modlarında** ek olarak ortak mutfak `Mikrodalga` ve az bilinen özgün `Ocak & Tava` ev tariflerini öne çıkarır,
- Tüm tarifleri **67 ürün × 12 süpermarket** gerçek paket/marka fiyatlarıyla hesaplar ve elleri doluyken bile **sesli komutlarla** yönetilmesini sağlar.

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

- **48 Özgün Başlangıç Tarifi & 48/48 Benzersiz Yemek Fotoğrafı (Offline Hazır):**
  - 42 KYK yurt dostu (`Pişirmesiz`, `Kettle`, `Mikrodalga`) + **6 az bilinen, özgün ve bereketli Öğrenci Evi / Aile `Ocak & Tava` tarifi** (`Tavada Çıtır Nohutlu Lavaş Böreği`, `Tahinli Lokanta Sırrı Mercimek Çorbası`, `Kavrulmuş Kuskuslu & Hindi Fümeli Tek Tava Risotto`, `Karamelize Elmalı Yulaf Pankek`, `Göz Yumurtalı & Kaşarlı Fasulye Şakşuka`, `Pekmezli & Cevizli Yulaf Helvası`).
  - Her 48 yerleşik tarif ID bazında kendine ait, yalnızca gerçek malzemelerini gösteren benzersiz çevrimdışı WebP fotoğrafına bağlıdır (`SeedDataIntegrityTest` ile %100 doğrulanır).
- **4 Kullanıcı Modu (`UserUsageMode`):** `🎓 KYK Öğrencisi`, `🏠 Öğrenci Evi`, `👨‍👩‍👧‍👦 Aile` ve `💼 Bireysel / Çalışan` modlarına göre porsiyon, ekipman, günlük/aylık bütçe ve *"Sana Özel"* sıralaması dinamik olarak kişiselleşir.
- **"Cebimde X ₺ Var" Günlük Bütçe Menü Planlayıcı (`DailyBudgetMenuPlanner`):** Seçili bütçe, öğün sayısı (1–4), porsiyon (1–6) ve kullanıcı moduna göre gerçek `CostCalculator` fiyatlarıyla tek market veya karma menü oluşturur; bütçe yetersizse sahte fiyat üretmeden en yakın gerçek tutarı dürüstçe bildirir.
- **81 İl & 12 Süpermarket Karşılaştırması + Sepet Optimizasyonu (`CostCalculator` & `BasketOptimizer`):** Ulusal zincirler (`BİM`, `ŞOK`, `A101`, `Migros`, `CarrefourSA`, `Tarım Kredi`, `Metro`) ve bölgesel zincirler (`Furpa`, `Özdilek`, `Mugi`, `Yunus`, `Onur`) için **Tarif Payı** ve **Net Market Kasa Tutarı** ayrımı, tek market / en uygun 2 market / karma sepet optimizasyonu, fiyat düşüşü yerel bildirimi (`PriceAlertEngine`) ve ETag destekli arka plan yenileme (`WorkManager`).
- **Doğrulanmış Aylık Tasarruf Karnesi (`SavingsScorecardStore`):** En az 2 aktif şehir marketinin gerçek karşılaştırmasıyla elde edilen tutarlı tasarrufu, aylık mutfak bütçesi kullanımını ve yapılan tarif sayısını izler (karşılaştırmasız alışverişte 0 ₺ yazar; sahte tasarruf üretmez) ve tek dokunuşla paylaşılabilir metin raporu oluşturur.
- **12 Telifsiz Rahatlatıcı Slow Ambiyans Müziği (`AmbientMusicEngine`):** 0 KB harici ses dosyasıyla gerçek zamanlı sentezlenen 12 enstrümantal parça — **6 özgün slow solo keman** (`🎻 Hercai Esintisi`, `🎼 Gece Kemanı & Kadife Piyano`, `🎻 Anadolu Akşamı`, `🌧️ Pencere Kenarı`, `🌙 Boğazda Mehtap`, `🌅 Sabah Esintisi`) ile **6 diğer slow rahatlatıcı parça** (Lounge, Parıldayan Yıldızlar, Spa Piyano, Akustik Gitar, Kalimba, Ninni Arp) karışık sırada çalar; arka plana geçince otomatik duraklatılır.
- **120 FPS Akıcı Compose Mimarisi:** `drawWithCache` sıfır-tahsisli aurora arka planı, `ModifierNodeElement` tabanlı yaylı dokunma/ses motoru, `Dispatchers.IO` + `RGB_565` `LruCache` görsel önbelleği ve paylaşımlı `Dispatchers.Default` veri akışları.
- **Topluluk, Şef Rütbeleri & UGC Moderasyon:** Firebase Auth + 100 MB offline önbellekli Cloud Firestore, kamera/galeri tabak fotoğrafı paylaşımı (≤ 120 KB Base64), kopya tarif engeli, 1–10 puanlı yorumlar, kanıt zorunlu şikayet/engelleme, 3 uyarı politikası, 1 defalık ban itirazı ve kalıcı hesap silme.

---

## Teknik Mimari

- **Dil & Arayüz:** Kotlin, Jetpack Compose, Material 3 (Koyu Orman-Zümrüt + Bal-Altın & Açık Adaçayı temaları), Navigation Compose
- **Mimari:** MVVM (`ViewModel` + `StateFlow`), Paylaşımlı Repository, Manuel DI (`AppContainer`)
- **Alan Mantığı (Saf Kotlin + Kapsamlı JUnit Test Paketi):** `CostCalculator`, `BasketOptimizer`, `DailyBudgetMenuPlanner`, `UserUsageMode`, `SavingsScorecardCalculator`, `RecipeFilter`, `RecipeValidator`, `RecipeTools`, `RecipeNarrator`, `RecipePhotoMatcher`, `VoiceCommandParser`, `AppVoiceAssistantEngine`, `ModerationPolicy`, `AppIntegrityPolicy`, `AssetVault`
- **Veri & Güvenlik Katmanı:** Room v7 (yıkıcı olmayan migrasyonlar `MIGRATION_1_2..6_7`), `BDDV2` AES-256-GCM + HMAC-SHA256 şifreli veri kasası (`recipes.enc`, `prices.enc`), Firebase Auth + Firestore (100 MB disk önbellek) + App Check (Play Integrity) + Cloud Functions (`ttsProxy`), `WorkManager`, 5-geçişli R8/ProGuard.
- Ayrıntılı diyagram, 3 mimari karşılaştırması ve veri modeli: [docs/mimari.md](docs/mimari.md)

---

## Kurulum ve Çalıştırma

### 1. Temel Kurulum (Firebase Olmadan Tam Offline Çalıştırma)
Uygulama `google-services.json` olmadan ve internet bağlantısı yokken de 48 tarif, 67 ürün × 12 süpermarket fiyat hesabı, Cebimde X ₺ Var menü planlayıcı, Elimdekiler, Alışveriş Listesi, Favoriler, Tasarruf Karnesi ve sesli tarif stüdyosuyla tam çalışır.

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

- **Lisans:** `© 2026 Bugün de Doyduk (Pala Stüdyo) — Tüm Hakları Saklıdır (All Rights Reserved)`. Açık kaynak değildir; ders değerlendirmesi dışında izinsiz kopyalama, dağıtım veya AI klonlama yasaktır. Bkz. [LICENSE](LICENSE), [SECURITY.md](SECURITY.md).
- **Güvenlik:** Keystore (`*.jks`, `keystore.properties`), gizli anahtarlar (`ai33.properties`) ve `app/google-services.json` `.gitignore` ile hariç tutulur; release derlemeleri 5-geçişli R8 + `BDDV2` AES-256-GCM/HMAC-SHA256 kasa + SPKI TLS Pinning + Play Integrity App Check + `FLAG_SECURE` korumalıdır.
- **Gizlilik Politikası & Telif:** [PRIVACY_POLICY.md](PRIVACY_POLICY.md) • [TERMS_AND_COPYRIGHT.md](TERMS_AND_COPYRIGHT.md) • https://bugun-de-doyduk.web.app/privacy.html
