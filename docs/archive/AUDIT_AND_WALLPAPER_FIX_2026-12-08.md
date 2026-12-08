> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# MaYLove Launcher — Audit & Wallpaper Repair 8 Desember 2026

## Ringkasan hasil audit

### Temuan utama
1. Halaman pemilih wallpaper sebelumnya menampilkan opsi foto, tetapi aksinya hanya membuka `ACTION_SET_WALLPAPER` milik Android. Foto yang dipilih tidak pernah disimpan sebagai latar Home/App Drawer MaYLove.
2. Home dan App Drawer selalu merender `maylove_default_wallpaper.png`, sehingga pilihan foto pribadi tidak dapat terlihat di dalam launcher.
3. Preferensi belum memiliki penyimpanan URI wallpaper pengguna.

### Perbaikan
- Tombol **Pilih Foto dari Galeri** kini memakai Android `OpenDocument` dengan MIME `image/*`.
- Izin baca URI diminta untuk dipertahankan (`takePersistableUriPermission`), lalu URI disimpan ke `SharedPreferences`.
- Home dan App Drawer menggunakan renderer wallpaper bersama. Foto pengguna ditampilkan dengan `ContentScale.Crop`; artwork MaYLove menjadi fallback jika belum ada foto atau URI tidak lagi dapat dibaca.
- Decode gambar dilakukan di dispatcher IO dan memakai downsampling berdasarkan ukuran layar agar foto kamera beresolusi tinggi tidak langsung dimuat penuh ke memori.
- Ditambahkan opsi **Kembalikan wallpaper bawaan**. Pilihan tersimpan setelah launcher ditutup/dibuka kembali.

## Pemeriksaan statis
- Seluruh 14 file XML di arsip berhasil diparse.
- Jalur wallpaper Home dan App Drawer telah dialihkan ke renderer bersama.
- Preferensi wallpaper memiliki default `null`, sehingga instalasi lama tetap menggunakan wallpaper MaYLove tanpa migrasi.
- Tidak menambah izin penyimpanan luas; pemilihan foto menggunakan Storage Access Framework.

## Batas verifikasi
Arsip tidak menyertakan Gradle Wrapper, dan lingkungan audit tidak memiliki executable Gradle maupun Android SDK. Karena itu `:app:testDebugUnitTest` dan `:app:assembleDebug` tidak dapat dijalankan. Perubahan Kotlin sudah diperiksa secara statis, tetapi belum diklaim lolos kompilasi.

Jalankan pada lingkungan Android/Gradle:
```bash
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:assembleDebug
```

## Uji perangkat yang disarankan
1. Buka Settings → Themes → Wallpaper → Pilih Foto dari Galeri.
2. Pilih foto portrait dan landscape; pastikan keduanya tampil tanpa distorsi di Home dan App Drawer.
3. Tutup paksa launcher lalu buka lagi; pastikan wallpaper tetap terpasang.
4. Pilih foto lain; pastikan wallpaper langsung berganti.
5. Pilih **Kembalikan wallpaper bawaan**; pastikan artwork MaYLove muncul kembali.
6. Uji dengan foto resolusi tinggi dan pastikan launcher tetap responsif.
