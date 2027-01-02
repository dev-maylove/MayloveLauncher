# Maylove Launcher

Launcher Android minimalis: home bersih, Flower App Drawer, favorit, dan pencarian. Ini **bukan** source code asli Niagara.

- Nama aplikasi: **MaYlove Launcher**
- Package / applicationId: `com.maylove.launcher`
- minSdk 26 · targetSdk 35 · compileSdk 36 · AGP 9.5 · Kotlin 2.5 · Compose BOM 2026.06

## Fitur utama

- **Home**: wallpaper + scrim, jam/tanggal, tombol bunga (membuka App Drawer; dapat disembunyikan di Pengaturan → MaYlove Button), titik notifikasi, kartu media (opsional), acara kalender berikutnya (opsional), saran aplikasi sering dipakai, ringkasan notifikasi, banner Usage Breaker.
- **App Drawer**: tampilan kelopak bunga; mode Edit menyediakan grid drag-and-drop — tekan lama ikon, seret ke slot tujuan, lalu lepaskan. Urutan tersimpan lokal dan bertahan setelah aplikasi dibuka ulang; pencarian tetap memakai daftar vertikal.
- **App Drawer**: menampilkan aplikasi favorit sebagai tile bunga; cubit dua jari untuk zoom (lihat `docs/reference/DRAWER_ZOOM.md`); tekan-lama favorit lalu seret untuk mengatur urutan, atau tahan tanpa menggeser untuk membuka menu. Cari aplikasi untuk menampilkan semua aplikasi; tekan lama hasilnya lalu pilih "Tambah ke favorit".
- **Menu konteks aplikasi**: favorit (+ urutan), sembunyikan, info, copot pemasangan.
- **Navigasi**:
  - Ketuk ikon Pengaturan / Cari di Home.
  - Ketuk dua kali area kosong Home → All Apps (atau Quick Lock jika diaktifkan dan admin aktif).
  - Tombol Home sistem kembali ke layar utama; Back tidak menutup launcher.
- **Tema**: Ready-Made, editor (aksen, gradien, redup), My Themes, bagikan/impor sebagai teks.
- **Wallpaper**: prosedural per kategori, diterapkan ke wallpaper sistem (izin `SET_WALLPAPER`).
- **Widget**: host Android penuh (pilih → bind → konfigurasi → tampilkan/hapus) lewat Settings → Productivity → Manage Widgets.
- **Pengaturan tampilan**: rata kiri/kanan, ikon tema (monochrome, Android 13+), ikon on/off, skala teks, haptik, rotasi Home, persen baterai.
- **Productivity / Digital Wellbeing**:
  - Home Screen Notifications (titik), Calendar Preview, Media Player + Music Apps, Usage Breaker, Notification Summary, Suggest / Sort by Usage, Hide Apps, Smart Search (baris web), MaYlove Button (FAB), Quick Lock (device admin force-lock saja), Backup & Restore (JSON).
- **Privasi**: tidak memakai `QUERY_ALL_PACKAGES`; Notification Listener hanya menghitung notifikasi per paket secara default. Judul/isi notifikasi baru dibaca jika pengguna mengaktifkan *Show notification previews* di Settings → Advanced. Data notifikasi tidak dikirim ke server; tidak ada analytics/iklan/server.

## Persyaratan build

- JDK 17, Android SDK Platform 36, Android Build Tools 36.0.0, Gradle 9.9.4, Android Gradle Plugin 9.5.3, Kotlin 2.5.0.
- Skrip `gradlew` dan `gradlew.bat` memakai distribusi Gradle 9.9.4 yang dipatok di `gradle/wrapper/gradle-wrapper.properties`; distribusi diunduh sekali lalu digunakan ulang. Skrip ini adalah bootstrap kompatibel-wrapper buatan proyek, bukan wrapper resmi Gradle karena `gradle-wrapper.jar` resmi tidak tersedia di lingkungan pembuatan arsip.
- Android Studio dapat membuka proyek dan menggunakan Gradle 9.9.4 dari konfigurasi Gradle lokal; untuk sinkronisasi otomatis mode *Gradle wrapper*, ganti bootstrap dengan wrapper resmi melalui `gradle wrapper --gradle-version 9.9.4` pada mesin yang memiliki Gradle.

## Build lokal

1. Ekstrak ZIP, buka folder di Android Studio.
2. Sync Gradle, pilih perangkat/emulator API 26+, jalankan `app`.
3. Tekan Home → pilih **MaYlove Launcher** sebagai launcher default.

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew connectedDebugAndroidTest  # perlu emulator/perangkat dan Android SDK
# APK: app/build/outputs/apk/debug/app-debug.apk
```

### Menjalankan Gradle dari ZIP

Jika aplikasi ekstraksi ZIP tidak mempertahankan bit executable pada `gradlew`, jalankan wrapper melalui shell:
```sh
sh ./gradlew --version
sh ./gradlew :app:testDebugUnitTest
sh ./gradlew :app:assembleDebug
```

Pada Linux/macOS, `chmod +x gradlew` juga dapat digunakan agar wrapper bisa dijalankan langsung. Pastikan `GRADLE_USER_HOME` menunjuk ke folder yang dapat ditulis.

## CI (GitHub Actions)

`.github/workflows/android.yml` menjalankan unit test dan build APK debug. Sumber instrumentation test tetap tersedia untuk dijalankan manual pada perangkat/emulator; job instrumentation tidak termasuk workflow CI saat ini. APK debug diunggah sebagai artifact `maylove-launcher-debug`.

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

## Batasan residual (diperbarui 13 Des 2026)

1. Build Gradle dan uji di perangkat belum dijalankan pada lingkungan audit ini (Android SDK tidak tersedia). Jalankan unit test + assemble + uji manual izin sebelum rilis.
2. Gesture swipe kustom (up/down/left) dan long-press Settings belum diimplementasikan.
3. Weather Forecast hanya membuka prakiraan di peramban (tanpa kartu cuaca di Home — butuh INTERNET + lokasi yang bertentangan dengan klaim privasi saat ini).
4. Folders belum ada.
5. `gradle-wrapper.jar` resmi belum dapat disertakan; skrip bootstrap lokal sudah tersedia, sedangkan sinkronisasi Android Studio melalui wrapper resmi masih memerlukan regenerasi JAR di mesin yang memiliki Gradle. Sumber instrumentation test tersedia untuk pengujian manual pada perangkat/emulator; workflow CI saat ini hanya menjalankan unit test dan build APK.
6. Quick Lock (`lockNow`) pada beberapa perangkat dapat meminta PIN/pola (bukan biometrik) saat pertama kali.

## Dokumentasi

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — struktur proyek dan alur utama.
- [`docs/README.md`](docs/README.md) — indeks dokumentasi.
- [`docs/reference/DRAWER_ZOOM.md`](docs/reference/DRAWER_ZOOM.md) — kontrol pinch-to-zoom App Drawer.
- [`docs/PERFORMANCE_PROFILING.md`](docs/PERFORMANCE_PROFILING.md) — Baseline Profile dan Macrobenchmark.

## Keamanan

- Tidak ditemukan penggunaan SHA-1 / MessageDigest("SHA-1").
- Package change receiver: `RECEIVER_NOT_EXPORTED`.
- Pembukaan activity sistem menangani `SecurityException` / `ActivityNotFoundException`.
- Backup JSON memvalidasi penuh sebelum menulis; persetujuan Terms dan URI wallpaper privat tidak ikut backup manual. Android Auto Backup mengecualikan `launcher_settings.xml` dan ID widget; pengaturan portabel dipindahkan melalui Backup & Restore di aplikasi.

## App language
MaYlove Launcher supports Indonesian and English interface languages. Open **Settings → Advanced → Language → App Language** and tap the language row to switch between **Bahasa Indonesia** and **English**. The selected language is saved on the device and applies across the launcher UI, including Home date/greeting, Settings, Themes, Productivity, app drawer guidance, widget screens, and app feedback messages. On first launch, the app follows the device language when it is Indonesian; otherwise it defaults to English.


### Gradle Wrapper permissions

The ZIP stores `gradlew` with Unix mode `0755`. Some Android archive managers discard
that mode; use `sh ./gradlew --version` to bypass the executable-bit requirement.
On Linux/macOS, `chmod +x gradlew` also enables direct `./gradlew` invocation.


## CI compatibility cleanup

The GitHub Actions workflow runs `python3 scripts/remove-legacy-voice.py` before compiling.
This removes obsolete voice-control source, unit-test, instrumentation-test, and resource files
that may remain when a newer ZIP is extracted over an older repository checkout. It fails early
if old Voice symbols or dependencies remain in any app source set. The script is idempotent and safe to run locally.
\n\n## CI maintenance (1.4.4)\nLegacy MaYlove Voice source files, accessibility metadata, and obsolete dependencies are removed and verified before CI build and test tasks.\n
### Productivity & Themes UI

Notification-dependent switches show as enabled only when Android Notification Access is granted. Use the dedicated Notification Access row to open Android's listener-access settings; MaYlove App Info opens the app details page. The theme editor provides selected-state feedback, live preview of icon/alignment settings, and a name prompt when saving a custom theme.

## 1.6.0 (2026-12-28)

- Optional notification popup (overlay + foreground service).
- Notification Access status button and detection fixes.
- Updated Privacy Policy and About changelog.
- Removed unused Camera, Microphone, Phone state, and Modify system settings permissions.

## 1.6.3 (2027-01-02)

- Unified version across build, About screen, Privacy Policy headers, and changelog.
- Null-safety hardening (wallpaper preview, backup restore, Home calendar).
- versionCode 29 · versionName 1.6.3
