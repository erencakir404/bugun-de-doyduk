# Hafta 1 – Problem, Personalar ve Fikir Tablosu

## Problem Cümlesi

Türkiye'deki KYK yurtlarında kalan üniversite öğrencileri, kısıtlı bütçeleri ve yurt yemekhanesinin kısıtlı saatleri nedeniyle sık sık aç kalmakta veya dengesiz beslenmektedir. Yurt odalarında ocak, tost makinesi ve rezistanslı pişirme cihazlarının yasak olması, mevcut tarif uygulamalarındaki yemeklerin çoğunu yurt ortamında uygulanamaz hâle getirmektedir. Bugün de Doyduk, öğrencilerin yalnızca yurt kurallarına uygun ekipmanlarla (pişirmesiz, kettle veya ortak mutfak mikrodalgası) düşük maliyetli, besleyici öğünler hazırlamasını ve tarif paylaşmasını sağlar.

## Kişisel Kısıt (Eğitmen Ataması — Eller Serbest Sesli Komut)

> **Kısıt:** *"Yemek yaparken telefona dokunamıyorsun. Tarif rehberini sesinle yönet: 'sonraki adım' → sonraki adıma geçer, 'tekrarla' → adımı tekrar okur, 'malzemeleri oku' → listeyi sesli söyler. Uygulama artık sadece okumayacak, seni de dinleyecek."*

Bu kısıt özellikle KYK odasında kısıtlı masa alanında yemek hazırlarken elleri ıslak, yağlı veya konserve/kase tutan tüm öğrenci personaları (Emir, Selin ve Mert) için doğrudan gerçek bir kullanım ihtiyacına karşılık verir. Tarif rehberi açıkken ekran kapanmadan (`keepScreenOn`) uygulamanın kullanıcıyı sürekli dinlemesi, kendi sesini dinlememesi için okuma sırasında mikrofonu duraklatması ve `"sonraki adım"`, `"tekrarla"`, `"malzemeleri oku"` gibi doğal Türkçe komutları algılaması kapsamın çekirdek parçası olarak planlanmış ve `v0.7.0` sürümünde çalışan hâle getirilmiştir.

## Hedef Kullanıcı Grubu

- KYK yurtlarında ikamet eden, bütçesi kısıtlı lisans/önlisans öğrencileri
- Spor yapan ve yüksek proteinli/ekonomik öğün arayan yurt öğrencileri
- Pratik yurt tariflerini arkadaşlarıyla paylaşmak isteyen öğrenciler

## 3 Kullanıcı Personası

### Persona 1: Emir (19, Mühendislik 1. Sınıf – Kısıtlı Bütçe)
- **Durum:** 4 kişilik KYK odasında kalıyor. KYK bursu ve sınırlı harçlıkla geçiniyor. Akşam yemekhane sırasına yetişemediğinde bisküvi veya çiğ köfteyle geçiştiriyor.
- **Ekipman:** Odada yalnızca temel saklama kapları ve su ısıtıcısı (izin verilen ortak/kat alanındaki kettle) erişimi var; ocak ve tost makinesi yasak.
- **Uygulamayı neden kullanır?** "50₺ altında, pişirme gerektirmeyen veya kettle ile 10 dakikada hazırlanan doyurucu tarifleri bulmak için."

### Persona 2: Selin (21, Beden Eğitimi / Spor Yapan Öğrenci)
- **Durum:** Haftada 4 gün üniversite spor salonuna gidiyor. Protein tozu ve dışarıdan et/tavuk menüleri bütçesini aşıyor.
- **Ekipman:** Konserve ton balığı, nohut, yulaf, süt, fıstık ezmesi gibi raf ömrü uzun veya günlük alınabilen ürünlerle beslenmek istiyor.
- **Uygulamayı neden kullanır?** "Sporcu filtresiyle 20 g+ proteinli, porsiyon maliyeti belli ekonomik tarifleri hızlıca seçmek için."

### Persona 3: Mert (22, İşletme 3. Sınıf – Yurt Kıdemlisi ve Paylaşımcı)
- **Durum:** 3 yıldır yurtta kalıyor; kuskus salatası, kettle'da bulgur demleme gibi onlarca pratik yöntem geliştirmiş ama bunları sadece oda arkadaşlarıyla WhatsApp'tan paylaşıyor.
- **Uygulamayı neden kullanır?** "Kendi geliştirdiği ucuz yurt tariflerini diğer öğrencilerle paylaşmak ve başka yurtlardaki öğrencilerin pratik fikirlerini görmek için."

### AI'ın Gerçek Dışı Varsayımları ve Düzeltmelerim

1. **AI Varsayımı 1:** "Her yurt odasında mini buzdolabı ve elektrikli çok amaçlı tava bulunur."
   - **Düzeltme:** Çoğu KYK yurdunda odalarda elektrikli pişirici (tava, tost makinesi, rezistans) kesinlikle yasaktır; birçok odada mini buzdolabı da bulunmaz. Tarifler raf ömrü uzun veya tek seferde tüketilebilecek malzemelerle ve yalnızca `Pişirmesiz`, `Kettle` ve `Ortak Mutfak Mikrodalgası` kategorileriyle sınırlandırıldı.
2. **AI Varsayımı 2:** "Öğrenciler haftalık 1.500₺ (aylık 6.000₺) ek market bütçesi ayırabilir."
   - **Düzeltme:** KYK bursu/kredisi alan bir öğrencinin ek öğün bütçesi günlük 40–80₺ bandındadır. Bu nedenle uygulamaya `≤50₺` bütçe filtresi ve porsiyon başına tahmini maliyet hesabı eklendi.
3. **AI Varsayımı 3:** "Yurtta internet her zaman hızlı ve kesintisizdir."
   - **Düzeltme:** KYK Wi-Fi ve mobil veri kotası sık sık sınırlı veya yavaştır. Temel tarif kataloğu ve favoriler Room veritabanı ile tamamen internetsiz çalışacak şekilde planlandı.

## AI ile Üretilen 20 Fikir

1. Kampüs yemekhanesi yoğunluk tahmini
2. **Öğrenci yemek tarifleri uygulaması (seçilen ve dönüştürülen)**
3. BİM/A101/ŞOK aktüel broşür karşılaştırıcı
4. Yurt oda arkadaşı ortak gider takipçisi
5. KYK yemekhane günlük menü ve kalori puanlayıcı
6. Evdeki malzemelerle tarif bulucu
7. Öğrenci indirimli kafe/lokanta haritası
8. Barkod okutarak ucuz protein/TL hesaplayıcı
9. Haftalık öğrenci alışveriş listesi planlayıcı
10. Sporcu öğrenci makro/kalori günlüğü
11. Kampüs içi fazla yemek paylaşım ağı
12. Çamaşırhane sıra ve makine boşluk takibi
13. Ortak mutfak randevu ve malzeme paylaşımı
14. Son kullanma tarihi yaklaşan gıda uyarıcısı
15. Su içme ve uyku düzeni takipçisi
16. Sınav haftası pratik atıştırmalık önerici
17. Vejetaryen/vegan öğrenci yemek rehberi
18. Aylık burs/kredi bütçe dağılım asistanı
19. Kişisel haftalık yemek planı oluşturucu
20. Bölgesel ucuz pazar/manav saat rehberi

## Seçilen Fikir: AI Önerisi / Benim Değişikliğim / Neden Değiştirdim

| AI Önerisi | Benim Değişikliğim | Neden Değiştirdim? |
|---|---|---|
| Genel "Öğrenci Yemek Tarifleri" uygulaması (ocaklı, tavada, fırında tarifler içeriyor) | Yasaklı yurt cihazlarını (ocak, tost makinesi, elektrikli ızgara) tamamen dışlayıp ekipmanı `Pişirmesiz`, `Kettle`, `Mikrodalga (Ortak Mutfak)` ile sınırladım ve profil ekranına yurt kuralları uyarısı ekledim | KYK yurtlarında rezistanslı/pişirici cihazlar yasak olduğu için genel öğrenci tarifleri (ör. menemen, makarna haşlama) odada yapılamıyor |
| Sadece tek yönlü, sabit tarif listesi | Firebase (Auth + Firestore) destekli "Topluluk" ve "Tarif Paylaş" ekranlarını ekleyip Room ile offline önbellek tasarladım | Öğrencilerin kendi bulduğu pratik yurt tariflerini paylaşabilmesi kataloğu canlı tutuyor; Room önbelleği ise KYK'da internet yokken erişimi koruyor |
| Standart kalori/tarif kartları | Spor yapan öğrenciler için `Sporcu (≥20g protein)` filtresi ve protein/kcal rozetleri ekledim | Spor yapan yurt öğrencileri pahalı takviyeler yerine ton balığı, nohut, yulaf, yoğurt gibi ucuz protein kaynaklarıyla tarif arıyor |
| Market sitelerini uygulama içinden canlı scrape ederek fiyat çekme | Canlı scraping'i reddedip genişletilebilir `PriceSource` arayüzü ve Aralık 2026 tahmini fiyat tablosuyla porsiyon maliyeti hesaplamaya geçtim | BİM/ŞOK/A101'in resmi açık API'si yok; scraping hem kullanım şartlarına takılabilir hem de sayfa yapısı değişince uygulamayı kırar. Arayüz sayesinde ileride resmi/harici JSON kaynağı kolayca bağlanabilir |
