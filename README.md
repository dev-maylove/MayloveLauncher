# Maylove Launcher

Launcher Android minimalis yang terinspirasi pola penggunaan Niagara Launcher: home bersih, daftar aplikasi vertikal, favorit, pencarian, dan indeks alfabet. Ini **bukan** source code asli Niagara.

- Nama aplikasi: **MaYlove Launcher**
- Versi source: **1.3.0 (versionCode 10)**
- Package / applicationId: `com.maylove.launcher`
- minSdk 26 · targetSdk / compileSdk 35 · Kotlin 2.0 · Compose BOM 2024.12

## Fitur utama

- **Home**: wallpaper sistem terlihat + scrim, jam/tanggal, daftar favorit, titik notifikasi, kartu media (opsional), acara kalender berikutnya (opsional), saran aplikasi sering dipakai, ringkasan notifikasi, banner Usage Breaker.
- **App Drawer**: tampilan kelopak bunga per kelompok huruf; daftar aplikasi muncul setelah huruf dipilih di rail kiri. Pinch-to-zoom dua jari adalah kontrol ukuran utama. Skala awal 2× (100% lebih besar dari skala dasar), tersimpan otomatis, dan dapat diatur 1×–3×; pencarian tetap memakai grid.
- **Indeks alfabet App Drawer**: rail futuristik di sisi kiri; sentuh/geser huruf untuk menampilkan kelompok aplikasi terkait; pemetaan jari akurat dan haptik opsional.
- **Menu konteks aplikasi**: favorit (+ urutan), sembunyikan, info, copot pemasangan.
- **Navigasi**:
  - Ketuk ikon Pengaturan / Cari di Home.
  - Ketuk/geser indeks alfabet lalu lepas → All Apps pada huruf tersebut.
  - Ketuk dua kali area kosong Home → All Apps (atau Quick Lock jika diaktifkan dan admin aktif).
  - Tombol Home sistem kembali ke layar utama; Back tidak menutup launcher.
- **Tema**: Ready-Made, editor (aksen, gradien, redup), My Themes, bagikan/impor sebagai teks.
- **Wallpaper**: prosedural per kategori, diterapkan ke wallpaper sistem (izin `SET_WALLPAPER`).
- **Widget**: host Android penuh (pilih → bind → konfigurasi → tampilkan/hapus) lewat Settings → Productivity → Manage Widgets.
- **Pengaturan tampilan**: rata kiri/kanan, ikon tema (monochrome, Android 13+), ikon on/off, skala teks, haptik, rotasi Home, persen baterai.
- **Productivity / Digital Wellbeing**:
  - Home Screen Notifications (titik), Calendar Preview, Media Player + Music Apps, Usage Breaker, Notification Summary, Suggest / Sort by Usage, Hide Apps, Smart Search (baris web), MaYlove Button (FAB), Quick Lock (device admin force-lock saja), Backup & Restore (JSON).
- **Privasi**: tidak memakai `QUERY_ALL_PACKAGES`; Notification Listener hanya menghitung jumlah per paket; tidak ada analytics/iklan/server.

## Persyaratan build

- Android Studio Ladybug+ / JDK 17 / Android SDK Platform 35
- Gradle Wrapper **belum** disertakan di arsip. Buat sekali:

```bash
gradle wrapper --gradle-version 8.9
```

Lalu commit folder `gradle/` dan skrip `gradlew` / `gradlew.bat`.

## Build lokal

1. Ekstrak ZIP, buka folder di Android Studio.
2. Sync Gradle, pilih perangkat/emulator API 26+, jalankan `app`.
3. Tekan Home → pilih **MaYlove Launcher** sebagai launcher default.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

## CI (GitHub Actions)

`.github/workflows/android.yml` menjalankan unit test dan `assembleDebug` (JDK 17, Gradle 8.9; cocok dengan Android Gradle Plugin 8.7.3). APK diunggah sebagai artifact `maylove-launcher-debug`.

## Izin

| Izin | Kegunaan |
|------|----------|
| (tanpa QUERY_ALL_PACKAGES) | Daftar app lewat `<queries>` + intent launcher |
| REQUEST_DELETE_PACKAGES | Dialog copot |
| SET_WALLPAPER | Wallpaper prosedural |
| WRITE_SETTINGS | Akses khusus; pengguna mengaktifkannya sendiri di Settings |
| READ_CALENDAR | Calendar Preview (diminta saat diaktifkan) |
| PACKAGE_USAGE_STATS | Suggest / Sort by Usage, Usage Breaker (akses khusus Settings) |
| Notification Listener | Titik notifikasi + Media Player (hanya setelah pengguna mengizinkan) |
| Device Admin (force-lock) | Quick Lock (hanya kunci layar) |

## Batasan residual (diperbarui 9 Des 2026)

1. Belum diverifikasi compile/run di perangkat di lingkungan audit ini (tidak ada Android SDK). Wajib jalankan unit test + assemble + uji manual izin.
2. Gesture swipe kustom (up/down/left) dan long-press Settings belum diimplementasikan.
3. Weather Forecast hanya membuka prakiraan di peramban (tanpa kartu cuaca di Home — butuh INTERNET + lokasi yang bertentangan dengan klaim privasi saat ini).
4. Folders belum ada.
5. Tidak ada Gradle Wrapper di arsip; tidak ada UI/instrumentation test.
6. Quick Lock (`lockNow`) pada beberapa perangkat dapat meminta PIN/pola (bukan biometrik) saat pertama kali.

## Dokumentasi

- [`CHANGELOG.md`](CHANGELOG.md) — riwayat perubahan per versi.
- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — struktur proyek dan alur utama.
- [`docs/README.md`](docs/README.md) — indeks referensi fitur dan arsip audit.

## Keamanan

- Tidak ditemukan penggunaan SHA-1 / MessageDigest("SHA-1").
- Package change receiver: `RECEIVER_NOT_EXPORTED`.
- Pembukaan activity sistem menangani `SecurityException` / `ActivityNotFoundException`.
- Backup JSON memvalidasi penuh sebelum menulis; widget ID dikecualikan dari backup Android.
