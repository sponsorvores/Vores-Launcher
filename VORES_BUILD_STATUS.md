# VORES Launcher 1.0 — Kaynak Paketi Durumu

## Bu pakette yapılan düzenlemeler
- Android uygulamasının görünen adı `VORES Launcher` olarak ayarlandı.
- Uygulama kimliği `com.vores.launcher` olarak korundu.
- Açılış aktivitesi eklendi: mavi VORES giriş ekranı, yumuşak ışık animasyonu ve OYNA geçişi.
- Uygulama simgeleri sade mavi VORES wordmark ile yenilendi.
- Gradle proje adı `VORESLauncher`, uygulama sürümü `1.0.0` yapıldı.
- Türkçe uygulama adı ve çökme mesajı VORES olarak düzenlendi.
- Üçüncü taraf lisansları ve telif bildirimleri korundu.

## Henüz doğrulanmayan / eksik noktalar
- Bu ortamda Android SDK/NDK kurulu olmadığı için APK derlemesi çalıştırılamadı.
- `app_pojavlauncher/src/main/assets/components/jre/` içinde Java runtime dosyaları yok. Launcher APK'sı derlense bile bu runtime'lar sağlanmadan Minecraft başlatma tamamlanamaz.
- Android native kaynakları ve alt modüller gerçek cihazda derlenip test edilmedi.
- Redmi 15C üzerinde açılış, oyun başlatma, grafik motoru ve FPS testleri yapılmadı.
- Kaynak ZIP'inde Microsoft hesabı olmadan yerel profil arayüzü bulunur; bu, Minecraft lisansını veya sunucu kimlik doğrulamasını atlatmaz.
- Minecraft oyun dosyaları ve gerekli varlıklar uygulamaya dahil değildir; kullanıcı bunları geçerli şekilde edinmelidir.

## Derleme ortamı
- JDK 21
- Android SDK Platform 37
- Android NDK `27.3.13750724`
- Android Gradle Plugin `9.3.1`
- CMake ve Ninja
- İnternet bağlantısı (Gradle bağımlılıkları ve eksik native kaynakları için)

Windows: `setup-vores.bat` dosyasını çalıştırın.
Linux/macOS: `bash setup-vores.sh`

Ardından Android Studio veya komut satırından:
`./gradlew :app_pojavlauncher:assembleDebug`

APK yolu (başarılı derleme sonrasında):
`app_pojavlauncher/build/outputs/apk/debug/app_pojavlauncher-debug.apk`

**Not:** Bu yönergeler derleme giriş noktasıdır; bu arşivden başarılı APK çıktısı alındığı anlamına gelmez.

## v1.1 değişiklikleri
- Topluluk sunucusu düğmesi, bağlantısı, simgesi ve ilgili metinler tüm dillerden kaldırıldı.
- Türkçe, İngilizce, Fransızca, Almanca, İtalyanca çevirileri tamamlandı; Ayarlar > Uygulama dili seçici eklendi.
- Açılış ekranı yenilendi; menü düğmelerine basma efekti, giriş animasyonu ve ekranlar arası geçiş animasyonu eklendi.
- Native kod debug derlemede de optimize derleniyor (APP_OPTIM), yalnızca arm64-v8a ve armeabi-v7a derleniyor.
