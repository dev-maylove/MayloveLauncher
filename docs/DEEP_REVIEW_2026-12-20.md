# Deep review: bug fixes & performance (2026-12-20)

Verification: static review + `scripts/detect-errors.py` (clean). Gradle build and unit tests
were NOT run (no Kotlin toolchain / network in the review environment). Run CI before release.

## Bugs fixed
1. **Crash saat start di perangkat tanpa device_admin** – `QuickLock.manager()` memakai `error()`
   dan dipanggil dari `MainActivity.onStart`. Sekarang null-safe.
2. **Crash-loop akibat cadangan bertipe salah** – `LauncherSettings`/`AppRepository` membaca semua
   key di konstruktor; `ClassCastException` menjatuhkan launcher setiap start. Pembacaan kini aman,
   dan `BackupManager.import` menolak nilai yang tipenya berbeda dari preferensi yang sudah ada.
3. **Live wallpaper beku/hitam** setelah surface dibuat ulang – visibilitas dan surface kini
   dilacak terpisah.
4. **Race di AppFolderStore** – operasi folder kini satu transaksi `DataStore.edit` (atomik).
5. **Folder basi di drawer** setelah uninstall/prune – daftar folder dimuat ulang saat daftar app berubah.
6. **Widget configure** – memakai `AppWidgetHost.startAppWidgetConfigureActivityForResult`
   (fallback ke intent langsung) agar activity konfigurasi non-exported tetap bisa dibuka.
7. **Bloom drawer restart sendiri** saat profil motion adaptif berubah (polling 30 dtk).
8. **Wallpaper foto non-crop miring** (EXIF tidak diterapkan di `WallpaperBackground`).

## Performance
- `IconCache`: anggaran 3 MiB (≈48 ikon) → 6–16 MiB berbasis heap; invalidasi **per paket**
  (bukan `evictAll` + reload semua ikon pada tiap broadcast); `trim()` tidak memaksa reload;
  pemuatan ikon dibatasi 4 thread paralel.
- `MainActivity`: broadcast paket di-debounce 350 ms; daftar aplikasi hanya di-query ulang bila
  ada perubahan paket atau data >10 menit (bukan tiap `onStart`).
- Usage stats 7 hari tidak lagi di-query tiap pindah layar (TTL 30 dtk).
- `AllAppsScreen`: `petalApps` di-remember (mencegah recompose `LoveShapeDrawer` yang berat).
- `glassBubble`/`glassPill`: `drawWithCache` (tanpa alokasi Brush per frame); `glass()` memakai brush konstan.
- Live wallpaper: shader dibuat sekali + `translate`, `lockHardwareCanvas` (API 26+).
- Listener notifikasi: refresh di-debounce 150 ms; Home menampilkan maks. 8 kartu notifikasi.
- Widget picker: label dihitung sekali di thread I/O (sebelumnya O(n log n) `loadLabel` di main thread).
- Aset: `favorite_portrait`, `tile_flower`, `ic_launcher_art` → WebP lossless (identik piksel, −1.0 MB APK).

## Belum diubah (butuh pengukuran di perangkat)
- Foto editor wallpaper mendekode hingga ±48 MB + salinan EXIF → risiko OOM di RAM rendah.
- `WidgetStore.save()` memakai `commit()` di main thread.
- `launchApp()` memakai `getLaunchIntentForPackage` (abaikan activity launcher kedua pada paket multi-launcher).

## Second pass (setelah merge)
- **Regresi saya sendiri:** TTL usage stats juga men-cache hasil kosong, sehingga data tidak dimuat
  ulang setelah pengguna memberi akses Usage dan kembali ke Home <30 dtk. Hasil kosong kini tidak di-cache.
- **Kamera (Advanced):** decode foto penuh + kompresi JPEG berjalan di main thread; berkas
  `capture-*.jpg` menumpuk di cache. Kini di thread I/O (pratinjau maks. 2048 px) dan berkas dihapus.
- **Editor wallpaper:** slider zoom tidak membatasi offset → zoom-out setelah geser menghasilkan
  crop dengan tepi hitam. Offset kini di-clamp saat skala berubah.

## Third pass (sisa bug + tooling performa)
- `launchApp()` kini membuka activity launcher yang dipilih daftar aplikasi (fallback ke intent paket).
- `WidgetStore.save()` memakai `apply()` (tidak memblokir main thread).
- `decodeOrientedBitmap()` memakai `ImageDecoder` di API 28+ (tanpa salinan rotasi EXIF → puncak memori ±½).
- ID tema/folder memakai `newEntityId()` (waktu + UUID pendek) agar tidak kembar; ada unit test.
- Baru: modul `:baselineprofile` (generator profil + Macrobenchmark), lihat `docs/PERFORMANCE_PROFILING.md`.
- Dilewati sengaja: batas slot favorit (hanya relevan untuk ratusan favorit) dan teks panduan wallpaper
  (terjemahan tersebar di beberapa tabel dictionary; risiko > manfaat).

## Fix CI: "Duplicate resources" (WebP vs PNG)
Menimpa checkout lama dengan versi baru tidak menghapus `favorite_portrait.png`, `tile_flower.png`,
`ic_launcher_art.png`, sehingga `.png` dan `.webp` ada bersamaan → AAPT gagal. Hapus yang lama:
`git rm app/src/main/res/drawable-nodpi/{favorite_portrait,tile_flower,ic_launcher_art}.png`.
`scripts/detect-errors.py` kini mendeteksi resource ganda dan dijalankan di CI sebelum Gradle.

## Fix CI (2): sisa PNG lama di repo
Log berikutnya berhenti di langkah "Static checks": `.png` lama masih ada di repo (menimpa arsip tidak
menghapus file). `scripts/remove-stale-resources.py` kini dijalankan di CI sebelum Static checks dan
menghapus raster lama yang punya padanan `.webp` (dengan peringatan). Perbaikan permanen tetap `git rm`
ketiga file `.png` (lihat bagian sebelumnya) agar skrip ini tidak perlu bekerja.

## Annotations CI (3 peringatan "Removed stale ... .png")
Peringatan muncul selama `.png` lama masih ter-commit. Hilangkan permanen dengan satu perintah:
`python3 scripts/remove-stale-resources.py --git` lalu commit (memakai `git rm`, jadi deletion ter-stage).

## Fourth pass: menu Advanced + performa runtime
- **Menu:** bagian "Permissions & Device Features" (Camera, Voice Input, Nearby Devices, Phone) tidak lagi
  tampil di Advanced. Seluruh logikanya dipindah utuh ke `DeviceFeaturesSection` (izin, FileProvider,
  launcher hasil, dialog); `SHOW_DEVICE_FEATURES_MENU = false` mematikan tampilannya, ubah ke `true`
  untuk menampilkannya lagi. Manifest, izin, dan terjemahan tidak diubah.
- **Wallpaper ambient:** `drift` memakai `rememberInfiniteTransition` (gambar ulang layar penuh tiap vsync,
  60–120 Hz) untuk gerakan 9 dtk per sapuan. Kini timer ±25 fps (`pingPongFraction` + easing yang sama),
  berhenti saat launcher tidak aktif. Brush gradien dibuat sekali per ukuran (`drawWithCache` + `translate`).
- **Drawer pertama:** potret favorit (±6 MB) di-decode di background (`TileArt.prewarm`) sehingga
  `painterResource` tidak men-decode di main thread saat drawer dibuka; fallback otomatis bila belum siap.

## Fifth pass: crash saat dipakai lama
Tanpa log, penyebab pasti belum bisa dipastikan; yang dikerjakan adalah menutup celah khas pemakaian lama
dan menambah diagnostik:
- `IconCache.get`: `OutOfMemoryError` ditangkap (cache dikosongkan, ikon dilewati). Sebelumnya Error
  merambat ke coroutine pemuat ikon dan mematikan proses saat heap penuh.
- `AppWidgetHost.startListening/stopListening` dijaga (melempar RuntimeException bila system_server
  restart/sibuk); pembuatan `AppWidgetHostView` dijaga; ukuran widget dikirim ke provider hanya saat berubah.
- `LauncherNotificationListener.refreshNow` dan `NowPlaying.refresh` dibungkus penuh: keduanya berjalan di
  proses launcher, jadi exception dari data notifikasi/media aplikasi lain mematikan launcher.
- `UsageRepository`: `RuntimeException` (bukan hanya `SecurityException`) dari UsageStatsManager ditangani.
- Diagnostik baru `CrashDiagnostics` (dipasang dari `MayLoveApplication`): stack trace crash terakhir +
  uptime proses + heap Java/native, dan alasan proses dimatikan sistem (LOW_MEMORY/ANR/CRASH_NATIVE,
  Android 11+). Dilampirkan otomatis ke email "Report a bug" (hanya terkirim bila pengguna menekan kirim).
  Alternatif lewat adb: `adb shell dumpsys activity exit-info com.maylove.launcher`.

## Fix CI: WRONG_ANNOTATION_TARGET di WallpaperBackground.kt
Konstanta `DRIFT_FRAME_INTERVAL_MS` dan `pingPongFraction` tersisip di antara `@Composable` dan
`rememberParallaxOffset`, sehingga anotasi menempel ke konstanta (dan `rememberParallaxOffset` kehilangan
`@Composable`, memicu 5 error turunan). Anotasi dikembalikan ke fungsinya.
`scripts/detect-errors.py` kini juga menandai `@Composable` yang tidak diikuti deklarasi `fun`.
