# Audit dan Perbaikan Maylove Launcher — 9 Desember 2026

## Perubahan App Drawer
- Kontrol utama ukuran tile kini menggunakan gesture pinch-to-zoom dua jari.
- Skala awal tile ditetapkan 2.0x (100% lebih besar dibanding ukuran dasar sebelumnya).
- Rentang pinch 1.0x sampai 3.0x; perubahan diterapkan pada ukuran ikon/tile dan perhitungan posisi slot bunga.
- Gesture dipasang pada kontainer flower drawer, sehingga tap satu jari pada ikon tetap dipakai untuk membuka aplikasi.
- Skala disimpan ke SharedPreferences setelah gesture berhenti selama 350 ms; nilai pulih setelah layar/proses dibuat ulang.
- App Drawer menggunakan rail alfabet di kiri dan menampilkan kelompok huruf yang dipilih saja.
- Mode pencarian tetap memakai grid; mode grid edit yang sebelumnya nonaktif tetap tidak ditampilkan.

## Catatan audit teknis
- ZIP berhasil dibaca dan struktur proyek Android/Compose terdeteksi.
- Package/applicationId: `com.maylove.launcher`; minSdk 26; targetSdk 35; Kotlin/JVM 17.
- AndroidManifest mendeklarasikan HOME dan LAUNCHER secara terpisah serta package visibility untuk intent launcher.
- Tidak ditemukan `gradlew`/`gradlew.bat` di arsip; lingkungan audit ini juga tidak menyediakan Gradle executable, sehingga build Android dan tes Gradle tidak dapat dijalankan di sini. Workflow CI diselaraskan ke Gradle 8.9 agar cocok dengan Android Gradle Plugin 8.7.3.
- Karena build tidak dijalankan, perubahan perlu diverifikasi dengan GitHub Actions atau `./gradlew assembleDebug test`.
- Perubahan ini tidak menambah permission Android atau akses data pengguna.
