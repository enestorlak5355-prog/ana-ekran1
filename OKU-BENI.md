# Ana Ekran (Android TV launcher)

## APK üretme
1. Android Studio'yu aç, File > Open ile bu klasörü seç (ilk açılışta Gradle ve SDK'yı kendisi indirir).
2. Build > Build Bundle(s) / APK(s) > Build APK(s). Çıktı: app/build/outputs/apk/debug/app-debug.apk

## TV'ye kurma
1. TV'de Ayarlar > Cihaz Tercihleri > Hakkında > "Derleme" satırına 7 kez bas (geliştirici modu).
2. Geliştirici seçeneklerinde USB/ağ hata ayıklamayı aç, TV'nin IP adresini not et.
3. Bilgisayarda: adb connect TV_IP:5555 ; adb install -r app-debug.apk

## Varsayılan ana ekran yapma
- Uygulama içinde Ayarlar > "Varsayılan Ana Ekran", veya
- adb shell cmd package set-home-activity com.example.arcelikhome/.MainActivity
- Eski ekrana dönmek için: TV ayarlarından bu uygulamanın verilerini sil / adb uninstall com.example.arcelikhome
