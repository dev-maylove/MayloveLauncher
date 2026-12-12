> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Audit mendalam Maylove Launcher — 4 Desember 2026

## Ruang lingkup
Audit dilakukan terhadap source ZIP yang diberikan: Android Manifest, Gradle Kotlin DSL, activity utama, repository aplikasi/favorit, Compose screen, preferences, widget host, notification listener, unit test, workflow CI, dan dokumentasi. Mockup interaktif ada di `mockup/index.html`.

## Ringkasan
Proyek sudah memiliki fondasi yang cukup baik: Compose, pemisahan repository, preferensi lokal, daftar aplikasi melalui intent launcher, widget host Android, dan notification listener yang tidak membaca isi notifikasi. Namun beberapa item di halaman Productivity hanya menyimpan nilai preferensi dan belum menjalankan fitur. Selain itu, layar pengelolaan widget sebelumnya tidak memiliki jalur navigasi yang jelas dari Settings, dan kegagalan membuka aplikasi yang baru dihapus/diubah dapat menimbulkan exception.

## Temuan dan tindakan

| Prioritas | Area | Temuan | Tindakan |
|---|---|---|---|
| Tinggi | Productivity settings | Toggle kalender, cuaca, media, well-being, statistik pemakaian, quick lock, baterai, rotasi, dan lainnya hanya menyimpan preferensi; tidak ada consumer runtime | Kontrol yang belum diimplementasikan sekarang dinonaktifkan dan diberi keterangan eksplisit. Mencegah status ON palsu |
| Tinggi | Widget navigation | `Screen.Widgets` tersedia, tetapi tidak ada jalur yang jelas dari halaman Settings; baris Add Custom Widget sebelumnya kosong | Baris tersebut diubah menjadi Manage Widgets dan dihubungkan ke layar widget/pemilih widget |
| Sedang | App launch | `getLaunchIntentForPackage()` dapat menghasilkan null; activity bisa hilang atau menolak start setelah daftar dimuat | `launchApp()` sekarang menangani null, `ActivityNotFoundException`, dan `SecurityException` dengan pesan singkat, bukan crash |
| Sedang | Placeholder navigation | Calendar Agenda, Hide Apps, Folders, dan Smart Search sebelumnya menerima klik tetapi tidak melakukan apa pun | Ditandai sebagai belum tersedia dan menampilkan feedback, bukan aksi kosong |
| Sedang | Gesture documentation | README sebelumnya menyatakan swipe up/down/left dan long-press Settings sudah tersedia; source HomeScreen yang diaudit hanya mengimplementasikan double-tap untuk membuka All Apps dan klik ikon pengaturan | Dokumentasi diperbarui agar tidak menjanjikan gesture yang belum ada; rancangan target gesture ditunjukkan di mockup |
| Sedang | Test coverage | Unit test hanya mencakup model daftar aplikasi; tidak ada UI/instrumentation test | Dicatat sebagai risiko tersisa; perlu tes perangkat untuk lifecycle, widget binding, permission, dan Compose UI |
| Rendah | Build reproducibility | ZIP tidak menyertakan Gradle Wrapper | Dicatat; wrapper perlu dibuat menggunakan Gradle 8.9/JDK 17 pada lingkungan build yang memiliki Gradle |

## Hal yang diperiksa dan dinilai baik
- Tidak ditemukan `QUERY_ALL_PACKAGES`; query package memakai intent yang relevan.
- Package receiver didaftarkan `RECEIVER_NOT_EXPORTED`.
- Notification listener hanya menghitung notifikasi aktif per package dan mengecualikan ongoing notification; tidak membaca title/text.
- Favorit disimpan sebagai urutan dan mendukung migrasi dari StringSet lama.
- Widget memakai `AppWidgetHost`, alokasi ID, binding, konfigurasi opsional, dan penyimpanan ID.
- Release mengaktifkan minify dan shrink resources.
- CI memisahkan job unit test dan assemble debug.

## Batasan yang belum diselesaikan
1. Gesture swipe up/down/left dan long-press belum diimplementasikan di source; mockup menampilkannya sebagai rancangan, bukan fitur aktif.
2. Integrasi kalender, cuaca, media control, music-app detection, usage stats, notification summary, hide apps, folders, smart search, quick lock, battery percentage, dan rotasi belum diimplementasikan.
3. UI/instrumentation test belum tersedia.
4. Tidak ada Gradle Wrapper di arsip.
5. Build Android tidak dapat diverifikasi pada lingkungan ini karena Gradle/Android SDK tidak tersedia. Perubahan Kotlin perlu dikonfirmasi dengan `:app:testDebugUnitTest` dan `:app:assembleDebug` di Android Studio atau CI.

## Verifikasi setelah ekstrak
```bash
gradle --version                         # Gradle 8.9, JDK 17
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```

## Isi paket
- `app/`: source Android yang diperbaiki.
- `docs/AUDIT_2026-12-04_DEEP.md`: hasil audit dan daftar residual.
- `mockup/index.html`: mockup interaktif responsive, dapat dibuka langsung di browser tanpa server.
