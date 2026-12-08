# App Drawer Drag-and-Drop — Audit & Perbaikan (7 Desember 2026)

## Temuan

1. Mode `Edit` sebelumnya hanya menyediakan tombol panah atas/bawah. Ikon tidak dapat dipindahkan dengan gestur sentuh.
2. `AppEntry` memakai `combinedClickable` dengan aksi long-press untuk membuka menu konteks. Jika tidak dinonaktifkan pada mode edit, aksi tersebut berkompetisi dengan gesture drag pada parent dan membuat drag tidak konsisten.
3. `AppRepository.moveApp()` sebelumnya menyusun ulang seluruh daftar dengan menggabungkan aplikasi yang dipindah lalu sisa daftar. Karena daftar yang diterima UI tidak memuat aplikasi tersembunyi, operasi itu dapat mendorong aplikasi tersembunyi ke bagian akhir urutan tersimpan.
4. Pengujian model belum menguji pemetaan ulang urutan yang terlihat sambil mempertahankan slot aplikasi tersembunyi.
5. Arsip sumber tidak menyertakan Gradle Wrapper dan lingkungan audit tidak menyediakan Gradle/Android SDK; kompilasi Android dan pengujian Gradle tidak dapat dijalankan di sini.

## Perubahan

- Mode Edit App Drawer kini memakai `LazyVerticalGrid` dengan `detectDragGesturesAfterLongPress`.
- Saat ikon dipegang lama, kartu ikon mendapat sorotan, skala, elevasi, dan mengikuti posisi jari. Saat jari melintasi slot aplikasi lain, item dipindahkan ke indeks target.
- Menu konteks long-press `AppEntry` dinonaktifkan hanya selama mode Edit agar tidak mengambil gesture drag. Di luar mode Edit, perilaku menu konteks tetap sama.
- Tombol panah dihapus; petunjuk penggunaan ditampilkan di bagian atas grid.
- Perubahan urutan tetap memakai jalur callback `onMoveApp` dan SharedPreferences yang sudah ada, sehingga urutan tersimpan secara lokal.
- Fungsi `replaceVisibleOrder()` menjaga posisi relatif slot aplikasi tersembunyi saat urutan aplikasi yang terlihat berubah.
- Ditambahkan unit test untuk pemindahan urutan dan perlindungan slot aplikasi tersembunyi.

## Cara menggunakan

1. Buka App Drawer.
2. Ketuk **Edit** di bagian atas.
3. Tekan lama ikon aplikasi sampai kartu terangkat/tersorot.
4. Sambil tetap menahan, seret ke posisi aplikasi tujuan.
5. Lepaskan jari, lalu tekan **Selesai**.

## Validasi yang masih harus dilakukan pada perangkat / CI

- Jalankan `gradle --no-daemon :app:testDebugUnitTest`.
- Jalankan `gradle --no-daemon :app:assembleDebug`.
- Uji pada layar kecil dan besar, termasuk drawer dengan banyak aplikasi.
- Uji drag lintas baris, scroll saat grid panjang, dan rotasi layar.
- Pastikan urutan bertahan setelah proses launcher dihentikan dan dibuka kembali.

Catatan: auto-scroll saat ikon diseret ke tepi grid belum ditambahkan. Untuk drawer yang sangat panjang, pengguna perlu menggulir grid ke area tujuan sebelum melakukan drag.
