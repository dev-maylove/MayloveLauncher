# Audit dan Perbaikan Mendalam — 9 Desember 2026

## Cakupan pemeriksaan
- Integritas arsip ZIP dan struktur sumber.
- Konfigurasi Gradle, AndroidManifest, permission, service/receiver.
- App repository, pengurutan/favorit, backup/restore, lifecycle activity.
- Implementasi App Drawer pinch-to-zoom dan batas ukuran tile.
- Pemeriksaan statis pola TODO/FIXME, operasi berisiko, dan penanganan exception.

## Perbaikan yang diterapkan
1. **Backup/Restore — validasi input diperketat**
   - Menolak file cadangan lebih besar dari 1 MB.
   - Menolak versi format yang tidak dikenal atau tidak valid.
   - Membatasi jumlah entry, panjang key/string, ukuran StringSet, dan nilai Float non-finite/ekstrem.
   - Menghentikan restore jika `SharedPreferences.commit()` gagal.
2. **Backup/Restore — mencegah hilangnya preferensi baru**
   - Sebelumnya proses import memanggil `clear()` pada seluruh file preferensi.
   - Akibatnya, restore dari backup yang lebih lama dapat menghapus key baru yang tidak ada di backup.
   - Import sekarang hanya memperbarui key yang tersedia di backup; key lain tetap dipertahankan.
3. **App Repository — normalisasi urutan tersimpan**
   - Urutan aplikasi dan favorit sekarang memangkas whitespace, membuang entri kosong, dan menghapus duplikat.
   - Mencegah favorit/urutan duplikat akibat data preferensi lama atau rusak.
4. **Penyegaran daftar aplikasi**
   - Menambahkan `ACTION_PACKAGE_REPLACED` agar daftar aplikasi diperbarui setelah aplikasi diperbarui.
5. **Dokumentasi build**
   - README sebelumnya menyebut Gradle 9.9.3, sedangkan workflow memakai Gradle 8.9 dan AGP 8.7.3.
   - README diselaraskan dengan konfigurasi build aktual.
   - Deskripsi App Drawer diperbarui agar sesuai dengan pinch-to-zoom, bukan mode Edit yang dinonaktifkan.

## Temuan yang perlu diketahui
- Arsip tidak menyertakan Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle-wrapper.jar`, dan `gradle-wrapper.properties`). CI saat ini memasang Gradle 8.9 secara langsung, jadi workflow tidak bergantung pada wrapper.
- Project menggunakan `targetSdk 35`, `compileSdk 35`, AGP 8.7.3, Kotlin 2.0.21, dan JDK 17.
- Permission sensitif/khusus yang dideklarasikan: `WRITE_SETTINGS`, `READ_CALENDAR`, `PACKAGE_USAGE_STATS`, `REQUEST_DELETE_PACKAGES`; akses Notification Listener dan Device Admin dilindungi oleh mekanisme Android dan memerlukan tindakan pengguna.
- `allowBackup=true`; file backup JSON milik aplikasi memang menyertakan preferensi dan favorit. ID widget dikecualikan dari Android backup karena tidak valid lintas perangkat.
- Pinch-to-zoom pada drawer menggunakan `detectTransformGestures`; skala awal 2.0× dan batas 1.0×–3.0×. Ini adalah skala tile/layout, bukan pembesaran bitmap sistem.

## Validasi yang dilakukan
- Arsip ZIP dapat dibaca dan CRC semua entry lolos.
- XML Android diparse untuk memeriksa well-formedness.
- Konfigurasi workflow, AGP, Kotlin, SDK, dan dependency diperiksa konsistensinya.
- Pemeriksaan sumber statis dilakukan pada Kotlin dan manifest.

## Belum dapat diverifikasi di lingkungan ini
- `:app:testDebugUnitTest` dan `:app:assembleDebug` belum dijalankan karena Gradle/Android SDK tidak tersedia di lingkungan pemeriksaan ini.
- Belum ada pengujian runtime pada perangkat Android untuk pinch gesture, widget binding, permission runtime, dan berbagai OEM.
- Karena itu, arsip ini adalah **perbaikan dan audit statis**, bukan klaim bahwa APK sudah berhasil dikompilasi atau lolos uji perangkat.

## Perintah verifikasi di GitHub Actions / mesin build
```bash
gradle --no-daemon --stacktrace :app:testDebugUnitTest
gradle --no-daemon --stacktrace :app:assembleDebug
```
