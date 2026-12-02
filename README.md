# Maylove Launcher

Launcher Android minimalis yang terinspirasi pola penggunaan Niagara Launcher: home bersih, daftar aplikasi vertikal, favorit, pencarian, dan indeks alfabet. Ini bukan source code asli Niagara.

- Nama aplikasi: **Maylove Launcher**
- Package / applicationId: `com.maylove.launcher`

## Fitur
- Terdaftar sebagai Home/Launcher Android (`singleTask`; tombol Home mengembalikan ke layar utama).
- Daftar aplikasi dengan header huruf, **indeks alfabet A–Z** di sisi kanan, dan daftar diperbarui otomatis saat aplikasi dipasang/dihapus.
- Pencarian nama aplikasi langsung (tombol Search di keyboard membuka hasil pertama). Hasil pencarian mencakup aplikasi favorit.
- Favorit tersimpan lokal (SharedPreferences): tahan baris atau ketuk ★.
- Jam dan tanggal yang ikut berganti tiap menit dan mengikuti format 12/24 jam sistem.
- Tema terang/gelap mengikuti sistem, tampilan edge-to-edge.
- Widget host Android: pilih, tambahkan (termasuk layar konfigurasi widget), tampilkan, dan hapus widget. Daftar widget tersimpan di perangkat.
- Gesture pada header jam: geser kiri = panel widget, geser turun = fokus ke pencarian.
- Notification Listener: **kerangka opsional** (belum ada fungsinya). Tidak aktif sebelum pengguna mengaktifkannya sendiri.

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
- Notification Listener hanya aktif setelah pengguna memberi akses khusus di Settings Android, dan saat ini tidak membaca atau menyimpan apa pun.
- Tidak ada analytics, iklan, atau pengiriman data ke server.

## Batas implementasi
Belum ada: ikon aplikasi asli di daftar, drag-and-drop widget di homescreen, backup/sinkronisasi, badge notifikasi, dan Accessibility Service.


## Perbaikan GitHub Actions (2 Desember 2026)
Log yang dikirim menunjukkan kedua job gagal pada langkah `actions/checkout`, sebelum Gradle dijalankan:
`fatal: couldn't find remote ref <commit-sha>`.
Workflow sekarang memeriksa `github.ref` (branch aktif atau PR merge ref) dengan `fetch-depth: 0`, bukan mengambil event SHA yang sudah tidak tersedia di remote. Jika branch telah berubah sejak run lama dibuat, workflow akan membangun commit terbaru pada ref tersebut.
