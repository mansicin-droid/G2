# Gökada Kâşifleri — GitHub Build & İmzalı APK Yayın Rehberi

Bu proje **GitHub Actions** üzerinden otomatik test, Debug APK ve `v*` etiketlerinde **imzalı Release APK** üretmek için yapılandırılmıştır.

## 1. İmzalı Release Anahtarı Oluşturma (Tek Seferlik)

Key alias mutlaka **`upload`** olmalıdır (`app/build.gradle.kts` yapılandırmasıyla eşleşir):

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

Ardından keystore dosyasını Base64'e çevirin:

```bash
base64 -w 0 my-upload-key.jks
```

> Güvenlik için `.jks` dosyasını repoya **eklemeyin** (`.gitignore` içinde engellidir).

## 2. GitHub Secrets Ayarları

GitHub deponuzda (`Settings > Secrets and variables > Actions`) şu secret'ları tanımlayın:

- `SIGNING_KEYSTORE_BASE64`: `my-upload-key.jks` dosyasının Base64 metni
- `STORE_PASSWORD`: Keystore parolanız
- `KEY_PASSWORD`: `upload` anahtar parolanız
- `GOOGLE_SERVICES_JSON_BASE64` *(İsteğe bağlı)*: `app/google-services.json` dosyasını dışarıdan enjekte etmek isterseniz Base64 metni

## 3. Yayınlama (`v*` Etiketi)

Yeni bir sürüm yayınlamak için:

```bash
git tag v1.0.1
git push origin v1.0.1
```

GitHub Actions otomatik olarak:
1. `versionCode` değerini artırır ve `versionName` değerini etiketten alır,
2. Birim testlerini çalıştırır,
3. İmzalı `GokadaKasifleri-v1.0.1.apk` dosyasını üretip GitHub Releases (`mansicin-droid/G`) üzerinde yayınlar.

Ayrıca `main` / `master` dalına yapılan her push işleminde **Android CI** iş akışı çalışır ve indirilebilir Debug APK üretir.
