# MaYlove Launcher — Audit & Perbaikan

Tanggal audit: 18 Desember 2026

## Perbaikan pada audit ini

1. **Bilingual pada dialog dan widget**
   - Menambah pasangan terjemahan untuk dialog widget, menu konteks aplikasi, pengaturan lanjutan, dan beberapa label yang sebelumnya belum memiliki pasangan.
   - Menambah unit test untuk bahasa Indonesia dan English pada label tersebut.

2. **Wallpaper Studio: status gagal memuat foto**
   - Sebelumnya hasil `null` dipakai untuk dua kondisi sekaligus: foto masih dimuat dan foto gagal dibaca.
   - Editor sekarang membedakan kondisi loading dari kegagalan decode, sehingga URI yang rusak atau akses foto yang dicabut tidak membuat layar terus menampilkan indikator loading.
   - Batas sampling decode ditambahkan agar gambar beresolusi sangat tinggi tidak terus memperbesar faktor sampling tanpa batas.

3. **Penyimpanan wallpaper hasil crop**
   - Batas ukuran decode sumber dinaikkan secara aman dengan batas atas eksplisit.
   - Berkas sementara `.part` dibersihkan ketika proses encode atau rename gagal.

## Temuan audit dan batasan

- Proyek memiliki unit test untuk localization, wallpaper store, app list, backup schema, theme spec, dan widget store.
- Proyek menyediakan skrip bootstrap Gradle sendiri. Pengujian `testDebugUnitTest` dicoba, tetapi distribusi Gradle tidak dapat diunduh karena DNS/jaringan tidak tersedia (`services.gradle.org` tidak dapat di-resolve). Karena itu hasil kompilasi Kotlin dan eksekusi unit test belum dapat dikonfirmasi.
- Fitur kamera memakai `TakePicturePreview`, yang biasanya menghasilkan thumbnail, bukan foto resolusi penuh. Untuk kualitas kamera lebih baik, disarankan beralih ke `TakePicture` dengan URI output sementara.
- Pemilihan wallpaper dari galeri sudah memakai penyimpanan privat atau persistable URI grant. Disarankan menambahkan pengujian instrumentasi pada Android nyata untuk provider galeri OEM, rotasi EXIF, pencabutan izin URI, dan proses setelah reboot.
- Terjemahan masih berbasis pasangan string dan fallback. Teks dinamis baru atau teks dari library Android pihak ketiga tetap perlu ditambahkan ke katalog bahasa atau diberi label agar tidak diterjemahkan.
- Audit ini tidak mengklaim pengujian performa pada perangkat nyata; animasi, sensor parallax, widget host, dan konsumsi memori perlu diuji di beberapa kelas perangkat.

## Saran prioritas pengembangan

1. **Kamera resolusi penuh** — gunakan `TakePicture` dan simpan ke MediaStore melalui pemilih lokasi; sediakan pratinjau dan penanganan batal/gagal.
2. **Localization coverage test** — buat daftar semua string UI dan tes otomatis agar string baru tidak lolos tanpa pasangan bahasa.
3. **Wallpaper robustness** — rotasi EXIF, validasi file gambar, penghapusan file lama yang tidak lagi dipakai, serta tes provider galeri dari beberapa vendor.
4. **Performance profiling** — ukur frame time, jank, alokasi bitmap, dan konsumsi baterai saat animasi Favorite/Wallpaper berjalan; sediakan opsi mengurangi efek visual.
5. **Lifecycle & recovery** — uji pemulihan setelah proses launcher dihentikan Android, perubahan orientasi, pergantian bahasa saat dialog terbuka, serta restore backup versi berbeda.
6. **Accessibility** — verifikasi TalkBack, ukuran teks besar, kontras, dan target sentuh untuk semua kontrol utama.

## Update implementasi (18 Des 2026)

Dikerjakan dari saran perbaikan:
1. Notification Access: cache + settle retries; string key SDK-safe.
2. Reduce motion: preferensi pengguna + AdaptiveMotionEngine.
3. Home: swipe-up ke App Drawer + semantics aksesibilitas.
4. Wallpaper: cleanup salinan privat yatim.
5. Folder aplikasi v1 (AppFolderStore + chip di App Drawer).
6. Tes: localization coverage, folder encode/decode.
7. Kamera full-res sudah memakai TakePicture di Advanced.

Residual: penambahan app ke folder dari menu ikon flower/search masih terbatas; membership penuh bisa diperluas di iterasi berikutnya. DataStore migrasi belum dilakukan (SharedPreferences tetap).

