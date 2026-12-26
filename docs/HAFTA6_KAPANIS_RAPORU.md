# 6. Hafta Kapanış ve Final Savunma Raporu – Bugün de Doyduk

**Öğrenci:** Eren Çakır (`231903035`)  
**Bölüm:** Bilişim Sistemleri ve Teknolojileri (4. Sınıf)  
**Uygulama:** Bugün de Doyduk (`com.erencakir.bugundedoyduk`)  
**Depo:** https://github.com/erencakir404/bugun-de-doyduk  
**Web / Gizlilik:** https://bugun-de-doyduk.web.app/privacy.html

---

## 1. Final Paketi Kontrol Listesi (`Final Projesi Öğrenci Kılavuzu` — Hafta 6)

| # | Teslim Kalemi | Durum | Konum / Kanıt |
|---|---|---|---|
| 1 | Git deposu (commit geçmişiyle) | ✅ Hazır | GitHub (`erencakir404/bugun-de-doyduk`), 90+ commit ile güncel (`origin/main`) |
| 2 | `README.md` (kurulum, özellikler, kişisel kısıt açıklaması) | ✅ Güncel | [`README.md`](../README.md) |
| 3 | Güncel mimari diyagramı ve veri modeli | ✅ Güncel | [`docs/mimari.md`](mimari.md) |
| 4 | 6 haftalık AI günlüğü | ✅ Güncel | [`docs/AI_GUNLUGU.md`](AI_GUNLUGU.md) (41 satır, Hafta 1–6 tam iz) |
| 5 | "AI hataları" bölümü (en az 3 gerçek hata + test) | ✅ Güncel | [`docs/AI_HATALARI.md`](AI_HATALARI.md) (11 gerçek yazılım/ses/performans/güvenlik hatası) |
| 6 | İmzalı APK (demo) ve AAB (Google Play) | ✅ Hazır | `v0.18.2 (Build 23)` imzalı APK ve AAB üretildi (`23` test sınıfı / `110` JUnit testi geçti) |
| 7 | Play Console İç/Kapalı Test + Mağaza Sayfası | ✅ Yayında | PALA STÜDYO Play Console (`com.erencakir.bugundedoyduk`), 14 günlük Kapalı Test (12+ testçi) tamamlandı; Üretim başvurusuna hazır |
| 8 | Offline çalışma ve canlı savunma provası | ✅ Doğrulandı | Room v7 + `BDDV3` şifreli `recipes.enc`/`prices.enc` + donanım `AndroidKeyStore` + 100 MB Firestore önbelleği ile uçak modunda tam açılış |

---

## 2. Altı Haftanın 1 Sayfalık Özeti — En Büyük 3 Karar

1. **Veri Mimarisi Kararı: Room + Şifreli Yerel Kasa + Firebase Hibrit & Soyutlanmış `PriceSource`**  
   KYK yurtlarında internet kesintisi yaygın olduğundan yalnızca buluta dayalı bir yapı kullanıcıyı yarı yolda bırakacaktı; öte yandan yalnızca yerel veritabanı öğrenci topluluğu ve canlı fiyat güncellemesini imkânsız kılacaktı. Bu yüzden Room v7'yi birincil doğruluk kaynağı yapıp `recipes.enc` ve `prices.enc` verilerini imza-bağlı 3-parçalı `BDDV3` AES-256-GCM AAD kasasında çevrimdışı paketledik, bulut tarafını ise 100 MB kalıcı önbellekli Firestore + ETag destekli `PriceSource` arayüzüyle bağladık. Böylece uygulama uçak modunda bile 56 tarif, 75 ürün × 12 süpermarket (7 ulusal + 5 bölgesel) kıyası ve sesli rehberle kesintisiz çalışıyor.

2. **Ürün & Güvenilirlik Kararı: "Gerçek Fiyat + Dürüst Hesap + 48/48 Benzersiz Görsel + Kullanıcı Modları"**  
   Kullanıcı testleri ve tasarım incelemeleri, yemek/market uygulamalarında en kritik sermayenin **güven** olduğunu gösterdi. Bu nedenle (a) her tarifte **Tarif Payı** ile **Market Kasa/Paket Tutarı** birbirinden ayrıldı, (b) `DailyBudgetMenuPlanner` ve `SavingsScorecardStore` hiçbir zaman yapay/tahmini fiyat veya karşılaştırmasız sahte tasarruf üretmeyecek şekilde deterministik tasarlandı, (c) 48 yerleşik tarifin tamamına yalnızca gerçek malzemelerini gösteren 48 benzersiz fotoğraf bağlandı ve (d) KYK kurallarını bozmadan (`KYK_YURT` yalnızca `Pişirmesiz + Kettle`) `Öğrenci Evi / Aile / Bireysel` kullanıcılarına özel 6 özgün `Ocak & Tava` tarifi eklendi.

3. **Güvenlik, Ses & Performans Mühendisliği Kararı: Sıfır-Sır + Yankısız Eller Serbest + 120 FPS Compose**  
   4. haftadaki *"eller serbest sesli komut"* kısıtını gerçek mutfak ortamında sorunsuz kılmak için yankı/müzik susturma, donanım AEC/NS destekli söz kesme (`VoiceBargeInDetector`) ve Android 16 `AudioFocus` koruması kuruldu. APK güvenliği için API anahtarları tamamen kaldırılıp App Check zorunlu `ttsProxy` sunucu katmanına taşındı; Red-Team denetimiyle istemci admin/OTP yolları ve `firestore.rules` şemaları sertleştirildi. Son olarak `drawWithCache`, `Modifier.Node`, asenkron `RGB_565` `LruCache` ve paylaşımlı `Dispatchers.Default` akışlarıyla arayüz akıcılığı üst seviyeye çıkarıldı.

---

## 3. AI Kullanım Özeti

Altı hafta boyunca AI araçları mimari alternatiflerin tartışılması, Compose bileşenlerinin hızla prototiplenmesi, birim test senaryolarının genişletilmesi, özgün yemek görsellerinin üretilmesi ve güvenlik/performans denetimi için aktif yardımcı olarak kullanıldı. Buna karşın AI çıktıları hiçbir aşamada körü körüne kabul edilmedi: 1. haftada KYK gerçeğine uymayan personalar reddedildi; 4. haftada sahte hata adayları elenip Türkçe `İ` normalizasyonu, ondalık virgül, çift tıklama yarış durumu ve atomik Room önbelleği gibi gerçek hatalar Red→Green testlerle düzeltildi; 6. haftada Android 16 `AudioFocus` çökmesi, Compose 120 Hz kasma kaynakları ve Red-Team OTP/admin atlatma riski bizzat tespit edilip kapatıldı.

---

## 4. "Yeniden Yapsaydım Neyi Farklı Yapardım?"

1. **Tasarım sistemini ve performans kurallarını 2. haftadan kilitlerdim:** `Modifier.composed` ve doğrudan `painterResource` yerine en baştan `Modifier.Node` ve asenkron `LruCache` görsel hattı kurarak son haftadaki yeniden yazım maliyetini önlerdim.
2. **Görsel envanterini tarif ID'sine 1-1 bağlayarak başlardım:** Kategori tabanlı paylaşılan stok fotoğraflar yerine ilk günden tarif başına tekil görsel kimliği ve malzeme doğrulaması uygular, görsel tutarsızlıklarını hiç yaşamazdım.
3. **Veri modellerini ilk günden çoklu kullanıcı moduna göre kurgulardım:** Yalnızca KYK ekipmanıyla başlayıp sonradan `OCAK_TAVA` ve `UserUsageMode` eklemek yerine ekipman yetenek matrisini 2. haftadaki veri şemasına yerleştirirdim.
4. **Yerel test OTP gibi geçici geliştirme kısayollarını hiç üretim koduna almazdım:** Bulut kimlik doğrulama devredeyken yerel test yollarını derleme bayrağıyla (`BuildConfig.DEBUG`) izole ederek Red-Team aşamasında ortaya çıkan istemci oturum riskini en baştan engellerdim.

---

## 5. Canlı Savunma & Change Request Notu

- **Offline Demo Senaryosu:** Uçak modunda açılış → `Keşfet` → `Cebimde X ₺ Var` (120 ₺ / 2 öğün gerçek A101 menüsü) → `Ocak & Tava` ev tarifleri & `Aile Modu` geçişi → `Tarif Detay` → `Sesli Rehber` (`"sonraki adım"`, `"tekrarla"`, `"malzemeleri oku"`) → `Profil` (`Tasarruf Karnesi` + `🎻 Hercai Esintisi • Slow Keman`).
- **Change Request Sonucu (26.12.2026 — İnanç Hoca 3 Noktalı Güvenlik Direktifi, `v0.18.2 / Build 23`):**
  1. **Sunucu Taraflı Yetkilendirme & Bütünlük (`functions/index.js` + `firestore.rules`):** İstemci Root/Frida tespitleri aşılsa dahi kritik yönetim işlemlerini sunucu tarafında doğrulayan `adminSecurityAction` (App Check + admin UID zorunlu) ve yalnızca sunucu Admin SDK'nın yazabildiği değiştirilemez `security_audit_logs` koleksiyonu eklendi.
  2. **Donanım `AndroidKeyStore` + Sunucu Yönetimli Anahtar (`DeviceKeystoreVault.kt` + `requestVaultKey`):** Çıkarılamaz donanım TEE/StrongBox AES-256-GCM anahtarıyla yerel güvenlik bayraklarının/anahtarlarının cihaza mühürlenmesi ve APK içinde statik sır bulundurmadan (`0 byte`) Play Integrity onaylı cihazlara 24 saatlik oturum kasa anahtarı dağıtan `requestVaultKey` uç noktası kuruldu.
  3. **Sunucu Taraflı Davranışsal Bot Savunması (`evaluateServerBotDefense` + `ServerAbusePolicy.kt`):** `tdmrep.json`'a ek olarak tüm sunucu uçlarında UID+IP ikili hız sınırı, `<450 ms` robotik istek ritmi tespiti, tekrarlı kazıma parmak izi ve scraper User-Agent risk puanlaması (`0–100`, `>=70` 15 dk otomatik geçici blok) eklendi ve `ServerAbusePolicyUnitTest` ile doğrulandı (**110 / 110 JUnit GEÇTİ**).
