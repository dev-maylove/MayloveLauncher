# Maylove Launcher

Launcher Android minimalis yang terinspirasi pola penggunaan Niagara Launcher: home bersih, daftar aplikasi vertikal, favorit, pencarian, dan indeks alfabet. Ini bukan source code asli Niagara.

- Nama aplikasi: **Maylove Launcher**
- Package / applicationId: `com.maylove.launcher`

## Fitur
Pola penggunaan mengikuti Niagara Launcher (kode, ikon, dan aset dibuat sendiri; tidak ada yang disalin dari aplikasi aslinya).
- **Home**: wallpaper sistem terlihat dengan scrim gelap, jam dan tanggal di atas, **favorit berupa teks besar di bagian bawah** (jangkauan ibu jari). Notifikasi tampil sebagai titik di samping nama aplikasi.
- **Semua aplikasi**: daftar A–Z berupa teks, pencarian di atas, dan **slider huruf di tepi kanan** dengan gelembung huruf besar serta getaran halus saat berpindah huruf.
- **Menu tahan-lama** pada aplikasi: tambah/hapus favorit, naikkan/turunkan urutan favorit, info aplikasi, copot pemasangan.
- **Gesture** di home: geser atas = semua aplikasi, geser bawah = cari (keyboard langsung muncul), geser kiri = widget, tekan lama = pengaturan.
- **Pengaturan tampilan**: rata kiri/kanan, ikon aplikasi on/off, ukuran teks (kecil/normal/besar).
- Widget host Android (pilih, konfigurasi, tampilkan, hapus). Daftar aplikasi diperbarui otomatis saat instal/hapus. Jam mengikuti format 12/24 jam. Tombol Home mengembalikan ke layar utama; Back tidak menutup launcher.
- Notification Listener: hanya menghitung jumlah notifikasi per aplikasi untuk titik penanda; isi notifikasi tidak dibaca. Aktif hanya jika diizinkan pengguna.

## Persyaratan
- Android Studio Ladybug atau lebih baru, JDK 17, Android SDK Platform 35.
- Gradle wrapper belum disertakan. Buat sekali dengan `gradle wrapper --gradle-version 8.9` (atau biarkan Android Studio membuatnya), lalu commit folder `gradle/` dan file `gradlew`.

## Build
1. Ekstrak ZIP dan buka folder `MayloveLauncher` di Android Studio.
2. Tunggu Gradle Sync, pilih perangkat/emulator Android 8.0 (API 26) atau lebih baru, lalu jalankan konfigurasi `app`.
3. Tekan Home, lalu pilih **Maylove Launcher** sebagai launcher default.

APK debug: **Build > Build Bundle(s) / APK(s) > Build APK(s)** → `app/build/outputs/apk/debug/app-debug.apk`.

Unit test: `gradle :app:testDebugUnitTest`.

## Build otomatis di GitHub
`.github/workflows/android.yml` memiliki dua job independen: `test` (unit test) dan `build` (`:app:assembleDebug`, JDK 17, Gradle 8.9). APK diunggah sebagai artifact `maylove-launcher-debug`.

## Izin dan privasi
- Tidak memakai `QUERY_ALL_PACKAGES`. Daftar aplikasi diperoleh lewat deklarasi `<queries>` untuk intent launcher dan provider widget.
- Notification Listener hanya aktif setelah pengguna memberi akses khusus di Settings Android; hanya jumlah per paket yang dihitung (di memori), tidak ada isi yang dibaca atau disimpan. `REQUEST_DELETE_PACKAGES` hanya dipakai untuk dialog "Copot pemasangan".
- Tidak ada analytics, iklan, atau pengiriman data ke server.

## Batas implementasi
Belum ada (fitur Niagara yang tidak ditiru): paket ikon, tema/warna kustom, pencarian web dan kontak, pengaturan gesture, panel notifikasi, fitur Pro, backup/sinkronisasi. Tampilan selalu gelap.


## Audit keamanan dan perubahan
- Pemindaian seluruh source dan konfigurasi dalam arsip tidak menemukan penggunaan SHA-1, `MessageDigest("SHA-1")`, atau referensi algoritma SHA-1. Karena tidak ada implementasi SHA-1 yang dapat diganti, tidak dibuat penggantian semu. Tidak ada alur hashing/checksum di versi ini.
- Receiver perubahan paket didaftarkan sebagai `RECEIVER_NOT_EXPORTED` agar aplikasi lain tidak dapat memicu refresh daftar aplikasi melalui broadcast yang dipalsukan.
- Pembukaan halaman pengaturan sistem kini juga menangani `SecurityException`, sehingga pembatasan OEM/perangkat tidak membuat launcher crash.
- Verifikasi build otomatis belum dijalankan di lingkungan audit ini; gunakan Android Studio/JDK 17/Gradle 8.9 atau workflow GitHub Actions untuk memastikan kompilasi dan unit test.

## Audit & polish 3 Desember 2026
Lihat `docs/AUDIT_2026-12-03.md`. Ringkas:
- Theme night mode diperbaiki agar wallpaper sistem tetap terlihat.
- Gesture home, empty state, search bar, dan slider alfabet diperhalus.
- Tidak ada salinan desain/aset dari Niagara Launcher.
