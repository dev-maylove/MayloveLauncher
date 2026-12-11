# Changelog

Format: versi terbaru di atas. Laporan audit lengkap ada di `docs/archive/`.

## 1.3.1 — 10 Des 2026
- Konfigurasi kedua job GitHub Actions ditegaskan memakai Gradle 9.9.3 (JDK 17), selaras dengan README. AGP 8.7.3 memenuhi batas minimum AGP untuk Gradle 9.
- **Perbaikan CI (job Unit tests gagal compile):** `BackupSchemaTest` memanggil `BackupManager.supportsEntry` dan `WidgetStoreTest` memanggil `parseWidgetIds`, keduanya belum ada di kode utama. Kedua fungsi ditambahkan (`supportsEntry(value)` dipakai juga oleh `export`; `parseWidgetIds(raw)` dipakai `WidgetStore.load` dan membuang entri non-angka, nol/negatif, dan ganda). Kedua berkas tes ditulis ulang agar cocok dengan fungsi tersebut.
- **Zoom drawer hanya untuk tile aplikasi:** tombol bunga di pangkal kipas dikeluarkan dari lapisan zoom sehingga ukuran dan posisinya tetap. Titik pangkal kipas tetap sejajar dengan tombol pada zoom bawaan 2×.

## 1.3.0 — 10 Des 2026
- **Pinch-to-zoom dua jari** sebagai kontrol utama App Drawer (zoom 1×–4×, pan, ketuk dua kali ganti 1×/2×). Lihat `docs/reference/DRAWER_ZOOM.md`.
- **Tile 100% lebih besar**: tampilan bawaan 2× (1× = tampilan ringkas semua aplikasi), dimulai dari tengah-bawah.
- **Garis gradien** (magenta → ungu → cyan, dengan glow tipis) dari tombol bunga ke tiap ikon menggantikan kelopak kaca di belakang tile.
- Audit: (1) pada ≥ ~200 aplikasi sebagian aplikasi tidak mendapat slot dan tidak tampil di drawer; kini ikon diperkecil bertahap lewat `fitFlowerLayout` sampai semua muat. (2) Offset posisi tile (`halfIcon`) disesuaikan dengan sel baru agar pusat tile tepat di slot. Tes baru: `FlowerLayoutTest`.

## 1.2.9 — 9 Des 2026
- Bunga tile diperbesar (diameter 1,55× sel ikon, `FLOWER_SCALE`), gelembung ikon 0,78× dan ikon 0,66× (sebelumnya 0,62× dan 0,54×).
- Sel layout kini tepat seukuran ikon dan bunga digambar dipusatkan di atasnya (tidak dipotong), sehingga pusat tile pas di slot (sebelumnya bergeser sekitar 0,12× ke kanan-bawah). Grid hasil pencarian disesuaikan: ikon 58dp dengan jarak vertikal lebih lega.

## 1.2.8 — 9 Des 2026
- Tile aplikasi di App Drawer sekarang berupa **bunga kaca lima kelopak** (`drawable-nodpi/tile_flower.png`, dipotong dan dipusatkan pada mutiara bunga); ikon aplikasi berada di tengah dalam gelembung kaca kecil. Gambar dimuat sekali (`TileArt`) dan dipakai semua tile.
- **Hasil pencarian** kini hanya ikon aplikasi dalam grid (bukan daftar vertikal berlabel), memakai tile bunga yang sama dan tetap punya menu tekan-lama (favorit/sembunyikan). Judul "HASIL PENCARIAN" dan baris pencarian web tetap ada sebagai baris selebar penuh.
- `FlowerAppIcon` dibuat `internal` agar dipakai ulang di hasil pencarian.

## 1.2.7 — 9 Des 2026
- Tile aplikasi berbentuk **gelembung kaca** (Home, daftar, dan App Drawer): isi tembus pandang, rim gradien putih → biru → ungu, kilau di atas, dan cahaya lembut. Tile favorit di drawer memakai rim emas/magenta. Kelopak enam di belakang tiap tile diganti halo lembut.
- **Kotak pencarian kaca** berbentuk pil dengan rim gradien biru → ungu, glow, dan bola cahaya berkilau di ujung kanan; placeholder menjadi "Cari aplikasi...".
- **Teks gradien**: semua teks terang memakai gradien biru → ungu lewat `com.maylove.launcher.ui.Text` (pengganti `material3.Text` dengan tanda tangan sama). Teks gelap (mis. di atas tombol terang) tetap solid; alpha warna asli dipertahankan.
- Komponen baru: `launcher/GlassBubble.kt` (`glassBubble`, `glassPill`, `SparkleOrb`), `ui/GradientText.kt`.

## 1.2.6 — 8 Des 2026
- Ikon tema (Android 13+): layer `monochrome` ikon aplikasi lain diwarnai aksen tema di atas latar polos gelap; mask bentuk tetap dari sistem. Aplikasi tanpa layer monochrome tetap memakai ikon aslinya.
- Pengaturan baru **Ikon tema** (Settings → Tema/Wallpaper, di bawah "Transparansi ikon"), default mati dan hanya tampil di Android 13+. Ikut tersimpan di backup.
- `IconCache` mendukung gaya ikon (`ThemedIconStyle`); mengubah pengaturan atau aksen tema memuat ulang ikon.

## 1.2.5 — 8 Des 2026
- Cabut izin `INTERNET` (tidak ada kode jaringan; sesuai teks "Tentang" di Settings).
- Ikon aplikasi dimuat dari activity launcher (`getActivityIcon`), fallback ke ikon aplikasi. `AppInfo.activityName` ditambahkan (default null).
- Hapus `clip(RoundedCornerShape(15.dp))` pada tile Home agar mask ikon bawaan tidak terpotong.
- Manifest: `enableOnBackInvokedCallback="true"` (predictive back).
- Docs dirapikan: `docs/reference/`, `docs/archive/`, `docs/ARCHITECTURE.md`, `CHANGELOG.md`.

## 1.2.4 — 8 Des 2026
- Ikon adaptive diperbaiki: foreground per densitas (`mipmap-*`) menggantikan PNG `nodpi` 432px yang terpotong di xxhdpi ke bawah. Artwork di zona aman; ditambah layer monochrome (themed icons).
- `BackupManager.import`: hanya menimpa berkas preferensi yang ada di cadangan.
- Bitmap ikon aplikasi 128 → 192px.

## 1.2.3 — 8 Des 2026
- Ikon baru: infinity/hati kaca holografik biru–ungu, latar `#03020A`.
- Gradle CI dipertahankan di 9.9.3; versi build diselaraskan.
- Izin `INTERNET` dan `WRITE_SETTINGS` ditambahkan (INTERNET dicabut di 1.2.5). Wallpaper Studio dan wallpaper bawaan.

## 1.2.2
- Perbaikan build: `AnimatedVisibility` di `AllAppsScreen.kt` dipanggil dari `ColumnScope` yang benar.

## 1.2.0
- Identitas ikon bunga enam kelopak dan gerak App Drawer premium.

## 3–7 Des 2026 (sebelum 1.2.0)
Putaran audit, perbaikan build, redesain Aurora Glass, Alphabet Index, Productivity/Notification, drag-and-drop drawer, dan peningkatan toolchain. Detail per tanggal: [docs/archive/](docs/archive/).

## Belum terverifikasi
Build dan unit test belum dijalankan di lingkungan audit (tanpa Gradle/Android SDK). Jalankan:
`gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug`


## 1.3.2 - 2026-12-11
- Updated Android Gradle Plugin to 9.5.3.
- Updated Kotlin and Compose compiler plugin to 2.5.0.
- Migrated to AGP built-in Kotlin support; removed legacy `org.jetbrains.kotlin.android` plugin.
- Updated Compose BOM to 2026.12.00.
- Updated Activity Compose to 1.13.0, Lifecycle to 2.11.1, and Core KTX to 1.19.1.
- Updated compileSdk to 37; kept targetSdk 35 to avoid unreviewed target behavior changes.
- Kept Gradle 9.9.3 as requested.
- Updated the unit-test-only org.json implementation to 20260814.


## CI fix — 2026-12-11
- Fixed GitHub Actions failure `sdkmanager: command not found` by adding `android-actions/setup-android@v3` before Android SDK package installation in both test and debug build jobs.
- Kept Gradle 9.9.3 and existing SDK package selections.


## CI action update — 2026-12-11
- Updated `android-actions/setup-android` from v3 to v4.0.4 (latest release verified).
- Removed redundant manual license acceptance because the action accepts Android SDK licenses by default.
- Retained explicit installation of Android API 37 and Build Tools 36.0.0.


## CI dependency-resolution fix
- Restrict AndroidX Core 1.17.0 pinning to `core` and `core-ktx`; do not rewrite the independently-versioned `core-viewtree` artifact.


## CI fix — Activity 1.12.4
- Downgraded Activity Compose 1.13.0 to 1.12.4 to resolve missing PictureInPictureProvider superclass during Kotlin compilation.


## App Drawer controls moved from Home
- Search and Settings controls now live in the Favorites App Drawer header.
- Search field opens only after tapping Search.
- Settings Back navigation returns to the App Drawer.
