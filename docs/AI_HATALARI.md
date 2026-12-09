# AI Kodunda Tespit Edilen Hatalar ve Düzeltmeler (Hafta 4)

Hafta 3 ve Hafta 4'te AI desteğiyle yazılan kod incelenmiş, 4 gerçek yazılım/güvenilirlik sorunu tespit edilerek ayrı commit'lerle düzeltilmiş ve mümkün olanlar önce başarısız olan (Red→Green) birim testlerle doğrulanmıştır.

> **Not (Reddedilen Adaylar):** İnceleme sırasında AI'ın ilk önerdiği iki aday ("SeedManager duplicate kaydı" ve "CostCalculator sıfıra bölme") kodu satır satır kontrol edince reddedildi: `RecipeDao.insertAll` zaten sabit birincil anahtarlarla `OnConflictStrategy.REPLACE` kullanıyor, `portions` ise `toDomain()`, Firestore dönüşümü ve `RecipeValidator` içinde en az 1'e sabitleniyor. Bunun yerine gerçekten yeniden üretilebilen aşağıdaki 4 hata düzeltildi.

---

## Özet Tablo

| # | Dosya / Fonksiyon | Sorun ve Neden Sorun Olduğu | Düzeltme ve Doğrulama | Commit |
|---|---|---|---|---|
| 1 | `CostCalculator.calculate()`, `RecipeFilter.apply()`, `RecipeCard`, `DetailScreen` | Kotlin'in `String.lowercase()` metodu `Locale.ROOT` kullanır; Türkçe `"İ"` harfini `"i\u0307"` (i + birleştirici nokta) olarak küçültür. Sonuç olarak kullanıcı `"ince"` aradığında `"İnce bulgur"` bulunamıyor, `"ince bulgur"` malzemesi fiyat tablosundaki `"İnce bulgur"` ile eşleşmiyor (`null` fiyat). Ayrıca `Locale("tr", "TR")` yapıcısı deprecated uyarısı veriyordu. | `TurkishText.normalize()` (`Locale.forLanguageTag("tr-TR")`) eklendi; tüm arama, fiyat eşleştirme ve formatlama bu yerel ayarla güncellendi. **Testler:** `CostCalculatorTest.matchesTurkishDottedIInPriceLookup` ve `RecipeFilterTest.findsTurkishDottedIIngredientWithLowercaseQuery` (önce FAIL, düzeltme sonrası PASS). | [`b0ed0c9`](https://github.com/erencakir404/bugun-de-doyduk/commit/b0ed0c9) |
| 2 | `RecipeValidator.parseIngredients()` | Türkiye'de ondalık ayırıcı olarak virgül yazıldığında (`"Muz, 1,5, adet"`) `line.split(",")` 4 parça üretiyor; eski kod `parts[1]` (`"1"`) ve `parts[2]` (`"5"`) değerlerini okuyup miktarı `1.0`, birimi ise yanlışlıkla `"5"` olarak kaydediyordu. | İlk parça malzeme adı, son parça birim, aradaki parçalar `"."` ile birleştirilerek miktar olarak ayrıştırıldı (`"Muz, 1,5, adet"` → `1.5 adet`). **Test:** `RecipeValidatorTest.parsesTurkishDecimalCommaInIngredientLine` (önce FAIL, düzeltme sonrası PASS). | [`4ecfe5c`](https://github.com/erencakir404/bugun-de-doyduk/commit/4ecfe5c) |
| 3 | `ShareViewModel.submit()` | `canSubmit` kontrolü `stateIn(WhileSubscribed)` anlık görüntüsünden okunuyor ve `isSubmittingFlow.value = true` ataması ancak `viewModelScope.launch { ... }` bloğunun içinde yapılıyordu. Kullanıcı "Paylaş" butonuna hızlıca iki kez dokunduğunda iki ayrı coroutine eşzamanlı başlayıp Firestore'a aynı tarifi iki kez gönderebiliyordu; ayrıca beklenmedik hata durumunda `isSubmittingFlow` sıfırlanmıyordu. | Fonksiyon başında doğrudan `repository.isCommunityConfigured`, `connectivityObserver.isCurrentlyOnline()` ve atomik `isSubmittingFlow.compareAndSet(false, true)` kontrolü eklendi; gönderim sonrası sıfırlama `try { ... } finally { isSubmittingFlow.value = false }` içine alındı. | [`8147597`](https://github.com/erencakir404/bugun-de-doyduk/commit/8147597) |
| 4 | `RecipeRepository.refreshCommunityRecipes()` & `RecipeDao` | Topluluk tarifleri yenilenirken `clearCommunityRecipes()` ve `insertAll()` ayrı iki veritabanı çağrısı olarak çalışıyordu. İki çağrı arasında bir hata oluşur veya uygulama sonlanırsa kullanıcının yerel offline topluluk önbelleği tamamen silinmiş kalıyordu. | `RecipeDao` içine `@Transaction suspend fun replaceCommunityRecipes(recipes: List<RecipeEntity>)` eklendi; silme ve ekleme tek atomik SQLite işlemi (transaction) hâline getirildi. | [`f379b09`](https://github.com/erencakir404/bugun-de-doyduk/commit/f379b09) |
| 5 | `VoiceCommandParser.kt`, `AppVoiceAssistantEngine.kt`, `RecipeNarrator.kt` | İlk sesli komut ayrıştırıcısı yalnızca tam kelime eşleştirdiği için sondan eklemeli Türkçe `"zamanlayıcıyı başlat"` komutu kaçıyor, `"favorileri aç"` içindeki `"favorile"` alt dizesi yanlış eylemi tetikliyor ve başlıklarda `"6 kişilik 6 Kişilik"` tekrarlı okunuyordu. | 6+ karakterli Türkçe kökler için önek (`startsWith`) + tam kelime token kontrolü ve `formatPortionedTitle()` eklendi; kısmi sonuçta çıplak `"oku"` erken tetiklemesi engellendi (`39/39` → `62/62` JUnit testi geçti). | [`741cc31`](https://github.com/erencakir404/bugun-de-doyduk/commit/741cc31), [`d094550`](https://github.com/erencakir404/bugun-de-doyduk/commit/d094550) |
| 6 | `AppIntegrityPolicy.kt`, `AuthRepository.kt`, `DetailScreen.kt` | (a) Play Store üzerinden indirilen sürüm Google Play App Signing anahtarıyla yeniden imzalandığı ve Google Cloud API anahtarında Android uygulama kısıtı bulunduğu için test kullanıcılarında kayıt başarısız oluyordu; (b) `DetailScreen` üzerinde `"En Ucuz"` etiketiyle karma market ürünleri gösterilirken toplam fiyat ile kişi başı pay etiketi kullanıcıda kafa karışıklığı yaratıyordu. | (a) Play App Signing SHA-256 sertifikası `TRUSTED_RELEASE_CERTS` listesine eklendi, `AuthRepository` içine 15 sn zaman aşımı + `FirebaseErrorMapper` detaylı ağ/API hata eşlemesi kondu ve Google Cloud API kısıtı düzeltildi; (b) kişi başı paylar kaldırılıp tek kesin **Net Market Tutarı (En Ucuz Karma)** gösterimine geçildi (`14,50 + 8,50 + 4,50 = 27,50 ₺` canlı doğrulandı). | [`192a8bd`](https://github.com/erencakir404/bugun-de-doyduk/commit/192a8bd) |

---

## Önce / Sonra Kod Karşılaştırmaları

### Hata 1 – `CostCalculator.calculate()` & `RecipeFilter.apply()` (Türkçe `İ` Normalizasyonu)

**Önce:**
```kotlin
// CostCalculator.kt
val priceMap = prices.associateBy { it.name.trim().lowercase() }
val matched = priceMap[item.name.trim().lowercase()]
// "İnce bulgur".lowercase() -> "i\u0307nce bulgur" != "ince bulgur"
```

**Sonra:**
```kotlin
// TurkishText.kt
object TurkishText {
    val LOCALE: Locale = Locale.forLanguageTag("tr-TR")
    fun normalize(text: String): String = text.trim().lowercase(LOCALE)
}

// CostCalculator.kt
val priceMap = prices.associateBy { TurkishText.normalize(it.name) }
val matched = priceMap[TurkishText.normalize(item.name)]
```

### Hata 2 – `RecipeValidator.parseIngredients()` (Türkçe Ondalık Virgül)

**Önce:**
```kotlin
parts.size >= 3 -> {
    val amount = parts[1].replace(",", ".").toDoubleOrNull()
    if (parts[0].isNotBlank() && amount != null && amount > 0.0 && parts[2].isNotBlank()) {
        IngredientItem(parts[0], amount, parts[2])
    } else null
}
```

**Sonra:**
```kotlin
parts.size >= 3 -> {
    val name = parts.first()
    val unit = parts.last()
    val amountText = parts.subList(1, parts.size - 1).joinToString(".")
    val amount = amountText.toDoubleOrNull()
    if (name.isNotBlank() && amount != null && amount > 0.0 && unit.isNotBlank()) {
        IngredientItem(name, amount, unit)
    } else null
}
```

### Hata 3 – `ShareViewModel.submit()` (Çift Tıklama Yarış Durumu)

**Önce:**
```kotlin
fun submit() {
    val currentState = uiState.value
    if (!currentState.canSubmit) return
    ...
    viewModelScope.launch {
        isSubmittingFlow.value = true
        ...
        isSubmittingFlow.value = false
    }
}
```

**Sonra:**
```kotlin
fun submit() {
    if (!repository.isCommunityConfigured) { ... return }
    if (!connectivityObserver.isCurrentlyOnline()) { ... return }
    if (!isSubmittingFlow.compareAndSet(expect = false, update = true)) return
    ...
    viewModelScope.launch {
        try {
            ...
        } finally {
            isSubmittingFlow.value = false
        }
    }
}
```

### Hata 4 – `RecipeDao` / `RecipeRepository.refreshCommunityRecipes()` (Atomik Önbellek Yenileme)

**Önce:**
```kotlin
is CommunityResult.Success -> {
    recipeDao.clearCommunityRecipes()
    recipeDao.insertAll(result.data.map { it.toEntity() })
    CommunityResult.Success(result.data.size)
}
```

**Sonra:**
```kotlin
// RecipeDao
@Transaction
suspend fun replaceCommunityRecipes(recipes: List<RecipeEntity>) {
    clearCommunityRecipes()
    insertAll(recipes)
}

// RecipeRepository
is CommunityResult.Success -> {
    recipeDao.replaceCommunityRecipes(result.data.map { it.toEntity() })
    CommunityResult.Success(result.data.size)
}
```
