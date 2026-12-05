# Hafta 2 – Rakip Analizi (Google Play Store & GitHub)

Bu inceleme, **Bugün de Doyduk** uygulamasının pazarda ve açık kaynak ekosisteminde hangi boşluğu doldurduğunu kanıtlamak için hem **Google Play Store**'daki lider ticari uygulamaları hem de **GitHub**'daki benzer açık kaynak Android tarif projelerini kapsar.

---

## Bölüm A – Google Play Store Rakip İncelemesi

### 1. Nefis Yemek Tarifleri
- **Paket Adı / Mağaza:** `com.nefisyemektarifleri.android` — [Google Play Store](https://play.google.com/store/apps/details?id=com.nefisyemektarifleri.android)
- **Mağaza İstatistikleri:** 10M+ indirme • ~4.8 / 5 puan • ~284B+ değerlendirme • Ücretsiz (reklam ve uygulama içi satın alma içerir)
- **Açıklama Özeti:** 800.000+ denenmiş fotoğraflı/videolu tarif, kişisel tarif defteri, yazar takibi, kategori/menü önerileri ve kullanıcı tarif paylaşımı sunan Türkiye'nin en büyük yemek tarifi platformu.
- **Ekran Görüntüsü ve Deneyim Gözlemleri:**
  - *Güçlü yönler:* Zengin görsel kartlar, adım adım video desteği, geniş Türkçe içerik havuzu.
  - *KYK öğrencisi için eksikler:* Tariflerin ezici çoğunluğu tam donanımlı ev mutfağı (ocak, fırın, tencere, blender) gerektirir; yasaklı yurt cihazlarını eleyen bir filtre yoktur. Porsiyon başına tahmini TL maliyeti hesaplamaz; taze içerik için aktif internet gerekir ve sporcu yurt öğrencisine özel `≤50₺ + ≥20g protein` kombinasyonu sunmaz.

### 2. Cookpad: Tarifler ve Yemek (`Cookpad: Recipes, Homemade Food`)
- **Paket Adı / Mağaza:** `com.cookpad.android.activities` — [Google Play Store](https://play.google.com/store/apps/details?id=com.cookpad.android.activities)
- **Mağaza İstatistikleri:** 10M+ indirme • ~4.1 / 5 puan • 120B+ değerlendirme • Reklamsız düzen + Premium abonelik / uygulama içi satın alma
- **Açıklama Özeti:** Küresel ev aşçıları topluluğu; evdeki malzemelerle akıllı arama, dijital tarif kutusu, "Cooksnap" fotoğraf geri bildirimi, haftalık yemek planlama ve alışveriş listesi sunar.
- **Ekran Görüntüsü ve Deneyim Gözlemleri:**
  - *Güçlü yönler:* Sade arayüz, malzeme bazlı arama ve topluluk etkileşimi güçlüdür.
  - *KYK öğrencisi için eksikler:* Genel ev mutfağına odaklıdır; Türkiye KYK yurt kurallarına göre ekipman filtresi (`Pişirmesiz`, `Kettle`, `Ortak Mutfak Mikrodalgası`), yerel TL porsiyon maliyet dökümü ve hazır offline yurt kataloğu bulunmaz; gelişmiş arama/filtreleme özellikleri ücretli Premium abonelik arkasındadır.

### Play Store Karşılaştırma Özeti

| Özellik | Nefis Yemek Tarifleri | Cookpad | **Bugün de Doyduk** |
|---|---|---|---|
| KYK yasaklı cihaz filtresi (`Pişirmesiz / Kettle / Mikrodalga`) | Yok | Yok | **Var (çekirdek kural + form engeli)** |
| Kalem kalem & porsiyon TL maliyet tahmini | Yok | Yok | **Var (`CostCalculator` + `PriceSource`)** |
| Sporcu (`≥20g protein`) + Bütçe (`≤50₺`) tek tık filtresi | Yok | Yok (filtreler Premium) | **Var (ücretsiz)** |
| İnternetsiz hazır yurt tarif kataloğu & favoriler | Sınırlı (internet ağırlıklı) | Sınırlı | **Var (Room SQLite – 20 tarif + önbellek)** |
| Topluluk tarif paylaşımı | Var (reklamlı) | Var (Premium katmanlı) | **Var (ücretsiz, Firebase + Room önbellek)** |

---

## Bölüm B – GitHub Açık Kaynak Rakip / Benzer Proje Analizi

Mevcut açık kaynak Android yemek tarifi projeleri de incelenerek projenin sıradan bir ders CRUD örneğinden farkı netleştirilmiştir:

| GitHub Deposu | Teknoloji / Kapsam | Güçlü Yönü | Bugün de Doyduk'a Göre Eksikleri |
|---|---|---|---|
| [atilsamancioglu/BTKAndroid08-YemekTarifleri](https://github.com/atilsamancioglu/BTKAndroid08-YemekTarifleri) | Kotlin + SQLite/Room eğitim projesi | Temel yerel kayıt (CRUD) yapısını sade biçimde gösterir | Yalnızca kişisel not defteri düzeyinde; hazır katalog, maliyet hesabı, ekipman/sporcu filtresi, topluluk paylaşımı ve birim test yok |
| [OmerAkkoyun/Recipes-Application-with-KOTLIN](https://github.com/OmerAkkoyun/Recipes-Application-with-KOTLIN) | Kotlin temel yemek tarifi uygulaması | Basit Türkçe tarif listeleme akışı | Genel ev tarifleri; KYK kısıtı, tahmini TL maliyet motoru, offline+bulut hibrit mimari ve modern Compose arayüz yok |
| [Tosunyan/food-recipes-android](https://github.com/Tosunyan/food-recipes-android) | Kotlin + MVVM + Jetpack Compose | Modern mimari ve Compose arayüz pratiği | İngilizce harici API'ye bağımlı genel tarifler; Türkiye yurt şartları, TL maliyet hesaplama, Türkçe karakter normalizasyonu ve öğrenci paylaşımı yok |
| [ramazanogunc/Android-Yemek-Tarifi](https://github.com/ramazanogunc/Android-Yemek-Tarifi) | Java + REST API ders projesi | Harici REST servis tüketimi örneği | Eski Java/XML mimarisi; internet kesilince çalışmıyor (offline önbellek yok), bütçe/ekipman filtresi ve güvenlik kuralı yok |

---

## Tek Cümlelik Farkımız

> **Bugün de Doyduk**, Play Store'daki genel ev mutfağı uygulamalarından ve GitHub'daki basit CRUD/API örneklerinden farklı olarak yalnızca KYK yurtlarında yasak olmayan ekipmanlarla (`Pişirmesiz`, `Kettle`, `Ortak Mutfak Mikrodalgası`) hazırlanabilen, kalem kalem TL porsiyon maliyeti ve sporcu protein değeri görünen, internetsiz de çalışan tamamen ücretsiz öğrenci tarif ve paylaşım uygulamasıdır.
