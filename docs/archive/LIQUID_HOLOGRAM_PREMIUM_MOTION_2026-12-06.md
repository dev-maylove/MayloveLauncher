> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Liquid Glass + Holographic Alphabet + Premium Motion

## Perubahan
- Home Screen: panel identitas (sapaan, jam, tanggal) memakai lapisan Liquid Glass bergradien, refleksi diagonal, border tipis, dan ambient shadow.
- AlphabetIndex (Home dan All Apps): rel holografik cyan, garis scan tipis, glow mengikuti jari, aksen cyan-violet, serta bubble huruf bergradien dengan outline neon.
- Gesture, pemetaan huruf, callback, haptik, commit saat jari dilepas, dan filter alfabet tetap memakai implementasi sebelumnya.
- `ProvideAdaptiveMotion` sekarang membungkus root launcher agar profil performa perangkat yang sudah ada aktif saat aplikasi berjalan.

## Catatan verifikasi
Build Android belum dapat dijalankan di lingkungan patch ini karena Android SDK dan Gradle executable/wrapper tidak tersedia. Jalankan `./gradlew :app:testDebugUnitTest` dan `./gradlew :app:assembleDebug` pada lingkungan Android SDK/JDK 17 sebelum instalasi.
