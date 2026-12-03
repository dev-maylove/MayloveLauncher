# Struktur Project

```text
MayloveLauncher/
├── .github/workflows/android.yml
├── app/
│   ├── build.gradle.kts
│   ├── proguard-rules.pro
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/maylove/launcher/
│       │   │   ├── MainActivity.kt
│       │   │   ├── apps/
│       │   │   │   ├── AppInfo.kt
│       │   │   │   ├── AppListModel.kt      (logika daftar/pencarian/grup huruf, murni Kotlin)
│       │   │   │   └── AppRepository.kt
│       │   │   ├── launcher/
│       │   │   │   ├── LauncherHome.kt      (router layar)
│       │   │   │   ├── HomeScreen.kt        (jam + favorit + gesture)
│       │   │   │   ├── AllAppsScreen.kt     (A–Z, pencarian, slider huruf)
│       │   │   │   ├── AppEntry.kt          (baris aplikasi, menu, ikon, launchApp)
│       │   │   │   ├── WidgetScreens.kt
│       │   │   │   └── SettingsScreen.kt
│       │   │   ├── settings/LauncherSettings.kt
│       │   │   ├── notifications/
│       │   │   │   ├── LauncherNotificationListener.kt
│       │   │   │   └── NotificationCounts.kt
│       │   │   ├── ui/LauncherTheme.kt
│       │   │   └── widgets/
│       │   │       ├── LauncherWidgetHost.kt
│       │   │       └── WidgetStore.kt
│       │   └── res/ (values, values-night, drawable, mipmap-anydpi-v26)
│       └── test/java/com/maylove/launcher/apps/AppListModelTest.kt
├── docs/ (PROJECT_STRUCTURE.md, AUDIT.md)
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
└── README.md
```

## Alur widget
`MainActivity` mengalokasikan ID lewat `LauncherWidgetHost`, meminta izin bind bila perlu, menjalankan activity konfigurasi lewat API host, lalu menyimpan ID di `WidgetStore`. `LauncherHome.kt` hanya menampilkan widget dan menangani gesture.

## Rencana lanjutan
- Ikon aplikasi lewat PackageManager.
- Drag-and-drop widget di homescreen.
- Backup/restore preferensi.
- Badge notifikasi di `LauncherNotificationListener`.
