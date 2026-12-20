# VORES Launcher — Entegrasyon Notları

Bu kaynak paketi, VORES markalı Android giriş ekranını ve üçüncü taraf açık kaynak Minecraft Java çalıştırma altyapısını bir araya getirir.

## VORES tarafında
- `com.vores.launcher.VoresHomeActivity`: VORES açılış ekranı.
- Mavi, sade VORES görsel kimliği ve hafif giriş animasyonu.
- OYNA düğmesi mevcut oyun başlatma ekranına geçiş yapar.
- Android uygulama kimliği: `com.vores.launcher`.
- Proje adı: `VORESLauncher`.

## Derleme ve çalıştırma
Kaynak ağacının APK olarak derlenmesi ile Minecraft'ın cihazda başlatılabilmesi farklı aşamalardır. APK derlemesi için Android SDK/NDK, JDK, Gradle ve native bağımlılıklar gerekir. Oyunun çalışması için ayrıca uyumlu Java runtime paketleri ve kullanıcının yasal olarak edindiği Minecraft oyun dosyaları gerekir.

`app_pojavlauncher/src/main/assets/components/jre/` klasöründe bu arşivde hazır runtime bulunmamaktadır. Bu nedenle yalnızca bu ZIP'i derlemek, oynanabilir kurulum garantisi vermez.

## Üçüncü taraf kod ve lisanslar
Oyun çalıştırma motoru ve grafik/Java bileşenleri üçüncü taraf açık kaynak projelerinden gelir. İlgili kaynak dosyaları, telif bildirimleri ve lisanslar korunmalıdır. `LICENSE`, `VORES_LICENSE.md` ve `app_pojavlauncher/src/main/assets/licenses/` altındaki bildirimleri silmeyin veya VORES mülkiyeti olarak göstermeyin.

## Test durumu
Bu paket için gerçek Android cihazda açılış, oyun başlatma, renderer uyumluluğu veya FPS testi yapılmış değildir. `VORES_BUILD_STATUS.md` güncel eksik ve doğrulama listesini içerir.
