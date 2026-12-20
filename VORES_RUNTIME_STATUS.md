# Java Runtime notu

Bu kaynak arşivinde gömülü Android Java runtime (JRE) ikilileri bulunmuyor. Minecraft Java'yı başlatabilmek için hedef cihaz mimarisiyle uyumlu runtime paketleri gerekir.

Beklenen konum:
`app_pojavlauncher/src/main/assets/components/jre/`

Runtime paketleri dağıtılırken her OpenJDK sürümünün lisansını, telif bildirimlerini ve karşılık gelen kaynak kodu yükümlülüklerini koruyun. Farklı Android ABI'leri için doğru paketler sağlanmalıdır (ör. `arm64-v8a`). Sadece klasör oluşturmak veya boş bir JRE dosyası koymak runtime sağlamaz.

Bu nedenle runtime dosyaları eklenmeden VORES Launcher APK'sının Minecraft başlatması garanti edilemez.
