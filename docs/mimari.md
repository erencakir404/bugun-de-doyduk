# Teknik Mimari ve Veri Modeli – Bugün de Doyduk (Final Sürüm)

## 1. Katmanlı Mimari Diyagramı (MVVM + Paylaşımlı Repository + Güvenlik & Ses Katmanı)

```mermaid
flowchart TD
    UI["UI Katmanı (Jetpack Compose + Material 3)<br/>Keşfet • Bütçe Menü Planlayıcı • Elimdekiler • Marketler & Sepet • Detay • Sesli Stüdyo • Paylaş • Favoriler • Profil"]
    PERF["Performans & Etkileşim Altyapısı<br/>AmbientScreenBackground (drawWithCache) • NaturalPressScaleNode (Modifier.Node)<br/>RecipePhotoHelper (IO + RGB_565 LruCache) • UiSoundEngine (Static AudioTrack)"]
    VM["ViewModel Katmanı (StateFlow / flowOn Default)<br/>HomeViewModel • DiscoverViewModel • DetailViewModel • ShareViewModel • FavoritesViewModel • ProfileViewModel"]
    DOMAIN["Saf Kotlin Alan Mantığı (JVM Birim Testli)<br/>CostCalculator • BasketOptimizer • DailyBudgetMenuPlanner • UserUsageMode<br/>SavingsScorecardCalculator • RecipeFilter • RecipeValidator • RecipePhotoMatcher<br/>VoiceCommandParser • AppVoiceAssistantEngine • ModerationPolicy • AssetVault (BDDV2)"]
    VOICE["Eller Serbest Ses & Ambiyans Katmanı<br/>HandsFreeVoiceListener • GlobalVoiceListener • VoiceBargeInDetector (AEC/NS)<br/>VoiceGuideManager (TTS / Cloud Proxy) • AmbientMusicEngine (12 Slow PCM Parça)"]
    REPO["Paylaşımlı Repository Katmanı (shareIn + Dispatchers.Default)<br/>RecipeRepository • ShoppingListRepository • CommentRepository • AuthRepository • ModerationRepository"]
    LOCAL["Yerel Depolama & Şifreli Kasalar<br/>Room v7 (SQLite, MIGRATION 1→7) • AssetVault (recipes.enc, prices.enc)<br/>ThemePreferenceManager • SavingsScorecardStore • PriceAlertRepository"]
    REMOTE["Bulut & Sunucu Katmanı (Play Integrity App Check Enforced)<br/>Firebase Auth • Cloud Firestore (100 MB Disk Önbellek + Katı Rules)<br/>Cloud Functions v2 (ttsProxy) • WorkManager + ETag Fiyat Senkronu"]
    SEC["Çalışma Zamanı Güvenlik Bekçisi<br/>AppIntegrityGuard (İmza/Root/Frida/Ptrace Watchdog) • SPKI TLS Pinning • FLAG_SECURE"]

    UI --> PERF
    UI --> VM
    UI --> VOICE
    VOICE --> DOMAIN
    VM --> DOMAIN
    VM --> REPO
    REPO --> LOCAL
    REPO --> REMOTE
    SEC --> UI
    SEC --> REPO
    SEC --> LOCAL
```

## 1.1 Kişisel Kısıtın Mimariye Etkisi (4. Hafta — Eller Serbest Sesli Komut)

Eğitmen tarafından 4. haftada atanan *"yemek yaparken telefona dokunamama — sesle adım ilerletme, tekrarlama ve malzemeleri okutma"* kısıtı mimariyi dört temel noktada şekillendirmiştir:

1. **Çift Yönlü Yankı Korumalı Ses Döngüsü & Söz Kesme (Barge-In):** Yalnızca çıktı veren TTS (`VoiceGuideManager`) yerine, `GuidedCookingSheet` içinde `HandsFreeVoiceListener`, ana navigasyonda ise `GlobalVoiceListener` + `VoiceBargeInDetector` (`AudioRecord` + donanım `AcousticEchoCanceler` / `NoiseSuppressor`) geliştirildi. Uygulama konuşurken arka plan müziği anında susturulup tamponu temizlenir; kullanıcı sözünü kestiğinde `AudioRecord` önce `finally` içinde tamamen serbest bırakılır ve 90–140 ms sonra `SpeechRecognizer` güvenle mikrofonu devralır.
2. **Test Edilebilir Saf Kotlin Komut Ayrıştırıcı:** Konuşma tanıma çıktıları UI içinde işlenmek yerine `domain/VoiceCommandParser.kt` ve `domain/AppVoiceAssistantEngine.kt` sınıflarına ayrıldı. Türkçe ek/karakter varyasyonları (`TurkishText.foldForSearch`), çoklu ürün fiyat sorguları ve N-best aday önceliklendirmesi JVM birim testleriyle bağımsız doğrulanır.
3. **Ekran Uyanıklığı, AudioFocus ve İzin Görünürlüğü:** `AndroidManifest.xml` içine `RECORD_AUDIO`, `WAKE_LOCK` ve Android 11+ `<queries>` (`RecognitionService` / `TTS_SERVICE`) bildirimleri; Android 16 uyumlu `AudioFocusRequest.Builder.setOnAudioFocusChangeListener` koruması ve `keepScreenOn = true` yaşam döngüsü yönetimi eklendi.
4. **Sıfır-Sır Ses Sentezi:** Hiçbir üçüncü taraf TTS API anahtarı APK/DEX içinde tutulmaz; uzak ses sentezi yalnızca Firebase App Check (Play Integrity) zorunlu `europe-west3` Cloud Function (`ttsProxy`) üzerinden çalışır, internet yoksa otomatik cihaz içi Türkçe TTS motoruna düşer.

## 1.2 Performans ve Akıcılık Mimarisi (Hafta 6 Optimizasyonu)

- **0 Recomposition Arka Plan:** `AmbientScreenBackground` animasyon değerini yalnızca `Modifier.drawWithCache { onDrawBehind { ... } }` çizim fazında okur; radial gradient fırçaları `translate(...)` ile taşınarak kare başına sıfır shader tahsisi yapar.
- **`Modifier.Node` Dokunma Motoru:** `Modifier.naturalPressScale` 105 bileşende `Modifier.composed` yerine doğrudan `LayoutModifierNode + PointerInputModifierNode` olarak çalışır; kaydırma sırasında alt-bileşim maliyeti sıfırlanmıştır.
- **Asenkron Görsel Önbelleği:** 48 yerleşik WebP tarif görseli `RecipePhotoHelper` içinde `Dispatchers.IO` üzerinde `RGB_565` olarak çözülüp 40 kapasiteli `LruCache`'te tutulur ve ilk 12 görsel açılışta ön-ısıtılır.
- **Paylaşımlı Arka Plan Hesaplama:** `RecipeRepository` ve `ShoppingListRepository` akışları `flowOn(Dispatchers.Default)` + `shareIn(..., replay = 1)` ile tek sefer hesaplanır; `CostCalculator` ana iş parçacığını asla bloklamaz.

## 2. Üç Mimari Karşılaştırması ve Seçim Gerekçesi

Aynı bütçe dostu yurt/ev tarifi ve topluluk paylaşımı problemi için üç mimari yaklaşım karşılaştırılmıştır:

| Kriter | Yalnızca Yerel (SQLite / Room) | Özel REST API + Room | Firebase (Auth + Firestore + App Check) + Room Hibrit (**Seçilen**) |
|---|---|---|---|
| **Offline Çalışma** | Tam offline çalışır | Room önbelleği ile offline çalışır | Room v7 + 100 MB Firestore disk önbelleği + `BDDV2` şifreli yerel kasayla tam offline çalışır |
| **Öğrenci Tarif Paylaşımı & Moderasyon** | Desteklemez | Destekler | Destekler; e-posta/şifre kimlik doğrulama, katı `firestore.rules` ve canlı moderasyonla hızlı devreye alınır |
| **Sunucu / Bakım Maliyeti** | Sıfır | Backend, DB hosting, SSL, uptime ve API güvenliği bakımı gerekir | Firebase Spark / düşük ölçekli bulut katmanı 6 haftalık proje ve kapalı test ölçeği için idealdir |
| **Güvenlik & Suistimal Koruması** | Yalnızca istemci tarafı | Manuel rate-limit / JWT / WAF geliştirme gerekir | Play Integrity App Check + sunucu tarafı şema doğrulamalı Firestore kuralları + Secret Manager proxy |
| **Dezavantajlar** | Topluluk ve canlı fiyat güncellemesi yapılamaz | 6 haftalık tek kişilik projede Android ürün kalitesinden çalar | Bulut sağlayıcı bağımlılığı; `CommunityRecipeDataSource` ve `PriceSource` arayüzleriyle soyutlanarak azaltıldı |

## 3. Veri Modeli (Tablolar, Konum ve Erişim)

| Varlık / Koleksiyon | Alanlar | Nerede Tutulur? | Kim Erişebilir? |
|---|---|---|---|
| `recipes` (Room: `RecipeEntity`) | `id`, `title`, `description`, `ingredientsJson`, `stepsJson`, `equipment` (`PISIRMESIZ`, `KETTLE`, `MIKRODALGA_ORTAK_MUTFAK`, `OCAK_TAVA`), `category`, `portions`, `prepMinutes`, `proteinGrams`, `kcal`, `isSporcu`, `source`, `authorName`, `authorUid`, `photoBase64`, `createdAt` | Cihaz içi SQLite (Room v7) + Şifreli `assets/recipes.enc` | Yalnızca cihazdaki kullanıcı (tam offline erişim; `allowBackup=false`) |
| `favorites` (Room: `FavoriteEntity`) | `recipeId`, `addedAt` | Cihaz içi SQLite (Room v7) | Yalnızca cihazdaki kullanıcı |
| `ingredient_prices` (Room: `IngredientPriceEntity`) | `name`, `unit`, `unitPriceTl`, `packageLabel`, `packageUnits`, `marketOffersJson` (12 süpermarket marka + paket + birim fiyat), `kcalPerUnit`, `updatedLabel` | Cihaz içi SQLite (Room v7) + Şifreli `assets/prices.enc` + ETag JSON yenileme | Yalnızca cihazdaki kullanıcı |
| `shopping_items` (Room: `ShoppingListItemEntity`) | `normalizedKey`, `name`, `amount`, `unit`, `isChecked`, `sourceRecipeTitle`, `updatedAt` | Cihaz içi SQLite (Room v7) | Yalnızca cihazdaki kullanıcı |
| `recipe_comments` (Room & Firestore) | `recipeId`, `authorUid`, `authorName`, `rating` (1–10), `text` (≤ 1000 krk), `createdAt` | Room v7 + Cloud Firestore | Okuma: Herkes • Yazma: Engelli olmayan girişli kullanıcı • Silme: Sahibi veya Admin |
| `recipes` (Firestore) | Tarif alanları + `authorUid` + `photoBase64` (≤ 120 KB) + zaman damgası doğrulaması | Google Cloud Firestore | Okuma: Herkes • Yazma: Engelli olmayan girişli kullanıcı + katı şema • Silme: Sahibi veya Admin |
| `users`, `usernames`, `content_reports`, `banned_emails`, `ban_appeals`, `user_warnings`, `security_alerts`, `app_config/security` | Hesap, benzersiz @handle, UGC moderasyon, tek seferlik ban itirazı, klon alarmı, küresel ekran izni | Google Cloud Firestore | En az yetki ilkesi: kullanıcı yalnızca kendi profilini; moderasyon/güvenlik/ayar yazımı yalnızca `isAdmin()` UID |
| `SavingsScorecardStore` & `ThemePreferenceManager` | Aylık doğrulanmış tasarruf, harcama, yapılan tarif sayısı, aylık bütçe, `UserUsageMode`, seçili şehir, tema | Cihaz içi `MODE_PRIVATE` SharedPreferences (`allowBackup=false`) | Yalnızca cihazdaki uygulama süreci |
