# Dokumentasi MaYlove Launcher

Dokumen aktif (selalu dirawat):

| Dokumen | Isi |
|---|---|
| [../README.md](../README.md) | Fitur, build, izin, batasan |
| [../CHANGELOG.md](../CHANGELOG.md) | Riwayat perubahan per versi |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Struktur proyek dan alur utama |

Referensi fitur (`reference/`):

| Dokumen | Isi |
|---|---|
| [HOME_DESIGN](reference/HOME_DESIGN.md) | Perilaku dan desain layar Home |
| [ADAPTIVE_MOTION_ENGINE](reference/ADAPTIVE_MOTION_ENGINE.md) | Anggaran animasi sesuai kondisi perangkat |
| [ALPHABET_ANIMATIONS](reference/ALPHABET_ANIMATIONS.md) | Animasi indeks alfabet |
| [APP_DRAWER_DRAG_DROP](reference/APP_DRAWER_DRAG_DROP.md) | Drag-and-drop di App Drawer |
| [DRAWER_ZOOM](reference/DRAWER_ZOOM.md) | Pinch-to-zoom dan pan App Drawer |
| [NOTIFICATION_ACCESS_TROUBLESHOOTING](reference/NOTIFICATION_ACCESS_TROUBLESHOOTING.md) | Akses notifikasi dan Restricted Settings |
| [PERMISSIONS](reference/PERMISSIONS.md) | Catatan izin (INTERNET dicabut, WRITE_SETTINGS) |
| [WALLPAPER_STUDIO](reference/WALLPAPER_STUDIO.md), [DEFAULT_WALLPAPER](reference/DEFAULT_WALLPAPER.md) | Wallpaper |

## Aturan perawatan
- Perubahan baru dicatat di `CHANGELOG.md`, bukan sebagai file baru di `docs/`.
- Hasil audit ringkas masuk ke CHANGELOG; laporan panjang boleh disimpan di `archive/` dengan nama `AUDIT_<tanggal>.md`.
- Isi `archive/` bersifat historis dan bisa tidak cocok dengan konfigurasi terkini.

## Arsip (32 berkas)

| Berkas | Judul |
|---|---|
| [ALPHABET_FAVORITES_UPDATE.md](archive/ALPHABET_FAVORITES_UPDATE.md) | Perubahan Home Maylove Launcher |
| [ALPHABET_INDEX_HALF_HEIGHT.md](archive/ALPHABET_INDEX_HALF_HEIGHT.md) | Alphabet Index — Half Screen Height |
| [AUDIT.md](archive/AUDIT.md) | Catatan Audit |
| [AUDIT_2026-12-03.md](archive/AUDIT_2026-12-03.md) | Audit & Perbaikan Maylove Launcher — 3 Desember 2026 |
| [AUDIT_2026-12-04.md](archive/AUDIT_2026-12-04.md) | Audit mendalam & perbaikan — 4 Desember 2026 |
| [AUDIT_2026-12-04_DEEP.md](archive/AUDIT_2026-12-04_DEEP.md) | Audit mendalam Maylove Launcher — 4 Desember 2026 |
| [AUDIT_2026-12-05.md](archive/AUDIT_2026-12-05.md) | Audit mendalam Maylove Launcher — 5 Desember 2026 |
| [AUDIT_2026-12-06.md](archive/AUDIT_2026-12-06.md) | Audit mendalam Maylove Launcher — 6 Desember 2026 |
| [AUDIT_ADAPTIVE_ICON_DENSITY_2026-12-08.md](archive/AUDIT_ADAPTIVE_ICON_DENSITY_2026-12-08.md) | Audit mendalam & perbaikan ikon adaptive (v1.2.4) |
| [AUDIT_ALPHABET_HAPTIC_GLOW_2026-12-04.md](archive/AUDIT_ALPHABET_HAPTIC_GLOW_2026-12-04.md) | Audit pass — Spring perf, haptic pattern, glow bloom (4 Des 2026) |
| [AUDIT_ALPHABET_PREMIUM_2026-12-04.md](archive/AUDIT_ALPHABET_PREMIUM_2026-12-04.md) | Audit & fix — Alphabet index premium (4 Des 2026) |
| [AUDIT_AND_DESIGN_RECOMMENDATIONS_2026-12-04.md](archive/AUDIT_AND_DESIGN_RECOMMENDATIONS_2026-12-04.md) | Audit mendalam & rekomendasi desain Maylove Launcher — 4 Desember 2026 |
| [AUDIT_AND_FIX_2026-12-07.md](archive/AUDIT_AND_FIX_2026-12-07.md) | MayloveLauncher — Audit & Perbaikan 7 Desember 2026 |
| [AUDIT_AND_WALLPAPER_FIX_2026-12-08.md](archive/AUDIT_AND_WALLPAPER_FIX_2026-12-08.md) | MaYLove Launcher — Audit & Wallpaper Repair 8 Desember 2026 |
| [AUDIT_DEEP_ADAPTIVE_ICON_2026-12-08.md](archive/AUDIT_DEEP_ADAPTIVE_ICON_2026-12-08.md) | MaYlove Launcher — Deep Audit & Adaptive Icon Repair |
| [AURORA_GLASS_REDESIGN_2026-12-04.md](archive/AURORA_GLASS_REDESIGN_2026-12-04.md) | Maylove Aurora Glass redesign — 2026-12-04 |
| [BUILD_ERROR_FIX_2026-12-04.md](archive/BUILD_ERROR_FIX_2026-12-04.md) | Build Error Fix — 2026-12-04 |
| [BUILD_ERROR_FIX_2026-12-05.md](archive/BUILD_ERROR_FIX_2026-12-05.md) | Build Error Fix — 5 December 2026 (follow-up) |
| [BUILD_ERROR_FIX_2026-12-05_API37.md](archive/BUILD_ERROR_FIX_2026-12-05_API37.md) | Build fix — compileSdk 37.2 (Android 17 QPR2) |
| [FIX_LOG_1.2.2.md](archive/FIX_LOG_1.2.2.md) | MaYLove Launcher 1.2.2 — Build Fix |
| [FLAGSHIP_ICON_PARALLAX_WIDGET_DEPTH_2026-12-05.md](archive/FLAGSHIP_ICON_PARALLAX_WIDGET_DEPTH_2026-12-05.md) | Maylove Launcher — Flagship Interaction Pass (2026-12-05) |
| [GRADLE_UPDATE_2026-12-07.md](archive/GRADLE_UPDATE_2026-12-07.md) | Gradle update - 7 December 2026 |
| [ICON_HOME_FIX.md](archive/ICON_HOME_FIX.md) | Perbaikan ikon dan Home Launcher Maylove |
| [LIQUID_HOLOGRAM_PREMIUM_MOTION_2026-12-06.md](archive/LIQUID_HOLOGRAM_PREMIUM_MOTION_2026-12-06.md) | Liquid Glass + Holographic Alphabet + Premium Motion |
| [NOTIFICATION_ACCESS_FLOW_FIX_2026-12-07.md](archive/NOTIFICATION_ACCESS_FLOW_FIX_2026-12-07.md) | Notification Access Flow Fix — 2026-12-07 |
| [PREMIUM_FLOWER_ICON_AND_DRAWER_MOTION_1_2_0.md](archive/PREMIUM_FLOWER_ICON_AND_DRAWER_MOTION_1_2_0.md) | MaYLove Launcher 1.2.0 — Flower Identity & Premium Drawer Motion |
| [PREMIUM_FLOWER_ICON_UPDATE.md](archive/PREMIUM_FLOWER_ICON_UPDATE.md) | Premium Flower App Icons |
| [PREMIUM_MOTION_GESTURES_WIDGET_GLASS_2026-12-05.md](archive/PREMIUM_MOTION_GESTURES_WIDGET_GLASS_2026-12-05.md) | Maylove Launcher — Premium Motion Pass (2026-12-05) |
| [PRODUCTIVITY_FUNCTIONALITY_FIX.md](archive/PRODUCTIVITY_FUNCTIONALITY_FIX.md) | Productivity Menu Functionality Update |
| [REPAIR_NOTES_2026-12-03.md](archive/REPAIR_NOTES_2026-12-03.md) | Catatan Perbaikan — 3 Desember 2026 |
| [TOOLCHAIN_LATEST_STABLE_2026-12-05.md](archive/TOOLCHAIN_LATEST_STABLE_2026-12-05.md) | Toolchain — latest stable versions verified 5 December 2026 |
| [TOOLCHAIN_UPGRADE_2026-12-05.md](archive/TOOLCHAIN_UPGRADE_2026-12-05.md) | Toolchain upgrade — 5 December 2026 |
