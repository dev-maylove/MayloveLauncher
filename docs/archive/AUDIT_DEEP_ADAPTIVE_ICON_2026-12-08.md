> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# MaYlove Launcher — Deep Audit & Adaptive Icon Repair
**Tanggal:** 8 Desember 2026

## Permintaan
- Mengganti ikon aplikasi menggunakan gambar infinity kaca holografik biru/ungu yang diunggah.
- Memastikan ikon adaptive tidak terpotong pada bentuk mask launcher yang berbeda.

## Perbaikan ikon
1. Artwork gambar unggahan diproses menjadi foreground PNG 432×432 dengan transparansi pada latar hitam.
2. Artwork diperkecil dan ditempatkan di tengah dalam batas aman adaptive icon. Efek cahaya dan refleksi tetap dipertahankan, tetapi area tepi tidak lagi memenuhi seluruh viewport.
3. Latar adaptive icon diselaraskan ke hitam pekat (`#03020A`).
4. `ic_launcher.xml` dan `ic_launcher_round.xml` tetap memakai format `<adaptive-icon>` dan resource foreground/background yang sama.
5. Foreground bitmap memakai `gravity="center"` agar rasio gambar dipertahankan, bukan dipaksa memenuhi seluruh viewport.

## Temuan audit tambahan
- **Gradle CI dipertahankan pada 9.9.3.** Pengguna mengonfirmasi build proyek berhasil menggunakan Gradle 9.9.3; karena itu versi Gradle tidak diturunkan. Kedua job CI menggunakan Gradle 9.9.3 agar konsisten dengan lingkungan build yang sudah berhasil.
- `compileSdk 35`, `targetSdk 35`, `minSdk 26`, Java 17, dan Kotlin 2.0.21 dipertahankan.
- Manifest tetap menggunakan adaptive icon untuk `application` dan `MainActivity`; filter HOME dan LAUNCHER tidak diubah.
- Versi build sebelumnya masih `versionCode 2` / `versionName 1.1.0`, tidak selaras dengan paket 1.2.2. Dinaikkan menjadi `versionCode 3` / `versionName 1.2.3` untuk rilis perbaikan ini.
- Tidak menambahkan permission baru atau mengubah perilaku launcher.

### Konsistensi dokumentasi toolchain
- Dua dokumen toolchain lama (`TOOLCHAIN_UPGRADE_2026-12-05.md` dan `TOOLCHAIN_LATEST_STABLE_2026-12-05.md`) menyebut AGP/Kotlin/SDK yang berbeda dari konfigurasi source aktif. Keduanya diberi catatan bahwa isinya historis dan bukan instruksi build untuk arsip ini.

## Validasi yang dilakukan
- Memeriksa struktur ZIP dan mengekstrak seluruh proyek.
- Memeriksa manifest, adaptive icon XML, foreground drawable, warna, konfigurasi Gradle, workflow CI, serta resource ikon.
- Memvalidasi seluruh file XML di `app/src/main/res` dan `AndroidManifest.xml`.
- Memastikan artwork hasil memiliki ukuran 432×432, mode RGBA, dan transparansi.
- Memeriksa keberadaan unit test yang sudah ada.

## Batas verifikasi
Build Android dan unit test belum dapat dijalankan pada lingkungan ini karena tidak tersedia Gradle executable, Gradle Wrapper, dan Android SDK. Karena itu perubahan ini **belum diklaim berhasil dikompilasi**.

Di lingkungan Android/CI dengan JDK 17 jalankan:
```bash
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:assembleDebug
```

## Uji perangkat yang disarankan
1. Pasang APK pada launcher dengan mask lingkaran, squircle, dan rounded-square.
2. Periksa ikon di Home, App Drawer, Recent Apps, dan App Info.
3. Pastikan artwork tidak terpotong dan tidak ada kotak hitam yang terlihat di luar bentuk ikon.
4. Uji ikon pada ukuran kecil dan besar serta dengan themed icons aktif/nonaktif.
5. Jalankan seluruh alur launcher: Home, App Drawer, pencarian, wallpaper, widget, dan pengaturan untuk memastikan tidak ada regresi.

