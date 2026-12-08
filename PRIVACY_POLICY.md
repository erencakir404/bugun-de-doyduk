# Gizlilik Politikası — Bugün de Doyduk

**Son Güncelleme Tarihi:** 08.12.2026  
**Uygulama:** Bugün de Doyduk (`com.erencakir.bugundedoyduk`)  
**Geliştirici / Veri Sorumlusu:** Eren Çakır  
**İletişim E-postası:** ecakir04@gmail.com  

Bu Gizlilik Politikası, **Bugün de Doyduk** Android mobil uygulamasının hangi verileri nasıl işlediğini, cihaz izinlerinin kullanım amaçlarını ve kullanıcı haklarını şeffaf biçimde açıklar.

---

## 1. Toplanan ve İşlenen Veriler

### a) Hesap ve Topluluk Verileri (İsteğe Bağlı)
Uygulama, temel 42 tarif, 7 süpermarket fiyat karşılaştırması, alışveriş listesi ve sesli mutfak rehberi özellikleri için **hesap oluşturma zorunluluğu olmadan** tamamen çevrimdışı çalışabilir. Kullanıcı kendi isteğiyle hesap açtığında veya toplulukta tarif/yorum paylaştığında Firebase Authentication ve Cloud Firestore üzerinde şu bilgiler saklanır:
- E-posta adresi (yalnızca hesap sahibinin kimlik doğrulaması için; diğer kullanıcılara açık değildir)
- Görünen ad, kullanıcı adı, isteğe bağlı üniversite ve kısa biyografi
- Kullanıcının kendi isteğiyle paylaştığı topluluk tarifleri ve yorum/puan kayıtları

### b) Cihaz İçi Yerel Veriler
- Favori tarifler, alışveriş listesi, tema tercihi ve sesli rehber hız ayarları yalnızca kullanıcının kendi cihazındaki yerel Room/SharedPreferences deposunda saklanır.

### c) Mikrofon İzni (`RECORD_AUDIO`)
- Mikrofon izni **yalnızca** kullanıcı "Sesli Asistan" veya "Sesli Rehber" özelliğini etkinleştirdiğinde sesli komutları (*"sonraki adım"*, *"tekrarla"*, *"malzemeleri oku"*, *"ayran en ucuz hangi markette"* vb.) anlamak ve tarif oluşturucuda sesle metin yazdırmak için Android'in yerleşik konuşma tanıma servisi aracılığıyla kullanılır.
- Ses kayıtları hiçbir harici sunucuya reklam veya analiz amacıyla gönderilmez, satılmaz ve üçüncü taraflarla paylaşılmaz.

---

## 2. Veri Paylaşımı ve Üçüncü Taraf Hizmetler
- **Google Firebase (Authentication & Cloud Firestore):** Yalnızca kullanıcı girişi ve topluluk tarif/yorum senkronizasyonu amacıyla Avrupa (Frankfurt) sunucularında güvenli TLS bağlantısı ve sıkı güvenlik kurallarıyla işlenir.
- Uygulamada üçüncü taraf reklam SDK'sı veya kullanıcı takip (tracking) aracı bulunmaz.

---

## 3. Veri Güvenliği
- Tüm ağ trafiği HTTPS/TLS ile şifrelenir.
- Cloud Firestore güvenlik kuralları (`firestore.rules`) gereği her kullanıcı yalnızca kendi profilini okuyabilir/güncelleyebilir ve yalnızca kendi oluşturduğu tarif/yorum kayıtlarını silebilir.

---

## 4. Hesap ve Veri Silme Talebi (Google Play Veri Güvenliği)
Hesabınızın, profil bilgilerinizin ve paylaştığınız içeriklerin tamamen silinmesini istediğinizde aşağıdaki e-posta adresine kayıtlı e-posta adresinizle birlikte bildirim göndermeniz yeterlidir; talebiniz en geç **7 iş günü** içinde işleme alınır:

- **E-posta:** `ecakir04@gmail.com`
- **Konu:** `Bugün de Doyduk - Hesap / Veri Silme Talebi`

---

## 5. Çocukların Gizliliği
Uygulama üniversite/KYK öğrencileri ve genel mutfak kullanıcıları için tasarlanmıştır; 13 yaş altındaki çocuklardan bilerek kişisel veri toplamaz.

---

## 6. Politika Değişiklikleri ve İletişim
Bu politika güncellendiğinde sayfanın üst kısmındaki "Son Güncelleme Tarihi" yenilenir. Her türlü soru ve gizlilik talebi için:

- **Geliştirici:** Eren Çakır  
- **E-posta:** ecakir04@gmail.com  
- **GitHub:** https://github.com/erencakir404/bugun-de-doyduk

---

### Privacy Policy Summary (English)
**Bugün de Doyduk** (`com.erencakir.bugundedoyduk`) by Eren Çakır (`ecakir04@gmail.com`) works offline-first without requiring an account. Optional account creation and community recipes/comments use Google Firebase (Authentication & Cloud Firestore) under strict user-owned security rules. Microphone (`RECORD_AUDIO`) permission is used strictly on user action for hands-free cooking voice commands and speech-to-text; audio is never sold or used for ads. No ad SDKs or trackers are included. To request account or data deletion, email **ecakir04@gmail.com**.
