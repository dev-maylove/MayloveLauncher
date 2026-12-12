# Arsitektur & Struktur Proyek

Package: `com.maylove.launcher` · minSdk 26 · targetSdk 35 · compileSdk 36 · AGP 9.5.3 · Kotlin 2.5.0 · Jetpack Compose (BOM 2026.06.01)

```text
MayloveLauncher/
├── .github/workflows/android.yml      CI: unit test + assembleDebug (JDK 17, Gradle 9.9.4, Android SDK 36)
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── java/com/maylove/launcher/
│   │   ├── MainActivity.kt            Entry point, receiver paket, alur bind widget
│   │   ├── apps/                      AppInfo, AppRepository (daftar/favorit/urutan), AppListModel (logika murni, diuji), RecentAppsStore
│   │   ├── launcher/                  UI Compose
│   │   │   ├── LauncherHome.kt        Router layar
│   │   │   ├── HomeScreen / HomeKit / HomeExtras   Home: jam, favorit, blok info
│   │   │   ├── AllAppsScreen.kt       Daftar A–Z, pencarian
│   │   │   ├── AlphabetIndex.kt       Indeks alfabet
│   │   │   ├── AppEntry.kt            Baris/tile aplikasi, menu, IconCache
│   │   │   ├── GlassBubble.kt         Modifier gelembung kaca, pil pencarian, SparkleOrb
│   │   │   ├── LoveShapeDrawer.kt     App Drawer: tile bunga, garis gradien, pinch-to-zoom, fitFlowerLayout
│   │   │   ├── SettingsScreen.kt      Semua halaman pengaturan
│   │   │   ├── WidgetScreens.kt       Pemilih/pengelola widget
│   │   │   ├── WallpaperBackground / Wallpapers / MayLoveLiveWallpaperService
│   │   │   └── AdaptiveMotionEngine.kt  Anggaran animasi sesuai kondisi perangkat
│   │   ├── settings/                  LauncherSettings (SharedPreferences), ThemeSpec
│   │   ├── notifications/             LauncherNotificationListener, NotificationCounts
│   │   ├── media/NowPlaying.kt        Kartu media (opsional)
│   │   ├── usage/UsageRepository.kt   Statistik pemakaian (akses khusus)
│   │   ├── system/QuickLock.kt        Device admin, hanya force-lock
│   │   ├── backup/BackupManager.kt    Backup/restore JSON
│   │   ├── widgets/                   LauncherWidgetHost, WidgetStore
│   │   └── ui/                        LauncherTheme, GradientText (Text pengganti dengan gradien)
│   └── res/
│       ├── mipmap-{mdpi..xxxhdpi}/    ic_launcher_foreground, ic_launcher_monochrome
│       ├── mipmap-anydpi-v26/         ic_launcher, ic_launcher_round (adaptive)
│       ├── mipmap-anydpi-v33/         versi dengan layer monochrome (themed icons)
│       ├── drawable-nodpi/            wallpaper bawaan, tile_flower (tile bunga kaca)
│       ├── anim/ values/ values-night/ xml/
├── app/src/test/                      AppListModelTest, ThemeSpecTest, FlowerLayoutTest
└── docs/                              README.md (indeks), reference/, archive/
```

## Alur utama
- **Daftar aplikasi:** `AppRepository.loadApps()` mengambil activity launcher lewat `queryIntentActivities`, mengurutkan A–Z lalu menerapkan urutan manual pengguna. `MainActivity` menyegarkannya saat paket ditambah/dihapus/diubah dan membersihkan `IconCache`.
- **Ikon aplikasi:** `IconCache` (LruCache 96 entri, bitmap 192px) memuat ikon activity launcher, lalu jatuh ke ikon aplikasi. Bila **Ikon tema** aktif (Android 13+), layer `monochrome` diwarnai aksen tema (`ThemedIconStyle`); `styleVersion` memicu muat ulang ikon di Compose.
- **Ikon launcher sendiri:** layer adaptive 108dp dengan foreground per densitas; konten dijaga di zona aman 66dp.
- **Widget:** `MainActivity` mengalokasikan ID lewat `LauncherWidgetHost`, meminta izin bind bila perlu, menjalankan activity konfigurasi, lalu menyimpan ID di `WidgetStore`. ID widget tidak ikut backup.
- **Notifikasi & media:** `LauncherNotificationListener` hanya menghitung notifikasi per paket dan mengikuti sesi media; isi notifikasi tidak dibaca.
- **Backup:** `BackupManager` menyimpan `launcher_settings` dan `launcher_preferences` ke JSON; import memvalidasi penuh dan hanya menimpa berkas yang ada di cadangan.
