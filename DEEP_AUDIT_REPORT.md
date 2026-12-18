# MayloveLauncher — Deep Audit & Fix Report

Tanggal: 18 Desember 2026
Basis source: `MayloveLauncher-fixed.zip` (source yang sebelumnya dipakai untuk build sukses)

## Perbaikan menu dan navigasi

1. Menghapus `Create Theme` dari Themes Hub karena tujuannya sama dengan `Edit Current Theme` (Theme Studio).
2. Menghapus jalur `Create your own` / `Create new theme` dari My Themes karena juga membuka Theme Studio yang sama. Pembuatan dan penyimpanan tema tetap tersedia melalui Theme Studio.
3. Menghapus `Browse ready-made` dari empty state My Themes karena tujuannya sama dengan menu `Ready-Made Themes` di Themes Hub.
4. Menghapus `Backup & Restore` dari Advanced karena halaman Backup & Restore sudah tersedia di menu utama Settings.
5. Menghapus `MaYlove App Info` dari Productivity karena membuka halaman Android App Info yang sama dengan `App Info` di Advanced.
6. Menghapus pintasan `Share MaYlove Launcher` dari Help & Feedback karena aksi berbagi aplikasi sudah tersedia di Settings utama.
7. Mengganti Changelog dari Toast singkat menjadi dialog yang dapat dibaca dan digulir.

## Perbaikan navigasi halaman

Menambahkan tombol kembali yang terlihat pada halaman Themes Hub, My Themes (termasuk kondisi kosong), Ready-Made Themes, Share & Import, Theme Studio, dan Wallpaper Studio. Sebelumnya beberapa halaman sudah menerima callback `onBack`, tetapi tidak menampilkannya sehingga pengguna hanya dapat mengandalkan tombol Back sistem.

## Perbaikan fungsi dan stabilitas

1. AppFolderStore menggunakan DataStore melalui wrapper sinkron (`runBlocking`). Pemanggilan sebelumnya dilakukan langsung saat komposisi dan callback UI App Drawer, berisiko memblokir main thread. Inisialisasi, pembacaan, dan mutasi folder kini dijalankan melalui `Dispatchers.IO`, sementara pembaruan Compose state kembali ke coroutine UI.
2. Aksi `Sembunyikan dari daftar` pada aplikasi di dalam folder sebelumnya hanya menghapus aplikasi dari folder. Sekarang aksi tersebut benar-benar menyembunyikan aplikasi dari App Drawer dan juga menghapus membership folder.
3. Folder dibersihkan dari paket aplikasi yang sudah di-uninstall saat refresh paket berhasil. Pembersihan tidak dijalankan jika daftar aplikasi kosong, untuk menghindari kehilangan data akibat query sementara gagal.
4. `addToFolder` tidak lagi menghapus aplikasi dari folder lama jika target folder sudah tidak ada (misalnya dialog kedaluwarsa setelah folder dihapus).
5. Ekspor backup tidak lagi diam-diam mengabaikan kegagalan membaca App Folders. Jika snapshot folder gagal, ekspor dinyatakan gagal agar file backup tidak terlihat sukses padahal tidak lengkap.
6. Deskripsi Backup & Restore diperbarui agar menyebut folder aplikasi.

## Tes dan pemeriksaan

- Menambahkan unit test untuk memastikan pruning folder menghapus paket yang sudah tidak terpasang dan folder yang menjadi kosong.
- `scripts/detect-errors.py`: **0 error, 0 warning** pada 51 file Kotlin.
- Referensi callback yang dihapus (`onPickReady`, `onOpenBackup`) diperiksa tidak tersisa.
- Pemeriksaan Gradle `:app:testDebugUnitTest` dicoba, tetapi wrapper tidak dapat mengunduh Gradle 9.9.4 karena DNS tidak dapat me-resolve `services.gradle.org`. Karena itu build dan unit test untuk revisi audit ini belum dapat diklaim berhasil di lingkungan ini.
- Uji interaksi perangkat nyata (OEM Android, izin, kamera, Bluetooth, widget, rotasi, dan lifecycle) tetap perlu dijalankan di perangkat.

## Catatan kompatibilitas

- Format DataStore folder dan format backup tetap dipertahankan.
- Tidak menghapus fitur Theme Studio, Ready-Made Themes, Share & Import, Backup & Restore, App Info, atau pengelolaan folder; hanya menghilangkan jalur duplikat.
- Tidak mengubah versi Gradle, dependency, manifest permission, atau workflow CI.
