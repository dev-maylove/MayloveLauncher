# MaYLove Launcher — Audit Stabilitas & Performa (2026-12-09)

## Cakupan

Audit dan perubahan dilakukan pada enam area yang diminta:
1. Stabilitas Home Launcher.
2. Penggunaan RAM dan CPU.
3. Widget Host dan gesture.
4. Wallpaper dan animasi.
5. Penyimpanan pengaturan dan backup.
6. Kompatibilitas Android 8 sampai Android terbaru.

## Perubahan yang diterapkan

### Home Launcher
- Registrasi receiver paket sekarang dijaga dengan flag lifecycle agar tidak didaftarkan atau dilepas berulang.
- Pemanggilan `AppWidgetHost.startListening/stopListening` dilindungi dan diseimbangkan berdasarkan lifecycle.
- Pekerjaan refresh daftar aplikasi dibatalkan ketika Activity berhenti.
- Callback double-tap Home memakai state callback terbaru agar tidak mengeksekusi closure lama.

### RAM dan CPU
- Cache ikon diubah dari batas jumlah item menjadi batas ukuran bitmap 12 MiB; ukuran ikon cache diturunkan menjadi 144×144.
- Cache ikon dibersihkan saat Android memberi sinyal tekanan memori (`TRIM_MEMORY_RUNNING_LOW` atau lebih tinggi).
- Profil gerakan adaptif yang sebelumnya tersedia di source sekarang benar-benar membungkus pohon UI launcher.
- Bitmap wallpaper foto didekode dengan sampling, memakai RGB_565, dan direcycle saat resource tidak lagi dipakai.
- Bitmap wallpaper prosedural direcycle juga ketika penerapan wallpaper gagal.

### Widget Host dan gesture
- ID widget tersimpan dibersihkan dari nilai rusak, duplikat, nol, dan negatif.
- Penyimpanan daftar widget menggunakan `commit()` sehingga kegagalan tulis dapat diketahui.
- Kegagalan menyimpan ID widget akan membuang ID host yang baru dibuat, bukan menampilkan widget yang tidak tercatat.
- Picker/provider dan pembuatan view widget diberi fallback jika provider dihapus atau gagal dimuat.
- Lebar/tinggi widget dibatasi agar tidak negatif atau melampaui area tampilan.
- Ditambahkan unit test untuk parsing ID widget.

### Wallpaper dan animasi
- Pengambilan wallpaper foto hanya disimpan jika izin URI persisten benar-benar tersedia.
- Izin URI yang sudah tersimpan dikenali tanpa meminta persistensi ulang.
- Sampling bitmap dibatasi untuk menghindari alokasi bitmap penuh dari foto resolusi sangat tinggi.
- Pembersihan bitmap dilakukan ketika wallpaper diganti atau composable dilepas.
- Render wallpaper prosedural menggunakan `finally` untuk memastikan bitmap dilepas.

### Pengaturan dan backup
- Nilai float pengaturan yang dibaca dari SharedPreferences divalidasi finite dan dibatasi ke rentang UI.
- Nilai skala teks dan redup tema juga dibatasi saat disimpan.
- Parser tema menolak nilai redup non-finite.
- Import backup dibatasi maksimum 4 MiB dan maksimum 5.000 key per file.
- Tipe data, key, array, dan float divalidasi sebelum perubahan dilakukan.
- Restore mengambil snapshot preferensi; bila salah satu commit gagal, aplikasi mencoba mengembalikan snapshot.
- Pembacaan file backup di UI dibatasi 4 MiB agar file tak wajar tidak dibaca tanpa batas.
- ID widget tetap tidak disertakan dalam backup lintas perangkat karena ID tersebut lokal perangkat.

### Build dan kompatibilitas
- `minSdk` tetap 26 (Android 8.0 Oreo).
- `compileSdk` dan `targetSdk` tetap 35; perubahan ini tidak menaikkan target API tanpa pengujian SDK/behavior yang sesuai.
- AGP dinaikkan ke 8.13.2 dan CI Gradle diselaraskan ke 8.13 agar tidak memasangkan AGP 8.7.3 dengan Gradle 9.x.
- Versi aplikasi dinaikkan menjadi 1.2.10 / versionCode 10.

## Pemeriksaan yang dilakukan

- Pemeriksaan delimiter/source statis pada file Kotlin.
- Pemeriksaan struktur manifest dan resource XML.
- Pemeriksaan konsistensi versi AGP/Gradle di konfigurasi proyek dan workflow.
- Pemeriksaan integritas arsip ZIP hasil.
- Unit test baru ditambahkan untuk parser ID widget.

## Batas verifikasi

Lingkungan audit ini tidak memiliki Gradle executable, Android SDK, maupun `android.jar`. Karena itu:
- `:app:testDebugUnitTest` belum dapat dijalankan di lingkungan ini.
- `:app:assembleDebug` belum dapat dijalankan di lingkungan ini.
- Tidak ada klaim bahwa APK sudah berhasil dibangun atau diuji pada perangkat fisik.
- Android 8 didukung oleh batas minimum API 26 pada konfigurasi; pengujian runtime lintas perangkat Android 8–versi terbaru tetap perlu dilakukan.
- Target SDK proyek masih API 35. Untuk adopsi target API lebih baru, lakukan migrasi terpisah setelah verifikasi perubahan behavior Android terkait.

## Pengujian perangkat yang disarankan

1. Tetapkan MaYLove sebagai Home default, tekan Home berulang, rotasi layar, lalu kembali dari aplikasi lain.
2. Uji perangkat RAM rendah dan amati proses launcher setelah membuka/menutup App Drawer berulang.
3. Tambah widget tanpa konfigurasi, widget dengan konfigurasi, hapus widget, lalu restart launcher.
4. Uji gesture double-tap, long-press, drag-and-drop, dan navigasi kembali.
5. Pilih foto besar sebagai wallpaper, restart perangkat, ganti wallpaper, dan cabut akses file asal jika memungkinkan.
6. Ekspor backup, ubah favorit/tema, restore backup, lalu verifikasi hasil; coba juga file JSON rusak dan file lebih dari 4 MiB.
7. Uji minimal Android 8 (API 26), Android 12 (API 31), Android 13 (API 33), Android 14/15, serta perangkat Android versi terbaru yang tersedia.
