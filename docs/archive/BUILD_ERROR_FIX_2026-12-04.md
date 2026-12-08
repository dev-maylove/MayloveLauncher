> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Build Error Fix — 2026-12-04

Berdasarkan log GitHub Actions yang diberikan:

1. `AllAppsScreen.kt` — Mengganti `AnimatedVisibility` yang ter-resolve sebagai overload `ColumnScope` dan gagal dipanggil dari scope aktual dengan conditional `if` + `Box`. Bubble alfabet tetap tampil saat `activeLetter != null && !searching`; animasi masuk/keluar dilepas agar kompatibel dan build tidak bergantung pada overload scope.
2. `SettingsScreen.kt` — Mengubah changelog menjadi Kotlin triple-quoted string sehingga baris baru dan bullet tidak memutus literal string.

Error `Themes`, `Alphabet`, dan `redesign` adalah error berantai dari string yang tidak tertutup, bukan unresolved symbol independen.

Validasi yang dilakukan: pemeriksaan perubahan dan struktur source. Kompilasi Gradle/Android belum dijalankan di lingkungan ini; jalankan workflow CI kembali untuk konfirmasi build APK dan unit tests.
