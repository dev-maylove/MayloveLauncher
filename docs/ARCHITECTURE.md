# Arsitektur MaYlove Launcher

## Lapisan utama

- `MainActivity.kt`: entry point Home, lifecycle AppWidgetHost, package broadcast receiver, dan state daftar aplikasi.
- `apps/`: penemuan aplikasi melalui intent `MAIN` + `LAUNCHER`, favorit, aplikasi tersembunyi, dan urutan manual.
- `launcher/`: UI Compose Home, Flower App Drawer, tema, wallpaper, widget, serta animasi.
- `settings/`: preferensi pengguna yang disimpan pada SharedPreferences dan model tema.
- `widgets/`: alokasi ID AppWidgetHost dan penyimpanan ID widget yang telah dikonfigurasi.
- `notifications/`: Notification Listener untuk hitungan notifikasi; judul/isi hanya dibaca jika pratinjau diaktifkan, serta kontrol media.
- `backup/`: ekspor/impor JSON dengan batas ukuran, jumlah entri, tipe nilai, dan validasi sebelum perubahan preferensi.
- `usage/`: statistik Usage Access; data dihitung dari UsageStatsManager dan tidak disinkronkan ke server.

## Alur daftar aplikasi

1. `AppRepository.loadApps()` meminta aktivitas yang memiliki `ACTION_MAIN` dan kategori `CATEGORY_LAUNCHER`.
2. Urutan manual diterapkan; aplikasi baru ditambahkan setelah item yang sudah memiliki urutan.
3. `MainActivity` memuat daftar pada dispatcher background dan meneruskan state ke Compose.
4. Broadcast paket memicu refresh. Pada `PACKAGE_REMOVED` dengan `EXTRA_REPLACING=true`, pembersihan data ditunda karena itu adalah fase sementara saat update.
5. Uninstall sungguhan membersihkan favorit, hidden, dan urutan paket yang sudah tidak terpasang.

## Penyimpanan

- `launcher_settings`: preferensi tampilan, fitur, bahasa, tema, dan wallpaper.
- `launcher_preferences`: favorit, hidden apps, dan urutan App Drawer.
- `launcher_widgets`: ID widget lokal perangkat; sengaja tidak dimasukkan ke backup karena ID host tidak portabel.
- `recent_apps`: riwayat aplikasi yang dibuka dari launcher.

Backup JSON hanya memulihkan dua file preferensi yang didaftarkan `BackupManager`; key yang tidak ada pada berkas backup tidak dihapus. Status persetujuan Terms tidak ikut dicadangkan karena bersifat spesifik instalasi. URI wallpaper dari penyedia dokumen juga tidak portabel; saat restore URI tersebut dibersihkan agar launcher kembali ke wallpaper preset/bawaan. Android Auto Backup mengecualikan `launcher_settings.xml` dan `launcher_widgets.xml`; pengaturan portabel dipindahkan melalui fitur JSON manual. Widget ID tidak dipulihkan.

## Lifecycle widget

`MainActivity` memulai `AppWidgetHost.startListening()` saat Activity aktif dan menghentikannya saat berhenti. Penambahan widget mengikuti alur allocate → bind → configure (jika diperlukan) → persist. Jika penyimpanan gagal, ID widget dilepas agar tidak menjadi orphan.

## Privasi dan izin

- Tidak ada `QUERY_ALL_PACKAGES`; aplikasi ditemukan melalui query intent launcher yang dideklarasikan di manifest.
- Calendar, Usage Access, Notification Listener, WRITE_SETTINGS, dan Device Admin bersifat opsional atau memerlukan tindakan eksplisit pengguna.
- Notification Listener menghitung jumlah per paket secara default. Judul/isi hanya dibaca setelah opt-in `notification_preview`; konten tidak dikirim ke server oleh kode launcher.
- Tidak ada modul kontrol suara dalam basis proyek ini.
