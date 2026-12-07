# Teknik Mimari ve Veri Modeli – Bugün de Doyduk

## 1. Katmanlı Mimari Diyagramı (MVVM + Repository)

```mermaid
flowchart TD
    UI["UI Katmanı (Jetpack Compose + Material 3)<br/>Ana Sayfa • Keşfet • Detay • Sesli Stüdyo • Paylaş • Favoriler • Alışveriş • Profil"]
    VM["ViewModel Katmanı (StateFlow / UiState)<br/>HomeViewModel • DiscoverViewModel • DetailViewModel • ShareViewModel • FavoritesViewModel"]
    DOMAIN["Alan Mantığı (Saf Kotlin – 28 Birim Testi)<br/>CostCalculator • RecipeFilter • RecipeValidator • RecipeNarrator • VoiceCommandParser"]
    VOICE["Eller Serbest Ses Katmanı (Kişisel Kısıt)<br/>HandsFreeVoiceListener (SpeechRecognizer) • VoiceGuideManager (AI33 + Android TTS)"]
    REPO["Repository Katmanı<br/>RecipeRepository (Tek Doğruluk Kaynağı)"]
    LOCAL["Yerel Veritabanı (Room v6 / SQLite)<br/>RecipeEntity • FavoriteEntity • IngredientPriceEntity • ShoppingItemEntity • UserProfileEntity"]
    REMOTE["Uzak Veri Kaynağı (CommunityRecipeDataSource)<br/>FirestoreCommunityDataSource (Auth + Firestore)<br/>DisabledCommunityDataSource (Fallback)"]
    PRICE["Fiyat Kaynağı Arayüzü (PriceSource)<br/>LocalPriceSource (7 Süpermarket + Uzak JSON Yenileme)"]
    NET["Ağ İzleyici<br/>ConnectivityObserver (ConnectivityManager)"]

    UI --> VM
    UI --> VOICE
    VOICE --> DOMAIN
    VM --> DOMAIN
    VM --> REPO
    VM --> NET
    REPO --> LOCAL
    REPO --> REMOTE
    REPO --> PRICE
```

## 1.1 Kişisel Kısıtın Mimariye Etkisi (4. Hafta — Eller Serbest Sesli Komut)

Eğitmen tarafından 4. haftada atanan *"yemek yaparken telefona dokunamama — sesle adım ilerletme, tekrarlama ve malzemeleri okutma"* kısıtı mimariyi üç temel noktada şekillendirmiştir:

1. **Çift Yönlü Yankı Korumalı Ses Döngüsü:** Yalnızca çıktı veren TTS (`VoiceGuideManager`) yerine, `GuidedCookingSheet` içinde `isSpeaking || isLoadingAudio` durumunu gözlemleyen sürekli bir `HandsFreeVoiceListener` (`android.speech.SpeechRecognizer`) eklendi. Uygulama konuşurken mikrofon duraklatılır; okuma bittiğinde 500 ms sonra otomatik dinlemeye dönülür.
2. **Test Edilebilir Saf Kotlin Komut Ayrıştırıcı:** Konuşma tanıma çıktıları doğrudan UI içinde `if/else` ile işlenmek yerine `domain/VoiceCommandParser.kt` sınıfına ayrıldı. Böylece Türkçe büyük/küçük harf, şapka/nokta ve ek varyasyonları (`"sonraki adım"`, `"tekrarla"`, `"malzemeleri oku"`, `"zamanlayıcıyı başlat"`) ile Android N-best aday önceliklendirmesi JVM birim testleriyle (`VoiceCommandParserUnitTest`) bağımsız olarak doğrulanabilir hâle getirildi.
3. **Ekran Uyanıklığı ve İzin Görünürlüğü:** `AndroidManifest.xml` içine `RECORD_AUDIO`, `WAKE_LOCK` ve Android 11+ `<queries>` (`RecognitionService` / `TTS_SERVICE`) bildirimleri; `GuidedCookingSheet` içine ise `keepScreenOn = true` yaşam döngüsü koruması eklendi.

## 2. Üç Mimari Karşılaştırması ve Seçim Gerekçesi

Aynı KYK yurt tarifi ve topluluk paylaşımı problemi için üç mimari yaklaşımı karşılaştırdık:

| Kriter | Yalnızca Yerel (SQLite / Room) | Özel REST API + Room | Firebase (Auth + Firestore) + Room Hibrit (**Seçilen**) |
|---|---|---|---|
| **Offline Çalışma** | Tam offline çalışır | Room önbelleği ile offline çalışır | Room önbelleği ile temel tarifler, favoriler ve önbelleklenmiş topluluk tarifleri tam offline çalışır |
| **Öğrenci Tarif Paylaşımı** | Desteklemez (veriler sadece cihazda kalır) | Destekler | Destekler; anonim kimlik doğrulama ve Firestore kurallarıyla hızlı devreye alınır |
| **Sunucu / Bakım Maliyeti** | Sıfır | Backend yazma, veritabanı hosting, SSL, uptime ve API güvenliği bakımı gerekir | Firebase Spark (ücretsiz) katmanı öğrenci projesi ölçeği için yeterli, sunucu yönetimi gerektirmez |
| **Geliştirme Süresi (6 hafta)** | En kısa | En uzun (hem backend hem Android geliştirmesi) | Dengeli; Android tarafında odaklanma sağlar |
| **Dezavantajlar** | Topluluk/tarif paylaşımı özelliği hiç yapılamaz; yeni tarif için uygulama güncellemesi gerekir | 6 haftalık tek kişilik mobil proje için ekstra sunucu geliştirme ve barındırma yükü oluşturur; ücretsiz barındırmalarda uyku/gecikme yaşanır | Bulut sağlayıcısına bağımlılık (vendor lock-in) ve karmaşık sorgularda sınırlılık; bu risk `CommunityRecipeDataSource` arayüzü ile soyutlanarak azaltıldı |

### Seçilen Mimarinin Savunması
**Firebase (Auth + Firestore) + Room Hibrit (MVVM)** mimarisi seçilmiştir:
1. **Neden sadece Room seçilmedi?** Uygulamanın temel değerlerinden biri öğrencilerin kendi pratik yurt tariflerini paylaşabilmesidir; yalnızca yerel veritabanı bu özelliği engeller.
2. **Neden özel REST API seçilmedi?** 6 haftalık proje takviminde ayrı bir backend servisi yazmak, yayınlamak ve güvenliğini yönetmek mobil ürün kalitesinden ve test süresinden çalar.
3. **Neden Hibrit (Room + Firestore) + `PriceSource` arayüzü?** KYK yurtlarında internet kesintisi veya kota sorunu sık yaşanır; bu yüzden yerel Room veritabanı uygulamanın birincil kaynağıdır. Market fiyatları ise resmi açık API bulunmadığı için `PriceSource` arayüzü arkasında tutulur; şimdilik tahmini yerel tablo kullanılır, ileride harici JSON/API değişimi üst katmanları etkilemeden yapılabilir.

## 3. Veri Modeli (Tablolar, Konum ve Erişim)

| Varlık / Koleksiyon | Alanlar | Nerede Tutulur? | Kim Erişebilir? |
|---|---|---|---|
| `recipes` (Room: `RecipeEntity`) | `id`, `title`, `description`, `ingredientsJson` (ad, miktar, birim), `stepsJson`, `equipment` (`PISIRMESIZ`, `KETTLE`, `MIKRODALGA_ORTAK_MUTFAK`), `portions`, `prepMinutes`, `proteinGrams`, `kcal`, `isSporcu`, `source` (`SEED` / `COMMUNITY`), `authorName`, `createdAt` | Cihaz içi SQLite (Room) | Yalnızca cihazdaki uygulama kullanıcısı (offline erişim) |
| `favorites` (Room: `FavoriteEntity`) | `recipeId`, `addedAt` | Cihaz içi SQLite (Room) | Yalnızca cihazdaki uygulama kullanıcısı |
| `ingredient_prices` (Room: `IngredientPriceEntity`) | `ingredientKey` (TR küçük harf normalize), `displayName`, `unit`, `unitPriceTl`, `updatedLabel` | Cihaz içi SQLite (Room, `assets/prices.json` başlangıç verisi) | Yalnızca cihazdaki uygulama kullanıcısı |
| `recipes` (Firestore Koleksiyonu) | `title`, `description`, `ingredients`, `steps`, `equipment`, `portions`, `prepMinutes`, `proteinGrams`, `kcal`, `isSporcu`, `authorName`, `authorUid`, `createdAt` | Google Cloud Firestore | **Okuma:** Herkese açık (`allow read: if true`) • **Oluşturma:** Anonim/girişli kullanıcı (`request.auth != null`) + şema doğrulama • **Güncelleme/Silme:** Yalnızca `authorUid == request.auth.uid` |
