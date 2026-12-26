# Baseline Profile & Benchmark

Modul `:baselineprofile` (`com.android.test`) berisi dua hal: **generator Baseline Profile** dan
**Macrobenchmark**. Keduanya memakai skenario yang sama (`LauncherJourneys.kt`): start dingin →
drawer bunga (buka, pan, cubit, cari) → Pengaturan.

| Komponen | Versi |
|---|---|
| `androidx.baselineprofile` (plugin) | 1.5.0 (mendukung AGP 9 tanpa `android.newDsl=false`) |
| `androidx.benchmark:benchmark-macro-junit4` | 1.5.0 |
| `androidx.profileinstaller:profileinstaller` | 1.4.1 (di `:app`) |

> Konfigurasi ini belum pernah dijalankan di perangkat oleh pembuatnya. Jalankan langkah 1–3 di
> bawah sekali dan laporkan bila ada selektor yang tidak cocok dengan UI.

## Prasyarat
- Perangkat atau emulator **API 28+** tersambung via `adb` (profil: emulator AOSP/Google APIs, atau
  perangkat fisik API 33+; benchmark: sebaiknya perangkat fisik, baterai ≥ 50%, layar menyala).
- Matikan animasi sistem **tidak** perlu; justru ukur dengan pengaturan default.
- Bahasa app bebas (selektor mendukung Indonesia dan Inggris). Dialog Terms diterima otomatis.

## 1. Buat Baseline Profile
```bash
./gradlew :app:generateBaselineProfile
```
Hasil: `app/src/main/generated/baselineProfiles/baseline-prof.txt` dan `startup-prof.txt`.
**Commit kedua file** agar build rilis (R8) memasukkannya ke APK/AAB. Ulangi setiap perubahan besar
pada alur start, drawer, atau Pengaturan.

## 2. Ukur manfaatnya
```bash
./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
```
(Bila nama tugas berbeda: `./gradlew :baselineprofile:tasks --all | grep -i connected`.)
Android Studio: buka kelas di `baselineprofile/src/main/java/...`, pilih varian `benchmarkRelease`.

| Kelas | Mengukur | Pembanding |
|---|---|---|
| `StartupBenchmarks` | `timeToInitialDisplayMs` (start dingin) | `None` vs `Partial(Require)` |
| `FrameTimingBenchmarks.drawer*` | jank saat buka drawer, pan, cari | `None` vs `Partial(Require)` |
| `FrameTimingBenchmarks.settings*` | jank saat buka dan scroll Pengaturan | `None` vs `Partial(Require)` |

Tes `*WithBaselineProfile` memakai `BaselineProfileMode.Require` dan akan **gagal bila langkah 1
belum dilakukan** (sengaja, agar tidak membandingkan dua kondisi yang sama).

Metrik yang dibaca: `timeToInitialDisplayMs` (P50/P90), `frameDurationCpuMs` P90/P99 dan
`frameOverrunMs` P99 (nilai negatif = frame selesai sebelum tenggat).

## 3. Telusuri jank dengan trace
Tiap run menyimpan trace Perfetto di `baselineprofile/build/outputs/connected_android_test_additional_output/`.
Buka di <https://ui.perfetto.dev>. Titik yang paling layak dicurigai (hasil review kode):
- `Modifier.blur` pada wallpaper dan layer offscreen layar penuh di `fadingEdges` (Home) pada GPU lemah.
- `LoveShapeDrawer`: banyak `graphicsLayer` per kelopak saat bloom/pan.
- Pemuatan ikon pertama kali (`IconCache.get`) saat membuka drawer dingin.

## Catatan teknis
- `app/src/benchmarkRelease` dan `app/src/nonMinifiedRelease` hanya berisi manifest `<profileable>`;
  build rilis produksi tidak menjadi profileable.
- Varian `benchmarkRelease`/`nonMinifiedRelease` dibuat oleh plugin dan ditandatangani debug
  (rilis tidak punya signing config di repo).
- `dexLayoutOptimization = true` memakai `startup-prof.txt`; bila ingin dimatikan, ubah di
  `app/build.gradle.kts` (blok `baselineProfile`).
- Selektor UI memakai `contentDescription`/teks yang sudah ada (mis. "Buka semua aplikasi",
  "Cari aplikasi", root Home berawalan "Home."). Bila label berubah, perbarui `LauncherJourneys.kt`.
- Pembuatan profil tidak dijalankan otomatis oleh build biasa maupun CI
  (`automaticGenerationDuringBuild = false`).
