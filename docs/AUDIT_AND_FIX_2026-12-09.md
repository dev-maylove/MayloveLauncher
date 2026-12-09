# MaYLove Launcher — Audit dan Perbaikan Mendalam

**Tanggal:** 9 Desember 2026  
**Cakupan:** source Kotlin, konfigurasi Gradle/CI, manifest, resource XML, penyimpanan preferensi, pemindaian aplikasi, backup/restore, widget, notifikasi, dan wallpaper.

## Perbaikan yang diterapkan

1. **Pemindaian aplikasi lebih tahan terhadap perubahan paket.** `AppRepository.loadApps()` sekarang mengabaikan entri `ResolveInfo` yang kehilangan `ActivityInfo`/`ApplicationInfo`, paket kosong, label kosong, atau gagal dimuat. Ini mencegah satu aplikasi yang sedang dipasang/dicopot merusak seluruh pemindaian launcher.
2. **Validasi versi backup diperketat.** Restore sekarang menolak versi `0`, versi negatif, versi yang hilang, dan versi yang lebih baru dari format yang didukung. Objek `data` juga harus benar-benar tersedia sebelum proses restore dimulai.
3. **Kegagalan penyimpanan backup tidak lagi dilaporkan sukses.** Restore memeriksa hasil `SharedPreferences.Editor.commit()` dan mengembalikan `false` jika penulisan gagal.

## Hasil pemeriksaan

- 17 file XML pada `app/src/main` berhasil diparse.
- 34 file Kotlin terdeteksi pada source dan test.
- File Kotlin murni `AppInfo.kt` + `AppListModel.kt` berhasil dikompilasi menggunakan `kotlinc` lokal.
- Struktur package, manifest HOME/LAUNCHER, deklarasi package visibility, widget host, notifikasi, media session, dan workflow CI diperiksa secara statis.
- Arsip proyek tidak menyertakan `gradlew` maupun `gradle/wrapper/gradle-wrapper.jar`.

## Batas verifikasi

Lingkungan audit tidak memiliki Gradle executable atau Android SDK. Karena itu Android Gradle Plugin, resource linking, unit test Android, dan APK **belum dapat dibangun atau dijalankan** di lingkungan ini. Kompilasi modul Kotlin murni bukan pengganti `:app:testDebugUnitTest` atau `:app:assembleDebug`.

Jalankan di Termux/Linux/CI dengan JDK 17 dan Android SDK yang sesuai:

```bash
gradle --no-daemon --stacktrace :app:testDebugUnitTest
gradle --no-daemon --stacktrace :app:assembleDebug
```

## Uji perangkat yang masih diperlukan

1. Jadikan MaYLove sebagai Home default, tekan Home berulang kali, lalu uji rotasi sesuai pengaturan.
2. Pasang/copot aplikasi saat launcher aktif; pastikan daftar aplikasi dan ikon diperbarui.
3. Uji favorit, hide/unhide, pencarian, pengurutan manual, dan indeks alfabet.
4. Tambah widget yang tidak memerlukan konfigurasi dan widget yang memerlukan konfigurasi; batalkan kedua alur dan pastikan tidak ada ID widget yatim.
5. Uji restore backup valid, backup rusak, backup versi lebih baru, dan ruang penyimpanan rendah.
6. Uji wallpaper foto yang izinnya dicabut, wallpaper bawaan, animasi, dan parallax.
7. Uji akses notifikasi, media session, Usage Access, dan Quick Lock setelah izin diberikan/dicabut.

## Catatan

Audit ini menerapkan perbaikan yang dapat dibuktikan dari source. Tidak ada klaim bahwa seluruh bug runtime telah ditemukan atau bahwa APK sudah lolos build/perangkat, karena toolchain Android tidak tersedia pada sesi ini.
