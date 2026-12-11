# Audit dan Perbaikan Mendalam — 11 Desember 2026

## Ringkasan

Audit dilakukan terhadap source ZIP `MayloveLauncher.zip` (168 file). Arsip asli lolos pemeriksaan CRC. Seluruh 17 resource XML berhasil diparse. Empat masalah fungsional/konfigurasi ditemukan dan diperbaiki.

## Temuan dan perbaikan

### 1. Konfigurasi Gradle CI tidak cocok dengan Android Gradle Plugin — tinggi

- Source memakai Android Gradle Plugin (AGP) `8.7.3` dan Kotlin Gradle Plugin `2.0.21`. Kedua job GitHub Actions ditetapkan memakai Gradle `9.9.3` dengan JDK 17.
- Koreksi kompatibilitas: dokumentasi resmi Gradle 9 menetapkan AGP minimum `8.4.0`; AGP `8.7.3` memenuhi batas minimum tersebut. Dokumentasi AGP 8.7 menetapkan Gradle minimum `8.9`, bukan versi maksimum. Karena itu Gradle `9.9.3` tidak perlu diturunkan hanya berdasarkan baseline minimum AGP.
- Kedua job CI menggunakan Gradle `9.9.3`, konsisten dengan README dan permintaan konfigurasi proyek.
- Tidak ada Gradle Wrapper di arsip. README tetap menyediakan perintah untuk membuat wrapper `9.9.3` di lingkungan yang memiliki Gradle.

### 2. Restore backup menghapus preferensi yang tidak ada di backup — tinggi

- Import sebelumnya memanggil `SharedPreferences.Editor.clear()` sebelum menulis data cadangan.
- Backup lama yang tidak mengenal key baru dapat menghapus pengaturan yang ditambahkan oleh versi aplikasi lebih baru.
- Import kini hanya memperbarui key yang memang tersedia di file backup; key lain tetap dipertahankan.
- Validasi kini menolak versi format yang tidak sama, file lebih dari 4 MiB, lebih dari 5.000 entry, key/string terlalu panjang, set terlalu besar, dan Float non-finite/ekstrem.
- Semua data divalidasi sebelum penulisan. Jika commit gagal, aplikasi mencoba mengembalikan snapshot preferensi.

### 3. Widget dapat tampil tidak tersimpan — tinggi

- `WidgetStore` sebelumnya menggunakan `apply()` dan tidak memberi tahu pemanggil jika penyimpanan gagal.
- Activity dapat menganggap widget sudah tercatat walaupun ID widget gagal disimpan; setelah proses launcher dimulai ulang widget tersebut tidak dapat dipulihkan dari daftar lokal.
- Penyimpanan kini menggunakan `commit()` dan mengembalikan status. ID widget baru dibuang jika gagal disimpan; penghapusan widget hanya dilakukan setelah daftar ID berhasil diperbarui.
- ID non-positif ditolak.

### 4. Daftar aplikasi tidak selalu diperbarui setelah aplikasi di-update — sedang

- Package receiver sebelumnya tidak menangani `ACTION_PACKAGE_REPLACED`.
- Action tersebut kini ditambahkan agar daftar aplikasi dan ikon disegarkan setelah update paket.

## Pemeriksaan

- ZIP sumber: CRC seluruh entry valid.
- Android XML: 17 file berhasil diparse.
- Pemeriksaan statis delimiter Kotlin: tidak ditemukan ketidakseimbangan kurung pada hitungan dasar.
- Pemeriksaan konfigurasi: AGP 8.7.3, Kotlin 2.0.21, Gradle CI 9.9.3, JDK 17, compile/target SDK 35.
- Unit test diperluas untuk menolak Float NaN/Infinity dan StringSet dengan tipe elemen yang salah.

## Batas verifikasi

Build dan unit test Android belum dapat dijalankan pada lingkungan audit ini karena executable Gradle dan Android SDK tidak tersedia. Karena itu belum ada klaim `:app:testDebugUnitTest` atau `:app:assembleDebug` berhasil. Pengujian runtime widget, permission, gesture, wallpaper, dan lifecycle tetap perlu dilakukan di perangkat Android.

## Perintah verifikasi

```bash
gradle --no-daemon --stacktrace :app:testDebugUnitTest
gradle --no-daemon --stacktrace :app:assembleDebug
```
