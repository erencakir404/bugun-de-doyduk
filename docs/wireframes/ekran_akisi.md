# Ekran Akışı ve Wireframe Özeti (6 Ekran)

## Ekranlar Arası Geçiş Akışı

```mermaid
flowchart LR
    A["1. Açılış Ekranı<br/>(SplashScreen – 1 sn)"] --> B["2. Tarifler (Ana Ekran)<br/>Arama + Ekipman/Sporcu/≤50₺ Filtre"]
    B -->|Tarif kartına tıkla| C["3. Tarif Detay Ekranı<br/>Malzeme Fiyatları + Adımlar + Favori"]
    B <-->|Alt Menü| D["4. Topluluk Ekranı<br/>Firebase + Offline Önbellek"]
    D -->|Tarif kartına tıkla| C
    B <-->|Alt Menü| E["5. Tarif Paylaş Ekranı<br/>Form + Doğrulama → Firestore"]
    E -->|Paylaşım başarılı| D
    B <-->|Alt Menü| F["6. Favoriler Ekranı<br/>Room Yerel Kayıtlar"]
    F -->|Tarif kartına tıkla| C
    B <-->|Alt Menü| G["7. Profil / Hakkında<br/>Yurt Kuralları + Fiyat Uyarısı"]
```

## Wireframe Dosyaları (`docs/wireframes/`)
1. [01_acilis.svg](01_acilis.svg) – Açılış (Splash) Ekranı
2. [02_tarifler.svg](02_tarifler.svg) – Ana Ekran (Arama, Filtre Çipleri, Tarif Kartları)
3. [03_tarif_detay.svg](03_tarif_detay.svg) – Tarif Detayı (Kalem Kalem Tahmini Maliyet, Protein, Adımlar, Favori)
4. [04_topluluk.svg](04_topluluk.svg) – Topluluk Tarifleri (Offline Uyarısı + Yenileme)
5. [05_tarif_paylas.svg](05_tarif_paylas.svg) – Tarif Paylaşım Formu (Ekipman Seçimi + Doğrulama)
6. [06_favoriler_profil.svg](06_favoriler_profil.svg) – Favoriler ve Profil / Yurt Kuralları
