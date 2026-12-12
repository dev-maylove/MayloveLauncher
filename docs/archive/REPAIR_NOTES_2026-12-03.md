> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Catatan Perbaikan — 3 Desember 2026

## Error dari log GitHub Actions

Kompilasi Kotlin gagal pada `AppRepository.kt` karena dua nama konstanta tidak dideklarasikan:

- `KEY_ORDER`
- `KEY_LEGACY`

## Perbaikan

- Membuat pembacaan urutan favorit menggunakan satu kunci utama `favorites_ordered`.
- Mendeklarasikan kunci kompatibilitas lama `favorites` untuk migrasi data `StringSet`.
- Menjadikan `loadFavorites()` memakai implementasi `loadFavoriteOrder()` agar logika pembacaan tidak bercabang dan tidak mengacu ke konstanta yang hilang.
- Mempertahankan penulisan favorit baru ke `favorites_ordered`.
- Mempertahankan workflow GitHub Actions yang mengunduh arsip source dari GitHub API, bukan melakukan checkout Git langsung. Cara ini menghindari negosiasi object format Git SHA-1/SHA-256 yang sebelumnya gagal.

## Validasi

Log yang diberikan menunjukkan dua error kompilasi tersebut pada job unit test dan build APK. File sumber serta workflow telah diperbarui untuk mengatasi penyebab yang terlihat pada log. Build Android belum dapat dijalankan di lingkungan ini karena Android SDK/Gradle project runtime tidak tersedia; keberhasilan APK harus dikonfirmasi pada GitHub Actions setelah perubahan diunggah.
