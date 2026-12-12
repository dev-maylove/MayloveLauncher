> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Perubahan Home Maylove Launcher

## Perilaku baru
- Layar utama hanya menampilkan aplikasi yang ditandai sebagai favorit.
- Aplikasi non-favorit tidak lagi ditampilkan di Home.
- Indeks huruf di sisi kiri menampilkan huruf awal aplikasi yang terpasang.
- Mengetuk huruf membuka daftar semua aplikasi dan langsung menggulir ke kelompok huruf tersebut.
- Kolom pencarian tetap tersedia untuk membuka daftar aplikasi dalam mode pencarian.
- Aplikasi dapat ditambahkan/dihapus dari favorit melalui daftar semua aplikasi seperti sebelumnya.

## File yang diubah
- `HomeScreen.kt`: daftar aplikasi biasa dihapus dari Home; indeks alfabet ditambahkan.
- `LauncherHome.kt`: meneruskan huruf yang dipilih ke layar semua aplikasi.
- `AllAppsScreen.kt`: menerima huruf awal dan menggulir ke bagian alfabet yang sesuai.

## Validasi
Pemeriksaan sintaks Kotlin awal tidak menemukan kesalahan parser. Build Android penuh dan pengujian perangkat tetap perlu dijalankan di Android Studio/CI dengan Android SDK.
