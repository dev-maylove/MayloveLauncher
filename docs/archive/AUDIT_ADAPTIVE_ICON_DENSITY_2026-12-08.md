> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Audit mendalam & perbaikan ikon adaptive (v1.2.4)

## Akar masalah ikon terpotong
Foreground sebelumnya berupa satu PNG 432×432 di `drawable-nodpi`, dibungkus `<bitmap gravity="center">`.
Resource `nodpi` tidak diskalakan sesuai densitas, padahal layer adaptive icon selalu 108dp:
- xxxhdpi (432px): pas.
- xxhdpi (324px): bitmap 432px lebih besar dari layer, sehingga tepinya terpotong.
- xhdpi/hdpi/mdpi: pemotongan makin parah.

## Perbaikan
1. Foreground dibuat per densitas: `mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_foreground.png` (108/162/216/324/432 px).
2. Artwork diposisikan di tengah dan diperkecil ±8% agar konten signifikan berada di dalam zona aman (lingkaran 66dp). Sudah diperiksa terhadap mask lingkaran, squircle, dan rounded-square.
3. Ditambah layer `monochrome` (themed icons Android 13+) lewat `mipmap-anydpi-v33/`.
4. `ic_launcher.xml` dan `ic_launcher_round.xml` merujuk `@mipmap/ic_launcher_foreground`; file lama `drawable/ic_launcher_foreground.xml` dan `drawable-nodpi/ic_launcher_art.png` dihapus.

## Temuan audit lain
- **BackupManager.import**: semua berkas preferensi dikosongkan walau tidak ada di cadangan, sehingga cadangan parsial bisa menghapus data. Sekarang hanya berkas yang ada di cadangan yang ditimpa.
- **IconCache**: bitmap ikon aplikasi 128px diperbesar menjadi 192px agar tidak buram di tile 58dp pada layar 3x–4x.
- `versionCode 4` / `versionName 1.2.4`.
- `RecentAppsStore` tidak dipanggil dari kode lain (kode mati; `MAX_RECENT` juga tidak terpakai). Tidak diubah.

## Belum diverifikasi
Build dan unit test tidak dapat dijalankan di sini (tidak ada Gradle/Android SDK). Jalankan di CI:
`gradle --no-daemon :app:testDebugUnitTest :app:assembleDebug`
