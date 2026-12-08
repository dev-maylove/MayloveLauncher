> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# MayloveLauncher — Audit & Perbaikan 7 Desember 2026

## Permintaan
- Mengganti ikon launcher dengan artwork infinity kaca holografik biru/ungu yang diberikan pengguna.
- Membuat App Drawer dapat diedit dan susunan aplikasi dapat dipindahkan.
- Mempertahankan tampilan Flower Petal saat tidak sedang mengedit.

## Perubahan

### 1. Ikon launcher
- Mengganti vector hati lama dengan artwork yang diberikan.
- Menyimpan raster launcher 432×432 pada `res/drawable-nodpi/ic_launcher_art.png`.
- Adaptive icon foreground kini memakai artwork tersebut; background diubah menjadi hitam agar menyatu dengan artwork.
- Kedua resource adaptive icon (`ic_launcher.xml` dan `ic_launcher_round.xml`) tetap menunjuk ke foreground/background yang sama.

### 2. App Drawer editable
- Menambahkan tombol **Edit** pada header App Drawer.
- Saat mode edit aktif, daftar Flower Petal berganti ke grid adaptif.
- Setiap aplikasi memiliki tombol panah atas/bawah untuk memindahkan urutannya.
- Tombol **Selesai** menutup mode edit dan mengembalikan Flower Petal.
- Ketukan pada item aplikasi tidak meluncurkan aplikasi selama mode edit aktif.
- Urutan disimpan pada SharedPreferences `launcher_preferences/app_drawer_order` dan dimuat kembali ketika daftar aplikasi direfresh.
- Aplikasi baru yang belum ada dalam urutan tersimpan tetap ditambahkan setelah aplikasi yang sudah dikenal.
- Urutan favorit yang tersimpan sebelumnya tetap dipisahkan dari urutan global App Drawer.

## Audit teknis

| Area | Hasil |
|---|---|
| Manifest HOME/LAUNCHER | Dipertahankan; ikon adaptive tetap dirujuk dari manifest |
| Adaptive icon XML | Valid secara XML |
| Seluruh resource XML | Lolos parsing XML |
| App discovery | Tetap menggunakan query `ACTION_MAIN` + `CATEGORY_LAUNCHER`; tidak menambah `QUERY_ALL_PACKAGES` |
| Persistensi susunan | SharedPreferences, bukan state sementara Compose |
| Aplikasi tersembunyi | Tetap dikecualikan dari daftar yang terlihat; urutan terlihat disimpan saat memindah item |
| Search | Tetap menggunakan daftar vertikal dan tidak mengubah urutan global |
| Flower Petal | Dipertahankan sebagai tampilan default non-edit |

## Batas verifikasi
Lingkungan audit ini tidak menyediakan perintah `gradle`, Android SDK, maupun Gradle Wrapper di arsip sumber. Karena itu build APK dan unit test Gradle **belum dapat dijalankan di sini**. XML telah divalidasi dan source diperiksa secara statis, tetapi hasil kompilasi Kotlin harus dikonfirmasi di Android/Termux dengan:

```bash
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:assembleDebug
```

Uji perangkat yang disarankan:
1. Pasang APK dan periksa ikon di launcher sistem serta App Info.
2. Buka App Drawer → Edit → pindahkan beberapa aplikasi ke atas/bawah → Selesai.
3. Tutup launcher/restart perangkat dan pastikan susunan tetap tersimpan.
4. Sembunyikan satu aplikasi, pindahkan aplikasi lain, lalu tampilkan kembali aplikasi tersembunyi.
5. Pastikan Flower Petal, pencarian, favorit, dan peluncuran aplikasi normal tetap bekerja.

## Catatan UX
Perpindahan posisi saat ini menggunakan tombol panah atas/bawah (kontrol eksplisit dan mudah diakses), bukan drag-and-drop. Ini memenuhi pengubahan urutan secara langsung tanpa menambah gesture drag yang rawan konflik dengan gesture launcher; drag-and-drop dapat menjadi peningkatan berikutnya.


## Audit lanjutan dan regresi yang diperbaiki

1. **Urutan manual tertimpa sort penggunaan.** `LauncherHome` sebelumnya mengirim `orderedApps` (yang dapat disortir berdasarkan statistik pemakaian) ke App Drawer. Saat `sortByUsage` aktif, urutan pengguna tidak selalu terlihat. Drawer sekarang menerima urutan `apps` langsung dari repository; sort pemakaian tetap digunakan pada Home.
2. **Urutan tersimpan dapat menggandakan aplikasi.** Loader lama memetakan seluruh entri tersimpan tanpa deduplikasi. Fungsi murni `applyAppOrder` kini membuang paket yang tidak terpasang dan duplikat, lalu menambahkan aplikasi baru di akhir.
3. **Pemindahan posisi divalidasi.** `movePackageInOrder` menangani perpindahan multi-posisi, paket tidak ditemukan, delta nol, dan batas indeks. Repository tetap menyertakan aplikasi tersembunyi di urutan persistensi.
4. **Adaptive themed icon.** Layer `monochrome` sebelumnya memakai bitmap penuh warna, bukan artwork monokrom yang sesuai spesifikasi themed icon Android. Layer tersebut dihapus agar mode ikon bertema tidak menampilkan hasil salah; ikon adaptive warna tetap aktif.
5. **Version catalog tidak sinkron.** Nilai di `gradle/libs.versions.toml` diselaraskan dengan versi yang benar-benar digunakan pada konfigurasi build.

### Tes regresi tambahan
- Urutan manual dipertahankan dan aplikasi baru ditambahkan di akhir.
- Paket hilang dan duplikat tidak membuat ikon ganda.
- Pemindahan multi-posisi, batas indeks, dan paket tidak ditemukan.

### Status validasi
- Pemeriksaan XML dan konsistensi konfigurasi dilakukan secara statis.
- Unit test regresi ditambahkan tetapi belum dieksekusi.
- Build APK belum dapat dijalankan di lingkungan ini karena Gradle executable, Gradle Wrapper, dan Android SDK tidak tersedia. Workflow CI menggunakan Gradle 8.9 + JDK 17.
