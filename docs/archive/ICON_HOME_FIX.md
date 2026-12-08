> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Perbaikan ikon dan Home Launcher Maylove

Perubahan:
- MainActivity mempertahankan intent filter MAIN + HOME + DEFAULT agar Android mengenali aplikasi sebagai kandidat aplikasi Home.
- Ditambahkan intent filter MAIN + LAUNCHER terpisah agar ikon Maylove Launcher muncul di App Drawer/daftar aplikasi.
- Label dan ikon juga ditetapkan secara eksplisit pada MainActivity.
- Ikon adaptive yang sudah ada (hati putih dengan latar hijau) dipertahankan.
- Workflow GitHub Actions dan konfigurasi SHA-256 tidak diubah.

Penerapan:
1. Ekstrak seluruh isi ZIP ke repository, timpa file lama.
2. Pastikan app/src/main/AndroidManifest.xml ikut diperbarui.
3. Commit dan push.
4. Jalankan GitHub Actions dan instal APK hasil build.
5. Jika ikon belum muncul, buka Pengaturan > Aplikasi > Maylove Launcher, lalu hapus cache launcher bawaan atau restart perangkat.
6. Untuk menjadikannya Home default, tekan tombol Home dan pilih Maylove Launcher.

Validasi lokal yang dilakukan: XML AndroidManifest dapat diparse. Build Android belum dijalankan di lingkungan ini.
