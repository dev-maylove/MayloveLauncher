> **Arsip historis.** Catatan ini bisa tidak sesuai konfigurasi saat ini (versi toolchain, izin, ikon). Rujukan terkini: [README](../../README.md), [CHANGELOG](../../CHANGELOG.md), [ARCHITECTURE](../ARCHITECTURE.md).

# Audit & fix — Alphabet index premium (4 Des 2026)

## Ruang lingkup
Audit mendalam terhadap interaksi indeks alfabet di Home dan All Apps, plus perbaikan animasi agar terasa premium.

## Temuan sebelumnya
- Scale huruf aktif hanya 1.4×, tanpa glow nyata (dokumen menyebut “Pop + Glow” tetapi glow tidak diimplementasikan).
- Bubble huruf fixed di `CenterStart`, tidak mengikuti posisi huruf/jari.
- Rail polos tanpa depth; font 10sp terasa kecil.
- Perhitungan indeks drag mengabaikan offset bintang favorit (★).
- Haptic sama untuk tap dan scrub; tidak ada dedupe saat drag di huruf yang sama.

## Perbaikan
1. **AlphabetRail premium (shared)** di `HomeScreen.kt`
   - Scale aktif ~1.7× + bloom glow pink di bawah huruf.
   - Spring under-damped (damping ≈ 0.52–0.62) untuk pop yang hidup.
   - Pill kaca semi-transparan di belakang rail.
   - Bubble 64dp dengan outer glow + shadow, teks 27sp SemiBold.
   - Bubble **melacak** indeks aktif / posisi jari (fraction 0–1, dianimasikan spring).
   - Drag index memperhitungkan fraksi bintang; haptic hanya saat huruf berganti.
2. **Home & All Apps** memakai komponen yang sama; bubble duplikat di parent dihapus.
3. Tinggi rail 0.55f, lebar 34dp agar glow dan bubble tidak terpotong.
4. Dokumentasi `ALPHABET_ANIMATIONS.md` dan `ALPHABET_INDEX_HALF_HEIGHT.md` diselaraskan.

## Validasi
- Diff source ditinjau; tidak ada crash path yang jelas pada gesture rail.
- Build Gradle penuh tidak dijalankan di lingkungan audit ini (butuh Android SDK). Disarankan:
  `gradle :app:assembleDebug` / workflow GitHub Actions.
