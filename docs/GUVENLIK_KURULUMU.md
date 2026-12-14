# Güvenlik Kurulumu: AI33 Proxy + Firebase App Check

Bu adımlar yalnızca proje sahibinin Firebase / Google Cloud konsolunda yapabileceği işlemlerdir.
Hiçbir anahtar bu depoya veya uygulamaya yazılmaz.

## 1. Eski AI33 anahtarını iptal et
AI33 panelinde mevcut anahtarı iptal edip yeni anahtar üret. Eski APK'lardan çıkarılabildiği için eski anahtar ele geçmiş sayılır.
Yerelde `ai33.properties` dosyası varsa anahtarı oradan sil (Gradle artık bu dosyayı okumuyor, bulursa uyarı verir).

## 2. Blaze planı
Cloud Functions ve Secret Manager için proje Blaze (kullandıkça öde) planında olmalı.
Google Cloud Console > Faturalandırma > Bütçeler ve uyarılar'dan düşük bir bütçe uyarısı (ör. 5 USD) ekle.

## 3. Anahtarı sunucuya koy ve fonksiyonu yayınla
```bash
cd functions && npm ci && npm test && cd ..
firebase functions:secrets:set AI33_API_KEY      # yeni anahtarı yapıştır
firebase deploy --only functions
```
Ses kimliği ve kotalar `functions/.env.bugun-de-doyduk` ile değiştirilebilir (varsayılanlar kodda):
`AI33_VOICE_ID`, `AI33_PER_USER_DAILY` (120), `AI33_GLOBAL_DAILY` (2000).

## 4. App Check kaydı
1. Firebase Konsolu > App Check > Uygulamalar > Android uygulaması > **Play Integrity** sağlayıcısını kaydet.
   Proje ayarlarında Android uygulamasına hem yükleme anahtarının hem Play App Signing anahtarının SHA-256 parmak izini ekle.
2. Debug derlemeyi bir kez çalıştır; Logcat'te `DebugAppCheckProvider` satırındaki belirteci
   App Check > Uygulamalar > menü > **Debug belirteçlerini yönet**'e ekle.
3. App Check > API'ler: **Cloud Firestore** ve **Cloud Functions** için önce birkaç gün metrikleri izle;
   doğrulanmış istek oranı yüksekse **Enforce (Zorunlu kıl)**. Bundan sonra Firestore'a REST/script ile
   erişim (depo herkese açık ve web API anahtarı bilinse bile) reddedilir; yalnızca gerçek uygulama okuyabilir.
   Not: zorunlu kılındığında yeniden imzalanmış (klon) APK'lar `security_alerts` alarmı da gönderemez; bu beklenen davranıştır.

## 5. Firestore kuralları
```bash
firebase deploy --only firestore:rules
```
İsteğe bağlı: Firestore > TTL politikaları > `ai33_quota` koleksiyonu, alan `expireAt` (eski kota belgeleri otomatik silinir).

## 6. Doğrulama
```bash
./gradlew testDebugUnitTest assembleRelease
# Release APK'da anahtar kalmadığını doğrula (çıktı BOŞ olmalı)
unzip -o -q app/build/outputs/apk/release/app-release.apk 'classes*.dex' -d /tmp/dex
strings /tmp/dex/classes*.dex | grep -iE 'xi-api-key|api\.ai33\.pro'
# App Check zorunluyken REST erişimi reddedilmeli (403 beklenir)
curl -s -o /dev/null -w '%{http_code}\n' "https://firestore.googleapis.com/v1/projects/bugun-de-doyduk/databases/(default)/documents/recipes?pageSize=1"
```
