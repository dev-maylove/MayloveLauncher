# Maylove Launcher

Launcher Android minimalis yang terinspirasi pola penggunaan Niagara Launcher: home bersih, daftar aplikasi vertikal, favorit, pencarian, dan indeks alfabet. Ini bukan source code asli Niagara.

- Nama aplikasi: **Maylove Launcher**
- Package / applicationId: `com.maylove.launcher`

## Fitur
Pola penggunaan mengikuti Niagara Launcher (kode, ikon, dan aset dibuat sendiri; tidak ada yang disalin dari aplikasi aslinya).
- **Home**: wallpaper sistem terlihat dengan scrim gelap, jam dan tanggal di atas, serta daftar favorit. Notifikasi tampil sebagai titik di samping nama aplikasi.
- **Semua aplikasi**: daftar A–Z berupa teks, pencarian di atas, dan indeks alfabet di tepi kanan/kiri sesuai layar dengan penanda huruf aktif.
- **Menu konteks aplikasi**: tambah/hapus favorit, atur urutan favorit, info aplikasi, dan copot pemasangan.
- **Navigasi Home yang tersedia saat ini**: ketuk ikon pengaturan untuk Settings, ketuk indeks alfabet untuk membuka daftar aplikasi pada huruf terkait, dan ketuk dua kali area Home untuk membuka All Apps. Gesture swipe lain masih menjadi rencana pengembangan.
- **Pengaturan tampilan**: rata kiri/kanan, ikon aplikasi on/off, ukuran teks (kecil/normal/besar).
- Widget host Android (pilih, konfigurasi, tampilkan, hapus) yang dapat dibuka melalui Settings > Productivity > Manage Widgets. Daftar aplikasi diperbarui otomatis saat instal/hapus. Jam mengikuti format 12/24 jam. Tombol Home mengembalikan ke layar utama; Back tidak menutup launcher.
- Notification Listener: hanya menghitung jumlah notifikasi per aplikasi untuk titik penanda; isi notifikasi tidak dibaca. Aktif hanya jika diizinkan pengguna.

## Persyaratan
- Android Studio Rabbit 2 (2026.2.2) atau lebih baru yang kompatibel dengan AGP 9.5.x, JDK 26 (versi tertinggi yang didukung Gradle 9.9.3; JDK 27 belum didukung), Android SDK Platform 37, dan Android Build Tools 36.0.0.
- Toolchain CI memakai rilis stabil terbaru yang diverifikasi pada 5 Desember 2026: Gradle 9.9.3, Android Gradle Plugin 9.5.3, Kotlin 2.5.0 melalui AGP built-in Kotlin + Compose compiler plugin 2.5.0, dan JDK 26. Target bytecode Java/Kotlin tetap 17 untuk kompatibilitas perangkat Android; versi JDK yang menjalankan build tidak memaksa aplikasi memakai bytecode Java 26. Arsip ini belum menyertakan Gradle Wrapper; untuk build lokal, gunakan Gradle 9.9.3.

## Build
1. Ekstrak ZIP dan buka folder `MayloveLauncher` di Android Studio.
2. Tunggu Gradle Sync, pilih perangkat/emulator Android 8.0 (API 26) atau lebih baru, lalu jalankan konfigurasi `app`.
3. Tekan Home, lalu pilih **Maylove Launcher** sebagai launcher default.

APK debug: **Build > Build Bundle(s) / APK(s) > Build APK(s)** → `app/build/outputs/apk/debug/app-debug.apk`.

Unit test: `gradle :app:testDebugUnitTest`.

## Build otomatis di GitHub
`.github/workflows/android.yml` memiliki dua job independen: `test` (unit test) dan `build` (`:app:assembleDebug`, JDK 26, Gradle 9.9.3). APK diunggah sebagai artifact `maylove-launcher-debug`.

## Izin dan privasi
- Tidak memakai `QUERY_ALL_PACKAGES`. Daftar aplikasi diperoleh lewat deklarasi `<queries>` untuk intent launcher dan provider widget.
- Notification Listener hanya aktif setelah pengguna memberi akses khusus di Settings Android; hanya jumlah per paket yang dihitung (di memori), tidak ada isi yang dibaca atau disimpan. `REQUEST_DELETE_PACKAGES` hanya dipakai untuk dialog "Copot pemasangan".
- Tidak ada analytics, iklan, atau pengiriman data ke server.

## Batas implementasi
Belum tersedia: paket ikon, tema/warna kustom, pencarian web dan kontak, gesture swipe yang dapat dikustomisasi, panel notifikasi, fitur Pro, backup/sinkronisasi, integrasi kalender/cuaca/media, statistik penggunaan, dan fitur produktivitas tambahan. Tampilan aplikasi saat ini gelap.


## Audit keamanan dan perubahan
- Pemindaian seluruh source dan konfigurasi dalam arsip tidak menemukan penggunaan SHA-1, `MessageDigest("SHA-1")`, atau referensi algoritma SHA-1. Karena tidak ada implementasi SHA-1 yang dapat diganti, tidak dibuat penggantian semu. Tidak ada alur hashing/checksum di versi ini.
- Receiver perubahan paket didaftarkan sebagai `RECEIVER_NOT_EXPORTED` agar aplikasi lain tidak dapat memicu refresh daftar aplikasi melalui broadcast yang dipalsukan.
- Pembukaan halaman pengaturan sistem kini juga menangani `SecurityException`, sehingga pembatasan OEM/perangkat tidak membuat launcher crash.
- Verifikasi build otomatis belum dijalankan di lingkungan audit ini; gunakan Android Studio/JDK 25/Gradle 9.8.1 atau workflow GitHub Actions untuk memastikan kompilasi dan unit test.

## Audit & polish 3 Desember 2026
Lihat `docs/AUDIT_2026-12-03.md`. Ringkas:
- Theme night mode diperbaiki agar wallpaper sistem tetap terlihat.
- Gesture home, empty state, search bar, dan slider alfabet diperhalus.
- Tidak ada salinan desain/aset dari Niagara Launcher.


## Mockup dan audit terbaru
- Mockup interaktif lengkap: buka `mockup/index.html` di browser. Mockup adalah prototipe visual/interaksi, bukan APK dan bukan bukti semua fitur sudah aktif di source.
- Audit mendalam: `docs/AUDIT_2026-12-04_DEEP.md`. Fitur Productivity yang belum memiliki implementasi runtime ditandai nonaktif agar tidak memberi kesan fitur sudah berjalan.


## Audit visual & polish terbaru — 4 Desember 2026
- Feedback tekan pada setiap baris aplikasi: skala halus saat disentuh.
- Rekomendasi visual/animasi, temuan audit, prioritas, dan batas verifikasi: `docs/AUDIT_AND_DESIGN_RECOMMENDATIONS_2026-12-04.md`.

## Adaptive Motion Engine

Motion effects now adapt to power saver, low battery, thermal pressure, available memory, low-RAM device status, processor count, and app memory class. See `docs/ADAPTIVE_MOTION_ENGINE.md` for profile behavior and validation notes.


Build fix (2026-12-05): compileSdk and CI SDK platform are set to Android API 36 because API 37 is not available in the stable SDK package repository used by CI. See docs/BUILD_ERROR_FIX_2026-12-05_API37.md.
