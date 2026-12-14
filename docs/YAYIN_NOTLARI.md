# Yayın ve İmzalama Notları – Bugün de Doyduk

Bu belge, Android Studio üzerinden imzalı `.aab` (Google Play) ve `.apk` (demo/savunma) üretme ile Play Console İç Test yükleme adımlarını özetler.

## 1. İmza Anahtarı (Keystore) Oluşturma (Sadece İlk Sefer)

1. Android Studio'da projeyi açın: **Build > Generate Signed App Bundle / APK**.
2. **Android App Bundle** seçip **Next** deyin.
3. **Key store path** alanında **Create new...** seçin:
   - Örnek dosya yolu: proje dışındaki güvenli bir klasör (örn. `<PROJE_DISI_GUVENLI_KLASOR>\bugundedoyduk-release.jks`).
   - Alias: `bugundedoyduk`
   - Güçlü bir keystore ve key şifresi belirleyin; geçerlilik süresini en az 25 yıl bırakın.
4. **ÖNEMLİ:** `.jks` dosyasını ve şifrelerini güvenli bir yere (şifre yöneticisi / yedek disk) yedekleyin. **Asla Git deposuna koymayın** (`.gitignore` otomatik olarak `*.jks`, `*.keystore` ve `keystore.properties` dosyalarını dışlar).

## 2. Gradle ile Otomatik İmzalama İçin `keystore.properties` (İsteğe Bağlı)

Proje kök dizininde (`Bu Günde Doyduk\keystore.properties`) şu dosyayı oluşturduğunuzda `.\gradlew.bat bundleRelease assembleRelease` otomatik olarak imzalı sürüm üretir (bu dosya `.gitignore` içindedir):

```properties
storeFile=<PROJE_DISI_GUVENLI_KLASOR>\\bugundedoyduk-release.jks
storePassword=BURAYA_KEYSTORE_SIFRENIZ
keyAlias=bugundedoyduk
keyPassword=BURAYA_KEY_SIFRENIZ
```

Bu dosya mevcut değilse Gradle imzasız release çıktısı üretir (`app/build/outputs/apk/release/` ve `app/build/outputs/bundle/release/`).

## 3. Release APK ve AAB Üretme

- **Android Studio'dan:**
  - `Build > Generate Signed App Bundle / APK > Android App Bundle > release` → `.aab` (Play Console için)
  - `Build > Generate Signed App Bundle / APK > APK > release` → `.apk` (gerçek cihaz demosu için)
- **Komut satırından:**
  ```powershell
  $env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat bundleRelease assembleRelease
  ```
- **Sürüm kontrolü:** Her yeni Play Console yüklemesinde `app/build.gradle.kts` içindeki `versionCode` değerini artırın (`1` → `2` → `3`...).
- **R8 / ProGuard kontrolü:** Release sürümünde `isMinifyEnabled = true` ve `isShrinkResources = true` etkindir. `app/proguard-rules.pro` dosyasında `@Keep`, `data.model.**`, `data.remote.**` ve `kotlinx.serialization` kuralları tanımlıdır. Release APK'yı gerçek cihaza kurup çökme olmadığını mutlaka test edin.

## 4. Google Play Console – İç Test (Internal Testing)

1. Google Play Console'da **Create app** diyerek **Bugün de Doyduk** uygulamasını oluşturun (Türkçe, Uygulama, Ücretsiz).
2. Paket adı (`applicationId`): `com.erencakir.bugundedoyduk`.
3. **Testing > Internal testing > Create new release** adımına gidin.
4. Play App Signing sorulduğunda kabul edin ve `app-release.aab` dosyasını yükleyin.
5. Sürüm adını (`0.3.0 (1)`, Hafta 4 güncellemesinde `0.4.0 (2)`) ve kısa sürüm notunu yazıp kaydedin, incelemeye gönderin.
6. **Testers** sekmesinde e-posta listesi oluşturup kendi Google hesabınızı ekleyin, **Copy link** bağlantısını telefondan açıp uygulamayı Play Store üzerinden kurun ve ekran görüntüsünü haftalık rapora ekleyin.
