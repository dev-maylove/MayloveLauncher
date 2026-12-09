# Changelog

Format: versi terbaru di atas. Laporan audit lengkap ada di `docs/archive/`.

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
