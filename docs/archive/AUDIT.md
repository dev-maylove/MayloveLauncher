> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Catatan Audit

Audit dilakukan dengan membaca seluruh source. Build tidak dijalankan di lingkungan audit (tanpa Android SDK/Kotlin compiler); verifikasi akhir ada di GitHub Actions / Android Studio.

## Kritis (kemungkinan gagal build atau salah fungsi)
| # | Temuan | Perbaikan |
|---|--------|-----------|
| 1 | `stickyHeader` dipakai tanpa `@OptIn(ExperimentalFoundationApi)` → error compile | Opt-in ditambahkan |
| 2 | `AppWidgetHost.appWidgetIds` tidak termasuk API publik yang dapat diandalkan → daftar widget bergantung pada API yang berisiko tidak ada | ID widget disimpan sendiri di `WidgetStore` |
| 3 | Aplikasi favorit **hilang** dari hasil pencarian (difilter dari daftar utama, tetapi bagian Favorit disembunyikan saat mencari) | Logika dipindah ke `buildRows` + unit test |
| 4 | Jam dihitung sekali saat komposisi, tidak pernah diperbarui | Diperbarui tiap pergantian menit, mengikuti format 12/24 jam |
| 5 | Daftar aplikasi tidak diperbarui saat instal/hapus aplikasi | Receiver paket + refresh di `onStart`, dimuat di background |
| 6 | Widget yang dibatalkan saat konfigurasi tidak dihapus (ID bocor); `pendingWidgetId` hilang saat proses dimatikan | Alur bind→konfigurasi→simpan/buang; ID disimpan di `savedInstanceState`; konfigurasi lewat API host |

## Penting
| # | Temuan | Perbaikan |
|---|--------|-----------|
| 7 | Manifest memakai tema bawaan; `AppTheme` tidak pernah dipakai; status bar terang dipaksa di mode gelap | `@style/AppTheme` + varian `values-night`, `enableEdgeToEdge()` |
| 8 | `QUERY_ALL_PACKAGES` (dibatasi Google Play) | Diganti `<queries>` untuk intent launcher dan widget |
| 9 | `POST_NOTIFICATIONS` dideklarasikan tetapi tidak dipakai | Dihapus |
| 10 | Tidak ada `launchMode`: Home bisa membuat instance ganda; Home saat di Pengaturan/Widget tidak kembali ke awal | `singleTask`, `clearTaskOnLaunch`, `onNewIntent` |
| 11 | `onDoubleClick` membuat setiap ketukan tunggal tertunda ±300 ms | Dihapus; favorit via tahan atau ★ (dengan haptic) |
| 12 | `MATCH_ALL` ikut memuat aplikasi yang dinonaktifkan; API deprecated di Android 13 | Flag 0 / `ResolveInfoFlags` |
| 13 | Favorit dirender di luar `LazyColumn` → daftar utama bisa tertekan habis bila favorit banyak | Semua baris dalam satu `LazyColumn` |
| 14 | Tombol Back di layar Home menutup activity Home | Dicegat; Back menghapus pencarian |
| 15 | Swipe-down memfokuskan pencarian tetapi keyboard tidak muncul; ambang gesture dalam piksel (tidak konsisten antar layar) | Keyboard ditampilkan; ambang dalam dp |
| 16 | Placeholder pencarian bertumpuk dengan input; kursor tak terlihat di mode gelap | `Box` + `cursorBrush`, tombol hapus |
| 17 | Widget tidak diberi ukuran; widget yang penyedianya hilang dilewati diam-diam | `updateAppWidgetSize`; placeholder + tombol Hapus |
| 18 | Warna Card/dialog memakai palet ungu bawaan M3 yang tidak cocok dengan tema | `surfaceContainer*`, `onSurface` didefinisikan |
| 19 | Tidak ada ikon aplikasi | Ikon adaptif (+monochrome) |
| 20 | Klaim README tidak sesuai kode (indeks A–Z, Accessibility Service, "menghitung notifikasi", ketuk dua kali, path `com/example/niagaramodern`, judul ganda, folder `MayloveLauncher`) | README & docs ditulis ulang |

## CI / Build
- Gradle wrapper tidak ada; workflow memakai `gradle` dari `setup-gradle`. **Disarankan** membuat wrapper (`gradle wrapper --gradle-version 8.9`) dan commit.
- Workflow: job `test` terpisah dari `build`, `concurrency`, `timeout-minutes`, retensi artifact.
- `.gitignore`: ditambah keystore/APK. Release: R8 diaktifkan.

## Sisa risiko / saran
- `LauncherNotificationListener` masih kerangka kosong. Pertimbangkan dihapus bila tidak dipakai (mengurangi permukaan izin).
- `material-icons-extended` besar; bila ingin menekan ukuran debug, ganti ikon ke set inti.
- Belum ada ikon aplikasi di daftar, drag-and-drop widget, dan test UI.

## Tahap 2: tampilan ala Niagara
Home gelap di atas wallpaper, favorit teks besar di bawah, daftar A–Z dengan slider huruf, menu tahan-lama, titik notifikasi, pengaturan tampilan. Tema dikunci gelap (tema terang/`values-night` dihapus). Daftar favorit kini berurutan (migrasi otomatis dari penyimpanan lama). Belum dikompilasi; periksa lewat Gradle Sync/GitHub Actions.
